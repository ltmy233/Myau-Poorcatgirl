package meowtils.furiahvisuals.render;

import java.lang.reflect.Field;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import meowtils.furiahvisuals.compat.ReflectionHelper;
import net.minecraft.client.renderer.ActiveRenderInfo;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public final class Camera {
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    public double rightX;
    public double rightY;
    public double rightZ;
    public double upX;
    public double upY;
    public double upZ;
    public double forwardX;
    public double forwardY;
    public double forwardZ;
    public double posX;
    public double posY;
    public double posZ;
    private static Field worldModelView;
    private static Field worldProjection;
    private static boolean looked;
    public double projectionScaleY;

    public void captureModelView() {
        ((Buffer)MATRIX).clear();
        GL11.glGetFloat(2982, MATRIX);
        this.read(MATRIX);
    }

    public void captureWorld() {
        if (!looked) {
            looked = true;

            try {
                worldModelView = ReflectionHelper.findField(ActiveRenderInfo.class, new String[]{"MODELVIEW", "MODELVIEW"});
                worldProjection = ReflectionHelper.findField(ActiveRenderInfo.class, new String[]{"PROJECTION", "PROJECTION"});
            } catch (RuntimeException var4) {
                worldModelView = null;
                worldProjection = null;
            }
        }

        if (worldModelView != null && worldProjection != null) {
            try {
                FloatBuffer mv = (FloatBuffer)worldModelView.get(null);
                FloatBuffer pr = (FloatBuffer)worldProjection.get(null);
                if (mv != null && pr != null) {
                    this.read(mv);
                    this.projectionScaleY = (double)pr.get(5);
                    return;
                }
            } catch (RuntimeException | IllegalAccessException var3) {
                worldModelView = null;
                worldProjection = null;
            }
        }

        this.captureModelView();
        ((Buffer)MATRIX).clear();
        GL11.glGetFloat(2983, MATRIX);
        this.projectionScaleY = (double)MATRIX.get(5);
    }

    private void read(FloatBuffer m) {
        float m0 = m.get(0);
        float m1 = m.get(1);
        float m2 = m.get(2);
        float m4 = m.get(4);
        float m5 = m.get(5);
        float m6 = m.get(6);
        float m8 = m.get(8);
        float m9 = m.get(9);
        float m10 = m.get(10);
        float m12 = m.get(12);
        float m13 = m.get(13);
        float m14 = m.get(14);
        double sx = Math.sqrt((double)(m0 * m0 + m4 * m4 + m8 * m8));
        double sy = Math.sqrt((double)(m1 * m1 + m5 * m5 + m9 * m9));
        double sz = Math.sqrt((double)(m2 * m2 + m6 * m6 + m10 * m10));
        if (!(sx < 1.0E-9) && !(sy < 1.0E-9) && !(sz < 1.0E-9)) {
            this.rightX = (double)m0 / sx;
            this.rightY = (double)m4 / sx;
            this.rightZ = (double)m8 / sx;
            this.upX = (double)m1 / sy;
            this.upY = (double)m5 / sy;
            this.upZ = (double)m9 / sy;
            this.forwardX = (double)(-m2) / sz;
            this.forwardY = (double)(-m6) / sz;
            this.forwardZ = (double)(-m10) / sz;
            double s2 = sx * sx;
            this.posX = (double)(-(m0 * m12 + m1 * m13 + m2 * m14)) / s2;
            this.posY = (double)(-(m4 * m12 + m5 * m13 + m6 * m14)) / s2;
            this.posZ = (double)(-(m8 * m12 + m9 * m13 + m10 * m14)) / s2;
        }
    }

    public double distanceSq(double x, double y, double z) {
        double dx = x - this.posX;
        double dy = y - this.posY;
        double dz = z - this.posZ;
        return dx * dx + dy * dy + dz * dz;
    }
}
