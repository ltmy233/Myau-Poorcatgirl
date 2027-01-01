package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 */

import java.lang.reflect.Field;

public final class RcFieldAccess<T> {
    private Field field;

    public RcFieldAccess(Class<?> clazz, String mcName, String[] srgNames, Class<?> type) {
        try {
            this.field = clazz.getDeclaredField(mcName);
            this.field.setAccessible(true);
            return;
        }
        catch (NoSuchFieldException noSuchFieldException) {
            if (srgNames != null) {
                for (String srg : srgNames) {
                    try {
                        this.field = clazz.getDeclaredField(srg);
                        this.field.setAccessible(true);
                        return;
                    }
                    catch (NoSuchFieldException noSuchFieldException2) {
                    }
                }
            }
            if (type != null) {
                block5: for (Class<?> c = clazz; c != null && this.field == null; c = c.getSuperclass()) {
                    for (Field f : c.getDeclaredFields()) {
                        if (!type.isAssignableFrom(f.getType())) continue;
                        this.field = f;
                        continue block5;
                    }
                }
                if (this.field != null) {
                    this.field.setAccessible(true);
                }
            }
            return;
        }
    }

    public T get(Object obj) {
        try {
            return (T)this.field.get(obj);
        }
        catch (IllegalAccessException e) {
            return null;
        }
    }

    public void set(Object obj, Object value) {
        try {
            this.field.set(obj, value);
        }
        catch (IllegalAccessException illegalAccessException) {
            // empty catch block
        }
    }

    public void setFinal(Object obj, Object value) {
        try {
            Field mods = Field.class.getDeclaredField("modifiers");
            mods.setAccessible(true);
            mods.setInt(this.field, this.field.getModifiers() & 0xFFFFFFEF);
            this.field.set(obj, value);
        }
        catch (Exception exception) {
            // empty catch block
        }
    }
}

