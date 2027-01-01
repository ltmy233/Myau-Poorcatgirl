package poorcatgirl.music;

import poorcatgirl.event.EventTarget;
import poorcatgirl.events.KeyEvent;
import poorcatgirl.events.Render2DEvent;
import poorcatgirl.events.TickEvent;
import poorcatgirl.event.types.EventType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/**
 * 把播放器挂到客户端自己的事件总线上，不用再改一遍 Mixin。
 * PRE 每 tick 同步主音量并落盘；Render2D 画右上角歌词卡片。
 */
public final class MusicHook {
    public MusicHook() {
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() != EventType.PRE) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return;
        }
        Music.frame(mc);
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.gameSettings.hideGUI) {
            return;
        }
        MusicMod.renderHud(mc, new ScaledResolution(mc));
    }

    /** .music 绑定的那按键被按下时开关界面。 */
    @EventTarget
    public void onKey(KeyEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return;
        }
        MusicMod.onKey(mc, event.getKey());
    }
}
