package poorcatgirl.mixin;

import meowtils.furiahvisuals.hook.FrameHooks;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把 FuriahVisuals 的渲染管线挂到 1.8.9 的原始帧结构上。
 *
 * <p>原版 FuriahVisuals 跑在 Meowtils 里时，由 Meowtils 的 ASM 钩子往
 * {@code Profiler} 里插入 section 名来驱动 {@code Sections}。这里改成在
 * 对应的原版方法上直接注入，触发点一一对应，观感不变。
 */
@SideOnly(Side.CLIENT)
@Mixin(value = {EntityRenderer.class}, priority = 1500)
public abstract class MixinFuriahFrame {

    /** 帧开始：runGameLoop 的 gameRenderer 阶段开始前。 */
    @Inject(method = {"updateCameraAndRender"}, at = {@At("HEAD")})
    private void furiahFrameStart(float partialTicks, long nanoTime, CallbackInfo ci) {
        FrameHooks.frameStart();
    }

    /** 帧结束。 */
    @Inject(method = {"updateCameraAndRender"}, at = {@At("RETURN")})
    private void furiahFrameEnd(float partialTicks, long nanoTime, CallbackInfo ci) {
        FrameHooks.frameEnd();
    }

    /** 世界渲染开始（level 段）。 */
    @Inject(method = {"renderWorld"}, at = {@At("HEAD")})
    private void furiahLevelStart(float partialTicks, long finishTimeNano, CallbackInfo ci) {
        FrameHooks.levelStart();
    }

    /** 世界渲染结束。 */
    @Inject(method = {"renderWorld"}, at = {@At("RETURN")})
    private void furiahLevelEnd(float partialTicks, long finishTimeNano, CallbackInfo ci) {
        FrameHooks.levelEnd();
    }

    /**
     * 光照贴图重建开始。
     *
     * <p>原版靠 profiler 的 {@code level → center} 收尾来触发，但 1.8.9 真正
     * 重建光照贴图的地方是 {@code updateLightmap}。全亮必须在重建前抬高
     * gamma、重建后立刻还原，挂它的 HEAD / RETURN 时序最准，也完全不依赖
     * profiler 能不能被替换。
     */
    @Inject(method = {"updateLightmap"}, at = {@At("HEAD")})
    private void furiahLightmapStart(float partialTicks, CallbackInfo ci) {
        FrameHooks.lightmapStart();
    }

    @Inject(method = {"updateLightmap"}, at = {@At("RETURN")})
    private void furiahLightmapDone(float partialTicks, CallbackInfo ci) {
        FrameHooks.lightmapDone();
    }

    // 手部渲染那个点搬到了 MixinEntityRenderer 里：那边同一处 FIELD 注入
    // 已经在给 Poorcatgirl 的 Render3DEvent 用，确定能命中，不用赌。
}
