package meowtils.furiahvisuals.zh;

import meowtils.furiahvisuals.gui.SmoothFont;

public final class ZhGlyph {
    public static boolean has(SmoothFont var0, char var1, int var2) {
        return var0.glyph(var1, var2) != null;
    }
}
