package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.entity.Entity
 *  net.minecraft.entity.EntityLivingBase
 *  net.minecraft.entity.player.EntityPlayer
 */

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

public final class EntityCullHooks {
    private static final double MIN_DIST = 16.0;
    private static final double MAX_DIST = 256.0;

    private EntityCullHooks() {
    }

    public static boolean skipEntity(Object entityObj) {
        try {
            double dz;
            double dy;
            double dx;
            if (!RcOptions.perfEnabled || !RcOptions.perfEntityCull) {
                return false;
            }
            if (!(entityObj instanceof EntityLivingBase)) {
                return false;
            }
            if (entityObj instanceof EntityPlayer) {
                return false;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) {
                return false;
            }
            Entity view = mc.getRenderViewEntity();
            if (view == null) {
                return false;
            }
            double limit = RcOptions.perfEntityDist;
            if (limit < 16.0) {
                limit = 16.0;
            }
            if (limit > 256.0) {
                limit = 256.0;
            }
            return (dx = view.posX - ((EntityLivingBase)entityObj).posX) * dx + (dy = view.posY - ((EntityLivingBase)entityObj).posY) * dy + (dz = view.posZ - ((EntityLivingBase)entityObj).posZ) * dz > limit * limit;
        }
        catch (Throwable ignored) {
            return false;
        }
    }
}

