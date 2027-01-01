package poorcatgirl.mixin;

import meowtils.furiahvisuals.module.misc.rc.EntityCullHooks;
import poorcatgirl.management.RotationState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SideOnly(Side.CLIENT)
@Mixin(value = {RenderManager.class}, priority = 9999)
public abstract class MixinRenderManager {
    @Unique
    private float _prevRenderYawOffset;
    @Unique
    private float _renderYawOffset;
    @Unique
    private float _prevRotationYawHead;
    @Unique
    private float _rotationYawHead;
    @Unique
    private float _prevRotationPitch;
    @Unique
    private float _rotationPitch;

    @Inject(
            method = {"renderEntityStatic"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void renderEntityStatic(Entity entity, float float2, boolean boolean3, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        // RC-Client 的 PatchRenderManager：超过实体渲染距离的生物直接不画（玩家永远画）。
        // 用 cancellable + cancel()，不要 setReturnValue（Mixin 0.7.11 对 boolean 返回值的
        // setReturnValue 在 HEAD/RETURN 都会抛 CancellationException）。
        if (EntityCullHooks.skipEntity(entity)) {
            callbackInfoReturnable.cancel();
        }
        if (entity instanceof EntityPlayerSP && RotationState.isRotated(1)) {
            EntityPlayerSP entityPlayerSP = (EntityPlayerSP) entity;
            this._prevRenderYawOffset = entityPlayerSP.prevRenderYawOffset;
            this._renderYawOffset = entityPlayerSP.renderYawOffset;
            this._prevRotationYawHead = entityPlayerSP.prevRotationYawHead;
            this._rotationYawHead = entityPlayerSP.rotationYawHead;
            this._prevRotationPitch = entityPlayerSP.prevRotationPitch;
            this._rotationPitch = entityPlayerSP.rotationPitch;
            entityPlayerSP.prevRenderYawOffset = RotationState.getPrevRenderYawOffset();
            entityPlayerSP.renderYawOffset = RotationState.getRenderYawOffset();
            entityPlayerSP.prevRotationYawHead = RotationState.getPrevRotationYawHead();
            entityPlayerSP.rotationYawHead = RotationState.getRotationYawHead();
            entityPlayerSP.prevRotationPitch = RotationState.getPrevRotationPitch();
            entityPlayerSP.rotationPitch = RotationState.getRotationPitch();
        }
    }

    @Inject(
            method = {"renderEntityStatic"},
            at = {@At("RETURN")}
    )
    private void renderEntityStaticPost(Entity entity, float float2, boolean boolean3, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (entity instanceof EntityPlayerSP && RotationState.isRotated(1)) {
            EntityPlayerSP entityPlayerSP = (EntityPlayerSP) entity;
            entityPlayerSP.prevRenderYawOffset = this._prevRenderYawOffset;
            entityPlayerSP.renderYawOffset = this._renderYawOffset;
            entityPlayerSP.prevRotationYawHead = this._prevRotationYawHead;
            entityPlayerSP.rotationYawHead = this._rotationYawHead;
            entityPlayerSP.prevRotationPitch = this._prevRotationPitch;
            entityPlayerSP.rotationPitch = this._rotationPitch;
        }
    }
}
