package poorcatgirl.util;

import poorcatgirl.event.EventTarget;
import poorcatgirl.events.LeftClickMouseEvent;
import poorcatgirl.events.RightClickMouseEvent;

import java.util.ArrayDeque;

/**
 * 全局点击统计，只记录「游戏真正处理的点击」。
 * <p>
 * 和 {@code Keystrokes} 里的统计不同，这里不跟模块开关、也不跟界面开关挂钩，
 * 打开 GUI 时点击队列不会被清空，所以辅助功能界面里能读到打开前的真实 CPS，
 * 而不是一开界面就归零。辅助界面自己也会往里记点击，方便当场测手速。
 */
public final class CpsTracker {
    /** CPS 统计窗口：最近 1000ms 内的点击次数。 */
    private static final long CPS_WINDOW_MS = 1000L;
    /** 历史柱状图窗口：最近 2000ms。 */
    public static final long HISTORY_WINDOW_MS = 2000L;

    private static final ArrayDeque<Long> LEFT = new ArrayDeque<Long>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<Long>();

    /** 需要被 EventManager 实例化注册，所以不能私有。 */
    public CpsTracker() {
    }

    @EventTarget
    public void onLeftClick(LeftClickMouseEvent event) {
        recordLeft();
    }

    @EventTarget
    public void onRightClick(RightClickMouseEvent event) {
        recordRight();
    }

    public static void recordLeft() {
        push(LEFT);
    }

    public static void recordRight() {
        push(RIGHT);
    }

    private static void push(ArrayDeque<Long> clicks) {
        long now = System.currentTimeMillis();
        synchronized (clicks) {
            clicks.addLast(now);
            while (!clicks.isEmpty() && now - clicks.peekFirst() > HISTORY_WINDOW_MS) {
                clicks.removeFirst();
            }
        }
    }

    /** 最近 1 秒的左键次数。 */
    public static int leftCps() {
        return count(LEFT);
    }

    /** 最近 1 秒的右键次数。 */
    public static int rightCps() {
        return count(RIGHT);
    }

    private static int count(ArrayDeque<Long> clicks) {
        long now = System.currentTimeMillis();
        int total = 0;
        synchronized (clicks) {
            while (!clicks.isEmpty() && now - clicks.peekFirst() > HISTORY_WINDOW_MS) {
                clicks.removeFirst();
            }
            for (Long stamp : clicks) {
                if (now - stamp <= CPS_WINDOW_MS) {
                    total++;
                }
            }
        }
        return total;
    }

    /**
     * 历史分桶，供柱状图使用。返回长度 buckets 的数组，下标 0 是最早的一段，
     * 最后一段是「刚刚」。
     */
    public static int[] history(boolean left, int buckets, long bucketMs) {
        if (buckets <= 0 || bucketMs <= 0) {
            return new int[0];
        }
        int[] out = new int[buckets];
        long now = System.currentTimeMillis();
        ArrayDeque<Long> clicks = left ? LEFT : RIGHT;
        synchronized (clicks) {
            while (!clicks.isEmpty() && now - clicks.peekFirst() > HISTORY_WINDOW_MS) {
                clicks.removeFirst();
            }
            for (Long stamp : clicks) {
                long age = now - stamp;
                if (age < 0) {
                    continue;
                }
                int slot = buckets - 1 - (int) (age / bucketMs);
                if (slot >= 0 && slot < buckets) {
                    out[slot]++;
                }
            }
        }
        return out;
    }
}
