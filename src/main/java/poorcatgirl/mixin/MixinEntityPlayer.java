package poorcatgirl.mixin;

import meowtils.furiahvisuals.module.misc.rc.OldSneakAnimation;
import meowtils.furiahvisuals.module.misc.rc.RcParticles;
import poorcatgirl.Poorcatgirl;
import poorcatgirl.module.modules.KeepSprint;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SideOnly(Side.CLIENT)
@Mixin(value = {EntityPlayer.class}, priority = 9999)
public abstract class MixinEntityPlayer extends MixinEntityLivingBase {
    /**
     * RC-Client 的 PatchEntityPlayer：旧版潜行动画把本地玩家的眼睛高度按
     * 8ms 的节奏拉回 1.62，返回负数表示这帧不接管。
     */
    @Inject(
            method = {"getEyeHeight"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void rcOldSneak(CallbackInfoReturnable<Float> cir) {
        float overridden = OldSneakAnimation.override(this);
        if (overridden >= 0.0F) {
            cir.setReturnValue(overridden);
        }
    }

    /**
     * RC-Client 的 PatchEntityPlayerItemUse：吃东西 / 喝药水时
     * 自己人身上的进食粒子被丢掉。
     */
    @Inject(
            method = {"updateItemUse"},
            at = {@At("HEAD")}
    )
    private void rcEatWindow(ItemStack stack, int count, CallbackInfo ci) {
        RcParticles.begin(RcParticles.KIND_EAT, this);
    }

    @Inject(
            method = {"updateItemUse"},
            at = {@At("RETURN")}
    )
    private void rcEatWindowEnd(ItemStack stack, int count, CallbackInfo ci) {
        RcParticles.end(RcParticles.KIND_EAT);
    }

    @ModifyConstant(
            method = {"attackTargetEntityWithCurrentItem"},
            constant = {@Constant(
                    doubleValue = 0.6
            )}
    )
    private double attackTargetEntityWithCurrentItem(double speed) {
        if (Poorcatgirl.moduleManager == null) {
            return speed;
        } else {
            KeepSprint keepSprint = (KeepSprint) Poorcatgirl.moduleManager.modules.get(KeepSprint.class);
            return keepSprint.isEnabled() && keepSprint.shouldKeepSprint()
                    ? speed + (1.0 - speed) * (1.0 - keepSprint.slowdown.getValue().doubleValue() / 100.0)
                    : speed;
        }
    }

    @Redirect(
            method = {"attackTargetEntityWithCurrentItem"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/EntityPlayer;setSprinting(Z)V"
            )
    )
    private void setSprinnt(EntityPlayer entityPlayer, boolean boolean2) {
        if (Poorcatgirl.moduleManager != null) {
            KeepSprint keepSprint = (KeepSprint) Poorcatgirl.moduleManager.modules.get(KeepSprint.class);
            if (!keepSprint.isEnabled() || !keepSprint.shouldKeepSprint()) {
                entityPlayer.setSprinting(boolean2);
            }
        }
    }
}
