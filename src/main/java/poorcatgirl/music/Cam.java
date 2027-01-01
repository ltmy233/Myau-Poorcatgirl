package poorcatgirl.music;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.Vec3;

/**
 * 1.7.10 的 RenderManager.renderPosX/Y/Z 是静态字段，1.8.9 改成了实例字段 viewerPosX/Y/Z，
 * 相机位置也从 ActiveRenderInfo.objectX/Y/Z 变成 getPosition() 返回的 Vec3。
 * 这里统一收口，剩下所有代码按旧名字调用。
 */
final class Cam {
    private Cam() {
    }

    static double x() {
        return Minecraft.getMinecraft().getRenderManager().viewerPosX;
    }

    static double y() {
        return Minecraft.getMinecraft().getRenderManager().viewerPosY;
    }

    static double z() {
        return Minecraft.getMinecraft().getRenderManager().viewerPosZ;
    }

    static double eyeX() {
        Vec3 at = ActiveRenderInfo.getPosition();
        return at == null ? 0.0D : at.xCoord;
    }

    static double eyeY() {
        Vec3 at = ActiveRenderInfo.getPosition();
        return at == null ? 0.0D : at.yCoord;
    }

    static double eyeZ() {
        Vec3 at = ActiveRenderInfo.getPosition();
        return at == null ? 0.0D : at.zCoord;
    }
}
