package poorcatgirl.mixin;

import poorcatgirl.music.MusicMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 3D 卡片必须在实体渲染之后、手部渲染之前画：
 * 那时模型视图矩阵还是世界坐标系，深度缓冲也还有整个世界的深度，
 * 卡片才能真的「悬在半空」并且被方块遮挡。
 */
@SideOnly(Side.CLIENT)
@Mixin(value = {EntityRenderer.class}, priority = 1500)
public abstract class MixinEntityRendererMusic {
    @Inject(
            method = {"renderWorldPass"},
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/EntityRenderer;renderHand:Z",
                    shift = At.Shift.BEFORE
            )
    )
    private void musicRenderWorld(int integer, float partialTicks, long long3, CallbackInfo callbackInfo) {
        MusicMod.renderWorld((EntityRenderer) (Object) this, partialTicks);
    }
}
