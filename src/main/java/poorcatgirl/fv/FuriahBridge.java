package poorcatgirl.fv;

import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.hook.Install;
import net.minecraft.client.Minecraft;
import poorcatgirl.event.EventManager;
import poorcatgirl.event.EventTarget;
import poorcatgirl.event.types.EventType;
import poorcatgirl.events.AttackEvent;
import poorcatgirl.events.TickEvent;
import poorcatgirl.fv.host.event.ClientTickEvent;
import poorcatgirl.fv.host.extension.Bus;
import poorcatgirl.fv.host.extension.Extension;

/**
 * 把 Poorcatgirl 的事件总线接到 FuriahVisuals 的宿主事件桩上。
 *
 * <p>FuriahVisuals 原本跑在 meowtils 加载器里，事件由那个加载器派发；
 * 这里把 Poorcatgirl 的 {@link TickEvent} / {@link AttackEvent} 转成
 * FuriahVisuals 期望的 {@link ClientTickEvent} 等类型。
 */
public final class FuriahBridge {
    private static boolean registered;

    private FuriahBridge() {
    }

    /** 注册桥接；重复调用只生效一次。 */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        // 原来这一步由 meowtils 加载器调用 Main.init() 完成；这里没有那个加载器，
        // 所以自己把 tick / attack 监听器注册进宿主的 EventBus，
        // 否则 FuriahVisuals 的每帧逻辑（含打开界面）永远不会执行。
        Extension.registerEvent(new Install.Listener());
        EventManager.register(new Listener());
    }

    public static final class Listener {
        @EventTarget
        public void onTick(TickEvent event) {
            ClientTickEvent.Phase phase =
                    event.getType() == EventType.PRE ? ClientTickEvent.Phase.PRE : ClientTickEvent.Phase.POST;
            Bus.tick(phase);
        }

        @EventTarget
        public void onAttack(AttackEvent event) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer != null) {
                Bus.attack(mc.thePlayer, event.getTarget());
            }
        }
    }

    /** FuriahVisuals 是否已经装好钩子（未装好时不要调它的渲染接口）。 */
    public static boolean hooksReady() {
        return FuriahsVisuals.instance != null && FuriahsVisuals.instance.isRunning() && Install.installed();
    }
}
