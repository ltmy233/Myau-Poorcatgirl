package meowtils.furiahvisuals.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ReflectionHelper {
    private ReflectionHelper() {
    }

    /**
     * 按名字找字段。开发环境里传的 MCP 名直接命中；
     * 发布 jar 被 reobf 之后字段只剩 SRG 名，这里会自动换算。
     */
    public static Field findField(Class<?> clazz, String... fieldNames) {
        Exception failed = null;

        for (String name : fieldNames) {
            if (name == null) {
                continue;
            }

            try {
                Field f = clazz.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Exception var8) {
                failed = var8;
            }

            String srg = SrgNames.field(clazz, name);
            if (srg != null && !srg.equals(name)) {
                try {
                    Field f = clazz.getDeclaredField(srg);
                    f.setAccessible(true);
                    return f;
                } catch (Exception var9) {
                    failed = var9;
                }
            }
        }

        throw new ReflectionHelper.UnableToFindFieldException(fieldNames, failed);
    }

    /**
     * 按名字找方法。规则同 {@link #findField}：先 MCP 名，再 SRG 名。
     */
    public static Method findMethod(Class<?> clazz, Object instance, String[] methodNames, Class<?>... methodTypes) {
        Exception failed = null;

        for (String name : methodNames) {
            if (name == null) {
                continue;
            }

            try {
                Method m = clazz.getDeclaredMethod(name, methodTypes);
                m.setAccessible(true);
                return m;
            } catch (Exception var10) {
                failed = var10;
            }

            java.util.List<String> candidates = SrgNames.methods(clazz, name, methodTypes);
            if (candidates != null) {
                for (String srg : candidates) {
                    if (srg.equals(name)) {
                        continue;
                    }

                    try {
                        Method m = clazz.getDeclaredMethod(srg, methodTypes);
                        m.setAccessible(true);
                        return m;
                    } catch (Exception var11) {
                        failed = var11;
                    }
                }
            }
        }

        throw new ReflectionHelper.UnableToFindMethodException(methodNames, failed);
    }

    public static class UnableToFindFieldException extends RuntimeException {
        public UnableToFindFieldException(String[] names, Exception cause) {
            super(String.join("/", names), cause);
        }
    }

    public static class UnableToFindMethodException extends RuntimeException {
        public UnableToFindMethodException(String[] names, Exception cause) {
            super(String.join("/", names), cause);
        }
    }
}
