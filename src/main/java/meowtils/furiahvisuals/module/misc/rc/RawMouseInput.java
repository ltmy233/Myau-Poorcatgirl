package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.util.MouseHelper
 */

import meowtils.furiahvisuals.core.FuriahsVisuals;
import com.sun.jna.Callback;
import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.ptr.IntByReference;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.MouseHelper;

public final class RawMouseInput {
    private static final long NEVER_EVENT_TIMEOUT_NANOS = 3000000000L;
    private static final int WM_INPUT = 255;
    private static final int RID_INPUT = 0x10000003;
    private static final int GWL_WNDPROC = -4;
    private static final int MOUSE_MOVE_ABSOLUTE = 1;
    private static boolean attempted;
    private static boolean available;
    private static String failReason;
    private static Pointer hwnd;
    private static Pointer oldProc;
    private static WndProcHook wndProc;
    private static int accX;
    private static int accY;
    private static volatile long lastEventNanos;

    private RawMouseInput() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static boolean hook(Object mouseHelper) {
        if (!RcOptions.rawMouseEnabled) {
            return false;
        }
        if (!RawMouseInput.ensureReady()) {
            return false;
        }
        long now = System.nanoTime();
        if (lastEventNanos == 0L || now - lastEventNanos > 3000000000L) {
            return false;
        }
        Class<RawMouseInput> clazz = RawMouseInput.class;
        synchronized (RawMouseInput.class) {
            int dx = accX;
            int dy = -accY;
            accX = 0;
            accY = 0;
            // ** MonitorExit[var5_2] (shouldn't be in output)
            try {
                MouseHelper helper = (MouseHelper)mouseHelper;
                helper.deltaX = dx;
                helper.deltaY = dy;
                return true;
            }
            catch (Throwable ignored) {
                return false;
            }
        }
    }

    public static synchronized boolean isAvailable() {
        return available;
    }

    public static synchronized String statusLine() {
        if (available) {
            return "raw input active";
        }
        if (!attempted) {
            return "raw input idle";
        }
        return "raw input off: " + failReason;
    }

    private static synchronized boolean ensureReady() {
        if (available) {
            return true;
        }
        if (attempted) {
            return false;
        }
        attempted = true;
        if (!Platform.isWindows()) {
            failReason = "not windows";
            return false;
        }
        try {
            if (!Platform.is64Bit()) {
                failReason = "32-bit jvm";
                return false;
            }
            Pointer window = RawMouseInput.findGameWindow();
            if (window == null) {
                failReason = "window not found";
                return false;
            }
            if (!RawMouseInput.registerRawInput(window)) {
                failReason = "register failed";
                return false;
            }
            WndProcHook proc = new WndProcHook();
            Pointer previous = User32.INSTANCE.SetWindowLongPtrW(window, -4, proc);
            if (previous == null) {
                failReason = "subclass failed";
                return false;
            }
            wndProc = proc;
            hwnd = window;
            oldProc = previous;
            available = true;
            FuriahsVisuals.LOG.info("RC Client: raw mouse input active");
            return true;
        }
        catch (Throwable t) {
            failReason = t.getClass().getSimpleName();
            FuriahsVisuals.LOG.info("RC Client: raw mouse input unavailable: " + t);
            return false;
        }
    }

    private static Pointer findGameWindow() {
        Pointer lwjgl = User32.INSTANCE.FindWindowW(new WString("LWJGL"), null);
        if (lwjgl != null) {
            return lwjgl;
        }
        int pid = Kernel32.INSTANCE.GetCurrentProcessId();
        PidFilter filter = new PidFilter(pid);
        User32.INSTANCE.EnumWindows(filter, null);
        return filter.get();
    }

