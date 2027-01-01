package poorcatgirl.module.modules;

/**
 * 中文输入法（IME）状态切换。
 *
 * <p>通过切换游戏窗口的键盘布局（HKL）让输入法在游戏内不介入按键，
 * 不模拟按键，也不改动系统的输入法设置。非 Windows 平台或调用失败时全部退化成空操作。
 */
public final class ImeUtil {
    private static boolean failed = false;

    private ImeUtil() {
    }

    /**
     * 把游戏窗口切到英文键盘或切回原来的输入法布局。
     *
     * @param english true = 英文键盘（游戏内），false = 恢复原来布局（打字界面）
     * @return 是否真的执行成功
     */
    public static boolean setEnglish(boolean english) {
        if (failed) {
            return false;
        }
        try {
            return ImeNative.setEnglish(english);
        } catch (Throwable failure) {
            failed = true;
            System.err.println("[ImeFix] 输入法切换不可用: " + failure);
            return false;
        }
    }

    static String describe() {
        try {
            return ImeNative.describe();
        } catch (Throwable failure) {
            return "unavailable: " + failure;
        }
    }
}
