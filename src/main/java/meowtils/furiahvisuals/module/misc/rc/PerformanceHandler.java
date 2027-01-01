package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.WorldClient
 *  net.minecraft.client.particle.EffectRenderer
 *  net.minecraft.client.renderer.entity.RenderManager
 *  net.minecraft.world.World
 *  net.minecraftforge.client.event.RenderLivingEvent$Pre
 *  net.minecraftforge.event.world.WorldEvent$Load
 *  net.minecraftforge.fml.common.eventhandler.SubscribeEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$ClientTickEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$Phase
 */

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class PerformanceHandler {
    private boolean lastPlantsHide;
    private boolean shadowsForced;
    private boolean cloudsForced;
    private int savedClouds = 2;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        this.injectParticleCap();
        this.applyRecordingSavers();
        this.reloadRenderersOnPlantToggle();
    }

    public static boolean skipAmbientScan() {
        return RcOptions.perfEnabled && RcOptions.perfSkipAmbient;
    }

    private void reloadRenderersOnPlantToggle() {
        boolean want;
        boolean bl = want = RcOptions.perfEnabled && RcOptions.perfHidePlants;
        if (want == this.lastPlantsHide) {
            return;
        }
        boolean hadState = this.lastPlantsHide;
        this.lastPlantsHide = want;
        if (!hadState && want) {
            return;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.theWorld == null || mc.renderGlobal == null) {
                return;
            }
            mc.renderGlobal.loadRenderers();
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private void applyRecordingSavers() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.gameSettings == null) {
            return;
        }
        boolean active = RcOptions.perfEnabled;
        try {
            RenderManager rm = mc.getRenderManager();
            if (rm != null) {
                if (active && RcOptions.perfNoEntityShadows) {
                    if (rm.isRenderShadow()) {
                        rm.setRenderShadow(false);
                    }
                    this.shadowsForced = true;
                } else if (this.shadowsForced) {
                    rm.setRenderShadow(true);
                    this.shadowsForced = false;
                }
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (active && RcOptions.perfNoClouds) {
                if (!this.cloudsForced) {
                    this.savedClouds = mc.gameSettings.clouds;
                    this.cloudsForced = true;
                }
                if (mc.gameSettings.clouds != 0) {
                    mc.gameSettings.clouds = 0;
                }
            } else if (this.cloudsForced) {
                mc.gameSettings.clouds = this.savedClouds;
                this.cloudsForced = false;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            if (active && RcOptions.perfNoWeather && mc.theWorld != null) {
                mc.theWorld.setRainStrength(0.0f);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private void injectParticleCap() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.theWorld == null || mc.effectRenderer == null) {
                return;
            }
            if (mc.effectRenderer instanceof CappedEffectRenderer) {
                return;
            }
            WorldClient w = mc.theWorld;
            EffectRenderer old = mc.effectRenderer;
            mc.effectRenderer = new CappedEffectRenderer((World)w, mc.getTextureManager(), old);
            if (old == null) return;
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    @SubscribeEvent
    public void onRenderLivingPre(RenderLivingEvent.Pre event) {
        if (!RcOptions.perfEnabled) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            return;
        }
        double dx = event.entity.posX - mc.thePlayer.posX;
        double dz = event.entity.posZ - mc.thePlayer.posZ;
        double distSq = dx * dx + dz * dz;
        double limit = RcOptions.perfEntityDist;
        if (distSq > limit * limit) {
            event.setCanceled(true);
        }
    }
}

