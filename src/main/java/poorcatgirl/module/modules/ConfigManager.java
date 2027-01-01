package poorcatgirl.module.modules;

import poorcatgirl.Poorcatgirl;
import poorcatgirl.config.Config;
import poorcatgirl.module.Module;
import poorcatgirl.ui.impl.ConfigManagerScreen;
import net.minecraft.client.Minecraft;

/**
 * 配置管理入口。
 * 这是个纯开关模块：一开启就打开配置管理界面，然后自己弹回关闭状态。
 */
public class ConfigManager extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private ConfigManagerScreen screen;

    public ConfigManager() {
        super("ConfigManager", false, true);
    }

    /** 配置目录，和 .config 命令用的是同一个。 */
    public static java.io.File configDir() {
        return new java.io.File("./config/Poorcatgirl/");
    }

    @Override
    public void onEnabled() {
        setEnabled(false);
        if (this.screen == null) {
            this.screen = new ConfigManagerScreen();
        }
        this.screen.refresh();
        mc.displayGuiScreen(this.screen);
    }

    /** 让 Poorcatgirl 的模块管理器能找到这个模块。 */
    public static ConfigManager get() {
        if (Poorcatgirl.moduleManager == null) {
            return null;
        }
        return (ConfigManager) Poorcatgirl.moduleManager.getModule(ConfigManager.class);
    }

    /** 供界面调用：把当前设置存成指定名字的配置。 */
    public static void saveAs(String name) {
        new Config(sanitize(name), true).save();
    }

    /** 供界面调用：读取指定配置。 */
    public static void load(String name) {
        new Config(sanitize(name), false).load();
    }

    /** 去掉文件名里不允许的字符，避免配置写到奇怪的位置。 */
    public static String sanitize(String name) {
        if (name == null) {
            return "config";
        }
        String cleaned = name.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        return cleaned.isEmpty() ? "config" : cleaned;
    }

    /** 供界面调用：把所有模块与设置恢复成默认值。 */
    public static void resetAll() {
        if (Poorcatgirl.moduleManager == null) {
            return;
        }
        for (Module module : Poorcatgirl.moduleManager.modules.values()) {
            module.resetToDefaults();
        }
    }
}
