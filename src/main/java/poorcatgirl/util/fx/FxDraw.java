package poorcatgirl.util.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;
import poorcatgirl.mixin.IAccessorRenderManager;

/**
 * 世界坐标特效的通用画板。
 * <p>
 * 拖尾和击杀特效都不走原版粒子系统：粒子是 16×16 位图、带重力、带生命周期上限，
 * 没法做「一条跟着身体流动的光带」或者「一束从地面升起的柱子」。
 * 这里直接用 {@code Tessellator} 的 POSITION_COLOR 顶点流，自己算几何。
 * <p>
 * 坐标约定：调用方传进来的必须是「已经减掉相机位置」的世界坐标，
 * 因为这一趟渲染的 modelview 里已经含了相机变换。
 * {@link #toWorldX} 这一组负责做这个减法。
 * <p>
 * 状态约定：{@link #begin} 会关掉纹理、关掉剔除、关掉 Alpha 测试、打开混合，
 * 并且 depthMask(false)（特效不写深度，免得把后面的东西挡掉），
 * {@link #end} 逐项还原。两者必须成对出现。
 */
public final class FxDraw {
    private static final Minecraft mc = Minecraft.getMinecraft();

    private FxDraw() {
    }

    // ------------------------------------------------------------ 坐标

    public static double camX() {
        return ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
    }

    public static double camY() {
        return ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
    }

    public static double camZ() {
        return ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
    }

    /** 世界坐标 → 渲染坐标（减掉相机位置）。 */
    public static double toWorldX(double worldX) {
        return worldX - camX();
    }

    public static double toWorldY(double worldY) {
        return worldY - camY();
    }

    public static double toWorldZ(double worldZ) {
        return worldZ - camZ();
    }

    /** 线性插值：实体在两个 tick 之间其实在连续移动，不插值会一顿一顿的。 */
    public static double lerp(double now, double prev, float partialTicks) {
        return prev + (now - prev) * (double) partialTicks;
    }

    // ------------------------------------------------------------ 状态

