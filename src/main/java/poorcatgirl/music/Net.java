package poorcatgirl.music;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Authenticator;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.List;

/**
 * 音乐模块统一的出网入口。
 * <p>
 * 三处网络（API 请求、音频下载、封面下载）都从这里拿连接，代理配置一份、全局生效：
 * <ul>
 *     <li>{@code Off} —— 直连</li>
 *     <li>{@code System} —— 用系统/IE 代理：先问 JVM 的 ProxySelector，
 *         拿不到就自己读注册表（HKCU\...\Internet Settings）</li>
 *     <li>{@code Custom} —— 自己填服务器、端口、用户名、密码，HTTP 或 SOCKS</li>
 * </ul>
 * 配置来自 {@link MusicSettings}，所以 ClickGui 里改完立刻生效，不用重启。
 */
public final class Net {
    private static final String REG_PATH =
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Internet Settings";
    private static final long SYSTEM_REFRESH_MS = 30000L;

    private static String appliedKey = "";
    private static Proxy proxy;
    private static String authHeader;
    private static String label = "Direct";
    private static long resolvedAt;

    private Net() {
    }

    /**
     * 启动时调一次：选 System 模式时得在第一次用到 ProxySelector 之前
     * 把 {@code java.net.useSystemProxies} 打开，之后再设就晚了。
     */
    public static void prepare() {
        try {
            if ("System proxy".equalsIgnoreCase(MusicSettings.mode("Proxy", "No proxy"))) {
                System.setProperty("java.net.useSystemProxies", "true");
            }
        } catch (Throwable ignored) {
        }
    }

    /** 所有音乐相关请求都走这里。 */
    public static HttpURLConnection open(String address) throws IOException {
        resolve();
        URL url = new URL(address);
        HttpURLConnection connection = proxy == null
                ? (HttpURLConnection) url.openConnection()
                : (HttpURLConnection) url.openConnection(proxy);
        if (authHeader != null && "http".equalsIgnoreCase(url.getProtocol())) {
            connection.setRequestProperty("Proxy-Authorization", authHeader);
        }
        return connection;
    }

    /** 给命令和界面显示用，例如 {@code HTTP 127.0.0.1:5200}。 */
    public static String describe() {
        resolve();
        return label;
    }

    /** 当前是不是真的走代理，用来判断连接失败要不要提示用户。 */
    public static boolean proxied() {
        resolve();
        return proxy != null;
    }

    private static synchronized void resolve() {
        String mode = trim(MusicSettings.mode("Proxy", "No proxy"), "No proxy");
        String type = trim(MusicSettings.mode("Proxy Type", "HTTP"), "HTTP");
        String host = trim(MusicSettings.mode("Proxy Host", "127.0.0.1"), "127.0.0.1");
        String portText = trim(MusicSettings.mode("Proxy Port", "5200"), "5200");
        String user = trim(MusicSettings.mode("Proxy User", ""), "");
        String pass = trim(MusicSettings.mode("Proxy Pass", ""), "");

        boolean system = "System proxy".equalsIgnoreCase(mode);
        long now = System.currentTimeMillis();
        String key = mode + '|' + type + '|' + host + '|' + portText + '|' + user + '|' + pass;
        if (key.equals(appliedKey) && (!system || now - resolvedAt < SYSTEM_REFRESH_MS)) {
            return;
        }
        appliedKey = key;
        resolvedAt = now;
        proxy = null;
        authHeader = null;
        label = "Direct";

        if (mode.isEmpty() || "No proxy".equalsIgnoreCase(mode)) {
            return;
        }
        if (system) {
            Proxy found = systemProxy();
            if (found == null) {
                label = "System (direct)";
            } else {
                proxy = found;
                label = "System " + found.address();
            }
            return;
        }
        int port = parseInt(portText, 5200);
        if (host.isEmpty() || port <= 0) {
            label = "Bad proxy " + host + ':' + portText;
            return;
        }
        InetSocketAddress address = new InetSocketAddress(host, port);
        if (address.isUnresolved()) {
            label = "Unknown host " + host;
            return;
        }
        boolean socks = "SOCKS".equalsIgnoreCase(type);
        proxy = new Proxy(socks ? Proxy.Type.SOCKS : Proxy.Type.HTTP, address);
        label = (socks ? "SOCKS " : "HTTP ") + host + ':' + port;
        if (!user.isEmpty()) {
            installAuth(host, port, user, pass);
            if (socks) {
                System.setProperty("java.net.socks.username", user);
                System.setProperty("java.net.socks.password", pass);
            } else {
                authHeader = "Basic " + base64(user + ':' + pass);
            }
        }
    }

