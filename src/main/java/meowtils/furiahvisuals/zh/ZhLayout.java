package meowtils.furiahvisuals.zh;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import meowtils.furiahvisuals.gui.Theme;
import meowtils.furiahvisuals.gui.Ui;

public final class ZhLayout {
    private static String last;
    private static float lastW;
    private static List<String> tipLines;

    public static List<String> lines(String var0, float var1, float var2) {
        String var3 = Zh.text(var0);
        ArrayList var4 = new ArrayList();
        if (var3 != null && !var3.isEmpty()) {
            for (String var8 : var3.split("\\r?\\n", -1)) {
                BreakIterator var9 = BreakIterator.getLineInstance(Locale.SIMPLIFIED_CHINESE);
                var9.setText(var8);
                String var10 = "";
                int var11 = var9.first();

                for (int var12 = var9.next(); var12 != -1; var12 = var9.next()) {
                    String var13 = var8.substring(var11, var12);
                    if (!var10.isEmpty() && Ui.width(var10 + var13, var1) > var2) {
                        var4.add(var10.trim());
                        var10 = "";
                    }

                    int var14 = 0;

                    while (var14 < var13.length()) {
                        int var15 = var13.codePointAt(var14);
                        String var16 = new String(Character.toChars(var15));
                        var14 += var16.length();
                        if (!var10.isEmpty() || !Character.isWhitespace(var15)) {
                            if (!var10.isEmpty() && Ui.width(var10 + var16, var1) > var2) {
                                var4.add(var10.trim());
                                var10 = "";
                            }

                            var10 = var10 + var16;
                        }
                    }

                    var11 = var12;
                }

                if (!var10.isEmpty() || var8.isEmpty()) {
                    var4.add(var10.trim());
                }
            }

            return var4;
        } else {
            return var4;
        }
    }

    public static void importLines(List<String> var0, List<Integer> var1, String var2, int var3, float var4) {
        for (String var6 : lines(var2, 8.2F, var4)) {
            var0.add(var6);
            var1.add(var3);
        }
    }

    public static void tooltip(String var0, float var1, float var2, float var3, float var4, float var5) {
        if (var0 != null && !var0.isEmpty() && !(var1 < 0.45F) && !(var4 < 30.0F) && !(var5 < 30.0F)) {
            float var6 = Math.max(14.0F, Math.min(340.0F, var4 - 22.0F));
            if (!var0.equals(last) || var6 != lastW) {
                tipLines = lines(var0, 8.6F, var6);
                last = var0;
                lastW = var6;
            }

            if (!tipLines.isEmpty()) {
                float var7 = 0.0F;

                for (String var9 : tipLines) {
                    var7 = Math.max(var7, Ui.width(var9, 8.6F));
                }

                var7 = Math.min(var4 - 8.0F, var7 + 16.0F);
                float var18 = 10.0F + (float)tipLines.size() * 11.5F;
                float var19 = Math.max(4.0F, Math.min(var2 + 12.0F, var4 - var7 - 4.0F));
                float var10 = var3 + 15.0F;
                if (var10 + var18 > var5 - Ui.offsetY - 4.0F) {
                    var10 = Math.max(3.0F, var3 - var18 - 6.0F);
                }

                Ui.pushAlpha(Math.min(1.0F, (var1 - 0.45F) / 0.15F));

                try {
                    Ui.shadow(var19, var10 + 2.0F, var7, var18, 6.0F, 8.0F, Theme.LIGHT ? 1073741824 : -2013265920);
                    Ui.roundRect(var19, var10, var7, var18, 6.0F, Theme.TOOLTIP);
                    Ui.outline(var19, var10, var7, var18, 6.0F, 0.8F, Theme.TOOLTIP_BORDER);
                    float var11 = var10 + 10.0F;

                    for (String var13 : tipLines) {
                        Ui.textMiddle(var13, var19 + 8.0F, var11, 8.6F, Theme.TEXT, false);
                        var11 += 11.5F;
                    }
                } finally {
                    Ui.popAlpha();
                }
            }
        }
    }
}
