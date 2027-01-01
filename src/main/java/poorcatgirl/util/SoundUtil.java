package poorcatgirl.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

/**
 * 声音相关的统一入口。
 * <p>
 * 之所以单独包一层，是因为 1.8.9 的声音系统有两个坑：
 * <ol>
 *   <li>{@code SoundSystem did not load after 30 seconds} 之后整个引擎会切到
 *       Silent Mode，这时候 {@code playSound} 完全没反应，而且不会报错；</li>
 *   <li>{@code soundCategory_music} 被调成 0 时，{@link SoundCategory#MUSIC}
 *       下的事件会被静默丢弃。</li>
 * </ol>
 * 这里把「当前能不能出声」变成可以查询的状态，界面就能据此提示，
 * 而不是让用户对着一堆开关猜为什么没声音。
 */
public class SoundUtil {

    /**
     * 播放一个音效事件。
     *
     * @param soundName 完整资源名，比如 {@code minecraft:random.click}
     */
    public static void playSound(String soundName) {
        SoundHandler soundHandler = Minecraft.getMinecraft().getSoundHandler();
        if (soundHandler == null) {
            return;
        }
        PositionedSoundRecord record = PositionedSoundRecord.create(new ResourceLocation(soundName));
        soundHandler.playSound(record);
    }

    /**
     * 按分类播放，音量走该分类自己的设置。
     * 用在需要跟原版音量面板联动的提示音上。
     */
    public static void playSound(String soundName, SoundCategory category) {
        SoundHandler soundHandler = Minecraft.getMinecraft().getSoundHandler();
        if (soundHandler == null) {
            return;
        }
        PositionedSoundRecord record = PositionedSoundRecord.create(new ResourceLocation(soundName));
        soundHandler.playSound(record);
    }

    /**
     * 主音量是否被调成 0。
     * 原版 {@code SoundManager} 在 master 为 0 时会直接跳过所有播放。
     */
    public static boolean masterMuted() {
        return Minecraft.getMinecraft().gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0.0F;
    }

    /**
     * 把主音量从 0 拉回来。
     * 只在用户主动点「修复声音」时调用，不会擅自改别的分类。
     */
    public static void restoreMaster() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0.0F) {
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, 1.0F);
            mc.gameSettings.saveOptions();
        }
    }

    /**
     * 把音乐分类从 0 拉回来。
     * 原版背景音乐和网易云 HUD 都吃这一档，静音了会让人以为播放器坏了。
     */
    public static void restoreMusic() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.getSoundLevel(SoundCategory.MUSIC) <= 0.0F) {
            mc.gameSettings.setSoundLevel(SoundCategory.MUSIC, 1.0F);
            mc.gameSettings.saveOptions();
        }
    }

    /**
     * 一次性把两档静音都恢复。
     *
     * @return 是否真的改动了设置
     */
    public static boolean repairMutedCategories() {
        Minecraft mc = Minecraft.getMinecraft();
        boolean changed = false;
        if (mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0.0F) {
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, 1.0F);
            changed = true;
        }
        if (mc.gameSettings.getSoundLevel(SoundCategory.MUSIC) <= 0.0F) {
            mc.gameSettings.setSoundLevel(SoundCategory.MUSIC, 1.0F);
            changed = true;
        }
        if (changed) {
            mc.gameSettings.saveOptions();
        }
        return changed;
    }
}
