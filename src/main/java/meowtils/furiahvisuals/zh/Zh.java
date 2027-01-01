package meowtils.furiahvisuals.zh;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public final class Zh {
    static final Map<String, String> map = new HashMap<>(8500);
    static final Map<String, String> insensitive = new HashMap<>(8500);
    static final Map<String, String> cache = Collections.synchronizedMap(new LinkedHashMap<String, String>(256, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Entry<String, String> var1) {
            return this.size() > 1024;
        }
    });

    static String exact(String var0) {
        String var1 = map.get(var0);
        return var1 != null ? var1 : insensitive.get(var0.toLowerCase(Locale.ROOT));
    }

    public static String text(String var0) {
        if (var0 != null && !var0.isEmpty() && var0.length() <= 1600) {
            String var1 = map.get(var0);
            if (var1 != null) {
                return var1;
            } else {
                boolean var2 = false;

                for (int var3 = 0; var3 < var0.length(); var3++) {
                    char var4 = var0.charAt(var3);
                    if (var4 < 128 && Character.isLetter(var4)) {
                        var2 = true;
                        break;
                    }
                }

                if (!var2) {
                    return var0;
                } else {
                    var1 = cache.get(var0);
                    if (var1 != null) {
                        return var1;
                    } else {
                        var1 = parts(var0, 0);
                        cache.put(var0, var1);
                        return var1;
                    }
                }
            }
        } else {
            return var0;
        }
    }

    static String parts(String var0, int var1) {
        if (var0.length() != 0 && var1 <= 4) {
            String var2 = exact(var0);
            if (var2 != null) {
                return var2;
            } else {
                String var3 = var0.trim();
                if (!var0.equals(var3)) {
                    int var13 = var0.indexOf(var3);
                    return var0.substring(0, var13) + parts(var3, var1 + 1) + var0.substring(var13 + var3.length());
                } else if (!var0.startsWith("/") && !var0.contains("://")) {
                    for (String var7 : new String[]{" (click to pick)", " (click to edit, right-click for more)", " (click to open)"}) {
                        if (var0.endsWith(var7)) {
                            return parts(var0.substring(0, var0.length() - var7.length()).trim(), var1 + 1) + exact(var7.trim());
                        }
                    }

                    for (String var18 : new String[]{"  ·  ", " · ", " › ", " → ", ": ", "  (", " (", "  — ", " / ", "  "}) {
                        int var8 = var0.indexOf(var18);
                        if (var8 > 0 && var8 + var18.length() < var0.length()) {
                            String var9 = parts(var0.substring(0, var8), var1 + 1);
                            String var10 = parts(var0.substring(var8 + var18.length()), var1 + 1);
                            return var9 + var18 + var10;
                        }
                    }

                    for (String var19 : new String[]{
                        "Turn ",
                        "Toggle ",
                        "Usage: ",
                        "Loading ",
                        "Editing ",
                        "Open ",
                        "Saved as \"",
                        "Loaded \"",
                        "Deleted \"",
                        "Duplicated \"",
                        "Imported \"",
                        "Updated \"",
                        "Renamed to \"",
                        "No presets match “",
                        "No options match “",
                        "No setting in any section matches “",
                        "Missing: "
                    }) {
                        if (var0.startsWith(var19)) {
                            String var20 = exact(var19.trim());
                            if (var20 == null) {
                                var20 = var19.startsWith("Usage") ? "用法：" : (!var19.startsWith("Turn") && !var19.startsWith("Toggle") ? null : "切换");
                            }

                            if (var20 != null) {
                                return var20 + " " + parts(var0.substring(var19.length()), var1 + 1);
                            }
                        }
                    }

                    return var0.matches("[0-9]+ (matches|results|settings|items|of [0-9]+)")
                        ? var0.replace(" matches", " 个匹配项")
                            .replace(" results", " 个结果")
                            .replace(" settings", " 项设置")
                            .replace(" items", " 个物品")
                            .replace(" of ", " / ")
                        : var0;
                } else {
                    return var0;
                }
            }
        } else {
            return var0;
        }
    }

    public static String[] choices(String[] var0) {
        if (var0 == null) {
            return null;
        } else {
            String[] var1 = (String[])var0.clone();

            for (int var2 = 0; var2 < var1.length; var2++) {
                var1[var2] = text(var1[var2]);
            }

            return var1;
        }
    }

    public static String[] aliases(String[] var0, String var1, String var2, String[] var3) {
        LinkedHashSet var4 = new LinkedHashSet();
        if (var0 != null) {
            Collections.addAll(var4, var0);
        }

        if (var1 != null) {
            var4.add(var1);
        }

        if (var2 != null) {
            var4.add(var2);
        }

        if (var3 != null) {
            Collections.addAll(var4, var3);
        }

        var4.remove(null);
        return (String[])var4.toArray(new String[0]);
    }

    static {
        ZhWords.init(map);

        for (Entry var1 : map.entrySet()) {
            insensitive.putIfAbsent(((String)var1.getKey()).trim().toLowerCase(Locale.ROOT), (String)var1.getValue());
        }
    }
}
