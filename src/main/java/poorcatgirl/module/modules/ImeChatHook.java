package poorcatgirl.module.modules;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;

/**
 * 截获输入法上屏的整串中文。
 *
 * <p>MC 1.8.9 用的 LWJGL 2 只会把 <b>一个</b> WM_CHAR 转成键盘事件，输入法一次上屏多个汉字时
 * 后面的会被直接覆盖丢掉，所以中文只能打出一个字。LWJGL 也完全不处理 WM_IME_CHAR /
 * WM_IME_COMPOSITION，这两个消息原本就是被丢弃的。
 *
 * <p>这里在窗口过程（WndProc）前面挂一层自己的处理函数，专门截这两条消息：
 * <ul>
 *   <li>WM_IME_COMPOSITION + GCS_RESULTSTR：输入法上屏的完整字符串（微软拼音这类 TSF 输入法用这条）</li>
 *   <li>WM_IME_CHAR：逐字上屏（传统输入法用这条）</li>
 * </ul>
 * 拿到的文字先攒着，由游戏主线程每 tick 取走写进聊天框，避免在窗口过程里直接动 GUI。
 *
 * <p>只在需要打字的界面挂着，平时游戏内不拦截任何消息。
 */
final class ImeChatHook {
    /** SetWindowLongPtr 的 GWLP_WNDPROC 下标。 */
    private static final int GWLP_WNDPROC = -4;

    private static final int WM_IME_STARTCOMPOSITION = 0x010A;
    private static final int WM_IME_ENDCOMPOSITION = 0x010C;
    private static final int WM_IME_COMPOSITION = 0x010F;
    private static final int WM_IME_CHAR = 0x0286;
    /** 取「已上屏结果字符串」。 */
    private static final int GCS_RESULTSTR = 0x0800;

    /** 等待写进输入框的文字。窗口过程和游戏主线程是同一个线程，加锁只是保险。 */
    private static final StringBuilder PENDING = new StringBuilder();

    /** 本次组字是否已经从 GCS_RESULTSTR 取到结果，用来挡掉随后的重复 WM_IME_CHAR。 */
    private static boolean tookResult;

    private static Pointer window;
    private static Pointer oldProc;
    /** 必须保留强引用，否则回调会被 GC 掉，窗口直接崩。 */
    private static WndProc callback;
    private static boolean installed;

    private ImeChatHook() {
    }

    /** 窗口过程：LRESULT CALLBACK WndProc(HWND, UINT, WPARAM, LPARAM)。 */
    interface WndProc extends StdCallLibrary.StdCallCallback {
        Pointer callback(Pointer hwnd, int msg, Pointer wParam, Pointer lParam);
    }

    private interface User32Ex extends StdCallLibrary {
        User32Ex INSTANCE = (User32Ex) Native.loadLibrary("user32", User32Ex.class, W32APIOptions.DEFAULT_OPTIONS);

        /** JNA 会把回调参数自动转成函数指针，省得碰包内私有的 CallbackReference。 */
        Pointer SetWindowLongPtrA(Pointer hwnd, int index, WndProc proc);

        Pointer CallWindowProcA(Pointer proc, Pointer hwnd, int msg, Pointer wParam, Pointer lParam);
    }

    /** 还原窗口过程时第三个参数是函数指针而不是回调对象，单独声明一份重载。 */
    private interface User32Restore extends StdCallLibrary {
        User32Restore INSTANCE = (User32Restore) Native.loadLibrary("user32", User32Restore.class, W32APIOptions.DEFAULT_OPTIONS);

        Pointer SetWindowLongPtrA(Pointer hwnd, int index, Pointer proc);
    }

    private interface Imm32 extends StdCallLibrary {
        Imm32 INSTANCE = (Imm32) Native.loadLibrary("imm32", Imm32.class, W32APIOptions.DEFAULT_OPTIONS);

        Pointer ImmGetContext(Pointer hwnd);

        boolean ImmReleaseContext(Pointer hwnd, Pointer himc);

        int ImmGetCompositionStringW(Pointer himc, int index, char[] buffer, int length);
    }

