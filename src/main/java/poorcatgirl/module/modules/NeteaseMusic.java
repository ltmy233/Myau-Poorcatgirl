package poorcatgirl.module.modules;

import poorcatgirl.event.EventTarget;
import poorcatgirl.event.types.EventType;
import poorcatgirl.events.TickEvent;
import poorcatgirl.module.Module;
import poorcatgirl.music.MusicSettings;
import poorcatgirl.property.properties.BooleanProperty;
import poorcatgirl.property.properties.FloatProperty;
import poorcatgirl.property.properties.IntProperty;
import poorcatgirl.property.properties.ModeProperty;
import poorcatgirl.property.properties.PercentProperty;
import poorcatgirl.property.properties.TextProperty;

/**
 * 网易云播放器在杂项里的入口。
 * <p>
 * 模块开关控制右上角歌词卡片是否显示；打开播放器界面用 {@code open-key} 或 {@code .music}。
 * 这里的设置项都是 {@link MusicSettings} 的镜像：改动经 {@link #verifyValue(String)}
 * 单向写进 MusicSettings，播放器每 tick 从那边读，所以不会出现两套状态互相打架。
 * <p>
 * 写盘统一走 {@link #dirty} 标记 + 每 tick 一次 {@link MusicSettings#save()}，
 * 免得拖滑条时每帧都往磁盘里刷一次 properties。
 */
public class NeteaseMusic extends Module {
    public final BooleanProperty card3d = new BooleanProperty("3d-player", Boolean.TRUE);
    public final BooleanProperty hudLyrics = new BooleanProperty("hud-lyrics", Boolean.TRUE);
    public final BooleanProperty translation = new BooleanProperty("translation", Boolean.TRUE);
    public final BooleanProperty darkMode = new BooleanProperty("dark-mode", Boolean.FALSE);
    public final FloatProperty hudScale = new FloatProperty("hud-scale", 1.0F, 0.5F, 2.0F);
    public final PercentProperty volume = new PercentProperty("volume", 50);
    public final ModeProperty quality = new ModeProperty("quality", 2, MusicSettings.QUALITY);
    public final ModeProperty playMode = new ModeProperty("play-mode", 0, MusicSettings.PLAY_MODES);
    public final IntProperty openKey = new IntProperty("open-key", 0, 0, 255);
    public final ModeProperty proxy = new ModeProperty("proxy", 0, MusicSettings.PROXY_MODES);
    public final ModeProperty proxyType = new ModeProperty("proxy-type", 0, MusicSettings.PROXY_TYPES,
            () -> this.proxy.getValue().intValue() == 2);
    public final TextProperty proxyHost = new TextProperty("proxy-host", "127.0.0.1",
            () -> this.proxy.getValue().intValue() == 2);
    public final TextProperty proxyPort = new TextProperty("proxy-port", "5200",
            () -> this.proxy.getValue().intValue() == 2);
    public final TextProperty proxyUser = new TextProperty("proxy-user", "",
            () -> this.proxy.getValue().intValue() == 2);
    public final TextProperty proxyPass = new TextProperty("proxy-pass", "",
            () -> this.proxy.getValue().intValue() == 2);

    private boolean dirty;

    public NeteaseMusic() {
        super("Music", true, false, "NetEase Cloud Music player");
        pull();
    }

    /** 把 settings.properties 里已有的值读进设置项，避免界面显示的和实际播放的不一致。 */
    public void pull() {
        this.card3d.setValue(Boolean.valueOf(MusicSettings.check("3D Player", true)));
        this.hudLyrics.setValue(Boolean.valueOf(MusicSettings.check("HUD Lyrics", true)));
        this.translation.setValue(Boolean.valueOf(MusicSettings.check("Translation", true)));
        this.darkMode.setValue(Boolean.valueOf(MusicSettings.check("Dark Mode", false)));
        this.hudScale.setValue(Float.valueOf((float) MusicSettings.slider("HUD Scale", 1.0D)));
        this.volume.setValue(Integer.valueOf((int) Math.round(MusicSettings.slider("Volume", 50.0D))));
        this.quality.setValue(Integer.valueOf(indexOf(MusicSettings.QUALITY, MusicSettings.mode("Quality", "Exhigh"))));
        this.playMode.setValue(Integer.valueOf(indexOf(MusicSettings.PLAY_MODES, MusicSettings.mode("Play Mode", "List"))));
        this.openKey.setValue(Integer.valueOf(MusicSettings.playerKey));
        this.proxy.setValue(Integer.valueOf(indexOf(MusicSettings.PROXY_MODES, MusicSettings.mode("Proxy", "No proxy"))));
        this.proxyType.setValue(Integer.valueOf(indexOf(MusicSettings.PROXY_TYPES, MusicSettings.mode("Proxy Type", "HTTP"))));
        this.proxyHost.setValue(MusicSettings.mode("Proxy Host", "127.0.0.1"));
        this.proxyPort.setValue(MusicSettings.mode("Proxy Port", "5200"));
        this.proxyUser.setValue(MusicSettings.mode("Proxy User", ""));
        this.proxyPass.setValue(MusicSettings.mode("Proxy Pass", ""));
        this.dirty = false;
    }

