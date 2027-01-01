package poorcatgirl.module.modules;

import poorcatgirl.event.EventTarget;
import poorcatgirl.events.LeftClickMouseEvent;
import poorcatgirl.events.Render2DEvent;
import poorcatgirl.events.RightClickMouseEvent;
import poorcatgirl.module.Module;
import poorcatgirl.property.properties.BooleanProperty;
import poorcatgirl.property.properties.FloatProperty;
import poorcatgirl.property.properties.IntProperty;
import poorcatgirl.property.properties.ModeProperty;
import poorcatgirl.property.properties.PercentProperty;
import poorcatgirl.property.properties.TextProperty;
import poorcatgirl.util.KeyBindUtil;
import poorcatgirl.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 屏幕按键显示，仿 Lunar 的 Keystrokes。
 * 每个按键可以单独开关；鼠标左右键会附带 CPS（每秒点击次数）。
 */
public class Keystrokes extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    private static final int CELL_HEIGHT = 24;
    private static final int GAP = 4;
    private static final float RADIUS = 3.0F;
    /** CPS 统计窗口：最近 1000ms 内的点击次数。 */
    private static final long CPS_WINDOW_MS = 1000L;
    /** 自定义按键每行放几个。 */
    private static final int EXTRA_PER_ROW = 4;

    public final ModeProperty posX = new ModeProperty("position-x", 0, new String[]{"LEFT", "RIGHT"});
    public final ModeProperty posY = new ModeProperty("position-y", 0, new String[]{"TOP", "BOTTOM"});
    public final IntProperty offsetX = new IntProperty("offset-x", 4, 0, 255);
    public final IntProperty offsetY = new IntProperty("offset-y", 4, 0, 255);
    public final FloatProperty scale = new FloatProperty("scale", 1.0F, 0.5F, 2.0F);
    public final PercentProperty background = new PercentProperty("background", 45);
    public final BooleanProperty shadow = new BooleanProperty("shadow", true);
    public final BooleanProperty outline = new BooleanProperty("outline", false);

    public final BooleanProperty showW = new BooleanProperty("show-w", true);
    public final BooleanProperty showA = new BooleanProperty("show-a", true);
    public final BooleanProperty showS = new BooleanProperty("show-s", true);
    public final BooleanProperty showD = new BooleanProperty("show-d", true);
    public final BooleanProperty showSpace = new BooleanProperty("show-space", true);
    public final BooleanProperty showShift = new BooleanProperty("show-shift", true);
    public final BooleanProperty showSprint = new BooleanProperty("show-sprint", false);
    public final BooleanProperty showLmb = new BooleanProperty("show-lmb", true);
    public final BooleanProperty showRmb = new BooleanProperty("show-rmb", true);
    public final BooleanProperty showCps = new BooleanProperty("show-cps", true);
    /** 额外的按键，用逗号分隔，例如 F、R、TAB、1。 */
    public final TextProperty extraKeys = new TextProperty("extra-keys", "");

    private final ArrayDeque<Long> leftClicks = new ArrayDeque<Long>();
    private final ArrayDeque<Long> rightClicks = new ArrayDeque<Long>();

    public Keystrokes() {
        super("Keystrokes", true, true);
    }

    @Override
    public void onEnabled() {
        this.leftClicks.clear();
        this.rightClicks.clear();
    }

    @Override
    public void onDisabled() {
        this.leftClicks.clear();
        this.rightClicks.clear();
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (mc.gameSettings.showDebugInfo || mc.gameSettings.hideGUI) {
            return;
        }
        // 打开任何界面（含聊天）时不显示。
        if (mc.currentScreen != null) {
            this.leftClicks.clear();
            this.rightClicks.clear();
            return;
        }

        long now = System.currentTimeMillis();
        prune(this.leftClicks, now);
        prune(this.rightClicks, now);

        List<List<Cell>> rows = this.buildRows();
        if (rows.isEmpty()) {
            return;
        }

        int contentWidth = 0;
        for (List<Cell> row : rows) {
            contentWidth = Math.max(contentWidth, rowWidth(row));
        }
        int contentHeight = rows.size() * CELL_HEIGHT + (rows.size() - 1) * GAP;

        float s = this.scale.getValue();
        ScaledResolution sr = new ScaledResolution(mc);
        float baseX = this.posX.getValue() == 0
                ? this.offsetX.getValue()
                : sr.getScaledWidth() - this.offsetX.getValue() - contentWidth * s;
        float baseY = this.posY.getValue() == 0
                ? this.offsetY.getValue()
                : sr.getScaledHeight() - this.offsetY.getValue() - contentHeight * s;

        GlStateManager.pushMatrix();
        try {
            GlStateManager.scale(s, s, 1.0F);
            GlStateManager.translate(baseX / s, baseY / s, 0.0F);
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(770, 771);

            int rowY = 0;
            for (int i = 0; i < rows.size(); i++) {
                List<Cell> row = rows.get(i);
                int rowX = (contentWidth - rowWidth(row)) / 2;
                int accent = this.accentColor(i, now);
                for (Cell cell : row) {
                    cell.x = rowX;
                    cell.y = rowY;
                    this.drawCell(cell, accent);
                    rowX += cell.width + GAP;
                }
                rowY += CELL_HEIGHT + GAP;
            }
        } finally {
            GlStateManager.disableBlend();
            GlStateManager.enableDepth();
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** 游戏真正处理的左键点击（含连点器产生的点击）。 */
    @EventTarget
    public void onLeftClick(LeftClickMouseEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }
        long now = System.currentTimeMillis();
        this.leftClicks.addLast(now);
        prune(this.leftClicks, now);
    }

    /** 游戏真正处理的右键点击。 */
    @EventTarget
    public void onRightClick(RightClickMouseEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }
        long now = System.currentTimeMillis();
        this.rightClicks.addLast(now);
        prune(this.rightClicks, now);
    }

    private static void prune(ArrayDeque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > CPS_WINDOW_MS) {
            clicks.removeFirst();
        }
    }

    private List<List<Cell>> buildRows() {
        List<List<Cell>> rows = new ArrayList<List<Cell>>();

        List<Cell> top = new ArrayList<Cell>();
        if (this.showW.getValue()) {
            top.add(this.keyCell(mc.gameSettings.keyBindForward, 24));
        }
        if (!top.isEmpty()) {
            rows.add(top);
        }

        List<Cell> middle = new ArrayList<Cell>();
        if (this.showA.getValue()) {
            middle.add(this.keyCell(mc.gameSettings.keyBindLeft, 24));
        }
        if (this.showS.getValue()) {
            middle.add(this.keyCell(mc.gameSettings.keyBindBack, 24));
        }
        if (this.showD.getValue()) {
            middle.add(this.keyCell(mc.gameSettings.keyBindRight, 24));
        }
        if (!middle.isEmpty()) {
            rows.add(middle);
        }

        List<Cell> bottom = new ArrayList<Cell>();
        if (this.showShift.getValue()) {
            bottom.add(this.keyCell(mc.gameSettings.keyBindSneak, 34));
        }
        if (this.showSpace.getValue()) {
            bottom.add(this.keyCell(mc.gameSettings.keyBindJump, 66));
        }
        if (this.showSprint.getValue()) {
            bottom.add(this.keyCell(mc.gameSettings.keyBindSprint, 34));
        }
        if (!bottom.isEmpty()) {
            rows.add(bottom);
        }

        List<Cell> mouseRow = new ArrayList<Cell>();
        if (this.showLmb.getValue()) {
            mouseRow.add(this.mouseCell("LMB", mc.gameSettings.keyBindAttack.isKeyDown(),
                    this.leftClicks.size(), 44));
        }
        if (this.showRmb.getValue()) {
            mouseRow.add(this.mouseCell("RMB", mc.gameSettings.keyBindUseItem.isKeyDown(),
                    this.rightClicks.size(), 44));
        }
        if (!mouseRow.isEmpty()) {
            rows.add(mouseRow);
        }

        List<Cell> extra = new ArrayList<Cell>();
        for (String raw : this.extraKeyNames()) {
            extra.add(this.customCell(raw));
            if (extra.size() >= EXTRA_PER_ROW) {
                rows.add(extra);
                extra = new ArrayList<Cell>();
            }
        }
        if (!extra.isEmpty()) {
            rows.add(extra);
        }

        return rows;
    }

    private List<String> extraKeyNames() {
        List<String> names = new ArrayList<String>();
        String raw = this.extraKeys.getValue();
        if (raw == null || raw.trim().isEmpty()) {
            return names;
        }
        for (String part : raw.split(",")) {
            String name = part.trim();
            if (!name.isEmpty() && names.size() < 16) {
                names.add(name.toUpperCase(Locale.ROOT));
            }
        }
        return names;
    }

    private static int rowWidth(List<Cell> row) {
        int width = 0;
        for (Cell cell : row) {
            width += cell.width + GAP;
        }
        return Math.max(0, width - GAP);
    }

    private Cell keyCell(KeyBinding binding, int minWidth) {
        String label = shortName(KeyBindUtil.getKeyName(binding.getKeyCode()));
        return new Cell(label, binding.isKeyDown(), minWidth);
    }

    private Cell mouseCell(String label, boolean pressed, int cps, int minWidth) {
        String text = this.showCps.getValue() ? label + " " + cps : label;
        return new Cell(text, pressed, minWidth);
    }

    private Cell customCell(String name) {
        int code = keyCodeOf(name);
        String label = shortName(name);
        boolean pressed = code != 0 && KeyBindUtil.isKeyDown(code);
        return new Cell(label, pressed, 26);
    }

    /** 把 "F"、"TAB"、"LMB"、"1" 之类的名字转成键码。 */
    private static int keyCodeOf(String name) {
        if ("LMB".equals(name)) {
            return -100;
        }
        if ("RMB".equals(name)) {
            return -99;
        }
        if ("MMB".equals(name)) {
            return -98;
        }
        int index = Keyboard.getKeyIndex(name);
        return index == Keyboard.KEY_NONE ? 0 : index;
    }

    private static String shortName(String name) {
        if (name == null || name.isEmpty()) {
            return "?";
        }
        if ("LCONTROL".equals(name) || "RCONTROL".equals(name)) {
            return "CTRL";
        }
        if ("LSHIFT".equals(name) || "RSHIFT".equals(name)) {
            return "SHIFT";
        }
        if ("LMENU".equals(name) || "RMENU".equals(name)) {
            return "ALT";
        }
        if ("NONE".equals(name)) {
            return "?";
        }
        return name;
    }

    private int accentColor(int rowIndex, long now) {
        HUD hud = HUD.get();
        if (hud == null) {
            return 0xFF66FF;
        }
        return hud.getColor(now, rowIndex).getRGB();
    }

    private void drawCell(Cell cell, int accent) {
        int fill;
        int textColor = 0xFFF4F4F4;
        if (cell.pressed) {
            fill = (accent & 0x00FFFFFF) | 0xF0000000;
            textColor = 0xFFF4F4F4;
        } else {
            int alpha = Math.round(this.background.getValue() * 255.0F / 100.0F);
            fill = alpha << 24;
        }
        RenderUtil.drawRoundedRect(cell.x, cell.y, cell.width, CELL_HEIGHT, RADIUS, fill,
                true, true, true, true);

        if (this.outline.getValue()) {
            int line = cell.pressed ? ((accent & 0x00FFFFFF) | 0xFF000000) : 0x40FFFFFF;
            RenderUtil.drawRoundedRectOutline(cell.x + 0.5F, cell.y + 0.5F, cell.width - 1.0F,
                    CELL_HEIGHT - 1.0F, RADIUS, 1.0F, line, true, true, true, true);
        }

        this.drawCellText(cell, textColor);
    }

    private void drawCellText(Cell cell, int color) {
        int rawWidth = mc.fontRendererObj.getStringWidth(cell.label);
        float textScale = rawWidth <= 0 ? 1.0F : Math.min(1.0F, (cell.width - 8.0F) / (float) rawWidth);
        textScale = Math.max(0.5F, textScale);
        float textWidth = rawWidth * textScale;
        float textHeight = 8.0F * textScale;
        float textX = cell.x + (cell.width - textWidth) * 0.5F;
        float textY = cell.y + (CELL_HEIGHT - textHeight) * 0.5F;

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(textX, textY, 0.0F);
            GlStateManager.scale(textScale, textScale, 1.0F);
            mc.fontRendererObj.drawString(cell.label, 0, 0, color, this.shadow.getValue());
        } finally {
            GlStateManager.popMatrix();
        }
    }

    /** 一个按键方块。 */
    private static final class Cell {
        private final String label;
        private final boolean pressed;
        private final int width;
        private int x;
        private int y;

        private Cell(String label, boolean pressed, int minWidth) {
            this.label = label;
            this.pressed = pressed;
            int textWidth = Minecraft.getMinecraft().fontRendererObj.getStringWidth(label);
            this.width = Math.max(minWidth, textWidth + 14);
        }
    }
}