    private static void installAuth(final String host, final int port, final String user, final String pass) {
        Authenticator.setDefault(new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                if (getRequestorType() != RequestorType.PROXY) {
                    return null;
                }
                String asking = getRequestingHost();
                if (asking == null || !asking.equalsIgnoreCase(host) || getRequestingPort() != port) {
                    return null;
                }
                return new PasswordAuthentication(user, pass.toCharArray());
            }
        });
    }

    private static Proxy systemProxy() {
        try {
            List<Proxy> found = ProxySelector.getDefault().select(new URI("https://music.163.com/"));
            for (Proxy candidate : found) {
                if (candidate.type() != Proxy.Type.DIRECT && candidate.address() != null) {
                    return candidate;
                }
            }
        } catch (Throwable ignored) {
        }
        return registryProxy();
    }

    /** JVM 没读到系统代理时，直接翻注册表里 IE 那份。 */
    private static Proxy registryProxy() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return null;
        }
        String enabled = reg("ProxyEnable");
        if (enabled == null || !(enabled.contains("0x1") || enabled.trim().endsWith(" 1"))) {
            return null;
        }
        String server = reg("ProxyServer");
        if (server == null || server.isEmpty()) {
            return null;
        }
        if (server.contains("=")) {
            String chosen = null;
            for (String part : server.split(";")) {
                int eq = part.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String scheme = part.substring(0, eq).trim();
                if (scheme.equalsIgnoreCase("https")) {
                    chosen = part.substring(eq + 1).trim();
                    break;
                }
                if (scheme.equalsIgnoreCase("http")) {
                    chosen = part.substring(eq + 1).trim();
                }
            }
            if (chosen == null) {
                return null;
            }
            server = chosen;
        }
        String host;
        String portText;
        int colon = server.lastIndexOf(':');
        if (colon > 0) {
            host = server.substring(0, colon).trim();
            portText = server.substring(colon + 1).trim();
        } else {
            host = server.trim();
            portText = "80";
        }
        int port = parseInt(portText, 80);
        if (host.isEmpty() || port <= 0) {
            return null;
        }
        InetSocketAddress address = new InetSocketAddress(host, port);
        if (address.isUnresolved()) {
            return null;
        }
        return new Proxy(Proxy.Type.HTTP, address);
    }

    private static String reg(String name) {
        BufferedReader reader = null;
        try {
            ProcessBuilder builder = new ProcessBuilder("reg", "query", REG_PATH, "/v", name);
            builder.redirectErrorStream(true);
            Process process = builder.start();
            reader = new BufferedReader(new InputStreamReader(process.getInputStream(), Charset.defaultCharset()));
            String line;
            while ((line = reader.readLine()) != null) {
                int at = line.indexOf(name);
                if (at < 0) {
                    continue;
                }
                String[] parts = line.substring(at + name.length()).trim().split("\\s+", 2);
                if (parts.length == 2) {
                    return parts[1].trim();
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }

    private static String base64(String text) {
        try {
            return java.util.Base64.getEncoder().encodeToString(text.getBytes("UTF-8"));
        } catch (Throwable e) {
            return javax.xml.bind.DatatypeConverter.printBase64Binary(text.getBytes());
        }
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String trim(String text, String fallback) {
        return text == null ? fallback : text.trim();
    }
}
