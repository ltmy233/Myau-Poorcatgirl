package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.network.NetHandlerPlayClient
 *  net.minecraft.client.settings.GameSettings$Options
 *  net.minecraft.network.NetworkManager
 *  net.minecraftforge.fml.common.eventhandler.SubscribeEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$ClientTickEvent
 *  net.minecraftforge.fml.common.gameevent.TickEvent$Phase
 *  net.minecraftforge.fml.common.gameevent.TickEvent$RenderTickEvent
 *  org.lwjgl.opengl.Display
 */

import java.lang.reflect.Field;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.Display;

public class LatencyOptimizer {
    private static final String[] FIELD_CHANNEL = new String[]{"channel", "field_150746_k"};
    private static final String[] FIELD_SCHEDULED_TASKS = new String[]{"scheduledTasks", "field_152351_aB"};
    private static Field channelField;
    private static Field scheduledTasksField;
    private static boolean channelResolved;
    private static boolean scheduledTasksResolved;
    private static boolean vsyncForced;
    private static int savedLimitFramerate;
    private static boolean threadPriorityBoosted;
    private static NetworkManager nagleAppliedTo;
    private static NetworkManager buffersAppliedTo;
    private static final int SOCKET_BUFFER_BYTES = 0x100000;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) {
            return;
        }
        if (!RcOptions.latencyEnabled) {
            LatencyOptimizer.restore(mc);
            return;
        }
        if (RcOptions.latencyNoVsync) {
            LatencyOptimizer.forceVsyncOff(mc);
        } else {
            LatencyOptimizer.restoreVsync(mc);
        }
        if (RcOptions.latencyUncapFps) {
            LatencyOptimizer.uncapFramerate(mc);
        } else {
            LatencyOptimizer.restoreFramerate(mc);
        }
        if (RcOptions.latencyNoNagle) {
            LatencyOptimizer.applyNoDelay(mc);
        }
        if (RcOptions.latencySocketBuffers) {
            LatencyOptimizer.applySocketBuffers(mc);
        }
        if (RcOptions.latencyPrioritizeNetThreads) {
            LatencyOptimizer.boostNetThreads();
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (!RcOptions.latencyEnabled || !RcOptions.latencyInstantInbound) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null) {
            return;
        }
        LatencyOptimizer.drainScheduledTasks(mc);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void drainScheduledTasks(Minecraft mc) {
        Field field = LatencyOptimizer.resolveScheduledTasks();
        if (field == null) {
            return;
        }
        try {
            Object value = field.get(mc);
            if (!(value instanceof Queue)) {
                return;
            }
            Queue queue = (Queue)value;
            if (queue.isEmpty()) {
                return;
            }
            Queue queue2 = queue;
            synchronized (queue2) {
                Runnable task;
                while ((task = (Runnable)queue.poll()) != null) {
                    try {
                        task.run();
                    }
                    catch (Throwable throwable) {}
                }
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static synchronized Field resolveScheduledTasks() {
        if (scheduledTasksResolved) {
            return scheduledTasksField;
        }
        scheduledTasksResolved = true;
        scheduledTasksField = LatencyOptimizer.findField(Minecraft.class, FIELD_SCHEDULED_TASKS);
        return scheduledTasksField;
    }

    private static void forceVsyncOff(Minecraft mc) {
        if (vsyncForced && !mc.gameSettings.enableVsync) {
            return;
        }
        try {
            Display.setVSyncEnabled((boolean)false);
            vsyncForced = true;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void restoreVsync(Minecraft mc) {
        if (!vsyncForced) {
            return;
        }
        try {
            Display.setVSyncEnabled((boolean)mc.gameSettings.enableVsync);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        vsyncForced = false;
    }

    private static void uncapFramerate(Minecraft mc) {
        try {
            int max;
            if (savedLimitFramerate < 0) {
                savedLimitFramerate = mc.gameSettings.limitFramerate;
            }
            if (mc.gameSettings.limitFramerate != (max = (int)GameSettings.Options.FRAMERATE_LIMIT.getValueMax())) {
                mc.gameSettings.limitFramerate = max;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void restoreFramerate(Minecraft mc) {
        if (savedLimitFramerate < 0) {
            return;
        }
        try {
            mc.gameSettings.limitFramerate = savedLimitFramerate;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        savedLimitFramerate = -1;
    }

    private static void applyNoDelay(Minecraft mc) {
        NetworkManager manager = LatencyOptimizer.currentManager(mc);
        if (manager == null || manager == nagleAppliedTo) {
            return;
        }
        Field field = LatencyOptimizer.resolveChannel();
        if (field == null) {
            return;
        }
        try {
            Object channel = field.get(manager);
            if (channel == null) {
                return;
            }
            Object config = channel.getClass().getMethod("config", new Class[0]).invoke(channel, new Object[0]);
            Class<?> optionClass = Class.forName("io.netty.channel.ChannelOption");
            Object noDelay = optionClass.getField("TCP_NODELAY").get(null);
            LatencyOptimizer.setOption(config, optionClass, noDelay, Boolean.TRUE);
            LatencyOptimizer.setOption(config, optionClass, optionClass.getField("WRITE_BUFFER_HIGH_WATER_MARK").get(null), 65536);
            LatencyOptimizer.setOption(config, optionClass, optionClass.getField("WRITE_BUFFER_LOW_WATER_MARK").get(null), 32768);
            nagleAppliedTo = manager;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void applySocketBuffers(Minecraft mc) {
        NetworkManager manager = LatencyOptimizer.currentManager(mc);
        if (manager == null || manager == buffersAppliedTo) {
            return;
        }
        Field field = LatencyOptimizer.resolveChannel();
        if (field == null) {
            return;
        }
        try {
            Object channel = field.get(manager);
            if (channel == null) {
                return;
            }
            Object config = channel.getClass().getMethod("config", new Class[0]).invoke(channel, new Object[0]);
            Class<?> optionClass = Class.forName("io.netty.channel.ChannelOption");
            int size = 0x100000;
            LatencyOptimizer.setOption(config, optionClass, optionClass.getField("SO_SNDBUF").get(null), size);
            LatencyOptimizer.setOption(config, optionClass, optionClass.getField("SO_RCVBUF").get(null), size);
            buffersAppliedTo = manager;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void setOption(Object config, Class<?> optionClass, Object option, Object value) {
        try {
            config.getClass().getMethod("setOption", optionClass, Object.class).invoke(config, option, value);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static NetworkManager currentManager(Minecraft mc) {
        try {
            NetHandlerPlayClient handler = mc.getNetHandler();
            return handler == null ? null : handler.getNetworkManager();
        }
        catch (Throwable t) {
            return null;
        }
    }

    private static synchronized Field resolveChannel() {
        if (channelResolved) {
            return channelField;
        }
        channelResolved = true;
        channelField = LatencyOptimizer.findField(NetworkManager.class, FIELD_CHANNEL);
        return channelField;
    }

    private static void boostNetThreads() {
        if (threadPriorityBoosted) {
            return;
        }
        try {
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                String name = thread.getName();
                if (name == null || !name.startsWith("Netty") && !name.contains(" Netty") || thread.getPriority() >= 10) continue;
                thread.setPriority(10);
            }
            threadPriorityBoosted = true;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static Field findField(Class<?> owner, String[] names) {
        for (String name : names) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }
            catch (Throwable throwable) {
            }
        }
        return null;
    }

    private static void restore(Minecraft mc) {
        LatencyOptimizer.restoreVsync(mc);
        LatencyOptimizer.restoreFramerate(mc);
        nagleAppliedTo = null;
        buffersAppliedTo = null;
    }

    /** mod 卸载时把 vsync 和帧率上限还回去（FuriahVisuals 有卸载路径，RC-Client 没有）。 */
    public static void restoreAll(Minecraft mc) {
        LatencyOptimizer.restore(mc);
    }

    static {
        savedLimitFramerate = -1;
    }
}

