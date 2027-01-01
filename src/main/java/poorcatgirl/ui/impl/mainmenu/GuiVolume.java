package poorcatgirl.ui.impl.mainmenu;

import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import poorcatgirl.util.FrostedGlass;
import poorcatgirl.util.RenderUtil;
import poorcatgirl.wallpaper.WallpaperManager;

import java.io.IOException;

/**
 * 主菜单里的音量面板。
 * <p>
 * 前四行直接改 {@link SoundCategory} 的音量，拖动即时生效（还是原版那套 setSoundLevel，
 * 关掉界面后音效设置照样保存）。最后一行是<b>壁纸视频的音量</b>——壁纸声音走
 * ffmpeg + 独立 SourceDataLine，根本不经过 OpenAL，所以原版那四档对它一点用都没有，
 * 必须单独一条接到 {@link WallpaperManager#setVolume(float)} 上。
 * <p>
 * 底子跟主菜单同款磨砂玻璃，滑条是圆角条 + 白色滑块，和旁边的按钮是一个风格。
 */
public class GuiVolume extends GuiScreen {
    private static final SoundCategory[] CATEGORIES = {
            SoundCategory.MASTER, SoundCategory.MUSIC, SoundCategory.BLOCKS, SoundCategory.MOBS};

    /** 最后一行的下标：壁纸视频音量。 */
    private static final int WALLPAPER_ROW = CATEGORIES.length;
    private static final int ROWS = CATEGORIES.length + 1;

    private static final int PANEL_W = 240;
    private static final int ROW_H = 22;
    private static final int ROW_TOP = 30;
    private static final int PANEL_H = ROW_TOP + ROWS * ROW_H + 32;

    private final GuiScreen parent;

    private int panelX;
    private int panelY;
    private int barLeft;
    private int barRight;
    private int dragging = -1;

    public GuiVolume(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        this.panelX = (this.width - PANEL_W) / 2;
        this.panelY = (this.height - PANEL_H) / 2;
        this.barLeft = this.panelX + 88;
        this.barRight = this.panelX + PANEL_W - 42;
        this.buttonList.clear();
        this.buttonList.add(new GuiButton(200, this.panelX + (PANEL_W - 90) / 2,
                this.panelY + PANEL_H - 24, 90, 16, I18n.format("gui.done")));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        poorcatgirl.wallpaper.MenuBackground.draw(new ScaledResolution(this.mc));

        if (!FrostedGlass.drawFrosted(this.panelX, this.panelY, PANEL_W, PANEL_H, 12.0F,
                this.width, this.height, 1.0F)) {
            RenderUtil.drawRoundedRect(this.panelX, this.panelY, PANEL_W, PANEL_H, 12.0F, 0x59000000);
        }

        drawCenteredString(this.fontRendererObj, "音量", this.panelX + PANEL_W / 2,
                this.panelY + 12, 0xFFFFFF);

        for (int i = 0; i < ROWS; i++) {
            int rowY = rowY(i);
            float value = this.value(i);
            String label = this.label(i);
            // 壁纸那条用稍微亮一点的字，跟游戏音效区分开。
            int labelColor = i == WALLPAPER_ROW ? 0xFFFFF0A8 : 0xFFF0F0F0;
            this.fontRendererObj.drawStringWithShadow(label, this.panelX + 14, rowY + 4, labelColor);

            float w = this.barRight - this.barLeft;
            RenderUtil.drawRoundedRect(this.barLeft, rowY + 4, w, 8.0F, 4.0F, 0x33FFFFFF);
            if (value > 0.0F) {
                RenderUtil.drawRoundedRect(this.barLeft, rowY + 4, Math.max(2.0F, w * value), 8.0F,
                        4.0F, 0xCCFFFFFF);
            }
            RenderUtil.drawRoundedRect(this.barLeft + w * value - 3.0F, rowY + 1, 6.0F, 14.0F,
                    3.0F, 0xFFFFFFFF);

            String pct = Math.round(value * 100.0F) + "%";
            this.fontRendererObj.drawStringWithShadow(pct, this.barRight + 6, rowY + 4, 0xD8FFFFFF);
        }

        this.buttonList.get(0).drawButton(this.mc, mouseX, mouseY);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0 && insidePanel(mouseX, mouseY)) {
            for (int i = 0; i < ROWS; i++) {
                if (mouseY >= rowY(i) - 2 && mouseY <= rowY(i) + 16
                        && mouseX >= this.barLeft - 4 && mouseX <= this.barRight + 4) {
                    this.dragging = i;
                    apply(i, mouseX);
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (this.dragging >= 0) {
            apply(this.dragging, mouseX);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        this.dragging = -1;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            back();
            return;
        }
        if (keyCode == 200 || keyCode == 208) {
            // 上下键也能调主音量，键盘党不用摸鼠标。
            adjust(SoundCategory.MASTER, keyCode == 200 ? 0.05F : -0.05F);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 200) {
            back();
        }
    }

    private void back() {
        this.mc.displayGuiScreen(this.parent);
    }

    private float value(int row) {
        if (row == WALLPAPER_ROW) {
            return WallpaperManager.get().getVolume();
        }
        return this.mc.gameSettings.getSoundLevel(CATEGORIES[row]);
    }

    private void apply(int row, int mouseX) {
        float w = Math.max(1, this.barRight - this.barLeft);
        float value = clamp((mouseX - this.barLeft) / w);
        if (row == WALLPAPER_ROW) {
            WallpaperManager.get().setVolume(value);
            return;
        }
        this.mc.gameSettings.setSoundLevel(CATEGORIES[row], value);
    }

    private void adjust(SoundCategory category, float delta) {
        this.mc.gameSettings.setSoundLevel(category, clamp(this.mc.gameSettings.getSoundLevel(category) + delta));
    }

    private int rowY(int index) {
        return this.panelY + ROW_TOP + index * ROW_H;
    }

    private boolean insidePanel(int mouseX, int mouseY) {
        return mouseX >= this.panelX && mouseX < this.panelX + PANEL_W
                && mouseY >= this.panelY && mouseY < this.panelY + PANEL_H;
    }

    private static float clamp(float value) {
        return value < 0.0F ? 0.0F : (value > 1.0F ? 1.0F : value);
    }

    private String label(int row) {
        if (row == WALLPAPER_ROW) {
            return "壁纸视频";
        }
        return I18n.format("soundCategory." + CATEGORIES[row].getCategoryName());
    }
}
