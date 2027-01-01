package poorcatgirl.mixin;

import meowtils.furiahvisuals.module.misc.rc.RawMouseInput;
import net.minecraft.util.MouseHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RC-Client 的 PatchMouseHelper：mouseXYChange 一进来就问 RawMouseInput，
 * 拿到原始输入就直接用它的 dx/dy，原版的窗口坐标累积被整个跳过。
 */
@SideOnly(Side.CLIENT)
@Mixin(value = {MouseHelper.class}, priority = 9999)
public abstract class MixinMouseHelper {
    @Inject(
            method = {"mouseXYChange"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void rawMouse(CallbackInfo callbackInfo) {
        if (RawMouseInput.hook(this)) {
            callbackInfo.cancel();
        }
    }
}
