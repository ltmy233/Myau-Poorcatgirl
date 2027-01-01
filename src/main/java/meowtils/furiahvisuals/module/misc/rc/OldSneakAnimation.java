package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.entity.EntityPlayerSP
 *  net.minecraft.entity.player.EntityPlayer
 */

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;

public final class OldSneakAnimation {
    private static final float BASE_EYE_HEIGHT = 1.62f;
    private static final float SNEAK_EYE_HEIGHT = 1.54f;
    private static final float SNEAK_DROP = 0.08f;
    private static final float SLEEP_EYE_HEIGHT = 0.2f;
    public static final float VANILLA = -1.0f;
    private static EntityPlayer stateOwner;
    private static final State STATE;

    private OldSneakAnimation() {
    }

    public static float override(Object receiver) {
        try {
            if (!RcOptions.oldSneak) {
                return -1.0f;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null) {
                return -1.0f;
            }
            EntityPlayerSP player = mc.thePlayer;
            if (player == null || player != receiver) {
                return -1.0f;
            }
            int tp = mc.gameSettings != null ? mc.gameSettings.thirdPersonView : 0;
            long now = System.currentTimeMillis();
            return OldSneakAnimation.compute(OldSneakAnimation.stateOf((EntityPlayer)player), player.isSneaking(), tp, player.isPlayerSleeping(), now);
        }
        catch (Throwable t) {
            return -1.0f;
        }
    }

    public static float compute(State state, boolean isSneaking, int thirdPersonView, boolean sleeping, long now) {
        float f = 1.62f;
        if (state.lastSneak == isSneaking) {
            if (state.sneakStamp <= 1L) {
                state.sneakStamp = now;
            }
        } else {
            state.sneakStamp = now;
        }
        state.lastSneak = isSneaking;
        if (thirdPersonView == 0) {
            f = 1.62f;
            if (isSneaking) {
                int a = (int)(state.sneakStamp + 8L - now);
                if (a >= -50) {
                    if ((f += (float)((double)a * 0.0017)) < 0.0f || f > 10.0f) {
                        f = 1.54f;
                    }
                } else {
                    f = (float)((double)f - (double)0.08f);
                }
            } else {
                int a = (int)(state.sneakStamp + 8L - now);
                if (a >= -50) {
                    f -= (float)((double)a * 0.0017);
                    if (!((f = (float)((double)f - (double)0.08f)) >= 0.0f)) {
                        f = 1.62f;
                    }
                }
            }
        } else if (isSneaking) {
            f -= 0.08f;
        }
        if (sleeping) {
            f = 0.2f;
        }
        return f;
    }

    private static State stateOf(EntityPlayer player) {
        if (player != stateOwner) {
            stateOwner = player;
            OldSneakAnimation.STATE.sneakStamp = 0L;
            OldSneakAnimation.STATE.lastSneak = false;
        }
        return STATE;
    }

    public static void reset() {
        stateOwner = null;
        OldSneakAnimation.STATE.sneakStamp = 0L;
        OldSneakAnimation.STATE.lastSneak = false;
    }

    static {
        STATE = new State();
    }

    public static final class State {
        public long sneakStamp;
        public boolean lastSneak;
    }
}

