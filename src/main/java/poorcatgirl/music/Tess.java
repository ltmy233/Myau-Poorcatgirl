package poorcatgirl.music;

import org.lwjgl.opengl.GL11;

/**
 * 1.7.10 立刻模式 Tessellator 的等价物。
 * <p>
 * 1.8.9 的 Tessellator 只剩 WorldRenderer 顶点缓冲，不再支持「同一个批次里改颜色」和
 * 「批次之间随手换贴图」这两种 1.7.10 时代天天用的写法。这张卡片（MusicView / MusicFont /
 * VisionMusic / MusicHud）全靠这两点，所以这里用 glBegin/glEnd 直接复刻旧语义，
 * 调用形状与 Tessellator 完全一致，移植时只改类型名不改逻辑。
 */
final class Tess {
    static final Tess instance = new Tess();

    private static final int QUADS = GL11.GL_QUADS;

    private boolean drawing;

    private Tess() {
    }

    void startDrawingQuads() {
        startDrawing(QUADS);
    }

    void startDrawing(int mode) {
        if (this.drawing) {
            GL11.glEnd();
        }
        GL11.glBegin(mode);
        this.drawing = true;
    }

    void setColorRGBA(int red, int green, int blue, int alpha) {
        Gl.color(red / 255.0F, green / 255.0F, blue / 255.0F, alpha / 255.0F);
    }

    void setColorOpaque(int red, int green, int blue) {
        setColorRGBA(red, green, blue, 255);
    }

    void addVertex(double x, double y, double z) {
        GL11.glVertex3d(x, y, z);
    }

    void addVertexWithUV(double x, double y, double z, double u, double v) {
        GL11.glTexCoord2d(u, v);
        GL11.glVertex3d(x, y, z);
    }

    void draw() {
        if (this.drawing) {
            this.drawing = false;
            GL11.glEnd();
        }
    }
}
