package meowtils.furiahvisuals.compat;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP 名 → SRG 名 的查找表。
 * <p>发布出去的 jar 会被 reobf 成 SRG（{@code field_71424_I} / {@code func_78472_g}），
 * 但源码里所有反射都按 MCP 名（{@code mcProfiler} / {@code updateLightmap}）去找，
 * 运行时必然 {@link NoSuchFieldException}。这里把整张对照表打进资源，
 * 反射找不到时先换成 SRG 名再试一次。
 * <p>表来自构建期导出的 {@code furiah_srg.txt}，格式：
 * <pre>
 * F owner mcpName srgName
 * M owner mcpName (paramDesc) srgName
 * </pre>
 */
public final class SrgNames {
    private static final String RESOURCE = "/furiah_srg.txt";
    private static final char SEP = '\u0000';
    private static Map<String, String> FIELDS;
    private static Map<String, List<String>> METHODS;
    private static boolean loaded;

    private SrgNames() {
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }

        loaded = true;
        Map<String, String> fields = new HashMap<>(8192);
        Map<String, List<String>> methods = new HashMap<>(16384);

        try (InputStream in = SrgNames.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                return;
            }

            BufferedReader r = new BufferedReader(new InputStreamReader(in, Charset.forName("UTF-8")));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.length() < 5) {
                    continue;
                }

                char kind = line.charAt(0);
                if (kind == 'F') {
                    int a = line.indexOf(' ', 2);
                    int b = a < 0 ? -1 : line.indexOf(' ', a + 1);
                    if (b < 0) {
                        continue;
                    }

                    fields.put(line.substring(2, a) + SEP + line.substring(a + 1, b), line.substring(b + 1));
                } else if (kind == 'M') {
                    int a = line.indexOf(' ', 2);
                    int b = a < 0 ? -1 : line.indexOf(' ', a + 1);
                    int c = b < 0 ? -1 : line.indexOf(' ', b + 1);
                    if (c < 0) {
                        continue;
                    }

                    String key = line.substring(2, a) + SEP + line.substring(a + 1, b) + SEP + line.substring(b + 1, c);
                    String srg = line.substring(c + 1);
                    List<String> list = methods.get(key);
                    if (list == null) {
                        list = new ArrayList<>(2);
                        methods.put(key, list);
                    }

                    list.add(srg);
                }
            }
        } catch (Throwable ignored) {
        }

        FIELDS = fields;
        METHODS = methods;
    }

    /** 返回 MCP 字段名对应的 SRG 名，没有就返回 null。 */
    public static String field(Class<?> owner, String mcpName) {
        load();
        if (FIELDS == null || owner == null || mcpName == null) {
            return null;
        }

        for (Class<?> k = owner; k != null && k != Object.class; k = k.getSuperclass()) {
            String srg = FIELDS.get(internal(k) + SEP + mcpName);
            if (srg != null) {
                return srg;
            }
        }

        return null;
    }

    /** 返回 MCP 方法名对应的 SRG 候选名，没有就返回 null。 */
    public static List<String> methods(Class<?> owner, String mcpName, Class<?>... params) {
        load();
        if (METHODS == null || owner == null || mcpName == null) {
            return null;
        }

        String desc = paramDescriptor(params);
        for (Class<?> k = owner; k != null && k != Object.class; k = k.getSuperclass()) {
            List<String> srg = METHODS.get(internal(k) + SEP + mcpName + SEP + desc);
            if (srg != null && !srg.isEmpty()) {
                return srg;
            }
        }

        return null;
    }

    private static String internal(Class<?> c) {
        return c.getName().replace('.', '/');
    }

    /** 只拼参数段，返回形如 {@code (Ljava/io/InputStream;)}。 */
    private static String paramDescriptor(Class<?>... params) {
        StringBuilder b = new StringBuilder("(");
        if (params != null) {
            for (Class<?> p : params) {
                if (p == null) {
                    return b.append(")").toString();
                }

                if (p.isPrimitive()) {
                    if (p == int.class) {
                        b.append('I');
                    } else if (p == long.class) {
                        b.append('J');
                    } else if (p == float.class) {
                        b.append('F');
                    } else if (p == double.class) {
                        b.append('D');
                    } else if (p == boolean.class) {
                        b.append('Z');
                    } else if (p == byte.class) {
                        b.append('B');
                    } else if (p == char.class) {
                        b.append('C');
                    } else if (p == short.class) {
                        b.append('S');
                    } else {
                        b.append('V');
                    }
                } else {
                    if (p.isArray()) {
                        Class<?> e = p;
                        while (e.isArray()) {
                            b.append('[');
                            e = e.getComponentType();
                        }

                        if (e.isPrimitive()) {
                            b.append(paramDescriptor(e).charAt(1));
                        } else {
                            b.append('L').append(internal(e)).append(';');
                        }
                    } else {
                        b.append('L').append(internal(p)).append(';');
                    }
                }
            }
        }

        return b.append(')').toString();
    }
}
