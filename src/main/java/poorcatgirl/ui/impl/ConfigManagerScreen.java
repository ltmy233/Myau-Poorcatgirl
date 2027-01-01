package poorcatgirl.ui.impl;

import poorcatgirl.config.Config;
import poorcatgirl.module.modules.ConfigManager;
import poorcatgirl.ui.ClickGui;
import poorcatgirl.ui.Lang;
import poorcatgirl.ui.UiText;
import poorcatgirl.ui.callback.GuiInput;
import poorcatgirl.util.RenderUtil;
import net.minecraft.client.gui.GuiScreen;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOCase;
import org.apache.commons.io.comparator.LastModifiedFileComparator;
import org.apache.commons.io.filefilter.WildcardFileFilter;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.awt.Color;
import java.io.File;
import java.io.FileFilter;
import java.util.Arrays;

/**
 * 配置管理界面：列出配置目录里的文件，支持保存 / 读取 / 重置 / 删除 / 打开目录。
 */
public class ConfigManagerScreen extends GuiScreen {
    private static final FileFilter FILE_FILTER = new WildcardFileFilter("*.json", IOCase.INSENSITIVE);

    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 226;
    private static final int LIST_TOP = 34;
    private static final int LIST_HEIGHT = 96;
    private static final int ROW_HEIGHT = 12;
    private static final float RADIUS = 6.0F;

    private File[] files = new File[0];
    private String selected;
    private int scroll;
    private String status;
    private long statusAt;

    private int panelX;
    private int panelY;

    public ConfigManagerScreen() {
        this.refresh();
    }

