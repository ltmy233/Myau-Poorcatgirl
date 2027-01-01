package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.Gui
 *  net.minecraft.client.gui.ScaledResolution
 */

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;

public final class MenuBlurHooks {
    private MenuBlurHooks() {
    }

    private static int radius() {
        int r = RcOptions.menuBlurRadius;
        if (r < 1) {
            r = 1;
        }
        if (r > 20) {
            r = 20;
        }
        return r;
    }

    public static boolean drawWorldBackground(int tint) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!RcOptions.menuBlurEnabled || mc == null || mc.theWorld == null) {
            return false;
        }
        if (!MenuBlur.draw(1.0f, MenuBlurHooks.radius())) {
            MenuBlurHooks.drawScrim(0.65f);
            return true;
        }
        MenuBlurHooks.drawScrim(0.28f);
        return true;
    }

    public static void drawMenuBackground() {
        if (!RcOptions.menuBlurEnabled) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.theWorld == null) {
            return;
        }
        MenuBlur.draw(1.0f, MenuBlurHooks.radius());
    }

    private static void drawScrim(float alpha) {
        if (alpha <= 0.01f) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution sr = new ScaledResolution(mc);
        int a = (int)(Math.min(1.0f, alpha) * 255.0f);
        Gui.drawRect((int)0, (int)0, (int)sr.getScaledWidth(), (int)sr.getScaledHeight(), (int)(a << 24));
    }
}

