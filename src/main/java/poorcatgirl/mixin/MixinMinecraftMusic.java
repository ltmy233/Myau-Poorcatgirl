package poorcatgirl.mixin;

import poorcatgirl.music.MusicMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 3D 卡片（VisionMusic）活在当前屏幕之外，Minecraft.runTick 的
 * Mouse.next() / Keyboard.next() 循环是唯一还能拿到原始输入的地方。
 * 把这两个调用接管：卡片吃掉的事件直接 continue，原版逻辑再也看不到它，
 * 所以不会走路、不会打人、不会转视角。
 */
@SideOnly(Side.CLIENT)
@Mixin(value = {Minecraft.class}, priority = 1500)
public abstract class MixinMinecraftMusic {
    @Redirect(
            method = {"runTick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/lwjgl/input/Mouse;next()Z", remap = false
            )
    )
    private boolean musicMouseNext() {
        Minecraft mc = (Minecraft) (Object) this;
        while (Mouse.next()) {
            if (MusicMod.takeMouse(mc)) {
                continue;
            }
            return true;
        }
        return false;
    }

    @Redirect(
            method = {"runTick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/lwjgl/input/Keyboard;next()Z", remap = false
            )
    )
    private boolean musicKeyboardNext() {
        Minecraft mc = (Minecraft) (Object) this;
        while (Keyboard.next()) {
            if (MusicMod.takeKey(mc)) {
                continue;
            }
            return true;
        }
        return false;
    }
}
