package poorcatgirl.music;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;

/**
 * 1.7.10 时代直接甩 GL11 是安全的，因为那时候 MC 没有状态缓存层。
 * 1.8.9 的 GlStateManager 会记住「我上次设过什么」，值没变就不再下发 GL 调用。
 * 卡片代码要是绕过它直接调 GL11，缓存就跟真实 GL 状态对不上：
 * 后面原版调 GlStateManager.bindTexture(A) 时缓存说「已经是 A 了」直接跳过，
 * 实际绑的却还是卡片留下的贴图 —— 整个 UI 和世界就花掉。
 * <p>
 * 所以这里把所有状态改动都从 GlStateManager 走，缓存永远准确；
 * save()/restore() 在真正压栈的同时，按 GL 实际值把缓存重新同步一遍。
 */
final class Gl {
    private static final int STACK = 8;
    private static final Snapshot[] STACKS = new Snapshot[STACK];
    private static int depth;
    /** 超出快照容量的压栈层数：这些层只压 glPushAttrib，不记快照，但必须成对计数。 */
    private static int overflow;

    private static final IntBuffer INT = BufferUtils.createIntBuffer(16);
    private static final FloatBuffer FLOAT = BufferUtils.createFloatBuffer(16);

    private Gl() {
    }

    static void enable(int cap) {
        switch (cap) {
            case GL11.GL_BLEND:
                GlStateManager.enableBlend();
                return;
            case GL11.GL_TEXTURE_2D:
                GlStateManager.enableTexture2D();
                return;
            case GL11.GL_DEPTH_TEST:
                GlStateManager.enableDepth();
                return;
            case GL11.GL_ALPHA_TEST:
                GlStateManager.enableAlpha();
                return;
            case GL11.GL_CULL_FACE:
                GlStateManager.enableCull();
                return;
            case GL11.GL_FOG:
                GlStateManager.enableFog();
                return;
            case GL11.GL_LIGHTING:
                GlStateManager.enableLighting();
                return;
            case GL11.GL_COLOR_MATERIAL:
                GlStateManager.enableColorMaterial();
                return;
            case GL11.GL_NORMALIZE:
                GlStateManager.enableNormalize();
                return;
            case GL12.GL_RESCALE_NORMAL:
                GlStateManager.enableRescaleNormal();
                return;
            case GL11.GL_COLOR_LOGIC_OP:
                GlStateManager.enableColorLogic();
                return;
            case 0x8037:
                GlStateManager.enablePolygonOffset();
                return;
            default:
                GL11.glEnable(cap);
        }
    }

    static void disable(int cap) {
        switch (cap) {
            case GL11.GL_BLEND:
                GlStateManager.disableBlend();
                return;
            case GL11.GL_TEXTURE_2D:
                GlStateManager.disableTexture2D();
                return;
            case GL11.GL_DEPTH_TEST:
                GlStateManager.disableDepth();
                return;
            case GL11.GL_ALPHA_TEST:
                GlStateManager.disableAlpha();
                return;
            case GL11.GL_CULL_FACE:
                GlStateManager.disableCull();
                return;
            case GL11.GL_FOG:
                GlStateManager.disableFog();
                return;
            case GL11.GL_LIGHTING:
                GlStateManager.disableLighting();
                return;
            case GL11.GL_COLOR_MATERIAL:
                GlStateManager.disableColorMaterial();
                return;
            case GL11.GL_NORMALIZE:
                GlStateManager.disableNormalize();
                return;
            case GL12.GL_RESCALE_NORMAL:
                GlStateManager.disableRescaleNormal();
                return;
            case GL11.GL_COLOR_LOGIC_OP:
                GlStateManager.disableColorLogic();
                return;
            case 0x8037:
                GlStateManager.disablePolygonOffset();
                return;
            default:
                GL11.glDisable(cap);
        }
    }

    static void bindTexture(int texture) {
        GlStateManager.bindTexture(texture);
    }

    static void color(float red, float green, float blue, float alpha) {
        GlStateManager.color(red, green, blue, alpha);
    }

    static void blendFunc(int src, int dst) {
        GlStateManager.blendFunc(src, dst);
    }

    static void depthMask(boolean mask) {
        GlStateManager.depthMask(mask);
    }

    static void depthFunc(int func) {
        GlStateManager.depthFunc(func);
    }

    static void alphaFunc(int func, float ref) {
        GlStateManager.alphaFunc(func, ref);
    }

    static void shadeModel(int mode) {
        GlStateManager.shadeModel(mode);
    }

    static void clearColor(float red, float green, float blue, float alpha) {
        GlStateManager.clearColor(red, green, blue, alpha);
    }

    static void clear(int mask) {
        GlStateManager.clear(mask);
    }

    static void viewport(int x, int y, int width, int height) {
        GlStateManager.viewport(x, y, width, height);
    }

    static void matrixMode(int mode) {
        GlStateManager.matrixMode(mode);
    }

    static void loadIdentity() {
        GlStateManager.loadIdentity();
    }

    static void pushMatrix() {
        GlStateManager.pushMatrix();
    }

    static void popMatrix() {
        GlStateManager.popMatrix();
    }

    static void ortho(double left, double right, double bottom, double top, double zNear, double zFar) {
        GlStateManager.ortho(left, right, bottom, top, zNear, zFar);
    }

    static void translate(float x, float y, float z) {
        GlStateManager.translate(x, y, z);
    }

    static void scale(float x, float y, float z) {
        GlStateManager.scale(x, y, z);
    }

    static void rotate(float angle, float x, float y, float z) {
        GlStateManager.rotate(angle, x, y, z);
    }

