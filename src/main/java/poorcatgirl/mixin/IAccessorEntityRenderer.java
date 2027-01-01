package poorcatgirl.mixin;

import net.minecraft.client.renderer.EntityRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@SideOnly(Side.CLIENT)
@Mixin({EntityRenderer.class})
public interface IAccessorEntityRenderer {
    @Invoker
    void callSetupCameraTransform(float float1, int integer);

    /** 这一帧画不画手。辉光的遮罩必须在它为 true 时才画，否则会画到别的地方。 */
    @Accessor("renderHand")
    boolean getRenderHand();

    /** 调试视角（F3 里的实体判定框视角）开着时，原版整个跳过手部渲染。 */
    @Accessor("debugView")
    boolean getDebugViewFlag();

    @Accessor("farPlaneDistance")
    float getFarPlaneDistance();

    /** 手部专用的 FOV：比世界的小一点，所以手看起来更稳。 */
    @Invoker("getFOVModifier")
    float callGetFOVModifier(float partialTicks, boolean useFovSetting);

    @Invoker("hurtCameraEffect")
    void callHurtCameraEffect(float partialTicks);

    @Invoker("setupViewBobbing")
    void callSetupViewBobbing(float partialTicks);
}
