package poorcatgirl.mixin;

import meowtils.furiahvisuals.hook.FrameHooks;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把 FuriahVisuals 的 HUD 分段钩子挂到 Forge 的 {@link GuiIngameForge} 上。
 *
 * <p>Forge 把 HUD 拆成了 renderBossHealth / renderArmor / renderHealth /
 * renderFood / renderAir / renderHealthMount / renderHUDText / renderChat 等
 * 独立方法，正好一一对应 FuriahVisuals 需要的分段名。原版 FuriahVisuals
 * 在 Meowtils 里也是靠这些段落边界来替换 HUD 的。
 */
@SideOnly(Side.CLIENT)
@Mixin(value = {GuiIngameForge.class}, priority = 1500)
public abstract class MixinFuriahHud {

    /** HUD 整体开始。 */
    @Inject(method = {"renderGameOverlay"}, at = {@At("HEAD")})
    private void furiahHudStart(float partialTicks, CallbackInfo ci) {
        FrameHooks.beforeHud();
    }

    /** HUD 整体结束。 */
    @Inject(method = {"renderGameOverlay"}, at = {@At("RETURN")})
    private void furiahHudEnd(float partialTicks, CallbackInfo ci) {
        FrameHooks.afterHud();
    }

    @Inject(method = {"renderBossHealth"}, at = {@At("HEAD")})
    private void furiahBossStart(CallbackInfo ci) {
        FrameHooks.hudSectionStart("bossHealth");
    }

    @Inject(method = {"renderBossHealth"}, at = {@At("RETURN")})
    private void furiahBossEnd(CallbackInfo ci) {
        FrameHooks.hudSectionEnd("bossHealth");
    }

    @Inject(method = {"renderArmor"}, remap = false, at = {@At("HEAD")})
    private void furiahArmorStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("armor");
    }

    @Inject(method = {"renderArmor"}, remap = false, at = {@At("RETURN")})
    private void furiahArmorEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("armor");
    }

    @Inject(method = {"renderHealth"}, remap = false, at = {@At("HEAD")})
    private void furiahHealthStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("health");
    }

    @Inject(method = {"renderHealth"}, remap = false, at = {@At("RETURN")})
    private void furiahHealthEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("health");
    }

    @Inject(method = {"renderFood"}, remap = false, at = {@At("HEAD")})
    private void furiahFoodStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("food");
    }

    @Inject(method = {"renderFood"}, remap = false, at = {@At("RETURN")})
    private void furiahFoodEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("food");
    }

    @Inject(method = {"renderAir"}, remap = false, at = {@At("HEAD")})
    private void furiahAirStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("air");
    }

    @Inject(method = {"renderAir"}, remap = false, at = {@At("RETURN")})
    private void furiahAirEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("air");
    }

    @Inject(method = {"renderHealthMount"}, remap = false, at = {@At("HEAD")})
    private void furiahMountStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("mountHealth");
    }

    @Inject(method = {"renderHealthMount"}, remap = false, at = {@At("RETURN")})
    private void furiahMountEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("mountHealth");
    }

    @Inject(method = {"renderHUDText"}, remap = false, at = {@At("HEAD")})
    private void furiahHudTextStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("overlayMessage");
    }

    @Inject(method = {"renderHUDText"}, remap = false, at = {@At("RETURN")})
    private void furiahHudTextEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("overlayMessage");
        FrameHooks.hudSectionEnd("selectedItemName");
        FrameHooks.hudSectionEnd("demo");
        FrameHooks.hudSectionEnd("titleAndSubtitle");
    }

    @Inject(method = {"renderChat"}, remap = false, at = {@At("HEAD")})
    private void furiahChatStart(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionStart("chat");
    }

    @Inject(method = {"renderChat"}, remap = false, at = {@At("RETURN")})
    private void furiahChatEnd(int width, int height, CallbackInfo ci) {
        FrameHooks.hudSectionEnd("chat");
    }
}
