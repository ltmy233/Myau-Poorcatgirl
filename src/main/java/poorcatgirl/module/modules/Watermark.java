package poorcatgirl.module.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import poorcatgirl.event.EventTarget;
import poorcatgirl.events.Render2DEvent;
import poorcatgirl.module.Module;
import poorcatgirl.music.MusicFont;
import poorcatgirl.property.properties.BooleanProperty;
import poorcatgirl.property.properties.FloatProperty;
import poorcatgirl.property.properties.IntProperty;
import poorcatgirl.property.properties.PercentProperty;
import poorcatgirl.util.FrostedGlass;
import poorcatgirl.util.RenderUtil;

/**
 * 屏幕顶部中间的一整条毛玻璃信息条。
 * <p>
 * 左段品牌、中段版本通道、右段服务器与延迟，三段共用同一块磨砂玻璃，中间只留一条细分割线。
 * 四段文字 myau / kaka / alpha / 版本号，版本号取自 {@code Poorcatgirl.version}（gradle.properties），其余写死；
 * 字体用 Pacifico 手写体（{@link MusicFont#script()}），能调的只有缩放、离顶距离、糊度与白度。
 * <p>
 * 玻璃走 {@link FrostedGlass#drawHudBlurMilky}：抓当前帧背景做高斯模糊 + 白色蒙层 + 亮边。
 * 失败（shader 不支持、抓帧失败）就在同一位置铺一块奶白实底，样式不塌。
 * <p>
 * 显示时机：按住 TAB 看玩家列表、打开任意界面、F3 调试时整条收起；
 * 重新出现时用欠阻尼弹簧从屏幕上方砸下来，并带一点拉伸回弹。
 */
