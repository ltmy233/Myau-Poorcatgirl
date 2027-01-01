package meowtils.furiahvisuals.hook;

import meowtils.furiahvisuals.core.EventHandler;
import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.core.GameClock;
import meowtils.furiahvisuals.mixin.AccessorMinecraft;
import meowtils.furiahvisuals.module.misc.MiscHooks;
import meowtils.furiahvisuals.render.post.PostChain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.Timer;

public final class Bridge {
    private static volatile EventHandler events;
    private static volatile boolean active;
    private static float partialTicks;
    private static boolean inWorld;

    // 同帧去重：profiler 路径（Sections）与 Mixin 路径可能同时活着，
    // 每个阶段每帧只允许跑一次，否则后处理会被执行两遍。
    private static final int STAGE_LEVEL = 1;
    private static final int STAGE_LIGHTMAP = 2;
    private static final int STAGE_HAND = 4;
    private static final int STAGE_HUD = 8;
    private static final int STAGE_AFTER_HUD = 16;
    private static int stageMask;

    private static boolean take(int stage) {
        if ((stageMask & stage) != 0) {
            return false;
        }

        stageMask |= stage;
        return true;
    }

    private Bridge() {
    }

    public static void attach(EventHandler handler) {
        events = handler;
    }

    public static EventHandler events() {
        return events;
    }

    public static boolean active() {
        return active && events != null && FuriahsVisuals.instance != null;
    }

    static void setActive(boolean on) {
        active = on;
    }

    public static float partialTicks() {
        return partialTicks;
    }

    public static boolean inWorldRender() {
        return inWorld;
    }

    static void frameStart() {
        frameStartCalls++;
        stageMask = 0;
        Timer t = AccessorMinecraft.getFvTimer(Minecraft.getMinecraft());
        if (t != null) {
            partialTicks = t.renderPartialTicks;
        }

        inWorld = false;
        Install.sync();
        if (active()) {
            events.onRenderTickStart(partialTicks);
        }
        if (frameStartCalls % 600 == 1) {
            FuriahsVisuals.LOG.info("FV diag: {}", new Object[]{diagnostics()});
        }
    }

    static void frameEnd() {
        inWorld = false;
        WorldHooks.frameEnd();
        HudHooks.frameEnd();
        Minecraft mc = Minecraft.getMinecraft();
        if (active() && mc.currentScreen != null) {
            events.onDrawScreen(mc.currentScreen);
        }
    }

    static void levelStart() {
        levelStartCalls++;
        inWorld = true;
        if (active() && take(STAGE_LEVEL)) {
            WorldHooks.applyWeather();
            WorldHooks.applyTemperature();
        }
    }

    static void lightmapStart() {
        if (!active() || !take(STAGE_LIGHTMAP)) {
            return;
        }

        // 走了 Mixin 兜底路径才需要自己登记（profiler 换成功时这两个已在 INSTALLED 里）。
        if (!Hooks.has("lightmapStart")) {
            Hooks.on("lightmapStart", "lightmapEnd");
        }

        MiscHooks.lightmapStart(Minecraft.getMinecraft().entityRenderer);
    }

    static void lightmapDone() {
        if (active()) {
            MiscHooks.lightmapEnd();
        }
    }

    static void levelEnd() {
        inWorld = false;
        if (active()) {
            WorldHooks.restoreWeather();
            WorldHooks.restoreTemperature();
        }
    }

    static void hand() {
        handCalls++;
        if (active() && take(STAGE_HAND)) {
            handActiveCalls++;
            Minecraft mc = Minecraft.getMinecraft();
            int pass = mc.gameSettings.anaglyph ? EntityRenderer.anaglyphField : 2;
            events.onRenderWorldLast(partialTicks);
            events.onRenderWorldLastFinal();
            PostChain.beforeHandHook(pass);
            events.onRenderHand(partialTicks, pass);
            CameraHooks.hurtApply();
        }
    }

    /** 诊断：hand() 到底有没有被调用，以及 active 是不是真。 */
    public static long handCalls;
    public static long handActiveCalls;
    public static long frameStartCalls;
    public static long levelStartCalls;

    public static String diagnostics() {
        return "frameStart=" + frameStartCalls
                + " levelStart=" + levelStartCalls
                + " handCalls=" + handCalls
                + " handActive=" + handActiveCalls
                + " active=" + active()
                + " events=" + (events != null)
                + " instance=" + (FuriahsVisuals.instance != null)
                + " running=" + (FuriahsVisuals.instance != null && FuriahsVisuals.instance.isRunning())
                + " installed=" + Install.installed();
    }

    static void beforeHud() {
        if (active() && take(STAGE_HUD)) {
            PostChain.beforeHudHook(partialTicks);
            HudHooks.guiStart(partialTicks);
        }
    }

    static void afterHud() {
        if (active() && take(STAGE_AFTER_HUD)) {
            HudHooks.guiEnd(partialTicks);
            PostChain.afterHudHook();
        }
    }
}
