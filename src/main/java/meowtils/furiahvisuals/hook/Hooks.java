package meowtils.furiahvisuals.hook;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meowtils.furiahvisuals.compat.SrgNames;

public final class Hooks {
    public static final Set<String> INSTALLED = Collections.synchronizedSet(new HashSet<>());

    private Hooks() {
    }

    public static boolean has(String hook) {
        return INSTALLED.contains(hook);
    }

    static void on(String... hooks) {
        Collections.addAll(INSTALLED, hooks);
    }

    public static void onHooks(String... hooks) {
        Hooks.on(hooks);
    }

    public static void offHooks(String... hooks) {
        Hooks.off(hooks);
    }

    static void off(String... hooks) {
        for (String h : hooks) {
            INSTALLED.remove(h);
        }
    }

    /**
     * 按名字找字段：先把给的名字全试一遍（开发环境是 MCP 名），
     * 都找不到就过一遍 SRG 名（发布 jar 被 reobf 之后只剩 SRG 名）。
     */
    public static Field field(Class<?> owner, String... names) {
        for (String n : names) {
            if (n == null) {
                continue;
            }

            try {
                Field f = owner.getDeclaredField(n);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }

            String srg = SrgNames.field(owner, n);
            if (srg != null && !srg.equals(n)) {
                try {
                    Field f = owner.getDeclaredField(srg);
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException ignored) {
                }
            }
        }

        return null;
    }

    /**
     * 按名字找方法，规则同上：先 MCP 名，再 SRG 名。
     */
    public static Method method(Class<?> owner, String[] names, Class<?>... params) {
        for (String n : names) {
            if (n == null) {
                continue;
            }

            try {
                Method m = owner.getDeclaredMethod(n, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {
            }

            List<String> candidates = SrgNames.methods(owner, n, params);
            if (candidates != null) {
                for (String srg : new ArrayList<>(candidates)) {
                    if (srg.equals(n)) {
                        continue;
                    }

                    try {
                        Method m = owner.getDeclaredMethod(srg, params);
                        m.setAccessible(true);
                        return m;
                    } catch (NoSuchMethodException ignored) {
                    }
                }
            }
        }

        return null;
    }
}
