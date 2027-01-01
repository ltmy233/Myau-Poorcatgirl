package poorcatgirl.mixin;

import meowtils.furiahvisuals.module.misc.rc.RcParticles;
import poorcatgirl.Poorcatgirl;
import poorcatgirl.event.EventManager;
import poorcatgirl.events.StrafeEvent;
import poorcatgirl.management.RotationState;
import poorcatgirl.module.modules.Jesus;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@SideOnly(Side.CLIENT)
@Mixin(value = {EntityLivingBase.class}, priority = 9999)
public abstract class MixinEntityLivingBase extends MixinEntity {
    /**
     * RC-Client 的 ParticleWindowInjector：这几个方法一进来就开一个
     * 「自己人的粒子」窗口，方法出去就关上；窗口开着时加进来的粒子全被丢掉。
     */
    @Inject(
            method = {"updatePotionEffects"},
            at = {@At("HEAD")}
    )
    private void rcPotionWindow(CallbackInfo ci) {
        RcParticles.begin(RcParticles.KIND_POTION, this);
    }

    @Inject(
            method = {"updatePotionEffects"},
            at = {@At("RETURN")}
    )
    private void rcPotionWindowEnd(CallbackInfo ci) {
        RcParticles.end(RcParticles.KIND_POTION);
    }

    @Inject(
            method = {"onEntityUpdate"},
            at = {@At("HEAD")}
    )
    private void rcBubbleWindow(CallbackInfo ci) {
        RcParticles.begin(RcParticles.KIND_BUBBLE, this);
    }

    @Inject(
            method = {"onEntityUpdate"},
            at = {@At("RETURN")}
    )
    private void rcBubbleWindowEnd(CallbackInfo ci) {
        RcParticles.end(RcParticles.KIND_BUBBLE);
    }

    @Inject(
            method = {"onDeathUpdate"},
            at = {@At("HEAD")}
    )
    private void rcDeathWindow(CallbackInfo ci) {
        RcParticles.begin(RcParticles.KIND_DEATH, this);
    }

    @Inject(
            method = {"onDeathUpdate"},
            at = {@At("RETURN")}
    )
    private void rcDeathWindowEnd(CallbackInfo ci) {
        RcParticles.end(RcParticles.KIND_DEATH);
    }

    @Inject(
            method = {"renderBrokenItemStack"},
            at = {@At("HEAD")}
    )
    private void rcBreakWindow(ItemStack stack, CallbackInfo ci) {
        RcParticles.begin(RcParticles.KIND_BREAK, this);
    }

    @Inject(
            method = {"renderBrokenItemStack"},
            at = {@At("RETURN")}
    )
    private void rcBreakWindowEnd(ItemStack stack, CallbackInfo ci) {
        RcParticles.end(RcParticles.KIND_BREAK);
    }

    @ModifyVariable(
            method = {"jump"},
            at = @At("STORE"),
            ordinal = 0
    )
    private float jump(float float1) {
        return (Entity) ((Object) this) instanceof EntityPlayerSP && RotationState.isActived()
                ? RotationState.getSmoothedYaw() * (float) (Math.PI / 180.0)
                : float1;
    }

    @Redirect(
            method = {"moveEntityWithHeading"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/EntityLivingBase;moveFlying(FFF)V"
            )
    )
    private void moveEntityWithHeading(EntityLivingBase entityLivingBase, float float2, float float3, float float4) {
        if ((Entity) ((Object) this) instanceof EntityPlayerSP) {
            StrafeEvent event = new StrafeEvent(float2, float3, float4);
            EventManager.call(event);
            float2 = event.getStrafe();
            float3 = event.getForward();
            float4 = event.getFriction();
            boolean actived = RotationState.isActived();
            float yaw = this.rotationYaw;
            if (actived) {
                this.rotationYaw = RotationState.getSmoothedYaw();
            }
            entityLivingBase.moveFlying(float2, float3, float4);
            if (actived) {
                this.rotationYaw = yaw;
            }
        } else {
            entityLivingBase.moveFlying(float2, float3, float4);
        }
    }

    @ModifyVariable(
            method = {"moveEntityWithHeading"},
            name = {"f3"},
            at = @At("STORE")
    )
    private float moveEntityWithHeading(float float1) {
        if ((EntityLivingBase) ((Object) this) instanceof EntityPlayerSP && float1 == (float) EnchantmentHelper.getDepthStriderModifier((EntityLivingBase) ((Object) this))) {
            if (Poorcatgirl.moduleManager == null) {
                return float1;
            }
            Jesus jesus = (Jesus) Poorcatgirl.moduleManager.modules.get(Jesus.class);
            if (jesus.isEnabled() && (!jesus.groundOnly.getValue() || this.onGround)) {
                return Math.max(float1, jesus.speed.getValue());
            }
        }
        return float1;
    }
}
