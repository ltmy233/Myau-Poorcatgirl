package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 */

import net.minecraft.client.Minecraft;

public final class RcParticles {
    public static final int KIND_POTION = 1;
    public static final int KIND_EAT = 2;
    public static final int KIND_BREAK = 4;
    public static final int KIND_DEATH = 8;
    public static final int KIND_BUBBLE = 16;
    public static final int KIND_CRIT = 32;
    private static int activeKinds;

    private RcParticles() {
    }

    public static void begin(int kind, Object self) {
        activeKinds = RcParticles.enabledFor(kind) && RcParticles.isLocalPlayer(self) ? (activeKinds |= kind) : (activeKinds &= ~kind);
    }

    public static void end(int kind) {
        activeKinds &= ~kind;
    }

    public static boolean isSuppressed() {
        return activeKinds != 0;
    }

    public static boolean cancelCrit() {
        return RcParticles.enabledFor(32);
    }

    public static boolean cancelEnchantCrit() {
        return RcParticles.enabledFor(32);
    }

    private static boolean enabledFor(int kind) {
        if (!RcOptions.cleanParticles) {
            return false;
        }
        switch (kind) {
            case 1: {
                return RcOptions.noSelfPotionParticles;
            }
            case 2: {
                return RcOptions.noSelfEatParticles;
            }
            case 4: {
                return RcOptions.noSelfBreakParticles;
            }
            case 8: {
                return RcOptions.noSelfDeathParticles;
            }
            case 16: {
                return RcOptions.noSelfBubbleParticles;
            }
            case 32: {
                return RcOptions.noSelfCritParticles;
            }
        }
        return false;
    }

    private static boolean isLocalPlayer(Object self) {
        try {
            return self != null && self == Minecraft.getMinecraft().thePlayer;
        }
        catch (Throwable t) {
            return false;
        }
    }
}

