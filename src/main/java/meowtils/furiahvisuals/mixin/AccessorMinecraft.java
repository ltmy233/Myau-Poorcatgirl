package meowtils.furiahvisuals.mixin;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;

public final class AccessorMinecraft {
    private static final Field TIMER = Access.field(Minecraft.class, "timer", "timer");

    private AccessorMinecraft() {
    }

    public static boolean available() {
        return TIMER != null;
    }

    public static Timer getFvTimer(Minecraft mc) {
        return TIMER == null ? null : (Timer)Access.get(TIMER, mc);
    }
}
