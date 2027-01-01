package poorcatgirl.ui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import poorcatgirl.module.Module;
import poorcatgirl.module.modules.GuiModule;
import poorcatgirl.ui.Lang;
import poorcatgirl.ui.UiText;
import poorcatgirl.util.FrostedGlass;
import poorcatgirl.util.RenderUtil;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * ClickGui 顶部的胶囊搜索框。
 * <p>
 * 输入时按模块名做模糊过滤：大小写、空格、连字符、中文名都会被忽略，
 * 所以「kill aura」「KillAura」「杀戮光环」都能搜到同一个模块。
 * 左键点结果开关模块，右键点结果跳到对应分类并展开设置。
 */
public class SearchBar {
    private static final float BAR_W = 190.0F;
    private static final float BAR_H = 18.0F;
    private static final float BAR_Y = 6.0F;
    private static final float RESULT_W = 232.0F;
    private static final float ROW_H = 15.0F;
    private static final float RESULT_GAP = 4.0F;
    private static final float RESULT_PAD = 3.0F;
    private static final int MAX_ROWS = 8;
    private static final int MAX_LENGTH = 32;
    /** 胶囊右端「FuriahVisuals」入口按钮的宽度。 */
    private static final float BTN_W = 24.0F;
    /** 输入文字的起始偏移与最大可用宽度。 */
    private static final float TEXT_X = 20.0F;
    private static final float TEXT_MAX_W = BAR_W - BTN_W - 40.0F;

    private final List<Module> modules = new ArrayList<>();
    private final Map<Module, String> categoryNames = new LinkedHashMap<>();
    private final List<Module> results = new ArrayList<>();

    private String text = "";
    private boolean focused = false;
    private int scroll = 0;
    private long panelShownAt = 0L;
    private Consumer<Module> onLocate;
    private Runnable onOpenMenu;

    public void setSource(List<Module> modules, Map<Module, String> categoryNames) {
        this.modules.clear();
        this.modules.addAll(modules);
        this.categoryNames.clear();
        this.categoryNames.putAll(categoryNames);
        this.rebuild();
    }

    /** 右键点结果时的回调：由 ClickGui 负责打开分类、展开设置。 */
    public void setOnLocate(Consumer<Module> onLocate) {
        this.onLocate = onLocate;
    }

    /** 胶囊右端按钮的回调：打开 FuriahVisuals 界面。 */
    public void setOnOpenMenu(Runnable onOpenMenu) {
        this.onOpenMenu = onOpenMenu;
    }

    public String getText() {
        return this.text;
    }

    public boolean isFocused() {
        return this.focused;
    }

    /** 搜索框正在被使用（有焦点或有内容），用来决定要不要抓帧做毛玻璃。 */
    public boolean isActive() {
        return this.focused || !this.text.isEmpty();
    }

    public void clear() {
        this.text = "";
        this.focused = false;
        this.scroll = 0;
        this.results.clear();
    }

    public void blur() {
        this.focused = false;
    }

    /** ESC：有内容时先清空并吃掉这次 ESC；输入框只是聚焦时交回给界面去关闭。 */
    public boolean handleEscape() {
        if (!this.text.isEmpty()) {
            this.clear();
            return true;
        }
        this.focused = false;
        return false;
    }

    // ------------------------------------------------------------ 几何

    private static ScaledResolution scaled() {
        return new ScaledResolution(Minecraft.getMinecraft());
    }

    private static float barX() {
        return (scaled().getScaledWidth() - BAR_W) * 0.5F;
    }

    private static float panelX() {
        return (scaled().getScaledWidth() - RESULT_W) * 0.5F;
    }

    private static float panelY() {
        return BAR_Y + BAR_H + RESULT_GAP;
    }

    private boolean showingPanel() {
        return !this.text.trim().isEmpty();
    }

    private int visibleRows() {
        return Math.min(this.results.size(), MAX_ROWS);
    }

    private float panelHeight() {
        if (!this.showingPanel()) {
            return 0.0F;
        }
        int rows = Math.max(1, this.visibleRows());
        return rows * ROW_H + RESULT_PAD * 2.0F;
    }

    private boolean insideBar(int mx, int my) {
        float x = barX();
        return mx >= x && mx <= x + BAR_W && my >= BAR_Y && my <= BAR_Y + BAR_H;
    }

    /** 胶囊右端的「FuriahVisuals」按钮区域。 */
    private boolean insideMenuButton(int mx, int my) {
        float x = barX();
        return mx >= x + BAR_W - BTN_W && mx <= x + BAR_W
                && my >= BAR_Y && my <= BAR_Y + BAR_H;
    }

