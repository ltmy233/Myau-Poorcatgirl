package poorcatgirl.wallpaper;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class WallpaperManager {
    private static final Logger logger = LogManager.getLogger();
    private static final Gson gson = new Gson();
    private static final WallpaperManager INSTANCE = new WallpaperManager();
    /** 就这一个壁纸，不做轮换。 */
    private static final String FIXED_ID = "eva";
    /** 打包进 jar 的壁纸，磁盘缺了自动释放。 */
    private static final String BUNDLE_PATH = "assets/poorcatgirl/wallpapers/eva";
    private static final String BUNDLE_FFMPEG = "assets/poorcatgirl/bin/ffmpeg.exe";

    public static class Manifest {
        @SerializedName("name")
        public String name;
        @SerializedName("fps")
        public double fps;
        @SerializedName("frames")
        public int frames;
        @SerializedName("width")
        public int width;
        @SerializedName("height")
        public int height;
        /** 素材版本；升级后旧文件会被重新释放，避免留着没声音的旧 mp4。 */
        @SerializedName("version")
        public int version;
    }

    public static class Config {
        @SerializedName("enabled")
        public boolean enabled = true;
        /** 主菜单壁纸是否播声音。 */
        @SerializedName("audio")
        public boolean audio = true;
        /** 音量，0-100。 */
        @SerializedName("volume")
        public int volume = 70;
    }

    private final List<WallpaperInfo> wallpapers = new ArrayList<WallpaperInfo>();
    private Config config = new Config();
    private boolean scanned;

    private WallpaperManager() {
    }

    public static WallpaperManager get() {
        return INSTANCE;
    }

    public synchronized void scan() {
        wallpapers.clear();
        extractBundledWallpaper();
        File base = new File("config/Poorcatgirl/wallpapers");
        File[] dirs = base.listFiles();
        if (dirs != null) {
            for (File dir : dirs) {
                if (!dir.isDirectory()) continue;
                File manifestFile = new File(dir, "manifest.json");
                if (!manifestFile.isFile()) continue;
                try {
                    Reader reader = new InputStreamReader(new FileInputStream(manifestFile), StandardCharsets.UTF_8);
                    Manifest m = gson.fromJson(reader, Manifest.class);
                    reader.close();
                    if (m == null || m.width <= 0 || m.height <= 0) {
                        logger.error("Bad wallpaper manifest: " + manifestFile);
                        continue;
                    }
                    String name = m.name == null || m.name.isEmpty() ? dir.getName() : m.name;
                    WallpaperInfo info = new WallpaperInfo(dir.getName(), name, m.fps, m.frames, m.width, m.height, dir);
                    boolean hasFrames = m.frames > 0 && m.fps > 0.0 && info.frame(0).isFile();
                    boolean hasMp4 = new File(dir, "source.mp4").isFile();
                    if (!hasFrames && !hasMp4) {
                        logger.error("Wallpaper has no frames and no mp4: " + dir);
                        continue;
                    }
                    wallpapers.add(info);
                } catch (Throwable t) {
                    logger.error("Failed to read wallpaper manifest: " + manifestFile, t);
                }
            }
        }
        Collections.sort(wallpapers, new Comparator<WallpaperInfo>() {
            @Override
            public int compare(WallpaperInfo a, WallpaperInfo b) {
                return a.id.compareTo(b.id);
            }
        });
        loadConfig();
        scanned = true;
        logger.info("Scanned " + wallpapers.size() + " wallpapers, fixed=" + FIXED_ID + ", enabled=" + config.enabled);
    }

    private void loadConfig() {
        File file = new File("config/Poorcatgirl/wallpapers.json");
        if (!file.isFile()) {
            // 首次运行就写一份，方便调声音开关和音量。
            saveConfig(file);
            return;
        }
        try {
            Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
            Config c = gson.fromJson(reader, Config.class);
            reader.close();
            if (c != null) config = c;
        } catch (Throwable t) {
            logger.error("Failed to read wallpapers.json", t);
        }
    }

    private void saveConfig(File file) {
        try {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();
            Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
            try {
                gson.toJson(config, writer);
            } finally {
                writer.close();
            }
        } catch (Throwable t) {
            logger.error("Failed to write wallpapers.json", t);
        }
    }

    private void extractBundledWallpaper() {
        InputStream manifestStream = WallpaperManager.class.getResourceAsStream("/" + BUNDLE_PATH + "/manifest.json");
        if (manifestStream == null) return;
        try {
            Reader reader = new InputStreamReader(manifestStream, StandardCharsets.UTF_8);
            Manifest m = gson.fromJson(reader, Manifest.class);
            reader.close();
            if (m == null || m.frames < 0 || m.width <= 0 || m.height <= 0) return;

            File dir = new File("config/Poorcatgirl/wallpapers/" + FIXED_ID);
            if (!dir.isDirectory() && !dir.mkdirs()) {
                logger.error("Cannot create wallpaper directory: " + dir);
                return;
            }

            // 素材升级时丢掉旧的本地副本，否则会一直用没声音的老 mp4。
            boolean upgrade = localManifestVersionLessThan(dir, m.version);
            if (upgrade) {
                deleteQuietly(new File(dir, "manifest.json"));
                deleteQuietly(new File(dir, "source.mp4"));
                deleteQuietly(new File(dir, "poster.jpg"));
                logger.info("Wallpaper assets upgraded to version " + m.version);
            }

            int written = 0;
            File manifestFile = new File(dir, "manifest.json");
            if (!manifestFile.isFile() || manifestFile.length() == 0L) {
                written += copyBundleResource(BUNDLE_PATH + "/manifest.json", manifestFile) ? 1 : 0;
            }
            for (int i = 1; i <= m.frames; i++) {
                File frame = new File(dir, String.format("f_%04d.jpg", i));
                if (frame.isFile() && frame.length() > 0L) continue;
                String name = String.format(BUNDLE_PATH + "/f_%04d.jpg", i);
                if (copyBundleResource(name, frame)) written++;
            }
            File poster = new File(dir, "poster.jpg");
            if (!poster.isFile() || poster.length() == 0L) {
                copyBundleResource(BUNDLE_PATH + "/poster.jpg", poster);
            }

            File mp4 = new File(dir, "source.mp4");
            if (!mp4.isFile() || mp4.length() == 0L) {
                if (copyBundleResource(BUNDLE_PATH + "/source.mp4", mp4)) written++;
            }
            File binDir = new File("config/Poorcatgirl/bin");
            if (!binDir.isDirectory() && !binDir.mkdirs()) {
                logger.error("Cannot create ffmpeg directory: " + binDir);
            }
            File ffmpeg = new File(binDir, "ffmpeg.exe");
            if (!ffmpeg.isFile() || ffmpeg.length() == 0L) {
                if (copyBundleResource(BUNDLE_FFMPEG, ffmpeg)) written++;
            }

            if (written > 0) {
                logger.info("Extracted bundled wallpaper assets " + FIXED_ID + " (" + written + " files)");
            }
        } catch (Throwable t) {
            logger.error("Failed to extract bundled wallpaper", t);
        }
    }

    private static boolean localManifestVersionLessThan(File dir, int version) {
        File f = new File(dir, "manifest.json");
        if (!f.isFile()) return false;
        try {
            Reader reader = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8);
            Manifest m = gson.fromJson(reader, Manifest.class);
            reader.close();
            return m != null && m.version < version;
        } catch (Throwable t) {
            return true;
        }
    }

    private static void deleteQuietly(File f) {
        if (f.isFile()) {
            try {
                if (!f.delete()) logger.warn("Cannot delete stale wallpaper file: " + f);
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean copyBundleResource(String resource, File dst) {
        InputStream in = WallpaperManager.class.getResourceAsStream("/" + resource);
        if (in == null) return false;
        File tmp = new File(dst.getPath() + ".tmp");
        try {
            try {
                OutputStream out = new FileOutputStream(tmp);
                try {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                } finally {
                    out.close();
                }
            } finally {
                in.close();
            }
            if (dst.exists() && !dst.delete()) return false;
            if (!tmp.renameTo(dst)) {
                InputStream src = new FileInputStream(tmp);
                try {
                    OutputStream out = new FileOutputStream(dst);
                    try {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = src.read(buf)) > 0) out.write(buf, 0, n);
                    } finally {
                        out.close();
                    }
                } finally {
                    src.close();
                }
                tmp.delete();
            }
            return dst.isFile() && dst.length() > 0L;
        } catch (IOException t) {
            logger.error("Failed to extract " + resource, t);
            tmp.delete();
            return false;
        }
    }

    public synchronized WallpaperInfo getSelected() {
        ensureScanned();
        return find(FIXED_ID);
    }

    public synchronized boolean isEnabled() {
        ensureScanned();
        return config.enabled;
    }

    public synchronized boolean isAudioEnabled() {
        ensureScanned();
        return config.audio;
    }

    public synchronized float getVolume() {
        ensureScanned();
        int v = config.volume;
        if (v < 0) v = 0;
        if (v > 100) v = 100;
        return v / 100.0F;
    }

    /** 壁纸视频音量，0–1；写盘后下次启动还是这一档。 */
    public synchronized void setVolume(float value) {
        ensureScanned();
        int v = Math.round(Math.max(0.0F, Math.min(1.0F, value)) * 100.0F);
        if (config.volume == v) {
            return;
        }
        config.volume = v;
        saveConfig(new File("config/Poorcatgirl/wallpapers.json"));
    }

    /** 壁纸声音总开关，关掉就不再起 ffmpeg。 */
    public synchronized void setAudioEnabled(boolean value) {
        ensureScanned();
        if (config.audio == value) {
            return;
        }
        config.audio = value;
        saveConfig(new File("config/Poorcatgirl/wallpapers.json"));
    }

    private void ensureScanned() {
        if (!scanned) scan();
    }

    private WallpaperInfo find(String id) {
        for (WallpaperInfo info : wallpapers) {
            if (info.id.equals(id)) return info;
        }
        return null;
    }
}
