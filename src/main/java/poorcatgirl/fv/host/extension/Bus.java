package poorcatgirl.fv.host.extension;

import java.lang.reflect.Method;
import java.util.List;
import poorcatgirl.fv.host.event.AttackEntityEvent;
import poorcatgirl.fv.host.event.ChatReceivedEvent;
import poorcatgirl.fv.host.event.ClientTickEvent;
import poorcatgirl.fv.host.event.KeyInputEvent;

/**
 * Dispatches host events to every listener registered through
 * {@link Extension#registerEvent(Object)}.
 *
 * <p>The original loader owns this dispatch loop; here it is a plain static bus
 * so the extension can run inside this client without a second event system.
 */
public final class Bus {
    private static boolean failed;

    private Bus() {
    }

    public static void fire(Object event) {
        if (event == null) {
            return;
        }
        Class<?> type = event.getClass();
        List<Object> listeners = Extension.listeners();
        for (int i = 0; i < listeners.size(); i++) {
            Object listener = listeners.get(i);
            List<Method> targets = Extension.targetsFor(listener, type);
            for (int j = 0; j < targets.size(); j++) {
                try {
                    targets.get(j).invoke(listener, event);
                } catch (Throwable t) {
                    if (!failed) {
                        failed = true;
                        t.printStackTrace();
                    }
                }
            }
        }
    }

    public static void tick(ClientTickEvent.Phase phase) {
        fire(new ClientTickEvent(phase));
    }

    public static void attack(Object player, Object target) {
        fire(new AttackEntityEvent((net.minecraft.entity.player.EntityPlayer)player, (net.minecraft.entity.Entity)target));
    }

    public static void chat(net.minecraft.util.IChatComponent component, byte type) {
        fire(new ChatReceivedEvent(component, type));
    }

    public static void key() {
        fire(new KeyInputEvent());
    }
}
