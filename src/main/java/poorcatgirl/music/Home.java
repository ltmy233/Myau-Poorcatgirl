package poorcatgirl.music;

import java.io.File;
import net.minecraft.client.Minecraft;

/**
 * 播放器数据目录统一入口：config/Poorcatgirl/music
 * 跟客户端配置放一起，换版本目录不会丢登录态。
 */
final class Home {
    private Home() {
    }

    static File dir() {
        File dir = new File(new File(Minecraft.getMinecraft().mcDataDir, "config"), "Poorcatgirl/music");
        if (!dir.isDirectory()) {
            dir.mkdirs();
        }
        return dir;
    }

    static File file(String name) {
        return new File(dir(), name);
    }
}