    /**
     * 压一份状态快照。同时照旧走 glPushAttrib，把我们没跟踪的位也交给驱动兜住。
     */
    static void save() {
        if (depth >= STACK) {
            overflow++;
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            return;
        }
        Snapshot s = STACKS[depth];
        if (s == null) {
            s = new Snapshot();
            STACKS[depth] = s;
        }
        depth++;
        s.read();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
    }

    /**
     * 弹出快照：先让 GL 自己还原，再按真实值把 GlStateManager 的缓存拉回一致。
     */
    static void restore() {
        if (overflow > 0) {
            overflow--;
            GL11.glPopAttrib();
            return;
        }
        if (depth <= 0) {
            return;
        }
        Snapshot s = STACKS[--depth];
        GL11.glPopAttrib();
        s.apply();
    }

    private static final class Snapshot {
        private boolean blend;
        private int blendSrcRgb;
        private int blendDstRgb;
        private int blendSrcAlpha;
        private int blendDstAlpha;

        private boolean texture2d;
        private int texture;

        private boolean depthTest;
        private boolean depthMask;
        private int depthFunc;

        private boolean alphaTest;
        private int alphaFunc;
        private float alphaRef;

        private boolean cull;
        private int cullMode;

        private int shade;

        private float red;
        private float green;
        private float blue;
        private float alpha;

        private float clearRed;
        private float clearGreen;
        private float clearBlue;
        private float clearAlpha;

        private boolean fog;

        private static int integer(int what) {
            INT.clear();
            GL11.glGetInteger(what, INT);
            return INT.get(0);
        }

        private static float number(int what) {
            FLOAT.clear();
            GL11.glGetFloat(what, FLOAT);
            return FLOAT.get(0);
        }

        void read() {
            this.blend = GL11.glGetBoolean(GL11.GL_BLEND);
            this.blendSrcRgb = integer(GL14.GL_BLEND_SRC_RGB);
            this.blendDstRgb = integer(GL14.GL_BLEND_DST_RGB);
            this.blendSrcAlpha = integer(GL14.GL_BLEND_SRC_ALPHA);
            this.blendDstAlpha = integer(GL14.GL_BLEND_DST_ALPHA);

            this.texture2d = GL11.glGetBoolean(GL11.GL_TEXTURE_2D);
            this.texture = integer(GL11.GL_TEXTURE_BINDING_2D);

            this.depthTest = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
            this.depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
            this.depthFunc = integer(GL11.GL_DEPTH_FUNC);

            this.alphaTest = GL11.glGetBoolean(GL11.GL_ALPHA_TEST);
            this.alphaFunc = integer(GL11.GL_ALPHA_TEST_FUNC);
            this.alphaRef = number(GL11.GL_ALPHA_TEST_REF);

            this.cull = GL11.glGetBoolean(GL11.GL_CULL_FACE);
            this.cullMode = integer(GL11.GL_CULL_FACE_MODE);

            this.shade = integer(GL11.GL_SHADE_MODEL);

            FLOAT.clear();
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, FLOAT);
            this.red = FLOAT.get(0);
            this.green = FLOAT.get(1);
            this.blue = FLOAT.get(2);
            this.alpha = FLOAT.get(3);

            FLOAT.clear();
            GL11.glGetFloat(GL11.GL_COLOR_CLEAR_VALUE, FLOAT);
            this.clearRed = FLOAT.get(0);
            this.clearGreen = FLOAT.get(1);
            this.clearBlue = FLOAT.get(2);
            this.clearAlpha = FLOAT.get(3);

            this.fog = GL11.glGetBoolean(GL11.GL_FOG);
        }

        void apply() {
            GlStateManager.tryBlendFuncSeparate(this.blendSrcRgb, this.blendDstRgb, this.blendSrcAlpha,
                    this.blendDstAlpha);
            setBlend(this.blend);

            GlStateManager.bindTexture(this.texture);
            setTexture2d(this.texture2d);

            GlStateManager.depthFunc(this.depthFunc);
            GlStateManager.depthMask(this.depthMask);
            setDepth(this.depthTest);

            GlStateManager.alphaFunc(this.alphaFunc, this.alphaRef);
            setAlpha(this.alphaTest);

            GlStateManager.cullFace(this.cullMode);
            setCull(this.cull);

            GlStateManager.shadeModel(this.shade);
            GlStateManager.color(this.red, this.green, this.blue, this.alpha);
            GlStateManager.clearColor(this.clearRed, this.clearGreen, this.clearBlue, this.clearAlpha);
            setFog(this.fog);
        }

        private static void setBlend(boolean on) {
            if (on) {
                GlStateManager.enableBlend();
            } else {
                GlStateManager.disableBlend();
            }
        }

        private static void setTexture2d(boolean on) {
            if (on) {
                GlStateManager.enableTexture2D();
            } else {
                GlStateManager.disableTexture2D();
            }
        }

        private static void setDepth(boolean on) {
            if (on) {
                GlStateManager.enableDepth();
            } else {
                GlStateManager.disableDepth();
            }
        }

        private static void setAlpha(boolean on) {
            if (on) {
                GlStateManager.enableAlpha();
            } else {
                GlStateManager.disableAlpha();
            }
        }

        private static void setCull(boolean on) {
            if (on) {
                GlStateManager.enableCull();
            } else {
                GlStateManager.disableCull();
            }
        }

        private static void setFog(boolean on) {
            if (on) {
                GlStateManager.enableFog();
            } else {
                GlStateManager.disableFog();
            }
        }
    }
}
