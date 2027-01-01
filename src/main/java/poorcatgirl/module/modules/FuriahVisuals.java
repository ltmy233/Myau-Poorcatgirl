package poorcatgirl.module.modules;

import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.hook.Install;
import net.minecraft.client.Minecraft;
import poorcatgirl.Poorcatgirl;
import poorcatgirl.fv.FuriahBridge;
import poorcatgirl.module.Module;

/**
 * 把 FuriahVisuals 整套（24 种拖尾 + 25 种击杀 + 它自己的界面）挂进 Poorcatgirl。
 *
 * <p>打开时启动 FuriahVisuals 内核并安装钩子；关闭时暂停它并把所有状态还给原版。
 */
public class FuriahVisuals extends Module {
    public FuriahVisuals() {
        super("FuriahVisuals", false, false, "Furiah's Visuals 1.3.0 全套拖尾与击杀特效");
    }

    @Override
    public void onEnabled() {
        if (FuriahsVisuals.instance == null) {
            FuriahsVisuals.start(new java.io.File(Minecraft.getMinecraft().mcDataDir, "config"));
        }
        FuriahsVisuals.instance.resume();
        FuriahBridge.register();
    }

    @Override
    public void onDisabled() {
        if (FuriahsVisuals.instance != null) {
            FuriahsVisuals.instance.pause();
        }
    }

    @Override
    public String[] getSuffix() {
        if (FuriahsVisuals.instance == null || !FuriahsVisuals.instance.isRunning()) {
            return new String[]{"OFF"};
        }
        return new String[]{Install.installed() ? "READY" : "WAIT"};
    }

    /** 打开 FuriahVisuals 自己的界面。 */
    public static void openMenu() {
        if (FuriahsVisuals.instance != null && FuriahsVisuals.instance.isRunning()) {
            FuriahsVisuals.instance.openMenuNextTick();
        }
    }

    /** 立即切换屏幕打开 FuriahVisuals 界面，不依赖 tick（给 ClickGui 按钮用）。 */
    public static void openMenuNow() {
        if (FuriahsVisuals.instance != null && FuriahsVisuals.instance.isRunning()) {
            FuriahsVisuals.instance.openMenu();
        }
    }

    /**
     * FuriahVisuals 是否正在接管特效渲染。
     *
     * <p>为 true 时 Poorcatgirl 自带的拖尾 / 击杀特效必须让位，否则两套会叠在一起，
     * 看起来就像「在 FuriahVisuals 里换了样式却没变化」。
     */
    public static boolean active() {
        if (Poorcatgirl.moduleManager == null) {
            return false;
        }
        Module self = Poorcatgirl.moduleManager.getModule(FuriahVisuals.class);
        return self != null
                && self.isEnabled()
                && FuriahsVisuals.instance != null
                && FuriahsVisuals.instance.isRunning();
    }
}