public class Watermark extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    /** 写死，不给 TextProperty，ClickGui 里也改不了。 */
    private static final String BRAND_TOP = "myau";
    private static final String BRAND_BOTTOM = "kaka";
    private static final String CHANNEL_TOP = "alpha";
    /** 版本号直接取运行时值，避免以后改 gradle.properties 时这里忘了同步。 */
    private static String channelBottom() {
        String v = poorcatgirl.Poorcatgirl.version;
        return v == null || v.isEmpty() ? "3.1" : v;
    }

    private static final int HEIGHT = 36;
    private static final int PAD = 14;
    private static final float RADIUS = 5.0F;
    private static final float MAIN_SCALE = 1.32F;
    private static final float SUB_SCALE = 0.98F;

    private static final int TEXT = 0xFFFFFFFF;
    private static final int DIM = 0xE6FFFFFF;
    private static final int DIVIDER = 0x44FFFFFF;

    public final FloatProperty scale = new FloatProperty("scale", 1.0F, 0.5F, 2.0F);
    public final IntProperty offsetY = new IntProperty("offset-y", 6, 0, 255);
    public final PercentProperty background = new PercentProperty("background", 70);
    public final PercentProperty frost = new PercentProperty("frost", 78);
    public final PercentProperty blur = new PercentProperty("blur", 60);
    public final BooleanProperty glow = new BooleanProperty("glow", true);
    public final BooleanProperty shadow = new BooleanProperty("shadow", true);

    /** 每秒刷一次的延迟，别在每帧渲染里读网络信息。 */
    private int ping = -1;
    private long pingAt;

    /** 弹出进度：0 = 完全收在屏幕上方，1 = 到位；弹簧会略微冲过 1。 */
    private float pop;
    private float popVel;
    private long lastAnim;

    public Watermark() {
        super("Watermark", true, false, "Frosted top bar with brand, version and server ping");
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.theWorld == null) {
            this.hide();
            return;
        }
        if (mc.gameSettings.showDebugInfo || mc.gameSettings.hideGUI || mc.currentScreen != null
                || this.playerListUp()) {
            this.hide();
            return;
        }

        MusicFont font = MusicFont.script();
        ScaledResolution sr = new ScaledResolution(mc);
        float s = this.scale.getValue();

        String right = trim(font, this.serverAddress(), 150.0F, MAIN_SCALE);
        String rightSub = this.ping() + "ms";

        float leftW = sectionWidth(font, BRAND_TOP, BRAND_BOTTOM);
        float midW = sectionWidth(font, CHANNEL_TOP, channelBottom());
        float rightW = sectionWidth(font, right, rightSub);
        float totalW = leftW + midW + rightW;

        float baseY = this.offsetY.getValue();
        this.advance();

        // 果冻：位置用欠阻尼弹簧从屏幕上方砸下来，速度越大越拉长，落到位时回弹一下。
        float stretchY = 1.0F + Math.min(0.30F, Math.abs(this.popVel) * 0.020F);
        float stretchX = 1.0F - Math.min(0.16F, Math.abs(this.popVel) * 0.011F);
        float slide = (1.0F - this.pop) * (HEIGHT * s + baseY + 4.0F);

        float barW = totalW * s * stretchX;
        float barH = HEIGHT * s * stretchY;
        float barX = (sr.getScaledWidth() - barW) * 0.5F;
        float barY = baseY - slide;

        // 一整条玻璃，绝对 GUI 坐标里画，模糊半径和描边宽度才不被缩放带歪。
        glass(barX, barY, barW, barH, RADIUS * s * (stretchX + stretchY) * 0.5F, sr);

        // 文字按真实像素密度烘焙，缩放后才不糊。
        float density = mc.displayWidth / (float) Math.max(1, sr.getScaledWidth());
        MusicFont.pixels(density > 0.0F ? density : 0.0F, true);
        try {
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(barX, barY, 0.0F);
                GlStateManager.scale(stretchX * s, stretchY * s, 1.0F);
                GlStateManager.disableDepth();
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(770, 771);

                section(font, BRAND_TOP, BRAND_BOTTOM, 0.0F, leftW);
                section(font, CHANNEL_TOP, channelBottom(), leftW, midW);
                section(font, right, rightSub, leftW + midW, rightW);

                divider(leftW);
                divider(leftW + midW);
            } finally {
                GlStateManager.disableBlend();
                GlStateManager.enableDepth();
                GlStateManager.popMatrix();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            }
        } finally {
            MusicFont.pixels(0.0F, false);
        }
    }

    /** 收起来，下次显示重新从顶部弹出。 */
    private void hide() {
        this.pop = 0.0F;
        this.popVel = 0.0F;
        this.lastAnim = 0L;
    }

    /** 欠阻尼弹簧：k=180、阻尼 14/s，约 15% 过冲，0.4 秒落定。 */
    private void advance() {
        long now = System.nanoTime();
        float dt = this.lastAnim == 0L ? 0.016F : (now - this.lastAnim) / 1.0E9F;
        this.lastAnim = now;
        if (dt <= 0.0F) {
            return;
        }
        if (dt > 0.05F) {
            dt = 0.05F;
        }
        this.popVel += (1.0F - this.pop) * 180.0F * dt;
        this.popVel *= (float) Math.exp(-14.0D * dt);
        this.pop += this.popVel * dt;
        if (this.pop > 1.35F) {
            this.pop = 1.35F;
            this.popVel = 0.0F;
        } else if (this.pop < -0.4F) {
            this.pop = -0.4F;
            this.popVel = 0.0F;
        }
    }

    /** 按住 TAB 显示玩家列表时，顶栏一起让位。 */
    private boolean playerListUp() {
        if (mc.gameSettings == null || mc.gameSettings.keyBindPlayerList == null) {
            return false;
        }
        if (mc.isSingleplayer() || mc.getNetHandler() == null) {
            return false;
        }
        return mc.gameSettings.keyBindPlayerList.isKeyDown();
    }

    /** 一段文字整体水平居中在 [x, x + width) 内。 */
    private void section(MusicFont font, String main, String sub, float x, float width) {
        float center = x + width * 0.5F;
        drawText(font, main, center, 4.5F, MAIN_SCALE, TEXT);
        drawText(font, sub, center, 20.0F, SUB_SCALE, DIM);
    }

    private void drawText(MusicFont font, String value, float centerX, float y, float scale, int color) {
        if (value == null || value.isEmpty()) {
            return;
        }
        float width = font.width(value, scale);
        float left = centerX - width * 0.5F;
        if (this.shadow.getValue()) {
            font.draw(value, left + 0.7F, y + 0.8F, 0x66000000, scale);
        }
        font.draw(value, left, y, color, scale);
    }

    private void divider(float x) {
        RenderUtil.drawRect(x, 7.0F, x + 1.0F, HEIGHT - 7.0F, DIVIDER);
    }

    /** 滑块 0–100 映射到 0.72–1.0，太小会看不清字，太大就成实心块。 */
    private float glassAlpha() {
        float pct = Math.max(0.0F, Math.min(100.0F, this.background.getValue())) / 100.0F;
        return 0.72F + 0.28F * pct;
    }

    /** 滑块 0–100 映射到 3.2–12 的模糊半径，默认 60 大约 8.5。 */
    private float blurStrength() {
        float pct = Math.max(0.0F, Math.min(100.0F, this.blur.getValue())) / 100.0F;
        return 3.15F + 8.85F * pct;
    }

    private void glass(float x, float y, float width, float height, float radius, ScaledResolution sr) {
        float milk = Math.max(0.0F, Math.min(100.0F, this.frost.getValue())) / 100.0F;
        boolean edge = this.glow.getValue();
        boolean drawn = false;
        try {
            drawn = FrostedGlass.drawHudBlurMilky(x, y, width, height, radius,
                    sr.getScaledWidth(), sr.getScaledHeight(), glassAlpha(), milk,
                    blurStrength(), edge);
        } catch (Throwable ignored) {
            drawn = false;
        }
        if (drawn) {
            return;
        }
        // shader 挂了也要有底：奶白半透明块 + 亮描边，观感接近磨砂版。
        int a = Math.round(glassAlpha() * 238.0F);
        RenderUtil.drawRoundedRect(x, y, width, height, radius,
                a << 24 | 0xF4F4F4, true, true, true, true);
        if (edge) {
            RenderUtil.drawRoundedRectOutline(x + 0.5F, y + 0.5F, width - 1.0F, height - 1.0F,
                    radius, 1.0F, 0x66FFFFFF, true, true, true, true);
        }
    }

    private float sectionWidth(MusicFont font, String main, String sub) {
        float width = Math.max(font.width(main, MAIN_SCALE), font.width(sub, SUB_SCALE));
        return Math.max(34.0F, width + PAD * 2.0F);
    }

    private String serverAddress() {
        ServerData data = mc.getCurrentServerData();
        if (data == null || data.serverIP == null || data.serverIP.trim().isEmpty()) {
            return mc.isSingleplayer() ? "Singleplayer" : "Unknown";
        }
        return data.serverIP.trim();
    }

    private int ping() {
        long now = System.currentTimeMillis();
        if (this.ping >= 0 && now - this.pingAt < 1000L) {
            return this.ping;
        }
        int value = 0;
        try {
            if (mc.getNetHandler() != null && mc.thePlayer != null) {
                NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
                if (info != null) {
                    value = Math.max(0, info.getResponseTime());
                }
            }
        } catch (Throwable ignored) {
        }
        this.ping = value;
        this.pingAt = now;
        return value;
    }

    private static String trim(MusicFont font, String value, float maxWidth, float scale) {
        if (value == null) {
            return "";
        }
        if (font.width(value, scale) <= maxWidth) {
            return value;
        }
        String cut = value;
        while (cut.length() > 3 && font.width(cut + "...", scale) > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "...";
    }
}