    private static boolean registerRawInput(Pointer window) {
        RawInputDevice device = new RawInputDevice();
        device.usUsagePage = 1;
        device.usUsage = (short)2;
        device.dwFlags = 0;
        device.hwndTarget = window;
        device.write();
        return User32.INSTANCE.RegisterRawInputDevices(device, 1, device.size());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void onRawInput(Pointer hRawInput) {
        try {
            Memory buffer = new Memory(128L);
            IntByReference size = new IntByReference(128);
            int copied = User32.INSTANCE.GetRawInputData(hRawInput, 0x10000003, buffer, size, new RawInputHeader().size());
            if (copied <= 0) {
                return;
            }
            RawInput raw = new RawInput(buffer);
            raw.read();
            if (raw.header.dwType != 0) {
                return;
            }
            if ((raw.mouse.usFlags & 1) != 0) {
                return;
            }
            int x = raw.mouse.lLastX;
            int y = raw.mouse.lLastY;
            if (x == 0 && y == 0) {
                return;
            }
            Class<RawMouseInput> clazz = RawMouseInput.class;
            synchronized (RawMouseInput.class) {
                accX += x;
                accY += y;
                // ** MonitorExit[var7_8] (shouldn't be in output)
                lastEventNanos = System.nanoTime();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    static Pointer forwardTarget() {
        return oldProc;
    }

    static {
        failReason = "";
    }

    public static final class RawInput
    extends Structure {
        public RawInputHeader header;
        public RawMouse mouse;

        RawInput(Pointer memory) {
            super(memory);
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("header", "mouse");
        }
    }

    public static final class RawMouse
    extends Structure {
        public short usFlags;
        public int ulButtons;
        public int ulRawButtons;
        public int lLastX;
        public int lLastY;
        public int ulExtraInformation;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("usFlags", "ulButtons", "ulRawButtons", "lLastX", "lLastY", "ulExtraInformation");
        }
    }

    public static final class RawInputHeader
    extends Structure {
        public int dwType;
        public int dwSize;
        public Pointer hDevice;
        public Pointer wParam;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwType", "dwSize", "hDevice", "wParam");
        }
    }

    public static final class RawInputDevice
    extends Structure {
        public short usUsagePage;
        public short usUsage;
        public int dwFlags;
        public Pointer hwndTarget;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("usUsagePage", "usUsage", "dwFlags", "hwndTarget");
        }
    }

    public static final class PidFilter
    implements Callback {
        private final int pid;
        Pointer result;

        PidFilter(int pid) {
            this.pid = pid;
        }

        public boolean callback(Pointer hWnd, Pointer lParam) {
            IntByReference owner = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hWnd, owner);
            if (owner.getValue() != this.pid) {
                return true;
            }
            this.result = hWnd;
            return false;
        }

        Pointer get() {
            return this.result;
        }
    }

    public static final class WndProcHook
    implements Callback {
        public long callback(Pointer hWnd, int msg, long wParam, long lParam) {
            try {
                if (msg == 255) {
                    RawMouseInput.onRawInput(Pointer.createConstant(lParam));
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            Pointer previous = RawMouseInput.forwardTarget();
            if (previous == null) {
                return 0L;
            }
            try {
                return User32.INSTANCE.CallWindowProcW(previous, hWnd, msg, wParam, lParam);
            }
            catch (Throwable ignored) {
                return 0L;
            }
        }
    }

    static interface User32
    extends Library {
        public static final User32 INSTANCE = (User32) Native.loadLibrary("user32", User32.class);

        public Pointer FindWindowW(WString var1, WString var2);

        public int EnumWindows(PidFilter var1, Pointer var2);

        public int GetWindowThreadProcessId(Pointer var1, IntByReference var2);

        public Pointer SetWindowLongPtrW(Pointer var1, int var2, WndProcHook var3);

        public long CallWindowProcW(Pointer var1, Pointer var2, int var3, long var4, long var6);

        public int GetRawInputData(Pointer var1, int var2, Pointer var3, IntByReference var4, int var5);

        public boolean RegisterRawInputDevices(RawInputDevice var1, int var2, int var3);
    }

    static interface Kernel32
    extends Library {
        public static final Kernel32 INSTANCE = (Kernel32) Native.loadLibrary("kernel32", Kernel32.class);

        public int GetCurrentProcessId();
    }
}

