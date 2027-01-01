package poorcatgirl.module.modules;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;
import org.lwjgl.opengl.Display;

import java.awt.Canvas;
import java.awt.Window;

/**
 * 中文输入法（IME）冲突处理。
 *
 * <p>做法是切换游戏窗口的键盘布局（HKL）：把窗口切到美式键盘之后，输入法完全不再介入按键，
 * WASD、空格、数字键都能正常送进游戏；进入聊天、告示牌等需要打字的界面时再把原来的布局切回来。
 *
 * <p>切换用 WM_INPUTLANGCHANGEREQUEST 发给窗口自己处理，只影响这个窗口，不会改动系统全局
 * 输入法，也不会影响别的程序。注意不能用 ImmSetConversionStatus：它对微软拼音这类 TSF
 * 输入法直接返回 false，没有效果。
 *
 * <p>只在 Windows 上有效，其他平台或调用失败时退化成空操作。
 */
final class ImeNative {
    /** 美式键盘（纯英文，不带输入法）。 */
    private static final String ENGLISH_LAYOUT = "00000409";
    /** WM_INPUTLANGCHANGEREQUEST */
    private static final int WM_INPUTLANGCHANGEREQUEST = 0x0050;
    /** KLF_ACTIVATE 不需要：我们只用 PostMessage 让窗口自己切，避免副作用。 */
    private static final int KLF_NONE = 0x00000000;

    private static WinDef.HWND cachedWindow;
    private static Pointer englishLayout;
    /** 切英文之前用户所处的键盘布局，恢复时原样切回。 */
    private static Pointer originalLayout;
    private static boolean failed = false;

    private ImeNative() {
    }

    private interface Extra extends StdCallLibrary {
        Extra INSTANCE = (Extra) Native.loadLibrary("user32", Extra.class, W32APIOptions.DEFAULT_OPTIONS);

        Pointer LoadKeyboardLayoutA(String id, int flags);

        boolean PostMessageA(WinDef.HWND hwnd, int msg, int wparam, Pointer lparam);

        int GetWindowThreadProcessId(WinDef.HWND hwnd, IntByReference pid);

        Pointer GetKeyboardLayout(int threadId);

        boolean EnumWindows(WinUser.WNDENUMPROC callback, Pointer data);

        int GetClassName(WinDef.HWND hwnd, char[] buffer, int size);
    }

    /** 找游戏窗口：优先用 LWJGL 的 AWT 窗口，找不到就按进程 ID 找 LWJGL 类名的窗口。 */
    private static WinDef.HWND findWindow() {
        if (cachedWindow != null) {
            return cachedWindow;
        }
        try {
            Canvas canvas = Display.getParent();
            if (canvas != null) {
                Object parent = canvas.getParent();
                if (parent instanceof Window) {
                    Pointer pointer = Native.getWindowPointer((Window) parent);
                    if (pointer != null) {
                        cachedWindow = new WinDef.HWND(pointer);
                        return cachedWindow;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        // MC 1.8.9 的 LWJGL 窗口本身就是顶层窗口，Display.getParent() 是 null，
        // 这里按窗口类名 + 进程 ID 找，不依赖窗口是否在前台。
        try {
            final int pid = Kernel32.INSTANCE.GetCurrentProcessId();
            final WinDef.HWND[] found = new WinDef.HWND[1];
            Extra.INSTANCE.EnumWindows((hwnd, data) -> {
                char[] name = new char[64];
                int length = Extra.INSTANCE.GetClassName(hwnd, name, name.length);
                if (length <= 0) {
                    return true;
                }
                String className = new String(name, 0, length);
                if (!"LWJGL".equals(className)) {
                    return true;
                }
                IntByReference owner = new IntByReference();
                Extra.INSTANCE.GetWindowThreadProcessId(hwnd, owner);
                if (owner.getValue() != pid) {
                    return true;
                }
                found[0] = hwnd;
                return false;
            }, null);
            if (found[0] != null) {
                cachedWindow = found[0];
                return cachedWindow;
            }
        } catch (Throwable ignored) {
        }
        WinDef.HWND foreground = User32.INSTANCE.GetForegroundWindow();
        if (foreground != null) {
            IntByReference pid = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(foreground, pid);
            if (pid.getValue() == Kernel32.INSTANCE.GetCurrentProcessId()) {
                cachedWindow = foreground;
            }
        }
        return cachedWindow;
    }

    /** 给聊天框输入法钩子用的窗口句柄。 */
    static Pointer getWindowHandle() {
        WinDef.HWND hwnd = findWindow();
        return hwnd == null ? null : hwnd.getPointer();
    }

    /** 当前窗口所属线程的键盘布局。 */
    private static Pointer currentLayout(WinDef.HWND hwnd) {
        int threadId = Extra.INSTANCE.GetWindowThreadProcessId(hwnd, null);
        return Extra.INSTANCE.GetKeyboardLayout(threadId);
    }

    private static long valueOf(Pointer pointer) {
        return pointer == null ? 0L : Pointer.nativeValue(pointer);
    }

    /**
     * 切换窗口键盘布局。
     *
     * @param english true = 切到美式键盘（游戏内），false = 切回进入游戏前的布局（打字界面）
     * @return 是否执行成功
     */
    static boolean setEnglish(boolean english) {
        if (failed) {
            return false;
        }
        try {
            WinDef.HWND hwnd = findWindow();
            if (hwnd == null) {
                return false;
            }
            if (english) {
                if (englishLayout == null) {
                    englishLayout = load(ENGLISH_LAYOUT);
                }
                if (englishLayout == null) {
                    return false;
                }
                Pointer current = currentLayout(hwnd);
                if (valueOf(current) == valueOf(englishLayout)) {
                    // 已经是英文键盘了，不用再发一遍消息。
                    return true;
                }
                if (originalLayout == null) {
                    // 第一次切英文，记住用户原本的布局（只记一次，之后一直用这个还原）。
                    originalLayout = current;
                }
                return post(hwnd, englishLayout);
            }
            Pointer target = originalLayout;
            if (target == null) {
                // 从没切过英文：说明用户本来就是英文键盘，不需要还原，什么都不做。
                return true;
            }
            boolean posted = post(hwnd, target);
            originalLayout = null;
            return posted;
        } catch (Throwable failure) {
            failed = true;
            System.err.println("[ImeFix] 键盘布局切换不可用: " + failure);
            return false;
        }
    }

    private static boolean post(WinDef.HWND hwnd, Pointer layout) {
        return Extra.INSTANCE.PostMessageA(hwnd, WM_INPUTLANGCHANGEREQUEST, 0, layout);
    }

    private static Pointer load(String id) {
        // flags 传 0：只加载布局，不激活，避免影响当前线程。
        Pointer hkl = Extra.INSTANCE.LoadKeyboardLayoutA(id, KLF_NONE);
        if (hkl == null) {
            System.err.println("[ImeFix] 加载键盘布局失败: " + id);
        }
        return hkl;
    }

    static String describe() {
        WinDef.HWND hwnd = findWindow();
        if (hwnd == null) {
            return "no-window";
        }
        Pointer current = currentLayout(hwnd);
        return "hwnd=" + hwnd
                + " current=0x" + Long.toHexString(valueOf(current))
                + " english=0x" + Long.toHexString(valueOf(englishLayout))
                + " original=0x" + Long.toHexString(valueOf(originalLayout));
    }
}