    /** `.music set ...` 改完之后把界面上的显示同步过来。 */
    public static void syncFromSettings() {
        if (poorcatgirl.Poorcatgirl.moduleManager == null) {
            return;
        }
        NeteaseMusic module = (NeteaseMusic) poorcatgirl.Poorcatgirl.moduleManager.getModule(NeteaseMusic.class);
        if (module != null) {
            module.pull();
        }
    }

    /** 让 `.music set hud off` 这类命令也能把模块开关拉回来，别让两处状态打架。 */
    public static void syncEnabled(boolean on) {
        if (poorcatgirl.Poorcatgirl.moduleManager == null) {
            return;
        }
        NeteaseMusic module = (NeteaseMusic) poorcatgirl.Poorcatgirl.moduleManager.getModule(NeteaseMusic.class);
        if (module != null) {
            module.setEnabled(on);
        }
    }

    private static int indexOf(String[] values, String value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equalsIgnoreCase(value)) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public void onEnabled() {
        MusicSettings.enabled = true;
        this.dirty = true;
    }

    @Override
    public void onDisabled() {
        MusicSettings.enabled = false;
        this.dirty = true;
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() != EventType.PRE) {
            return;
        }
        // 模块开关是 HUD 显隐的最终决定权，每 tick 覆盖一次，防止别处改乱。
        MusicSettings.enabled = this.isEnabled();
        if (this.dirty) {
            this.dirty = false;
            MusicSettings.save();
        }
    }

    @Override
    public void verifyValue(String name) {
        if ("3d-player".equals(name)) {
            MusicSettings.put("3D Player", this.card3d.getValue());
        } else if ("hud-lyrics".equals(name)) {
            MusicSettings.put("HUD Lyrics", this.hudLyrics.getValue());
        } else if ("translation".equals(name)) {
            MusicSettings.put("Translation", this.translation.getValue());
        } else if ("dark-mode".equals(name)) {
            MusicSettings.put("Dark Mode", this.darkMode.getValue());
        } else if ("hud-scale".equals(name)) {
            MusicSettings.put("HUD Scale", Double.valueOf(this.hudScale.getValue().doubleValue()));
        } else if ("volume".equals(name)) {
            MusicSettings.put("Volume", Double.valueOf(this.volume.getValue().intValue()));
        } else if ("quality".equals(name)) {
            MusicSettings.put("Quality", clamp(MusicSettings.QUALITY, this.quality.getValue().intValue()));
        } else if ("play-mode".equals(name)) {
            MusicSettings.put("Play Mode", clamp(MusicSettings.PLAY_MODES, this.playMode.getValue().intValue()));
        } else if ("open-key".equals(name)) {
            MusicSettings.playerKey = this.openKey.getValue().intValue();
        } else if ("proxy".equals(name)) {
            MusicSettings.put("Proxy", clamp(MusicSettings.PROXY_MODES, this.proxy.getValue().intValue()));
        } else if ("proxy-type".equals(name)) {
            MusicSettings.put("Proxy Type", clamp(MusicSettings.PROXY_TYPES, this.proxyType.getValue().intValue()));
        } else if ("proxy-host".equals(name)) {
            MusicSettings.put("Proxy Host", this.proxyHost.getValue());
        } else if ("proxy-port".equals(name)) {
            String port = this.proxyPort.getValue() == null ? "" : this.proxyPort.getValue().trim();
            MusicSettings.put("Proxy Port", port.isEmpty() ? "5200" : port);
        } else if ("proxy-user".equals(name)) {
            MusicSettings.put("Proxy User", this.proxyUser.getValue());
        } else if ("proxy-pass".equals(name)) {
            MusicSettings.put("Proxy Pass", this.proxyPass.getValue());
        } else {
            return;
        }
        this.dirty = true;
    }

    private static String clamp(String[] values, int index) {
        return values[Math.max(0, Math.min(values.length - 1, index))];
    }
}