    /** 重新扫描配置目录。 */
    public void refresh() {
        File dir = ConfigManager.configDir();
        File[] found = dir.listFiles(FILE_FILTER);
        if (found == null) {
            found = new File[0];
        }
        Arrays.sort(found, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
        this.files = found;
        if (this.selected == null || !contains(this.selected)) {
            this.selected = found.length > 0 ? nameOf(found[0]) : null;
        }
        this.clampScroll();
        if (this.selected == null) {
            this.selected = null;
        }
    }

    private boolean contains(String name) {
        for (File file : this.files) {
            if (nameOf(file).equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static String nameOf(File file) {
        return FilenameUtils.removeExtension(file.getName());
    }

    private int visibleRows() {
        return Math.max(1, LIST_HEIGHT / ROW_HEIGHT);
    }

    private void clampScroll() {
        int max = Math.max(0, this.files.length - this.visibleRows());
        if (this.scroll > max) {
            this.scroll = max;
        }
        if (this.scroll < 0) {
            this.scroll = 0;
        }
    }

    private void setStatus(String text) {
        this.status = text;
        this.statusAt = System.currentTimeMillis();
    }

    @Override
    public void initGui() {
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = (this.height - PANEL_HEIGHT) / 2;
        this.refresh();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, this.width, this.height, new Color(0, 0, 0, 110).getRGB());

        RenderUtil.drawRoundedRect(this.panelX, this.panelY, PANEL_WIDTH, PANEL_HEIGHT, RADIUS,
                new Color(18, 18, 22, 235).getRGB());
        RenderUtil.drawRoundedRectOutline(this.panelX + 0.5F, this.panelY + 0.5F, PANEL_WIDTH - 1,
                PANEL_HEIGHT - 1, RADIUS, 1.0F, new Color(255, 255, 255, 38).getRGB(),
                true, true, true, true);
        RenderUtil.drawRoundedRect(this.panelX + 8, this.panelY + 22, PANEL_WIDTH - 16, 1.0F, 0.5F,
                new Color(255, 255, 255, 34).getRGB());

        float titleScale = 1.1F;
        UiText.draw(this.fontRendererObj, Lang.t("config-manager"), this.panelX + 10.0F,
                this.panelY + 7.0F, 0xFFF2F2F2, true, titleScale);
        String current = Lang.t("current-config") + ": " + (Config.lastConfig == null ? "-" : Config.lastConfig);
        UiText.draw(this.fontRendererObj, current,
                this.panelX + PANEL_WIDTH - 10.0F - this.fontRendererObj.getStringWidth(current) * 0.85F,
                this.panelY + 9.0F, 0xFF9AA4B2, false, 0.85F);

        this.drawList(mouseX, mouseY);
        this.drawButtons(mouseX, mouseY);

        if (this.status != null && System.currentTimeMillis() - this.statusAt < 2600L) {
            float alpha = 1.0F;
            long age = System.currentTimeMillis() - this.statusAt;
            if (age > 2100L) {
                alpha = 1.0F - (age - 2100L) / 500.0F;
            }
            int a = Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
            UiText.draw(this.fontRendererObj, this.status, this.panelX + 10.0F,
                    this.panelY + PANEL_HEIGHT - 14.0F, (a << 24) | 0x9AA4B2, false, 0.85F);
        }
    }

    private void drawList(int mouseX, int mouseY) {
        int listX = this.panelX + 10;
        int listY = this.panelY + LIST_TOP;
        int listW = PANEL_WIDTH - 20;
        RenderUtil.drawRoundedRect(listX, listY, listW, LIST_HEIGHT, 4.0F,
                new Color(0, 0, 0, 90).getRGB());

        if (this.files.length == 0) {
            UiText.draw(this.fontRendererObj, Lang.t("no-configs"), listX + 6.0F, listY + 8.0F,
                    0xFF7A828E, false, 0.9F);
            return;
        }

        int rows = this.visibleRows();
        for (int i = 0; i < rows; i++) {
            int index = this.scroll + i;
            if (index >= this.files.length) {
                break;
            }
            File file = this.files[index];
            String name = nameOf(file);
            int rowY = listY + i * ROW_HEIGHT;
            boolean hovered = mouseX >= listX && mouseX <= listX + listW
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            boolean isSelected = this.selected != null && this.selected.equalsIgnoreCase(name);

            if (isSelected) {
                RenderUtil.drawRoundedRect(listX + 1, rowY + 1, listW - 2, ROW_HEIGHT - 1, 2.5F,
                        new Color(60, 162, 253, 70).getRGB());
            } else if (hovered) {
                RenderUtil.drawRoundedRect(listX + 1, rowY + 1, listW - 2, ROW_HEIGHT - 1, 2.5F,
                        new Color(255, 255, 255, 18).getRGB());
            }

            int color = isSelected ? 0xFFF2F7FF : 0xFFCDD3DC;
            UiText.draw(this.fontRendererObj, name, listX + 6.0F, rowY + 2.0F, color, false, 0.9F);
        }

        if (this.files.length > rows) {
            int trackX = listX + listW - 3;
            float trackH = LIST_HEIGHT - 4.0F;
            float barH = Math.max(12.0F, trackH * rows / this.files.length);
            float maxScroll = this.files.length - rows;
            float barY = listY + 2 + (trackH - barH) * (maxScroll <= 0 ? 0 : this.scroll / maxScroll);
            RenderUtil.drawRoundedRect(trackX, barY, 2.0F, barH, 1.0F,
                    new Color(255, 255, 255, 60).getRGB());
        }
    }

    private void drawButtons(int mouseX, int mouseY) {
        int x = this.panelX + 10;
        int w = PANEL_WIDTH - 20;
        int half = (w - 6) / 2;
        int row1 = this.panelY + LIST_TOP + LIST_HEIGHT + 8;
        int row2 = row1 + 24;
        int row3 = row2 + 24;

        this.button(Lang.t("save-config"), x, row1, half, 20, mouseX, mouseY, true);
        this.button(Lang.t("load-config"), x + half + 6, row1, half, 20, mouseX, mouseY,
                this.selected != null);
        this.button(Lang.t("reset-config"), x, row2, half, 20, mouseX, mouseY, true);
        this.button(Lang.t("delete-config"), x + half + 6, row2, half, 20, mouseX, mouseY,
                this.selected != null);
        this.button(Lang.t("open-folder"), x, row3, half, 20, mouseX, mouseY, true);
        this.button(Lang.t("back"), x + half + 6, row3, half, 20, mouseX, mouseY, true);
    }

    private void button(String label, int x, int y, int width, int height, int mouseX, int mouseY,
                        boolean enabled) {
        boolean hovered = enabled && mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
        int fill = !enabled ? new Color(255, 255, 255, 12).getRGB()
                : hovered ? new Color(60, 162, 253, 90).getRGB()
                : new Color(255, 255, 255, 26).getRGB();
        int textColor = !enabled ? 0xFF6C7480 : 0xFFE9EEF6;
        RenderUtil.drawRoundedRect(x, y, width, height, 3.5F, fill);
        int w = this.fontRendererObj.getStringWidth(label);
        UiText.draw(this.fontRendererObj, label, x + (width - w) * 0.5F, y + (height - 8) * 0.5F,
                textColor, false, 1.0F);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        int listX = this.panelX + 10;
        int listY = this.panelY + LIST_TOP;
        int listW = PANEL_WIDTH - 20;

        if (mouseX >= listX && mouseX <= listX + listW
                && mouseY >= listY && mouseY < listY + LIST_HEIGHT) {
            int row = (mouseY - listY) / ROW_HEIGHT;
            int index = this.scroll + row;
            if (index >= 0 && index < this.files.length) {
                this.selected = nameOf(this.files[index]);
                if (isDoubleClick(mouseX, mouseY)) {
                    this.doLoad();
                }
            }
            return;
        }

        int x = this.panelX + 10;
        int w = PANEL_WIDTH - 20;
        int half = (w - 6) / 2;
        int row1 = this.panelY + LIST_TOP + LIST_HEIGHT + 8;
        int row2 = row1 + 24;
        int row3 = row2 + 24;

        if (hit(mouseX, mouseY, x, row1, half, 20)) {
            this.doSave();
        } else if (hit(mouseX, mouseY, x + half + 6, row1, half, 20)) {
            this.doLoad();
        } else if (hit(mouseX, mouseY, x, row2, half, 20)) {
            this.doReset();
        } else if (hit(mouseX, mouseY, x + half + 6, row2, half, 20)) {
            this.doDelete();
        } else if (hit(mouseX, mouseY, x, row3, half, 20)) {
            this.doOpenFolder();
        } else if (hit(mouseX, mouseY, x + half + 6, row3, half, 20)) {
            this.mc.displayGuiScreen(ClickGui.getInstance());
        }    }

    private long lastClickAt;
    private int lastClickX;
    private int lastClickY;

    private boolean isDoubleClick(int x, int y) {
        long now = System.currentTimeMillis();
        boolean result = now - this.lastClickAt < 320L
                && Math.abs(x - this.lastClickX) < 4 && Math.abs(y - this.lastClickY) < 4;
        this.lastClickAt = now;
        this.lastClickX = x;
        this.lastClickY = y;
        return result;
    }

    private static boolean hit(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private void doSave() {
        String suggested = this.selected == null ? "config" : this.selected;
        GuiInput.prompt(Lang.t("config-name"), suggested, name -> {
            String trimmed = name == null ? "" : name.trim();
            if (trimmed.isEmpty()) {
                this.setStatus(Lang.t("invalid-name"));
                return;
            }
            ConfigManager.saveAs(trimmed);
            this.selected = ConfigManager.sanitize(trimmed);
            this.refresh();
            this.setStatus(Lang.t("config-saved") + ": " + this.selected);
        }, this);
    }

    private void doLoad() {
        if (this.selected == null) {
            this.setStatus(Lang.t("no-config-selected"));
            return;
        }
        ConfigManager.load(this.selected);
        this.setStatus(Lang.t("config-loaded") + ": " + this.selected);
    }

    private void doReset() {
        ConfigManager.resetAll();
        this.setStatus(Lang.t("config-reset"));
    }

    private void doDelete() {
        if (this.selected == null) {
            this.setStatus(Lang.t("no-config-selected"));
            return;
        }
        if ("default".equalsIgnoreCase(this.selected)) {
            this.setStatus(Lang.t("cannot-delete-default"));
            return;
        }
        File target = new File(ConfigManager.configDir(), this.selected + ".json");
        if (target.exists() && target.delete()) {
            this.setStatus(Lang.t("config-deleted") + ": " + this.selected);
            this.selected = null;
            this.refresh();
        } else {
            this.setStatus(Lang.t("delete-failed"));
        }
    }

    private void doOpenFolder() {
        try {
            File dir = ConfigManager.configDir();
            if (!dir.exists()) {
                dir.mkdirs();
            }
            java.awt.Desktop.getDesktop().open(dir);
            this.setStatus(Lang.t("folder-opened"));
        } catch (Exception e) {
            this.setStatus(Lang.t("folder-open-failed"));
        }
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int notches = wheel / 120;
        if (notches == 0) {
            notches = wheel > 0 ? 1 : -1;
        }
        this.scroll -= notches;
        this.clampScroll();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(ClickGui.getInstance());
            return;
        }
        if (keyCode == Keyboard.KEY_F5) {
            this.refresh();
            this.setStatus(Lang.t("config-list-refreshed"));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
