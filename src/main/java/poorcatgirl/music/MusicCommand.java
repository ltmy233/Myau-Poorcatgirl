package poorcatgirl.music;

import java.util.Locale;
import java.net.HttpURLConnection;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import org.lwjgl.input.Keyboard;

public final class MusicCommand {
    private static final String COMMAND = ".music";

    private MusicCommand() {
    }

    public static boolean handle(Minecraft mc, String message) {
        return handle(mc, message, true);
    }

    public static boolean handle(Minecraft mc, String message, boolean echo) {
        String trimmed = message.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String[] words = trimmed.split("\\s+");
        if (!words[0].equalsIgnoreCase(COMMAND)) {
            return false;
        }
        if (echo) {
            mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(message));
        }
        String rest = trimmed.substring(Math.min(trimmed.length(), COMMAND.length())).trim();
        String action = rest.toLowerCase(Locale.ROOT);
        MusicPlayer player = Music.get().player;
        if (rest.isEmpty()) {
            open(mc, null);
        } else if (action.equals("pause") || action.equals("play")) {
            player.toggle();
        } else if (action.equals("next")) {
            player.next();
        } else if (action.equals("prev") || action.equals("previous")) {
            player.previous();
        } else if (action.equals("stop")) {
            player.stop();
        } else if (action.equals("logout")) {
            Music.get().logout();
            say(mc, "Logged out of NetEase Cloud Music");
        } else if (action.equals("resethud")) {
            MusicHud.resetPosition();
        } else if (action.equals("3d") || action.equals("3D")) {
            boolean on = !MusicSettings.check("3D Player", true);
            MusicSettings.set("3D Player", String.valueOf(on));
            poorcatgirl.module.modules.NeteaseMusic.syncFromSettings();
            say(mc, "3D card " + (on ? "on" : "off"));
        } else if (action.equals("set") || action.startsWith("set ")) {
            String[] parts = rest.substring(3).trim().split("\\s+", 2);
            if (parts.length < 2) {
                say(mc, MusicSettings.describe());
            } else {
                String result = MusicSettings.set(parts[0], parts[1]);
                say(mc, result == null ? "Unknown setting or value: " + rest.substring(3).trim() : result);
                poorcatgirl.module.modules.NeteaseMusic.syncFromSettings();
            }
        } else if (action.equals("proxy") || action.equals("proxytest")) {
            testProxy(mc);
        } else {
            open(mc, rest);
        }
        return true;
    }

    public static void onKey(Minecraft mc, int key) {
        if (key == Keyboard.KEY_NONE || key != MusicSettings.playerKey || Keyboard.isKeyDown(Keyboard.KEY_F3)) {
            return;
        }
        if (VisionMusic.isActive()) {
            VisionMusic.close();
        } else {
            open(mc, null);
        }
    }

    public static void open(Minecraft mc, String search) {
        if (MusicSettings.check("3D Player", true) && VisionMusic.open(mc, search)) {
            return;
        }
        mc.displayGuiScreen(new GuiMusic(search));
    }

    /**
     * {@code .music proxy} —— 打印当前代理配置，再真连一次 music.163.com 看通不通。
     * 测试放后台跑，别把渲染线程卡死。
     */
    private static void testProxy(final Minecraft mc) {
        say(mc, "Proxy: " + Net.describe());
        Thread thread = new Thread(new Runnable() {
            public void run() {
                long start = System.currentTimeMillis();
                String result;
                HttpURLConnection connection = null;
                try {
                    connection = Net.open("https://music.163.com/");
                    connection.setConnectTimeout(8000);
                    connection.setReadTimeout(8000);
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                    int status = connection.getResponseCode();
                    result = "§aOK §7HTTP " + status + " §8· " + (System.currentTimeMillis() - start) + "ms";
                } catch (Throwable e) {
                    String message = e.getMessage();
                    result = "§cFAIL §7" + e.getClass().getSimpleName()
                            + (message == null ? "" : " (" + message + ")");
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
                final String text = result;
                mc.addScheduledTask(new Runnable() {
                    public void run() {
                        say(mc, text);
                    }
                });
            }
        }, "Music proxy test");
        thread.setDaemon(true);
        thread.start();
    }

    static void say(Minecraft mc, String text) {
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(new ChatComponentText("§7[Music] §f" + text));
        }
    }
}
