package meowtils.furiahvisuals.hook;

/**
 * 由 Poorcatgirl 的 Mixin 直接驱动 FuriahVisuals 渲染管线的入口。
 *
 * <p>原版在 Meowtils 里是往 {@code Profiler.startSection} 里塞 section 名来触发
 * {@link Sections}；这里把这些触发点原样暴露成公开静态方法，Mixin 在对应的
 * 注入点直接调用，效果与原来完全一致，但不再依赖 profiler 的栈结构。
 */
public final class FrameHooks {
    private FrameHooks() {
    }

    /** 帧开始：对应原版 profiler 的 {@code root → gameRenderer}。 */
    public static void frameStart() {
        Bridge.frameStart();
    }

    /** 帧结束。 */
    public static void frameEnd() {
        Bridge.frameEnd();
    }

    /** 进入世界渲染（对应 {@code gameRenderer → level}）。 */
    public static void levelStart() {
        Bridge.levelStart();
    }

    /** 世界渲染结束。 */
    public static void levelEnd() {
        Bridge.levelEnd();
    }

    /** 光照贴图重建开始（对应 {@code level → center} 前半）。 */
    public static void lightmapStart() {
        Bridge.lightmapStart();
    }

    /** 光照贴图结束（对应 {@code level → center} 收尾）。 */
    public static void lightmapDone() {
        Bridge.lightmapDone();
    }

    /** 手部渲染（对应 {@code level → hand}）。 */
    public static void hand() {
        Bridge.hand();
    }

    /** HUD 开始（对应 {@code gameRenderer → gui}）。 */
    public static void beforeHud() {
        Bridge.beforeHud();
    }

    /** HUD 结束。 */
    public static void afterHud() {
        Bridge.afterHud();
    }

    /** 鼠标事件（对应 {@code tick → mouse}）。 */
    public static void mouse() {
        InputHooks.mouse();
    }

    /** 键输入事件。 */
    public static void keyInput() {
        InputHooks.keyInput();
    }

    /** 天空开始。 */
    public static void skyStart() {
        WorldHooks.skyStart();
    }

    /** 天空结束。 */
    public static void skyEnd() {
        WorldHooks.skyEnd();
    }

    /** 云层开始。 */
    public static void cloudsStart() {
        WorldHooks.cloudsStart();
    }

    /** 云层结束。 */
    public static void cloudsEnd() {
        WorldHooks.cloudsEnd();
    }

    /** 天气着色。 */
    public static void applyWeather() {
        WorldHooks.applyWeather();
    }

    /** 恢复天气。 */
    public static void restoreWeather() {
        WorldHooks.restoreWeather();
    }

    /** 温度着色。 */
    public static void applyTemperature() {
        WorldHooks.applyTemperature();
    }

    /** 恢复温度。 */
    public static void restoreTemperature() {
        WorldHooks.restoreTemperature();
    }

    /** 雾色（对应 {@code level → camera}）。 */
    public static void fogColors() {
        WorldHooks.fogColors();
    }

    /** 受伤镜头。 */
    public static void hurtApply() {
        CameraHooks.hurtApply();
    }

    /** 恢复受伤镜头。 */
    public static void hurtRestore() {
        CameraHooks.hurtRestore();
    }

    /** HUD section 开始（bossHealth / armor / health / food / air / chat 等）。 */
    public static void hudSectionStart(String name) {
        HudHooks.sectionStart(name);
    }

    /** HUD section 结束。 */
    public static void hudSectionEnd(String name) {
        HudHooks.sectionEnd(name);
    }
}
