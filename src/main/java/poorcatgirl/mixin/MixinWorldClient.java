package poorcatgirl.mixin;

import meowtils.furiahvisuals.module.misc.rc.PerformanceHandler;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RC-Client 的 PatchWorldClient：性能优化勾着的时候，每 tick 一千次
 * 随机方块粒子探测（void fog / 环境粒子）直接整段跳过。
 */
@SideOnly(Side.CLIENT)
@Mixin(value = {WorldClient.class}, priority = 9999)
public abstract class MixinWorldClient {
    @Inject(
            method = {"doVoidFogParticles"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void skipAmbientScan(int x, int y, int z, CallbackInfo callbackInfo) {
        if (PerformanceHandler.skipAmbientScan()) {
            callbackInfo.cancel();
        }
    }
}
