package poorcatgirl.util.fx;

/**
 * 一条按时间记录的路径，拖尾的所有样式都从它上面取材。
 * <p>
 * 用环形缓冲存固定容量的点，读的时候按「基准时刻 − 时长」筛出还有效的一段。
 * 这样每帧不用 new 数组，也不会因为玩家跑太久而无限增长。
 */
public final class FxPath {
    /** 最多记多少个点。按 60 帧、每个点 0.03 秒算，够 1.5 秒多一点，容量放大到 512 以防低帧率。 */
    private static final int CAPACITY = 512;

    private final double[] xs = new double[CAPACITY];
    private final double[] ys = new double[CAPACITY];
    private final double[] zs = new double[CAPACITY];
    private final double[] ts = new double[CAPACITY];
    private final float[] speeds = new float[CAPACITY];

    /** 写入位置（下一个要覆盖的下标）。 */
    private int head;
    private int size;

    public void clear() {
        this.head = 0;
        this.size = 0;
    }

    public int size() {
        return this.size;
    }

    /** index 0 是最新的点。空路径返回 0。 */
    public double timeAt(int index) {
        return this.size <= 0 ? 0.0 : this.ts[this.slot(index)];
    }

    public double xAt(int index) {
        return this.size <= 0 ? 0.0 : this.xs[this.slot(index)];
    }

    public double yAt(int index) {
        return this.size <= 0 ? 0.0 : this.ys[this.slot(index)];
    }

    public double zAt(int index) {
        return this.size <= 0 ? 0.0 : this.zs[this.slot(index)];
    }

    public float speedAt(int index) {
        return this.size <= 0 ? 0.0F : this.speeds[this.slot(index)];
    }

    /** index 0 是最新的点。 */
    private int slot(int index) {
        int at = this.head - 1 - index;
        while (at < 0) {
            at += CAPACITY;
        }
        return at % CAPACITY;
    }

    public void push(double x, double y, double z, double now, float speed) {
        int at = this.head % CAPACITY;
        this.xs[at] = x;
        this.ys[at] = y;
        this.zs[at] = z;
        this.ts[at] = now;
        this.speeds[at] = speed;
        this.head = (this.head + 1) % CAPACITY;
        if (this.size < CAPACITY) {
            this.size++;
        }
    }

    /** 丢掉比 cutoff 更早的点。 */
    public void trim(double cutoff) {
        while (this.size > 0 && this.timeAt(this.size - 1) < cutoff) {
            this.size--;
        }
    }

    /** 最新点距今多少秒。空路径返回一个很大的值。 */
    public double span() {
        if (this.size < 2) {
            return 0.0;
        }
        return this.timeAt(0) - this.timeAt(this.size - 1);
    }

    /**
     * 以 base 为「现在」，往回 age 秒取一个点，写进 out[0..3] = {x, y, z, speed}。
     * <p>
     * 相邻两点之间做线性插值，否则低帧率时拖尾会变成一串折线。
     * 超出记录范围时夹到两端（头/尾各取一个点），不会返回 null——
     * 调用方只要拿到连续的点就能直接铺顶点。
     */
    public double[] sample(double base, double age, double[] out) {
        if (this.size <= 0) {
            return null;
        }
        if (this.size == 1) {
            out[0] = this.xAt(0);
            out[1] = this.yAt(0);
            out[2] = this.zAt(0);
            out[3] = this.speedAt(0);
            return out;
        }
        double want = base - age;
        if (want >= this.timeAt(0)) {
            return this.write(0, out);
        }
        if (want <= this.timeAt(this.size - 1)) {
            return this.write(this.size - 1, out);
        }
        for (int i = 0; i < this.size - 1; i++) {
            double t1 = this.timeAt(i);
            double t0 = this.timeAt(i + 1);
            if (want <= t1 && want >= t0) {
                double span = t1 - t0;
                double f = span <= 1.0E-9 ? 1.0 : (t1 - want) / span;
                out[0] = this.xAt(i + 1) + (this.xAt(i) - this.xAt(i + 1)) * f;
                out[1] = this.yAt(i + 1) + (this.yAt(i) - this.yAt(i + 1)) * f;
                out[2] = this.zAt(i + 1) + (this.zAt(i) - this.zAt(i + 1)) * f;
                out[3] = this.speedAt(i + 1) + (this.speedAt(i) - this.speedAt(i + 1)) * f;
                return out;
            }
        }
        return this.write(0, out);
    }

    private double[] write(int index, double[] out) {
        out[0] = this.xAt(index);
        out[1] = this.yAt(index);
        out[2] = this.zAt(index);
        out[3] = this.speedAt(index);
        return out;
    }

    public double newestX() {
        return this.xAt(0);
    }

    public double newestY() {
        return this.yAt(0);
    }

    public double newestZ() {
        return this.zAt(0);
    }
}