    /**
     * 开始一趟特效绘制。
     *
     * @param additive true 用相加混合（发光感），false 用普通 alpha 混合（烟雾感）
     */
    public static void begin(boolean additive) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        if (additive) {
            // SRC_ALPHA, ONE：越亮的地方叠得越亮，天然像光。
            GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        } else {
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        }
        GlStateManager.enableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.resetColor();
    }

    public static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.resetColor();
        GlStateManager.popMatrix();
    }

    // ------------------------------------------------------------ 基本形状

    /**
     * 一个面向相机的方片（billboard）。
     * <p>
     * 「面向相机」按相机在原点、方片中心在 p 来近似：用 p 的水平分量当朝向。
     * 对粒子大小的东西足够，而且不用每帧反解矩阵。
     */
    public static void billboard(WorldRenderer wr, double x, double y, double z,
                                 float size, float roll, int rgb, float alpha) {
        double dx = -x;
        double dz = -z;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4) {
            dx = 0.0;
            dz = 1.0;
            len = 1.0;
        }
        // 屏幕右向量 = 视线 × 世界上方。
        double rightX = dz / len;
        double rightZ = -dx / len;
        float cos = (float) Math.cos(roll);
        float sin = (float) Math.sin(roll);
        // 右向量随 roll 旋转，上向量取垂直的那一根。
        float rx = (float) rightX * cos - (float) rightZ * sin;
        float rz = (float) rightZ * cos + (float) rightX * sin;

        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;

        wr.pos(x - rx * size, y - size, z - rz * size).color(r, g, b, alpha).endVertex();
        wr.pos(x + rx * size, y - size, z + rz * size).color(r, g, b, alpha).endVertex();
        wr.pos(x + rx * size, y + size, z + rz * size).color(r, g, b, alpha).endVertex();
        wr.pos(x - rx * size, y + size, z - rz * size).color(r, g, b, alpha).endVertex();
    }

    /** 水平圆环（放在 cy 高度上，r0 到 r1 之间的一圈）。 */
    public static void flatRing(WorldRenderer wr, double cx, double cy, double cz,
                                double r0, double r1, int segments, int rgb, float alphaIn, float alphaOut) {
        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        for (int i = 0; i < segments; i++) {
            double a0 = Math.PI * 2.0 * i / segments;
            double a1 = Math.PI * 2.0 * (i + 1) / segments;
            double c0 = Math.cos(a0);
            double s0 = Math.sin(a0);
            double c1 = Math.cos(a1);
            double s1 = Math.sin(a1);
            wr.pos(cx + c0 * r0, cy, cz + s0 * r0).color(r, g, b, alphaIn).endVertex();
            wr.pos(cx + c1 * r0, cy, cz + s1 * r0).color(r, g, b, alphaIn).endVertex();
            wr.pos(cx + c1 * r1, cy, cz + s1 * r1).color(r, g, b, alphaOut).endVertex();
            wr.pos(cx + c0 * r1, cy, cz + s0 * r1).color(r, g, b, alphaOut).endVertex();
        }
    }

    /** 竖直圆筒（去掉上下盖），用于光柱。 */
    public static void cylinder(WorldRenderer wr, double cx, double y0, double y1, double cz,
                                double radius, int segments, int rgb, float alphaBottom, float alphaTop) {
        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        for (int i = 0; i < segments; i++) {
            double a0 = Math.PI * 2.0 * i / segments;
            double a1 = Math.PI * 2.0 * (i + 1) / segments;
            double x0 = cx + Math.cos(a0) * radius;
            double z0 = cz + Math.sin(a0) * radius;
            double x1 = cx + Math.cos(a1) * radius;
            double z1 = cz + Math.sin(a1) * radius;
            wr.pos(x0, y0, z0).color(r, g, b, alphaBottom).endVertex();
            wr.pos(x1, y0, z1).color(r, g, b, alphaBottom).endVertex();
            wr.pos(x1, y1, z1).color(r, g, b, alphaTop).endVertex();
            wr.pos(x0, y1, z0).color(r, g, b, alphaTop).endVertex();
        }
    }

    /** 一条粗线：用一块朝相机的面片拼，比 glLineWidth 稳定（线宽上限因驱动而异）。 */
    public static void streak(WorldRenderer wr, double x0, double y0, double z0,
                              double x1, double y1, double z1, float thickness,
                              int rgb, float alpha0, float alpha1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-5) {
            return;
        }
        // 侧向量 = 线段方向 × 视线方向。
        double vx = -x0;
        double vy = -y0;
        double vz = -z0;
        double sx = dy * vz - dz * vy;
        double sy = dz * vx - dx * vz;
        double sz = dx * vy - dy * vx;
        double slen = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (slen < 1.0E-5) {
            // 线段正对相机：随便挑一个垂直方向。
            sx = dy;
            sy = -dx;
            sz = 0.0;
            slen = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (slen < 1.0E-5) {
                return;
            }
        }
        sx = sx / slen * thickness;
        sy = sy / slen * thickness;
        sz = sz / slen * thickness;

        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;

        wr.pos(x0 - sx, y0 - sy, z0 - sz).color(r, g, b, alpha0).endVertex();
        wr.pos(x0 + sx, y0 + sy, z0 + sz).color(r, g, b, alpha0).endVertex();
        wr.pos(x1 + sx, y1 + sy, z1 + sz).color(r, g, b, alpha1).endVertex();
        wr.pos(x1 - sx, y1 - sy, z1 - sz).color(r, g, b, alpha1).endVertex();
    }

    /** 一块立在 y 轴上、始终朝向相机的竖直四边形（墓碑、纸片、残影）。 */
    public static void verticalQuad(WorldRenderer wr, double x, double y, double z,
                                    float halfW, float height, float roll,
                                    int rgb, float alphaTop, float alphaBottom) {
        double dx = -x;
        double dz = -z;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4) {
            dx = 0.0;
            dz = 1.0;
            len = 1.0;
        }
        float cos = (float) Math.cos(roll);
        float sin = (float) Math.sin(roll);
        double ux = (dz / len) * cos + (dx / len) * sin;
        double uz = (-dx / len) * cos + (dz / len) * sin;
        ux *= halfW;
        uz *= halfW;
        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        wr.pos(x - ux, y, z - uz).color(r, g, b, alphaBottom).endVertex();
        wr.pos(x + ux, y, z + uz).color(r, g, b, alphaBottom).endVertex();
        wr.pos(x + ux, y + height, z + uz).color(r, g, b, alphaTop).endVertex();
        wr.pos(x - ux, y + height, z - uz).color(r, g, b, alphaTop).endVertex();
    }

    /** 取一个可复用的 Tessellator 顶点器，并开一个新的 QUADS 批次。 */
    public static WorldRenderer beginQuads() {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        return wr;
    }

    public static void drawBatch() {
        Tessellator.getInstance().draw();
    }

    /**
     * 一条带宽度的带子：给定一串点，逐点算侧向量并铺三角带。
     * 用于拖尾主体、光柱这类「跟着路径走」的几何。
     * <p>
     * 侧向量 = 切线 × 视线，所以带子永远正对相机，从侧面看也不会变成一条线。
     */
    public static void ribbon(double[] xs, double[] ys, double[] zs,
                              float[] widths, float[] alphas, int[] rgbs, int count) {
        if (count < 2) {
            return;
        }
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);

        double lastSx = 0.0;
        double lastSy = 0.0;
        double lastSz = 0.0;
        boolean hasLast = false;

        for (int i = 0; i < count; i++) {
            int prev = i == 0 ? 0 : i - 1;
            int next = i == count - 1 ? count - 1 : i + 1;

            double tx = xs[next] - xs[prev];
            double ty = ys[next] - ys[prev];
            double tz = zs[next] - zs[prev];
            double tlen = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tlen > 1.0E-6) {
                tx /= tlen;
                ty /= tlen;
                tz /= tlen;
            } else {
                tx = 0.0;
                ty = 1.0;
                tz = 0.0;
            }

            // 视线 = 从点指向相机，即 -p（相机在原点）。
            double vx = -xs[i];
            double vy = -ys[i];
            double vz = -zs[i];
            double sx = ty * vz - tz * vy;
            double sy = tz * vx - tx * vz;
            double sz = tx * vy - ty * vx;
            double slen = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (slen < 1.0E-5) {
                if (!hasLast) {
                    continue;
                }
                sx = lastSx;
                sy = lastSy;
                sz = lastSz;
            } else {
                sx /= slen;
                sy /= slen;
                sz /= slen;
                lastSx = sx;
                lastSy = sy;
                lastSz = sz;
                hasLast = true;
            }

            float w = widths[i];
            int c = rgbs[i];
            float r = ((c >> 16) & 255) / 255.0F;
            float g = ((c >> 8) & 255) / 255.0F;
            float b = (c & 255) / 255.0F;
            float a = alphas[i];

            wr.pos(xs[i] + sx * w, ys[i] + sy * w, zs[i] + sz * w).color(r, g, b, a).endVertex();
            wr.pos(xs[i] - sx * w, ys[i] - sy * w, zs[i] - sz * w).color(r, g, b, a).endVertex();
        }
        tessellator.draw();
    }
}
