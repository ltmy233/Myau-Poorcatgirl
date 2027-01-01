package meowtils.furiahvisuals.module.misc.rc;

import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.hook.Hooks;
import meowtils.furiahvisuals.hook.Swap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraftforge.common.MinecraftForge;

/**
 * 把 RC-Client 里挂在 Forge 事件总线上的那些监听器接进 FuriahVisuals 的安装步骤，
 * 和 RCClient.init() 里对应的几行一一对应。
 */
public final class RcHooks {
    static final String[] HOOKS = new String[]{"rcRawMouse", "rcMenuBlur", "rcPlants", "rcAmbient", "rcCull", "rcOldSneak", "rcHurt"};
    private static boolean registered;

    private RcHooks() {
    }

    public static void install() {
        register(new OldAnimations());
        register(new BlockhitAnimation());
        register(new CleanVisionHooks());
        register(new LatencyOptimizer());
        register(new PerformanceHandler());
        register(new FontSwapper());
        registered = true;
        Hooks.onHooks(HOOKS);
        FuriahsVisuals.LOG.info("RC Client: the {} features are wired up", new Object[]{HOOKS.length});
    }

    public static void uninstall() {
        Minecraft mc = Minecraft.getMinecraft();
        // CappedEffectRenderer 先退回普通渲染器，ParticleSwaps 的卸载逻辑才能认出它自己的。
        if (mc.effectRenderer instanceof CappedEffectRenderer) {
            EffectRenderer plain = Swap.downgrade(mc.effectRenderer, EffectRenderer.class);
            if (plain != null) {
                mc.effectRenderer = plain;
            }
        }
        // PerformanceHandler 不再跑 tick 了，它压下去的东西得自己恢复。
        try {
            if (mc.getRenderManager() != null) {
                mc.getRenderManager().setRenderShadow(true);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (mc.gameSettings != null && RcOptions.perfNoClouds) {
                mc.gameSettings.clouds = 2;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (mc.theWorld != null && RcOptions.perfNoWeather) {
                mc.theWorld.setRainStrength(mc.theWorld.getRainStrength(0.0F));
            }
        } catch (Throwable ignored) {
        }
        try {
            LatencyOptimizer.restoreAll(mc);
        } catch (Throwable ignored) {
        }
        try {
            FontSwapper.restore();
        } catch (Throwable ignored) {
        }
        try {
            MenuBlur.reset();
        } catch (Throwable ignored) {
        }
        registered = false;
        Hooks.offHooks(HOOKS);
    }

    public static boolean installed() {
        return registered;
    }

    private static void register(Object handler) {
        try {
            MinecraftForge.EVENT_BUS.register(handler);
        } catch (Throwable t) {
            FuriahsVisuals.LOG.error("RC Client: could not register {}", new Object[]{handler.getClass().getSimpleName(), t});
        }
    }
}
