package poorcatgirl.ui;

import net.minecraft.client.gui.FontRenderer;
import org.lwjgl.opengl.GL11;
import poorcatgirl.module.modules.GuiModule;

/**
 * ClickGui 文字绘制工具。
 * 只放大文字本身，面板宽高、行高与点击区域都不改变。
 */
public final class UiText {
    /** MC 字体高度，用于行内垂直居中。 */
    private static final float FONT_HEIGHT = 8.0F;
    /** 设置项最多放大到 1.3 倍，否则会顶出 12px 的行高。 */
    private static final float SETTINGS_MAX = 1.3F;
    /** 模块名最多放大到 1.5 倍，行高 16px。 */
    private static final float MODULE_MAX = 1.5F;

    private UiText() {
    }

    /** 以 (x, y) 为文字左上角，按 scale 缩放绘制。 */
    public static void draw(FontRenderer fontRenderer, String text, float x, float y,
                            int color, boolean shadow, float scale) {
        if (text == null || text.isEmpty()) {
            return;
        }
        // 位图字体落在半像素上会糊，这里统一吸附到整像素。
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(Math.round(x), Math.round(y), 0.0F);
            GL11.glScalef(scale, scale, 1.0F);
            fontRenderer.drawString(text, 0.0F, 0.0F, color, shadow);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** 在 rowHeight 高的行内垂直居中绘制。 */
    public static void drawInRow(FontRenderer fontRenderer, String text, float x, float rowTop,
                                 float rowHeight, int color, boolean shadow, float scale) {
        float y = rowTop + (rowHeight - FONT_HEIGHT * scale) * 0.5F;
        draw(fontRenderer, text, x, y, color, shadow, scale);
    }

    /** 水平居中绘制，centerX 为行的水平中点。 */
    public static void drawCentered(FontRenderer fontRenderer, String text, float centerX, float rowTop,
                                    float rowHeight, int color, boolean shadow, float scale) {
        float width = fontRenderer.getStringWidth(text) * scale;
        drawInRow(fontRenderer, text, centerX - width * 0.5F, rowTop, rowHeight, color, shadow, scale);
    }

    /** 缩放后的文字宽度，用于拼接第二段文字。 */
    public static int width(FontRenderer fontRenderer, String text, float scale) {
        return (int) Math.ceil(fontRenderer.getStringWidth(text) * scale);
    }

    /** 在可用宽度内取尽量大的缩放倍数；结果夹在 [min, desired] 之间，避免文字超出面板。 */
    public static float fit(FontRenderer fontRenderer, String text, float desired, float maxWidth, float min) {
        if (text == null || text.isEmpty()) {
            return desired;
        }
        int raw = fontRenderer.getStringWidth(text);
        if (raw <= 0) {
            return desired;
        }
        float scale = Math.min(desired, maxWidth / raw);
        return Math.max(min, scale);
    }

    /** 设置项文字：原版是 0.5 倍（4px），现在恢复成 MC 原始字号并随设置放大。 */
    public static float settingsScale() {
        float scale = GuiModule.getFontScale();
        return scale > SETTINGS_MAX ? SETTINGS_MAX : scale;
    }

    /** 模块名文字。 */
    public static float moduleScale() {
        float scale = GuiModule.getFontScale();
        return scale > MODULE_MAX ? MODULE_MAX : scale;
    }

    /** 分类标题文字。 */
    public static float titleScale() {
        return moduleScale();
    }
}
