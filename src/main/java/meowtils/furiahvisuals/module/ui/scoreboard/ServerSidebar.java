package meowtils.furiahvisuals.module.ui.scoreboard;

import java.util.Arrays;
import meowtils.furiahvisuals.module.MiniSection;
import meowtils.furiahvisuals.module.ui.UiModule;
import meowtils.furiahvisuals.setting.BooleanSetting;

public final class ServerSidebar {
    static final String KEY = "scoreboard.nativeSidebar";
    private static BooleanSetting original;
    private static ScoreboardElement element;
    private static boolean failed;

    public static void install(UiModule var0, MiniSection var1, ScoreboardElement var2) {
        BooleanSetting var3 = new BooleanSetting("scoreboard.nativeSidebar", "使用原版计分板", "让 Lunar 或 Minecraft 直接绘制服务器侧栏。要使用 Furiah 的计分板样式，请关闭此项。", true);
        var3.group("Style");
        var0.addOwned(var1, var3);
        element = var2;
        original = var3;
        failed = false;
    }

    public static void failed() {
        failed = true;
    }

    public static boolean custom() {
        try {
            return original != null && !original.get() && !failed && element != null && element.on() && element.hookIn() && !ScoreboardElement.labyModDraws();
        } catch (RuntimeException | LinkageError var1) {
            failed = true;
            return false;
        }
    }

    public static String[] mainRows(String[] var0) {
        String[] var1 = Arrays.copyOf(var0, var0.length + 1);
        System.arraycopy(var1, 1, var1, 2, var0.length - 1);
        var1[1] = "scoreboard.nativeSidebar";
        return var1;
    }
}
