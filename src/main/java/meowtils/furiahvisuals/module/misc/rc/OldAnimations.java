package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.entity.RenderManager
 *  net.minecraft.client.renderer.entity.RenderPlayer
 *  net.minecraft.client.renderer.entity.RendererLivingEntity
 *  net.minecraft.client.renderer.entity.layers.LayerHeldItem
 *  net.minecraftforge.client.event.RenderPlayerEvent$Pre
 *  net.minecraftforge.fml.common.eventhandler.SubscribeEvent
 */

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class OldAnimations {
    private boolean installed = false;
    private boolean installFailed = false;

    @SubscribeEvent
    public void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (!RcOptions.oldThirdPersonBlocking) {
            return;
        }
        if (this.installed || this.installFailed) {
            return;
        }
        try {
            this.installed = this.installLayers();
            this.installFailed = !this.installed;
        }
        catch (Throwable t) {
            this.installFailed = true;
        }
    }

    private boolean installLayers() throws Exception {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) {
            return false;
        }
        RenderManager rm = mc.getRenderManager();
        if (rm == null) {
            return false;
        }
        Object layersField = null;
        block0: for (Class c = RendererLivingEntity.class; c != null && layersField == null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!List.class.isAssignableFrom(f.getType())) continue;
                layersField = f;
                continue block0;
            }
        }
        if (layersField == null) {
            return false;
        }
        ((Field)layersField).setAccessible(true);
        boolean any = false;
        for (Object value : rm.getSkinMap().values()) {
            RendererLivingEntity living;
            Object raw;
            if (!(value instanceof RenderPlayer) || !((raw = ((Field)layersField).get(living = (RendererLivingEntity)value)) instanceof List)) continue;
            List layers = (List)raw;
            LayerHeldItem vanilla = null;
            for (Object layer : layers) {
                if (!(layer instanceof LayerHeldItem)) continue;
                vanilla = (LayerHeldItem)layer;
                break;
            }
            if (vanilla == null) continue;
            layers.set(layers.indexOf(vanilla), new RcLayerHeldItem(living));
            any = true;
        }
        return any;
    }
}