    /** 把窗口过程换成自己的，原来那个留着链式调用。 */
    static boolean install(Pointer hwnd) {
        if (installed || hwnd == null) {
            return installed;
        }
        try {
            callback = ImeChatHook::handle;
            oldProc = User32Ex.INSTANCE.SetWindowLongPtrA(hwnd, GWLP_WNDPROC, callback);
            if (oldProc == null) {
                System.err.println("[ImeFix] 挂窗口过程失败，中文输入不可用");
                callback = null;
                return false;
            }
            window = hwnd;
            installed = true;
            return true;
        } catch (Throwable failure) {
            System.err.println("[ImeFix] 挂窗口过程异常: " + failure);
            callback = null;
            return false;
        }
    }

    /** 还原窗口过程。 */
    static void uninstall() {
        if (!installed || window == null) {
            return;
        }
        try {
            User32Restore.INSTANCE.SetWindowLongPtrA(window, GWLP_WNDPROC, oldProc);
        } catch (Throwable ignored) {
        }
        installed = false;
        window = null;
        oldProc = null;
        callback = null;
        synchronized (PENDING) {
            PENDING.setLength(0);
        }
    }

    /** 取走这期间攒下的文字，并把缓冲清空。 */
    static String drain() {
        synchronized (PENDING) {
            if (PENDING.length() == 0) {
                return "";
            }
            String text = PENDING.toString();
            PENDING.setLength(0);
            return text;
        }
    }

    private static Pointer handle(Pointer hwnd, int msg, Pointer wParam, Pointer lParam) {
        try {
            switch (msg) {
                case WM_IME_STARTCOMPOSITION:
                    // 新一次组字开始，重置"已取过结果"标记。
                    tookResult = false;
                    break;
                case WM_IME_COMPOSITION:
                    if (takeComposition(hwnd, lParam)) {
                        // 已经拿到整串结果，这条消息我们自己消费掉。
                        return null;
                    }
                    break;
                case WM_IME_CHAR:
                    // 逐字上屏的传统输入法走这条。GCS_RESULTSTR 已经给过整串时直接丢弃，
                    // 免得重复；并且一律吃掉这条消息，不让它经默认窗口过程再生成 WM_CHAR，
                    // 否则同一个字会被插入两次。
                    if (!tookResult) {
                        append((char) Pointer.nativeValue(wParam));
                    }
                    return null;
                default:
                    break;
            }
        } catch (Throwable ignored) {
        }
        // 其余消息（含上面没消费掉的）原样交回给 LWJGL 原来的窗口过程。
        return User32Ex.INSTANCE.CallWindowProcA(oldProc, hwnd, msg, wParam, lParam);
    }

    /** 读 GCS_RESULTSTR；有结果就追加并返回 true。 */
    private static boolean takeComposition(Pointer hwnd, Pointer lParam) {
        long flags = Pointer.nativeValue(lParam);
        if ((flags & GCS_RESULTSTR) == 0L) {
            return false;
        }
        Pointer context = Imm32.INSTANCE.ImmGetContext(hwnd);
        if (context == null) {
            return false;
        }
        try {
            int bytes = Imm32.INSTANCE.ImmGetCompositionStringW(context, GCS_RESULTSTR, null, 0);
            if (bytes <= 0) {
                return false;
            }
            char[] buffer = new char[bytes / 2];
            int copied = Imm32.INSTANCE.ImmGetCompositionStringW(context, GCS_RESULTSTR, buffer, bytes);
            if (copied <= 0) {
                return false;
            }
            String text = new String(buffer, 0, copied / 2);
            if (!text.isEmpty()) {
                tookResult = true;
                synchronized (PENDING) {
                    PENDING.append(text);
                }
                return true;
            }
        } finally {
            Imm32.INSTANCE.ImmReleaseContext(hwnd, context);
        }
        return false;
    }

    private static void append(char c) {
        if (c == 0 || c < 32) {
            return;
        }
        synchronized (PENDING) {
            PENDING.append(c);
        }
    }
}
