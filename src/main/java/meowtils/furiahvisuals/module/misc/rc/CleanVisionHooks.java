package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.material.Material
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.GlStateManager
 *  net.minecraft.entity.Entity
 *  net.minecraft.entity.EntityLivingBase
 *  net.minecraft.potion.Potion
 *  net.minecraft.util.Vec3
 *  net.minecraftforge.client.event.EntityViewRenderEvent$FogColors
 *  net.minecraftforge.client.event.EntityViewRenderEvent$FogDensity
 *  net.minecraftforge.fml.common.eventhandler.EventPriority
 *  net.minecraftforge.fml.common.eventhandler.SubscribeEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$Phase
 *  net.minecraftforge.fml.common.gameevent.TickEvent$RenderTickEvent
 */

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class CleanVisionHooks {
    private static float farPlane() {
        Minecraft mc = Minecraft.getMinecraft();
        int rd = mc.gameSettings.renderDistanceChunks;
        if (rd < 2) {
            rd = 2;
        }
        return (float)rd * 16.0f;
    }

    private static boolean enabled() {
        return RcOptions.cleanVision && Minecraft.getMinecraft().theWorld != null;
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void onFogDensity(EntityViewRenderEvent.FogDensity event) {
        if (!CleanVisionHooks.enabled()) {
            return;
        }
        boolean clear = false;
        if (RcOptions.cleanVisionWater && event.block.getMaterial() == Material.water) {
            clear = true;
        } else if (RcOptions.cleanVisionLava && event.block.getMaterial() == Material.lava) {
            clear = true;
        } else if (RcOptions.cleanVisionBlindness && event.entity instanceof EntityLivingBase && ((EntityLivingBase)event.entity).isPotionActive(Potion.blindness)) {
            clear = true;
        }
        if (!clear) {
            return;
        }
        event.setCanceled(true);
        event.density = 0.0f;
        float far = CleanVisionHooks.farPlane();
        GlStateManager.setFog((int)9729);
        GlStateManager.setFogStart((float)(far * 0.75f));
        GlStateManager.setFogEnd((float)far);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void onFogColors(EntityViewRenderEvent.FogColors event) {
        float thunder;
        if (!CleanVisionHooks.enabled() || !RcOptions.cleanVisionBlindness) {
            return;
        }
        Entity view = event.entity;
        if (!(view instanceof EntityLivingBase) || !((EntityLivingBase)view).isPotionActive(Potion.blindness)) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        double pt = event.renderPartialTicks;
        int rd = mc.gameSettings.renderDistanceChunks;
        float f = 0.25f + 0.75f * (float)rd / 32.0f;
        f = 1.0f - (float)Math.pow(f, 0.25);
        Vec3 fog = mc.theWorld.getFogColor((float)pt);
        Vec3 sky = mc.theWorld.getSkyColor(view, (float)pt);
        float r = (float)(fog.xCoord + (sky.xCoord - fog.xCoord) * (double)f);
        float g = (float)(fog.yCoord + (sky.yCoord - fog.yCoord) * (double)f);
        float b = (float)(fog.zCoord + (sky.zCoord - fog.zCoord) * (double)f);
        float rain = mc.theWorld.getRainStrength((float)pt);
        if (rain > 0.0f) {
            r *= 1.0f - rain * 0.5f;
            g *= 1.0f - rain * 0.5f;
            b *= 1.0f - rain * 0.4f;
        }
        if ((thunder = mc.theWorld.getThunderStrength((float)pt)) > 0.0f) {
            float mul = 1.0f - thunder * 0.5f;
            r *= mul;
            g *= mul;
            b *= mul;
        }
        event.red = r;
        event.green = g;
        event.blue = b;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (!RcOptions.cleanVision || !RcOptions.cleanVisionNausea) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            return;
        }
        if (!mc.thePlayer.isPotionActive(Potion.confusion)) {
            return;
        }
        mc.thePlayer.timeInPortal = 0.0f;
        mc.thePlayer.prevTimeInPortal = 0.0f;
    }
}