    private boolean hoveredMenuButton(int mx, int my) {
        return this.insideMenuButton(mx, my);
    }

    /** 清空按钮：只在有内容时存在，位于入口按钮左侧。 */
    private float closeX() {
        return barX() + BAR_W - BTN_W - 11.0F;
    }

    private boolean insideClose(int mx, int my) {
        if (this.text.isEmpty() || !this.insideBar(mx, my)) {
            return false;
        }
        float cx = this.closeX();
        return mx >= cx - 6.0F && mx <= cx + 6.0F;
    }

    private boolean insidePanel(int mx, int my) {
        if (!this.showingPanel()) {
            return false;
        }
        float x = panelX();
        float y = panelY();
        return mx >= x && mx <= x + RESULT_W && my >= y && my <= y + this.panelHeight();
    }

    private int rowAt(int mx, int my) {
        if (!this.insidePanel(mx, my)) {
            return -1;
        }
        float top = panelY() + RESULT_PAD;
        int row = (int) ((my - top) / ROW_H);
        if (row < 0) {
            return -1;
        }
        int index = row + this.scroll;
        return index >= 0 && index < this.results.size() ? index : -1;
    }

    // ------------------------------------------------------------ 过滤

    /** 只保留字母数字和汉字，全部转小写，用来做「无视空格和符号」的匹配。 */
    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                builder.append(Character.toLowerCase(c));
            }
        }
        return builder.toString();
    }

    private String haystack(Module module) {
        String category = this.categoryNames.get(module);
        return normalize(module.getName())
                + "\u0000" + normalize(Lang.t(module.getName()))
                + "\u0000" + normalize(category)
                + "\u0000" + normalize(category == null ? null : Lang.t(category));
    }

    private void rebuild() {
        this.results.clear();
        this.scroll = 0;
        String raw = this.text.trim();
        if (raw.isEmpty()) {
            return;
        }
        String[] tokens = raw.split("\\s+");
        List<String> needles = new ArrayList<>();
        for (String token : tokens) {
            String normalized = normalize(token);
            if (!normalized.isEmpty()) {
                needles.add(normalized);
            }
        }
        if (needles.isEmpty()) {
            return;
        }
        String whole = normalize(raw);
        List<Module> prefixHits = new ArrayList<>();
        List<Module> bodyHits = new ArrayList<>();
        for (Module module : this.modules) {
            String haystack = this.haystack(module);
            boolean all = true;
            for (String needle : needles) {
                if (!haystack.contains(needle)) {
                    all = false;
                    break;
                }
            }
            if (!all) {
                continue;
            }
            if (normalize(module.getName()).startsWith(whole)) {
                prefixHits.add(module);
            } else {
                bodyHits.add(module);
            }
        }
        this.results.addAll(prefixHits);
        this.results.addAll(bodyHits);
        this.panelShownAt = System.nanoTime();
    }

    // ------------------------------------------------------------ 绘制

    public void draw(FontRenderer fontRenderer, int mouseX, int mouseY) {
        ScaledResolution sr = scaled();
        float x = barX();
        float y = BAR_Y;
        int accent = GuiModule.getAccentColor();

        boolean blurred = FrostedGlass.drawGuiBlur(x, y, BAR_W, BAR_H, BAR_H * 0.5F,
                sr.getScaledWidth(), sr.getScaledHeight(), 1.0F);
        if (!blurred) {
            RenderUtil.drawRoundedRect(x, y, BAR_W, BAR_H, BAR_H * 0.5F,
                    new Color(0, 0, 0, 120).getRGB());
        }
        RenderUtil.drawRoundedRect(x, y, BAR_W, BAR_H, BAR_H * 0.5F,
                this.focused ? new Color(0, 0, 0, 168).getRGB() : new Color(0, 0, 0, 132).getRGB());
        int outline = this.focused ? accent : new Color(255, 255, 255, 42).getRGB();
        RenderUtil.drawRoundedRectOutline(x, y, BAR_W, BAR_H, BAR_H * 0.5F, 1.0F, outline,
                true, true, true, true);

        // 放大镜：圆环 + 斜柄
        float iconX = x + 11.0F;
        float iconY = y + BAR_H * 0.5F;
        int iconColor = this.focused ? accent : new Color(150, 150, 150).getRGB();
        RenderUtil.drawRoundedRectOutline(iconX - 3.0F, iconY - 3.5F, 6.0F, 6.0F, 3.0F, 1.0F,
                iconColor, true, true, true, true);
        RenderUtil.drawLine(iconX + 2.4F, iconY + 2.2F, iconX + 4.6F, iconY + 4.4F, 1.2F, iconColor);

        String display = this.text.isEmpty() ? Lang.t("Search...") : this.text;
        int textColor = this.text.isEmpty() ? new Color(145, 145, 145).getRGB() : Color.WHITE.getRGB();
        float textX = x + TEXT_X;
        // 文字超出可用宽度时左移，保证光标始终可见。
        float textWidth = fontRenderer.getStringWidth(display);
        float textOffset = Math.max(0.0F, textWidth - TEXT_MAX_W);
        UiText.drawInRow(fontRenderer, display, textX - textOffset, y, BAR_H, textColor, false, 1.0F);

        if (this.focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            float caretX = textX + fontRenderer.getStringWidth(this.text) - textOffset + 1.0F;
            RenderUtil.drawRoundedRect(caretX, y + 4.5F, 1.0F, BAR_H - 9.0F, 0.5F, accent);
        }

        if (!this.text.isEmpty()) {
            float cx = this.closeX();
            int closeColor = this.insideClose(mouseX, mouseY)
                    ? new Color(235, 235, 235).getRGB() : new Color(160, 160, 160).getRGB();
            RenderUtil.drawLine(cx - 2.0F, iconY - 2.0F, cx + 2.0F, iconY + 2.0F, 1.2F, closeColor);
            RenderUtil.drawLine(cx + 2.0F, iconY - 2.0F, cx - 2.0F, iconY + 2.0F, 1.2F, closeColor);
        }

        // 分隔线 + 右端「FuriahVisuals」入口按钮
        float dividerX = x + BAR_W - BTN_W + 0.5F;
        RenderUtil.drawRect(dividerX, y + 4.0F, dividerX + 1.0F, y + BAR_H - 4.0F,
                new Color(255, 255, 255, 34).getRGB());
        this.drawMenuButton(x + BAR_W - BTN_W * 0.5F, iconY, accent,
                this.hoveredMenuButton(mouseX, mouseY));

        if (this.showingPanel()) {
            this.drawResults(fontRenderer, accent, mouseX, mouseY);
        }
    }

    /** 入口按钮：打开 FuriahVisuals 界面，三个可调滑杆的小图标，悬停时点亮并浮出一层白雾。 */
    private void drawMenuButton(float cx, float cy, int accent, boolean hover) {
        if (hover) {
            RenderUtil.drawRoundedRect(cx - 10.0F, cy - 8.0F, 20.0F, 16.0F, 8.0F,
                    new Color(255, 255, 255, 30).getRGB());
        }
        int color = hover ? accent : new Color(168, 168, 168).getRGB();
        float[] rows = {cy - 4.0F, cy, cy + 4.0F};
        float[] knobs = {cx + 2.5F, cx - 2.5F, cx + 1.0F};
        for (int i = 0; i < rows.length; i++) {
            RenderUtil.drawRoundedRect(cx - 5.5F, rows[i] - 0.5F, 11.0F, 1.0F, 0.5F, color);
            RenderUtil.fillCircle(knobs[i], rows[i], 1.7D, 10, color);
        }
    }

    private void drawResults(FontRenderer fontRenderer, int accent, int mouseX, int mouseY) {
        float elapsed = (System.nanoTime() - this.panelShownAt) / 1_000_000.0F;
        float t = Math.min(1.0F, elapsed / 110.0F);
        float eased = 1.0F - (1.0F - t) * (1.0F - t);
        float offset = (1.0F - eased) * -4.0F;
        int alpha = (int) (255.0F * eased);

        float x = panelX();
        float y = panelY() + offset;
        float h = this.panelHeight();

        RenderUtil.drawRoundedRect(x, y, RESULT_W, h, 6.0F, new Color(0, 0, 0, Math.round(190.0F * eased)).getRGB());
        RenderUtil.drawRoundedRectOutline(x, y, RESULT_W, h, 6.0F, 1.0F,
                new Color(255, 255, 255, Math.round(34.0F * eased)).getRGB(), true, true, true, true);

        if (this.results.isEmpty()) {
            UiText.drawInRow(fontRenderer, Lang.t("No matches"), x + 9.0F, y + RESULT_PAD, ROW_H,
                    new Color(150, 150, 150, alpha).getRGB(), false, 1.0F);
            return;
        }

        int hovered = this.rowAt(mouseX, mouseY);

        int rows = this.visibleRows();
        for (int i = 0; i < rows; i++) {
            Module module = this.results.get(this.scroll + i);
            float rowY = y + RESULT_PAD + i * ROW_H;
            boolean hover = this.scroll + i == hovered;
            if (hover) {
                RenderUtil.drawRoundedRect(x + 2.0F, rowY, RESULT_W - 4.0F, ROW_H - 1.0F, 4.0F,
                        new Color(255, 255, 255, Math.round(28.0F * eased)).getRGB());
            }
            String name = Lang.t(module.getName());
            float nameScale = UiText.fit(fontRenderer, name, 1.0F, RESULT_W - 84.0F, 0.7F);
            int nameColor = module.isEnabled()
                    ? new Color((accent >> 16) & 255, (accent >> 8) & 255, accent & 255, alpha).getRGB()
                    : new Color(210, 210, 210, alpha).getRGB();
            UiText.drawInRow(fontRenderer, name, x + 8.0F, rowY, ROW_H - 1.0F, nameColor, false, nameScale);

            String category = this.categoryNames.get(module);
            if (category != null) {
                String label = Lang.t(category);
                float categoryWidth = fontRenderer.getStringWidth(label);
                UiText.drawInRow(fontRenderer, label, x + RESULT_W - 8.0F - categoryWidth, rowY,
                        ROW_H - 1.0F, new Color(120, 120, 120, alpha).getRGB(), false, 1.0F);
            }
        }

        if (this.results.size() > MAX_ROWS) {
            float trackTop = y + RESULT_PAD;
            float trackHeight = rows * ROW_H;
            float thumbHeight = Math.max(8.0F, trackHeight * MAX_ROWS / this.results.size());
            int maxScroll = this.results.size() - MAX_ROWS;
            float thumbY = trackTop + (trackHeight - thumbHeight) * (maxScroll <= 0 ? 0.0F : (float) this.scroll / maxScroll);
            RenderUtil.drawRoundedRect(x + RESULT_W - 3.5F, thumbY, 2.0F, thumbHeight, 1.0F,
                    new Color(255, 255, 255, Math.round(60.0F * eased)).getRGB());
        }
    }

    // ------------------------------------------------------------ 输入

    public boolean mouseClicked(int mx, int my, int button) {
        if (this.insideMenuButton(mx, my)) {
            this.focused = false;
            if (button == 0 && this.onOpenMenu != null) {
                this.onOpenMenu.run();
            }
            return true;
        }
        if (this.insideClose(mx, my)) {
            this.text = "";
            this.results.clear();
            this.scroll = 0;
            this.focused = true;
            return true;
        }
        if (this.insideBar(mx, my)) {
            this.focused = true;
            return true;
        }
        if (this.insidePanel(mx, my)) {
            int index = this.rowAt(mx, my);
            if (index >= 0) {
                Module module = this.results.get(index);
                if (button == 0) {
                    module.toggle();
                } else if (button == 1 && this.onLocate != null) {
                    this.onLocate.accept(module);
                }
            }
            return true;
        }
        this.focused = false;
        return false;
    }

    public boolean mouseScrolled(int mx, int my, int notches) {
        if (!this.showingPanel() || this.results.size() <= MAX_ROWS) {
            return false;
        }
        if (!this.insidePanel(mx, my) && !this.insideBar(mx, my)) {
            return false;
        }
        int maxScroll = this.results.size() - MAX_ROWS;
        this.scroll = Math.max(0, Math.min(maxScroll, this.scroll - notches));
        return true;
    }

    public boolean keyTyped(char typedChar, int keyCode) {
        if (!this.focused) {
            return false;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            return false;
        }
        if (keyCode == Keyboard.KEY_BACK) {
            if (!this.text.isEmpty()) {
                this.text = this.text.substring(0, this.text.length() - 1);
                this.rebuild();
            }
            return true;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            if (!this.results.isEmpty()) {
                this.results.get(0).toggle();
            }
            return true;
        }
        if (keyCode == Keyboard.KEY_TAB) {
            return true;
        }
        if (keyCode == Keyboard.KEY_V
                && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            try {
                String clipboard = net.minecraft.client.gui.GuiScreen.getClipboardString();
                if (clipboard != null && !clipboard.isEmpty()) {
                    this.append(clipboard.replace('\n', ' ').replace('\r', ' '));
                }
            } catch (Throwable ignored) {
            }
            return true;
        }
        if (typedChar >= ' ' && typedChar != 127) {
            this.append(String.valueOf(typedChar));
            return true;
        }
        return false;
    }

    private void append(String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        int room = MAX_LENGTH - this.text.length();
        if (room <= 0) {
            return;
        }
        this.text += value.length() > room ? value.substring(0, room) : value;
        this.rebuild();
    }
}
