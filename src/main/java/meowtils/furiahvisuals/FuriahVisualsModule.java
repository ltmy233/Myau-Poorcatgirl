package meowtils.furiahvisuals;

import java.io.File;
import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.zh.Zh;
import net.minecraft.client.Minecraft;
import poorcatgirl.fv.host.config.Config;
import poorcatgirl.fv.host.extension.Extension;

public final class FuriahVisualsModule extends Extension {
    @Config
    public boolean enabled = false;
    @Config
    public int key = 0;

    public FuriahVisualsModule() {
        super("Furiah's Visuals", "Furiah");
        this.tooltip(Zh.text("Furiah's Visuals 1.3.0, fully offline. Its own menu (Right Shift by default, or /furiah) has every section and setting."));
        this.button(Zh.text("Open menu"), 1.0F, new Runnable() {
            @Override
            public void run() {
                FuriahsVisuals mod = FuriahsVisuals.instance;
                if (mod != null && mod.isRunning()) {
                    mod.openMenuNextTick();
                }
            }
        });
    }

    public void onEnable() {
        if (FuriahsVisuals.instance == null) {
            FuriahsVisuals.start(new File(Minecraft.getMinecraft().mcDataDir, "config"));
        }

        FuriahsVisuals.instance.resume();
    }

    public void onDisable() {
        if (FuriahsVisuals.instance != null) {
            FuriahsVisuals.instance.pause();
        }
    }
}
