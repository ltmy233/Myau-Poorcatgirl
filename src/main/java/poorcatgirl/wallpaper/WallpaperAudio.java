package poorcatgirl.wallpaper;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.io.File;
import java.io.InputStream;

/**
 * 主菜单壁纸的声音。
 *
 * <p>用 ffmpeg 把音轨解成 PCM 直接喂给声卡，不走游戏的 OpenAL（那套不一定可用）。
 * 播放和视频同步：同样带 {@code -re} 按实时速度输出、循环播放；视频那边暂停时
 * 这里也不读数据，让 ffmpeg 卡在管道上，两边就不会越走越偏。</p>
 */
public final class WallpaperAudio {
    private static final Logger logger = LogManager.getLogger();

    private static final int SAMPLE_RATE = 44100;
    private static final int CHANNELS = 2;
    private static final int BITS = 16;
    private static final int BUFFER_BYTES = 8192;

    private volatile Thread thread;
    private volatile Process process;
    private volatile boolean running;
    private volatile boolean paused;
    private volatile float volume = 0.7F;
    /** 放不出来（没有声卡、音轨缺失等）。失败一次就不再重试，免得每帧起 ffmpeg。 */
    private volatile boolean failed;
    /** 每次 start/stop 递增，旧线程收尾时用来判断自己是不是过期了。 */
    private int generation;

    public void setVolume(float value) {
        this.volume = Math.max(0.0F, Math.min(1.0F, value));
    }

    public void setPaused(boolean value) {
        this.paused = value;
    }

    public boolean hasFailed() {
        return failed;
    }

    public boolean isRunning() {
        Thread t = this.thread;
        return t != null && t.isAlive();
    }

    public synchronized void start(final File ffmpeg, final File src) {
        if (isRunning()) {
            return;
        }
        final int gen = ++this.generation;
        failed = false;
        paused = false;
        running = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                playLoop(gen, ffmpeg, src);
            }
        }, "Poorcatgirl-WallpaperAudio");
        t.setDaemon(true);
        this.thread = t;
        t.start();
    }

    public synchronized void stop() {
        int gen = ++this.generation;
        running = false;
        Process p = this.process;
        this.process = null;
        if (p != null) {
            try {
                p.destroy();
            } catch (Throwable ignored) {
            }
        }
        Thread t = this.thread;
        this.thread = null;
        if (t != null) {
            t.interrupt();
            try {
                t.join(400L);
            } catch (InterruptedException ignored) {
            }
        }
    }

    private void playLoop(int gen, File ffmpeg, File src) {
        SourceDataLine line = null;
        Process p = null;
        try {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, BITS, CHANNELS, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
            if (!AudioSystem.isLineSupported(info)) {
                logger.warn("Wallpaper audio: no supported output line, skipping");
                failed = true;
                return;
            }
            line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(format, BUFFER_BYTES * 4);
            line.start();
            line.flush();

            ProcessBuilder pb = new ProcessBuilder(
                    ffmpeg.getAbsolutePath(), "-re", "-stream_loop", "-1",
                    "-i", src.getAbsolutePath(), "-vn",
                    "-f", "s16le", "-acodec", "pcm_s16le",
                    "-ar", String.valueOf(SAMPLE_RATE), "-ac", String.valueOf(CHANNELS), "-");
            File logFile = new File("config/Poorcatgirl/bin/ffmpeg-audio.log");
            if (logFile.getParentFile() != null) logFile.getParentFile().mkdirs();
            pb.redirectError(logFile);
            p = pb.start();
            this.process = p;
            logger.info("Wallpaper audio started: " + src.getName());

            InputStream in = p.getInputStream();
            byte[] buf = new byte[BUFFER_BYTES];
            boolean wasPaused = false;
            while (running && gen == this.generation) {
                if (paused) {
                    if (!wasPaused) {
                        wasPaused = true;
                        line.stop();
                        line.flush();
                    }
                    // 不读数据，ffmpeg 卡在管道上，恢复时和画面同步。
                    Thread.sleep(30L);
                    continue;
                }
                if (wasPaused) {
                    wasPaused = false;
                    line.flush();
                    line.start();
                }
                int n = in.read(buf);
                if (n < 0) {
                    if (running && gen == this.generation) {
                        // 音轨不存在之类的：别再反复重启 ffmpeg。
                        failed = true;
                        logger.warn("Wallpaper audio stream ended: " + src.getName());
                    }
                    break;
                }
                if (n == 0) {
                    continue;
                }
                float vol = this.volume;
                if (vol <= 0.001F) {
                    continue;
                }
                if (vol < 0.999F) {
                    scaleSamples(buf, n, vol);
                }
                line.write(buf, 0, n);
            }
        } catch (InterruptedException e) {
            // 正常停止
        } catch (Throwable t) {
            if (running && gen == this.generation) {
                failed = true;
                logger.error("Wallpaper audio failed", t);
            }
        } finally {
            if (gen == this.generation) {
                running = false;
                this.process = null;
            }
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
            if (line != null) {
                try {
                    line.stop();
                    line.flush();
                    line.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 按音量缩放 16 位小端 PCM。 */
    private static void scaleSamples(byte[] buf, int length, float volume) {
        for (int i = 0; i + 1 < length; i += 2) {
            int sample = (short) ((buf[i] & 0xFF) | (buf[i + 1] << 8));
            sample = (int) (sample * volume);
            if (sample > 32767) sample = 32767;
            if (sample < -32768) sample = -32768;
            buf[i] = (byte) (sample & 0xFF);
            buf[i + 1] = (byte) ((sample >> 8) & 0xFF);
        }
    }
}
