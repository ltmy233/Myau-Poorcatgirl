package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.FontRenderer
 *  net.minecraftforge.fml.common.eventhandler.SubscribeEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$ClientTickEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$Phase
 */

import meowtils.furiahvisuals.core.FuriahsVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class FontSwapper {
    private static FontRenderer vanillaFont;
    private static GlobalFontRenderer customFont;
    private static boolean failed;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.fontRendererObj == null) {
            return;
        }
        if (!RcOptions.betterFont) {
            if (mc.fontRendererObj instanceof GlobalFontRenderer && vanillaFont != null) {
                mc.fontRendererObj = vanillaFont;
            }
            return;
        }
        if (mc.fontRendererObj instanceof GlobalFontRenderer || failed) {
            return;
        }
        vanillaFont = mc.fontRendererObj;
        if (customFont == null) {
            try {
                GlobalFontRenderer created = new GlobalFontRenderer();
                if (!created.fitsLineBox()) {
                    failed = true;
                    FuriahsVisuals.LOG.error("RC Client: better font disabled: YaHei line box is taller than 9px, chat lines would overlap");
                    return;
                }
                customFont = created;
            }
            catch (Throwable t) {
                failed = true;
                FuriahsVisuals.LOG.error("RC Client: better font disabled after failure: " + t);
                return;
            }
        }
        mc.fontRendererObj = customFont;
    }

    /** 卸载时把原版字体换回来（RC-Client 没有 mod 卸载路径，这是 FuriahVisuals 需要的收尾）。 */
    public static void restore() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && vanillaFont != null && mc.fontRendererObj instanceof GlobalFontRenderer) {
            mc.fontRendererObj = vanillaFont;
        }
    }

    static {
        failed = false;
    }
}

