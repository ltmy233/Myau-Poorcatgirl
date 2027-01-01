package meowtils.furiahvisuals.module.misc.rc;

/**
 * RC-Client 的 RCConfig 静态门面：字段名、默认值和 RCConfig 的 static 块一模一样，
 * 只是值由杂项模块的开关写进来，不再读 Forge 的 Configuration。
 */
public final class RcOptions {
    public static boolean oldBlockhit;
    public static boolean oldPunching;
    public static boolean oldFlashingHearts;
    public static boolean oldRedArmor;
    public static boolean oldRod;
    public static boolean oldEnchantGlint;
    public static boolean oldThirdPersonBlocking;
    public static boolean oldSneak;
    public static boolean oldAnimations;
    public static boolean noHurtShake;
    public static boolean cleanParticles;
    public static boolean noSelfCritParticles;
    public static boolean noSelfPotionParticles;
    public static boolean noSelfEatParticles;
    public static boolean noSelfBreakParticles;
    public static boolean noSelfDeathParticles;
    public static boolean noSelfBubbleParticles;
    public static boolean perfEnabled;
    public static int perfEntityDist;
    public static int perfParticleCap;
    public static boolean perfNoEntityShadows;
    public static boolean perfNoClouds;
    public static boolean perfNoWeather;
    public static boolean perfHidePlants;
    public static boolean perfSkipAmbient;
    public static boolean perfEntityCull;
    public static boolean betterFont;
    public static boolean menuBlurEnabled;
    public static int menuBlurRadius;
    public static boolean cleanVision;
    public static boolean cleanVisionWater;
    public static boolean cleanVisionLava;
    public static boolean cleanVisionBlindness;
    public static boolean cleanVisionNausea;
    public static boolean rawMouseEnabled;
    public static boolean latencyEnabled;
    public static boolean latencyNoVsync;
    public static boolean latencyUncapFps;
    public static boolean latencyNoNagle;
    public static boolean latencyInstantInbound;
    public static boolean latencySocketBuffers;
    public static boolean latencyPrioritizeNetThreads;

    private RcOptions() {
    }

    static {
        // 与 RCConfig 的 static 初始化块完全一致（oldAnimations 是杂项页的主开关，RC 里没有）。
        oldBlockhit = true;
        oldPunching = true;
        oldFlashingHearts = true;
        oldRedArmor = true;
        oldRod = true;
        oldEnchantGlint = true;
        oldThirdPersonBlocking = true;
        oldSneak = true;
        oldAnimations = false;
        noHurtShake = false;
        cleanParticles = false;
        noSelfCritParticles = true;
        noSelfPotionParticles = true;
        noSelfEatParticles = true;
        noSelfBreakParticles = true;
        noSelfDeathParticles = true;
        noSelfBubbleParticles = true;
        perfEnabled = false;
        perfEntityDist = 64;
        perfParticleCap = 4000;
        perfNoEntityShadows = true;
        perfNoClouds = true;
        perfNoWeather = true;
        perfHidePlants = true;
        perfSkipAmbient = true;
        perfEntityCull = true;
        betterFont = false;
        menuBlurEnabled = false;
        menuBlurRadius = 8;
        cleanVision = false;
        cleanVisionWater = true;
        cleanVisionLava = true;
        cleanVisionBlindness = true;
        cleanVisionNausea = true;
        rawMouseEnabled = false;
        latencyEnabled = false;
        latencyNoVsync = true;
        latencyUncapFps = true;
        latencyNoNagle = true;
        latencyInstantInbound = true;
        latencySocketBuffers = true;
        latencyPrioritizeNetThreads = true;
    }
}
