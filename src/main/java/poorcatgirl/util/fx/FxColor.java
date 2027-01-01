package poorcatgirl.util.fx;

/**
 * 颜色与曲线的小工具。
 * <p>
 * 拖尾和击杀特效都要「同一套颜色在不同进度上给不同亮度」，
 * 所以这里统一按 {@code 0xRRGGBB} 处理，alpha 单独算，避免到处拆位。
 */
public final class FxColor {
    private FxColor() {
    }

    /** 取 0xRRGGBB 里的红分量（0–255）。 */
    public static int red(int rgb) {
        return (rgb >> 16) & 255;
    }

    public static int green(int rgb) {
        return (rgb >> 8) & 255;
    }

    public static int blue(int rgb) {
        return rgb & 255;
    }

    /** 两个 RGB 之间线性插值，t 会被夹到 [0, 1]。 */
    public static int lerp(int a, int b, float t) {
        float f = t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
        int r = (int) (red(a) + (red(b) - red(a)) * f);
        int g = (int) (green(a) + (green(b) - green(a)) * f);
        int bl = (int) (blue(a) + (blue(b) - blue(a)) * f);
        return (r << 16) | (g << 8) | bl;
    }

    /** 整体乘一个系数，用来做淡出和亮度起伏。 */
    public static int scale(int rgb, float factor) {
        float f = factor < 0.0F ? 0.0F : factor;
        int r = (int) (red(rgb) * f);
        int g = (int) (green(rgb) * f);
        int b = (int) (blue(rgb) * f);
        if (r > 255) {
            r = 255;
        }
        if (g > 255) {
            g = 255;
        }
        if (b > 255) {
            b = 255;
        }
        return (r << 16) | (g << 8) | b;
    }

    /** 往白色提亮，用于高光和核心。 */
    public static int towardWhite(int rgb, float t) {
        return lerp(rgb, 0xFFFFFF, t);
    }

    /**
     * 彩虹：给一个基准色和进度，绕色相走一段。
     * base 的色相当起点，进度 t 走满一圈。
     */
    public static int hue(int base, float t, float saturation, float brightness) {
        float[] hsb = java.awt.Color.RGBtoHSB(red(base), green(base), blue(base), null);
        float h = hsb[0] + t;
        h = h - (float) Math.floor(h);
        int v = java.awt.Color.HSBtoRGB(h, saturation, brightness);
        return v & 0xFFFFFF;
    }

    /** 把 0xRRGGBB 转成 GL 用的 0–1 三分量，写进 out[0..2]。 */
    public static void toFloats(int rgb, float[] out) {
        out[0] = red(rgb) / 255.0F;
        out[1] = green(rgb) / 255.0F;
        out[2] = blue(rgb) / 255.0F;
    }

    /**
     * 平滑的 0→1→0 包络，用于「中间最亮、两头淡」的拖尾。
     */
    public static float bell(float t) {
        float f = t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
        return (float) Math.sin(Math.PI * f);
    }

    /** 缓出：开头快后面慢。 */
    public static float easeOut(float t) {
        float f = t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
        return 1.0F - (1.0F - f) * (1.0F - f);
    }

    /** 缓入：开头慢后面快。 */
    public static float easeIn(float t) {
        float f = t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
        return f * f;
    }

    /** 指数淡出。tau 越大越慢。 */
    public static float fade(float t, float tau) {
        if (tau <= 1.0E-4F) {
            return 0.0F;
        }
        return (float) Math.exp(-t / tau);
    }
}
