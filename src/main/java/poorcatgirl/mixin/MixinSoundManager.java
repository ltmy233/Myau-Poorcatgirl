package poorcatgirl.mixin;

import net.minecraft.client.audio.SoundManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修掉「SoundSystem did not load after 30 seconds.」→「Switching to No Sound」，也就是整个游戏没声音。
 * <p>
 * 真实原因不是驱动、不是设备，而是原版 1.8.9 自己的加载竞态：
 * <ol>
 *   <li>{@code loadSoundSystem()} 里 {@code loaded = true} 是在「Sound Library Loader」
 *       这个后台线程里才赋值的，方法本身立刻返回；</li>
 *   <li>OptiFine / 皮肤 mod / 资源包会让 {@code Reloading ResourceManager} 连着触发两次，
 *       第二次的 {@code unloadSoundSystem()} 看到 {@code loaded == false} 直接空转，
 *       紧接着的 {@code loadSoundSystem()} 也看到 {@code loaded == false}，于是又起一个加载线程；</li>
 *   <li>两个 {@code SoundSystemStarterThread} 同时去建 {@code LibraryLWJGLOpenAL}。
 *       后建的那个会重置 paulscode 里 <b>静态</b> 的 {@code initialized} 标记，
 *       自己又因为 OpenAL 设备已被占用而永远初始化不完；</li>
 *   <li>30 秒后抛 {@code did not load after 30 seconds}，paulscode 直接换成
 *       {@code Switching to No Sound}，并且把先建好的那个也一起废掉。</li>
 * </ol>
 * 结果就是：原版音效全没，{@code AlAudioOut} 那边也拿不到可用的 OpenAL 源。
 * <p>
 * 这里只做一件事：<b>同一时刻只允许一个加载线程在跑</b>。
 * 上一次还没跑完（{@code loaded} 仍为 false 且时间戳很新）时，直接取消新的加载请求。
 * 只有确认上一次真的加载完了（{@code loaded == true}）才在卸载时清掉时间戳，
 * 所以正常的「卸载 → 重新加载」流程完全不受影响。
 */
@SideOnly(Side.CLIENT)
@Mixin(SoundManager.class)
public abstract class MixinSoundManager {

    /** 加载线程是否已经跑完。原版字段，{@code field_148617_f}。 */
    @Shadow
    private boolean loaded;

    /** 上一次发起加载的时刻，0 表示空闲。 */
    @Unique
    private long poorcatgirlSoundLoadStarted;

    /** 加载线程最长等待时间。比 paulscode 自己的 30 秒短一点，留出重试窗口。 */
    @Unique
    private static final long POORCATGIRL_SOUND_LOAD_TIMEOUT = 25000L;

    @Inject(method = "loadSoundSystem", at = @At("HEAD"), cancellable = true)
    private void poorcatgirlSerialiseSoundLoad(CallbackInfo ci) {
        if (this.loaded) {
            return;
        }
        long now = System.currentTimeMillis();
        if (this.poorcatgirlSoundLoadStarted != 0L
                && now - this.poorcatgirlSoundLoadStarted < POORCATGIRL_SOUND_LOAD_TIMEOUT) {
            // 已经有一个加载线程在跑了，再起一个就会把 OpenAL 设备抢死。
            ci.cancel();
            return;
        }
        this.poorcatgirlSoundLoadStarted = now;
    }

    /**
     * 只有真正卸载成功了才重置时间戳。
     * {@code loaded == false} 时 {@code unloadSoundSystem()} 是空转，
     * 这时候如果清掉时间戳，就会把上面的保护整个废掉。
     */
    @Inject(method = "unloadSoundSystem", at = @At("HEAD"))
    private void poorcatgirlResetSoundLoadGuard(CallbackInfo ci) {
        if (this.loaded) {
            this.poorcatgirlSoundLoadStarted = 0L;
        }
    }
}
