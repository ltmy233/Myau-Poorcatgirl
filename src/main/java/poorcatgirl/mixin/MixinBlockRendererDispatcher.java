package poorcatgirl.mixin;

import meowtils.furiahvisuals.module.misc.rc.PlantHider;
import poorcatgirl.Poorcatgirl;
import poorcatgirl.module.modules.BedESP;
import poorcatgirl.module.modules.Xray;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockBed.EnumPartType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SideOnly(Side.CLIENT)
@Mixin(value = {BlockRendererDispatcher.class}, priority = 9999)
public abstract class MixinBlockRendererDispatcher {
    /**
     * RC-Client 的 PatchBlockRendererDispatcher：性能优化勾着的时候
     * 高草、花、双株植物、枯灌木和树苗整块不渲染。
     */
    @Inject(
            method = {"renderBlock"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void rcHidePlants(IBlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (PlantHider.isHidden(state)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = {"renderBlock"},
            at = {@At("HEAD")}
    )
    private void renderBlock(
            IBlockState iBlockState,
            BlockPos blockPos,
            IBlockAccess iBlockAccess,
            WorldRenderer worldRenderer,
            CallbackInfoReturnable<Boolean> callbackInfoReturnable
    ) {
        if (Poorcatgirl.moduleManager != null) {
            BedESP bedESP = (BedESP) Poorcatgirl.moduleManager.modules.get(BedESP.class);
            if (bedESP.isEnabled() && iBlockState.getBlock() instanceof BlockBed && iBlockState.getValue(BlockBed.PART) == EnumPartType.HEAD) {
                bedESP.beds.add(new BlockPos(blockPos));
            }
            Xray Xray = (Xray) Poorcatgirl.moduleManager.modules.get(Xray.class);
            if (Xray.isEnabled() && Xray.isXrayBlock(Block.getIdFromBlock(iBlockState.getBlock()))) {
                if (Xray.checkBlock(blockPos)) {
                    Xray.trackedBlocks.add(new BlockPos(blockPos));
                } else {
                    Xray.trackedBlocks.remove(blockPos);
                }
            }
        }
    }
}
