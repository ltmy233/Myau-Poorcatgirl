package poorcatgirl.ui.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import poorcatgirl.Poorcatgirl;
import poorcatgirl.module.Module;
import poorcatgirl.module.modules.ConfigManager;
import poorcatgirl.module.modules.DamageTags;
import poorcatgirl.module.modules.DamageTint;
import poorcatgirl.module.modules.ESP;
import poorcatgirl.module.modules.Freelook;
import poorcatgirl.module.modules.FullBright;
import poorcatgirl.module.modules.GuiModule;
import poorcatgirl.module.modules.HUD;
import poorcatgirl.module.modules.HitParticleEffects;
import poorcatgirl.module.modules.ItemPhysics;
import poorcatgirl.module.modules.Keystrokes;
import poorcatgirl.module.modules.NeteaseMusic;
import poorcatgirl.module.modules.NoHurtCam;
import poorcatgirl.module.modules.PotionHUD;
import poorcatgirl.module.modules.TNTTimer;
import poorcatgirl.module.modules.TargetHUD;
import poorcatgirl.module.modules.Watermark;
import poorcatgirl.module.modules.Xray;
import poorcatgirl.music.MusicFont;
import poorcatgirl.property.Property;
import poorcatgirl.property.properties.BooleanProperty;
import poorcatgirl.property.properties.ColorProperty;
import poorcatgirl.property.properties.FloatProperty;
import poorcatgirl.property.properties.IntProperty;
import poorcatgirl.property.properties.ModeProperty;
import poorcatgirl.property.properties.PercentProperty;
import poorcatgirl.ui.Lang;
import poorcatgirl.util.CpsTracker;
import poorcatgirl.util.FrostedGlass;
import poorcatgirl.util.RenderUtil;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * 搜索框右端按钮打开的「辅助功能」界面。
 * <p>
 * 一张卡 = 一个功能模块：上方图标、中间名字、下方启用/关闭胶囊、右下角齿轮进参数设置。
 * 齿轮点开的是该模块在 {@code PropertyManager} 里登记的全部参数，不需要手写清单。
 * 顶部单独一条点击速度卡，实时显示左右键 CPS 和最近 2 秒柱状图。
 * <p>
 * 视觉按 emilkowalski/skills 的 {@code apple-design} + {@code emil-design-eng} 落地：
 * 大表面更厚（更强模糊 + 更深投影），绝不把浅色玻璃叠在另一层浅色玻璃上；
 * 进场 scale 0.94→1 与透明度一起推进；UI 一律强 ease-out，按下给 scale(0.97) 反馈。
 * <p>
 * 所有图标一律线框 + 深灰描边。实心色块缩到 20px 会糊成一团灰，
 * 而浅色玻璃上用白色画白色等于没画。
 */
public class GuiAssist extends GuiScreen {
    private static final Minecraft mc = Minecraft.getMinecraft();

    // ---- 设计单位布局
    private static final float PANEL_W = 600.0F;
    private static final float RAIL_W = 74.0F;
    private static final float PAD = 16.0F;
    private static final float HEADER_H = 60.0F;
    private static final float CPS_H = 96.0F;
    private static final float GAP = 10.0F;
    private static final float CARD_H = 168.0F;
    private static final float VIEW_H = 392.0F;
    private static final int COLS = 3;

    /** ESP 参数页右侧的史蒂夫预览卡宽度。 */
    private static final float ESP_PREVIEW_W = 168.0F;

    /** 预览模型绕竖轴的旋转角（鼠标左右拖）。 */
    private float espYaw = -34.0F;
    /** 预览模型绕横轴的旋转角（鼠标上下拖）。 */
    private float espPitch = 8.0F;
    private boolean espDragging = false;
    private int espDragX = 0;
    private int espDragY = 0;
    /** 设计尺寸允许放大的上限——窗口大时界面就跟着大。 */
    private static final float MAX_SCALE = 1.5F;

    private static final int HISTORY_BUCKETS = 40;
    private static final long HISTORY_BUCKET_MS = CpsTracker.HISTORY_WINDOW_MS / HISTORY_BUCKETS;

    private static final float SPRING_RESPONSE = 0.32F;
    private static final float SPRING_DAMPING = 1.0F;
    private static final float KNOB_RESPONSE = 0.22F;

    private static final int INK = new Color(30, 32, 38).getRGB();
    private static final int INK_DIM = new Color(30, 32, 38, 168).getRGB();
    private static final int INK_FAINT = new Color(30, 32, 38, 108).getRGB();
    private static final int ICON = new Color(84, 88, 98).getRGB();
    private static final int ICON_IDLE = new Color(84, 88, 98, 150).getRGB();

    /** 强调色固定为墨黑：之前跟着 GuiModule 的粉色走，整片粉得刺眼。 */
    private static final int ACCENT = new Color(26, 28, 34).getRGB();

    private static final MusicFont FONT = MusicFont.get();

    private final GuiScreen parent;

    private float appear = 0.0F;
    private float appearVelocity = 0.0F;
    private long lastFrameNanos = 0L;

    private float hoverAmount = 0.0F;

    private boolean hoverClose = false;
    private boolean pressClose = false;

    /** 内容区滚动：设计单位，带缓动。 */
    private float scroll = 0.0F;
    private float scrollTarget = 0.0F;

    /** 当前鼠标在设计坐标下的位置，供卡片内部做局部悬停判定。 */
    private float mouseDX = -9999.0F;
    private float mouseDY = -9999.0F;

    /** 参数设置：同一块面板里翻页，返回时滚动位置都还在。 */
    private boolean settingsOpen = false;
    private float settingsAppear = 0.0F;
    private float settingsVelocity = 0.0F;
    private int settingCard = -1;
    private int hoverSetting = -1;
    private int pressSetting = -1;
    private boolean hoverBack = false;

    /** 左栏当前页：0 主页、1 模组、2 配置、3 设置。 */
    private int page = 1;
    private int hoverRail = -1;

    /** 配置页：目录里现有的配置名，以及待输入的新名字。 */
    private final List<String> configNames = new ArrayList<String>();
    private String configInput = "";
    private int hoverConfig = -1;
    private int hoverConfigAction = -1;

    /** 设置页：可调项来自 GuiModule 自身的参数。 */
    private final List<Setting> guiSettings = new ArrayList<Setting>();
    private int hoverGuiSetting = -1;
    private int hoverGuiStep = 0;

    /** 顶部浮层提示：存 / 载配置后给一句反馈，1.6 秒后自动消失。 */
    private String toast = "";
    private float toastLife = 0.0F;

    /** 颜色选择器：凡是 ColorProperty，值旁边都摆一个色块，点开就是取色面板。 */
    private ColorProperty colorTarget = null;
    private String colorTargetName = "";
    private float pickH = 0.0F;
    private float pickS = 0.0F;
    private float pickV = 0.0F;
    private int colorDrag = 0; // 0 没拖、1 在饱和度块、2 在色相条

    private final List<Card> cards = new ArrayList<Card>();
    private final List<Setting> settings = new ArrayList<Setting>();

    public GuiAssist(GuiScreen parent) {
        this.parent = parent;
        this.buildCards();
    }

    // ------------------------------------------------------------ 数据

    private static Module module(Class<? extends Module> type) {
        if (Poorcatgirl.moduleManager == null) {
            return null;
        }
        return Poorcatgirl.moduleManager.getModule(type);
    }

    /** 卡片顺序就是网格顺序。 */
    private void buildCards() {
        this.add(Keystrokes.class, Icon.KEYBOARD);
        this.add(FullBright.class, Icon.SUN);
        this.add(Xray.class, Icon.ORE);
        this.add(ESP.class, Icon.BOXES);
        this.add(Freelook.class, Icon.EYE);
        this.add(TargetHUD.class, Icon.CROSSHAIR);
        this.add(NoHurtCam.class, Icon.CAMERA);
        this.add(HUD.class, Icon.LAYERS);
        this.add(HitParticleEffects.class, Icon.SPARK);
        this.add(DamageTags.class, Icon.TAG);
        this.add(DamageTint.class, Icon.DROP);
        this.add(ItemPhysics.class, Icon.CUBE);
        this.add(PotionHUD.class, Icon.FLASK);
        this.add(TNTTimer.class, Icon.BOMB);
        this.add(Watermark.class, Icon.TEXT);
        this.add(NeteaseMusic.class, Icon.NOTE);
    }

    private void add(Class<? extends Module> type, Icon icon) {
        Module m = module(type);
        if (m != null) {
            this.cards.add(new Card(m, icon));
        }
    }

    @Override
    public void initGui() {
        this.appear = 0.0F;
        this.appearVelocity = 0.0F;
        this.lastFrameNanos = 0L;
        this.pressClose = false;
        this.settingsOpen = false;
        this.settingsAppear = 0.0F;
        this.settingsVelocity = 0.0F;
        this.settingCard = -1;
        this.scroll = 0.0F;
        this.scrollTarget = 0.0F;
        FrostedGlass.invalidateGuiBackdrop();
        FrostedGlass.setGuiBackdropDim(0.12F);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ------------------------------------------------------------ 布局

    private float designH() {
        return HEADER_H + CPS_H + GAP + VIEW_H + PAD;
    }

    private float contentW() {
        return PANEL_W - RAIL_W - PAD * 2.0F;
    }

    private float contentX() {
        return RAIL_W + PAD;
    }

    private float cpsY() {
        return HEADER_H;
    }

    private float viewY() {
        return HEADER_H + CPS_H + GAP;
    }

    private float cardW() {
        return (contentW() - GAP * (COLS - 1)) / COLS;
    }

    private int rows() {
        return (this.cards.size() + COLS - 1) / COLS;
    }

    private float cardsH() {
        int r = this.rows();
        return r <= 0 ? 0.0F : r * CARD_H + (r - 1) * GAP;
    }

    private float maxScroll() {
        return Math.max(0.0F, this.cardsH() - VIEW_H);
    }

    private float cardX(int i) {
        return contentX() + (i % COLS) * (this.cardW() + GAP);
    }

    private float cardY(int i) {
        return this.viewY() + (i / COLS) * (CARD_H + GAP) - this.scroll;
    }

    private float originX() {
        return Math.round((this.width - PANEL_W * this.layoutScale()) * 0.5F);
    }

    private float originY() {
        return Math.round((this.height - designH() * this.layoutScale()) * 0.5F);
    }

    /**
     * 缩放：窗口大就放大，最大 1.5；窗口小到放不下才缩。
     * 用 0.05 的台阶而不是连续值，避免出现 0.857 这种让像素对不齐的比例。
     */
    private float layoutScale() {
        float fitX = (this.width - 10.0F) / PANEL_W;
        float fitY = (this.height - 10.0F) / designH();
        float raw = Math.min(fitX, fitY);
        if (raw > MAX_SCALE) {
            raw = MAX_SCALE;
        }
        if (raw < 0.6F) {
            return 0.6F;
        }
        return Math.round(raw * 20.0F) / 20.0F;
    }

    private float toDesignX(int screenX) {
        return (screenX - originX()) / this.layoutScale();
    }

    private float toDesignY(int screenY) {
        return (screenY - originY()) / this.layoutScale();
    }

    private float closeCX() {
        return PANEL_W - 20.0F;
    }

    private float closeCY() {
        return 20.0F;
    }

    private boolean insideClose(float dx, float dy) {
        float ox = dx - closeCX();
        float oy = dy - closeCY();
        return ox * ox + oy * oy <= 121.0F;
    }

    private boolean insideView(float dx, float dy) {
        return dx >= contentX() && dx <= contentX() + contentW()
                && dy >= viewY() && dy <= viewY() + VIEW_H;
    }

    /** 左栏一项的纵向范围：和 drawRail 的排布必须完全一致。 */
    private float railItemTop(int index) {
        return 22.0F + index * 58.0F;
    }

    private int railAt(float dx, float dy) {
        if (dx < 0.0F || dx > RAIL_W) {
            return -1;
        }
        for (int i = 0; i < 4; i++) {
            float top = this.railItemTop(i);
            if (dy >= top - 4.0F && dy <= top + 44.0F) {
                return i;
            }
        }
        return -1;
    }

    /** 卡片内三个热区：图标区（切换）、胶囊（切换）、齿轮（进设置）。 */
    private static final float GEAR_R = 11.0F;

    private float gearCX(int i) {
        return this.cardX(i) + this.cardW() - 24.0F;
    }

    private float gearCY(int i) {
        return this.cardY(i) + CARD_H - 26.0F;
    }

    private boolean insideGear(int i, float dx, float dy) {
        float ox = dx - this.gearCX(i);
        float oy = dy - this.gearCY(i);
        return ox * ox + oy * oy <= (GEAR_R + 3.0F) * (GEAR_R + 3.0F);
    }

    private float pillX(int i) {
        return this.cardX(i) + 16.0F;
    }

    private float pillY(int i) {
        return this.cardY(i) + CARD_H - 44.0F;
    }

    private float pillW() {
        return 88.0F;
    }

    private float pillH() {
        return 28.0F;
    }

    private boolean insidePill(int i, float dx, float dy) {
        return dx >= this.pillX(i) && dx <= this.pillX(i) + this.pillW()
                && dy >= this.pillY(i) - 3.0F && dy <= this.pillY(i) + this.pillH() + 3.0F;
    }

    private int cardAt(float dx, float dy) {
        if (!this.insideView(dx, dy)) {
            return -1;
        }
        for (int i = 0; i < this.cards.size(); i++) {
            float x = this.cardX(i);
            float y = this.cardY(i);
            if (dx >= x && dx <= x + this.cardW() && dy >= y && dy <= y + CARD_H) {
                return i;
            }
        }
        return -1;
    }

    // ---- 设置页

    private float backCX() {
        return contentX() + 12.0F;
    }

    private float backCY() {
        return 20.0F;
    }

    private boolean insideBack(float dx, float dy) {
        float ox = dx - backCX();
        float oy = dy - backCY();
        return ox * ox + oy * oy <= 121.0F;
    }

    private float settingRowH() {
        return 34.0F;
    }

    private float settingTop() {
        return HEADER_H + 6.0F;
    }

    private float settingX() {
        return contentX();
    }

    private float settingW() {
        // ESP 参数页右侧要放史蒂夫预览，参数行让出这一块宽度。
        return contentW() - this.espPreviewReserve();
    }

    /** ESP 参数页是否正在显示：只有 ESP 模块的齿轮页才有预览。 */
    private boolean espPreviewActive() {
        if (!this.settingsOpen || this.settingCard < 0 || this.settingCard >= this.cards.size()) {
            return false;
        }
        return this.cards.get(this.settingCard).module instanceof ESP;
    }

    /** 参数行需要让出的宽度（预览卡宽 + 间距）。 */
    private float espPreviewReserve() {
        return this.espPreviewActive() ? ESP_PREVIEW_W + 12.0F : 0.0F;
    }

    private float espPreviewX() {
        return PANEL_W - PAD - ESP_PREVIEW_W;
    }

    /** 鼠标是否落在 ESP 预览卡里（含深色舞台）。 */
    private boolean insideEspPreview(float dx, float dy) {
        float x = this.espPreviewX();
        float y = this.settingTop();
        float w = ESP_PREVIEW_W;
        float h = designH() - this.settingTop() - PAD;
        return dx >= x && dx <= x + w && dy >= y && dy <= y + h;
    }

    private float settingY(int index) {
        return this.settingTop() + index * this.settingRowH() - this.scroll;
    }

    private float settingsMaxScroll() {
        float h = this.settings.size() * this.settingRowH() + 8.0F;
        return Math.max(0.0F, h - (designH() - this.settingTop() - PAD));
    }

    private int settingAt(float dx, float dy) {
        if (dy < this.settingTop() || dy > designH() - PAD) {
            return -1;
        }
        for (int i = 0; i < this.settings.size(); i++) {
            float y = this.settingY(i);
            if (dx >= this.settingX() && dx <= this.settingX() + this.settingW()
                    && dy >= y && dy <= y + this.settingRowH()) {
                return i;
            }
        }
        return -1;
    }

    /** 数值项右侧两个 14×14 加减钮的命中：-1 减、+1 加、0 没中。 */
    private int stepHit(int index, float dx, float dy) {
        Setting setting = this.settings.get(index);
        if (setting.property instanceof BooleanProperty) {
            return 0;
        }
        float y = this.settingY(index);
        float top = y + (this.settingRowH() - 16.0F) * 0.5F;
        if (dy < top - 3.0F || dy > top + 19.0F) {
            return 0;
        }
        String value = setting.display();
        float valueW = FONT.width(value, 0.9F);
        float valueX = this.settingX() + this.settingW() - valueW - 52.0F;
        float minusX = valueX + valueW + 10.0F;
        float plusX = valueX + valueW + 32.0F;
        if (dx >= minusX - 3.0F && dx <= minusX + 19.0F) {
            return -1;
        }
        if (dx >= plusX - 3.0F && dx <= plusX + 19.0F) {
            return 1;
        }
        return 0;
    }

    // ------------------------------------------------------------ 绘制

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.stepSprings();

        FrostedGlass.captureScreen();
        rect(0.0F, 0.0F, this.width, this.height, new Color(0, 0, 0, 46).getRGB());

        float dx = this.toDesignX(mouseX);
        float dy = this.toDesignY(mouseY);
        this.mouseDX = dx;
        this.mouseDY = dy;
        this.updateHover(dx, dy);

        float eased = easeOut(clamp01(this.appear));
        float base = this.layoutScale();
        float scale = base * (0.94F + 0.06F * eased);
        float entry = Math.round((1.0F - eased) * 12.0F);

        // 以「最终布局的面板中心」为基准缩放：平移回设计原点后面板左上角正好落在
        // originX/originY，进场只是绕中心从 0.94 长到 1，不会把整块推到左上角。
        float centerX = originX() + PANEL_W * base * 0.5F;
        float centerY = originY() + designH() * base * 0.5F + entry;

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(centerX, centerY, 0.0F);
            GL11.glScalef(scale, scale, 1.0F);
            GL11.glTranslatef(-PANEL_W * 0.5F, -designH() * 0.5F, 0.0F);
            this.drawPanel(eased);
        } finally {
            GL11.glPopMatrix();
        }
    }

    // ------------------------------------------------------------ 描边工具
    //
    // RenderUtil.drawLine / drawRect 不会关掉 GL_TEXTURE_2D。
    // MusicFont 画字时会把纹理打开，之后直接画线就会去采样字体图集上的透明像素，
    // 结果「线全都不见了」。所以这里统一包一层：先关纹理再画，画完复原。

    private static void line(float x1, float y1, float x2, float y2, float w, int color) {
        GlStateManager.disableTexture2D();
        RenderUtil.drawLine(x1, y1, x2, y2, w, color);
        GlStateManager.enableTexture2D();
    }

    private static void rect(float x1, float y1, float x2, float y2, int color) {
        GlStateManager.disableTexture2D();
        RenderUtil.drawRect(x1, y1, x2, y2, color);
        GlStateManager.enableTexture2D();
    }

    private static void dot(double cx, double cy, double r, int color) {
        // 关剔除：drawRoundedRect 收尾会 enableCull，三角扇正面朝内会被整片剔掉，
        // 表现就是「这个样式图里什么都没有」。
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        RenderUtil.fillCircle(cx, cy, r, 20, color);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
    }

    private void drawPanel(float eased) {
        int accent = ACCENT;
        float ph = designH();
        int white = (int) (152.0F + 40.0F * eased);

        this.softShadow(0.0F, 0.0F, PANEL_W, ph, 18.0F, 96, 8.0F);
        this.lightGlass(0.0F, 0.0F, PANEL_W, ph, 18.0F, white, 1.0F);
        RenderUtil.drawRoundedRectOutline(0.0F, 0.0F, PANEL_W, ph, 18.0F, 1.0F,
                new Color(255, 255, 255, 216).getRGB(), true, true, true, true);
        RenderUtil.drawRoundedRect(18.0F, 0.5F, PANEL_W - 36.0F, 1.0F, 0.5F,
                new Color(255, 255, 255, 238).getRGB());

        MusicFont.pixels(this.density(), true);
        try {
            this.drawRail(accent);
            this.drawCloseButton(accent);
            if (this.settingsOpen) {
                this.drawSettings(accent, clamp01(this.settingsAppear));
            } else {
                switch (this.page) {
                    case 0:
                        this.drawHomePage(accent);
                        break;
                    case 2:
                        this.drawConfigPage(accent);
                        break;
                    case 3:
                        this.drawGuiSettingsPage(accent);
                        break;
                    default:
                        this.drawHome(accent);
                        break;
                }
            }
            this.drawToast(accent);
            this.drawPicker();
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** 顶部浮层提示：存 / 载配置后浮一小条，1.6 秒内淡出。 */
    private void drawToast(int accent) {
        if (this.toastLife <= 0.0F || this.toast.isEmpty()) {
            return;
        }
        float a = Math.min(1.0F, this.toastLife / 0.35F);
        float tw = FONT.width(this.toast, 0.9F);
        float w = tw + 30.0F;
        float h = 30.0F;
        float x = (PANEL_W - w) * 0.5F;
        float y = designH() - PAD - h;
        RenderUtil.drawRoundedRect(x, y, w, h, h * 0.5F,
                new Color(26, 28, 34, (int) (226 * a)).getRGB());
        textCentered(this.toast, PANEL_W * 0.5F, y, h, 0.9F,
                new Color(255, 255, 255, (int) (255 * a)).getRGB());
    }

    private void drawHome(int accent) {
        text(Lang.t("Assist"), contentX(), 12.0F, 1.6F, INK);
        text(Lang.t("Assist subtitle"), contentX(), 36.0F, 1.0F, INK_DIM);

        this.drawCpsCard(accent);

        // 内容区裁剪：卡片滚出视窗就整块切掉，不能画到标题和 CPS 卡上。
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        try {
            this.applyScissor(this.contentX() - 2.0F, this.viewY() - 2.0F,
                    contentW() + 4.0F, VIEW_H + 4.0F);
            for (int i = 0; i < this.cards.size(); i++) {
                float y = this.cardY(i);
                if (y > this.viewY() + VIEW_H || y + CARD_H < this.viewY()) {
                    continue;
                }
                this.drawCard(i, accent);
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }

        this.drawScrollBar(accent);
    }

    /** 把设计坐标换算成屏幕坐标去开 scissor（scissor 只认屏幕像素）。 */
    private void applyScissor(float x, float y, float w, float h) {
        float s = this.layoutScale();
        float ox = originX();
        float oy = originY();
        int sx = Math.round(ox + x * s);
        int sy = Math.round(oy + y * s);
        int sw = Math.round(w * s);
        int sh = Math.round(h * s);
        int fbH = mc.displayHeight;
        float fbScale = fbH / (float) Math.max(1, this.height);
        GL11.glScissor(Math.round(sx * fbScale), Math.round(fbH - (sy + sh) * fbScale),
                Math.max(0, sw == 0 ? 0 : Math.round(sw * fbScale)),
                Math.max(0, Math.round(sh * fbScale)));
    }

    // ------------------------------------------------------------ 主页 / 配置 / 设置

    /** 主页：当前开了哪些功能、总开关数量，一眼看全。 */
    private void drawHomePage(int accent) {
        text(Lang.t("Assist"), contentX(), 12.0F, 1.6F, INK);
        text(Lang.t("Overview"), contentX(), 36.0F, 1.0F, INK_DIM);

        int total = this.cards.size();
        int on = 0;
        for (Card card : this.cards) {
            if (card.module.isEnabled()) {
                on++;
            }
        }

        // 顶部个人卡：头像 + 名字 + 当前配置
        float y = HEADER_H;
        float profileH = 76.0F;
        this.drawProfile(y, profileH, on, total);

        // 三个数字块：已启用 / 总数 / 当前配置
        float statsY = y + profileH + GAP;
        float bw = (contentW() - GAP * 2.0F) / 3.0F;
        this.drawStat(0, contentX(), statsY, bw, String.valueOf(on), Lang.t("Enabled"));
        this.drawStat(1, contentX() + bw + GAP, statsY, bw, String.valueOf(total), Lang.t("Total"));
        this.drawStat(2, contentX() + (bw + GAP) * 2.0F, statsY, bw,
                poorcatgirl.config.Config.lastConfig == null ? "-" : poorcatgirl.config.Config.lastConfig,
                Lang.t("Config"));

        // 已启用的功能列表
        float listY = statsY + 92.0F + GAP;
        text(Lang.t("Running now"), contentX(), listY, 0.9F, INK_DIM);
        listY += 26.0F;

        int shown = 0;
        for (Card card : this.cards) {
            if (!card.module.isEnabled()) {
                continue;
            }
            if (shown >= 8) {
                break;
            }
            float rowY = listY + shown * 30.0F;
            if (rowY + 26.0F > designH() - PAD) {
                break;
            }
            RenderUtil.drawRoundedRect(contentX(), rowY, contentW(), 26.0F, 8.0F,
                    new Color(30, 32, 38, 12).getRGB());
            dot(contentX() + 12.0F, rowY + 13.0F, 3.0D, ACCENT);
            String label = Lang.t(card.module.getName(), card.module.getName());
            textInRow(label, contentX() + 24.0F, rowY, 26.0F, 0.9F, INK);
            shown++;
        }
        if (shown == 0) {
            text(Lang.t("Nothing running"), contentX() + 4.0F, listY, 0.9F, INK_FAINT);
        }
    }

    /** 主页顶部：玩家头像 + 名字 + 一行状态。头像直接用原版皮肤贴图。 */
    private void drawProfile(float y, float h, int on, int total) {
        float x = contentX();
        float w = contentW();
        this.softShadow(x, y, w, h, 12.0F, 34, 3.0F);
        this.lightGlass(x, y, w, h, 12.0F, 208, 0.9F);
        RenderUtil.drawRoundedRectOutline(x, y, w, h, 12.0F, 1.0F,
                new Color(255, 255, 255, 236).getRGB(), true, true, true, true);

        float face = 52.0F;
        float fx = x + 14.0F;
        float fy = y + (h - face) * 0.5F;
        // 头像底：白圆角块，皮肤贴图透明的地方不会露出后面的背景。
        RenderUtil.drawRoundedRect(fx, fy, face, face, 12.0F,
                new Color(255, 255, 255, 236).getRGB());
        this.drawPlayerHead(fx, fy, face);
        RenderUtil.drawRoundedRectOutline(fx, fy, face, face, 12.0F, 1.2F,
                new Color(255, 255, 255, 250).getRGB(), true, true, true, true);

        String name = this.playerName();
        float textX = fx + face + 14.0F;
        textInRow(name, textX, y + 12.0F, 30.0F, 1.15F, INK);
        String sub = on + " / " + total + "  " + Lang.t("Enabled");
        textInRow(sub, textX, y + 40.0F, 22.0F, 0.82F, INK_FAINT);
    }

    private String playerName() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null && mc.thePlayer.getName() != null) {
            return mc.thePlayer.getName();
        }
        if (mc.getSession() != null && mc.getSession().getUsername() != null) {
            return mc.getSession().getUsername();
        }
        return Lang.t("Player");
    }

    /** 画玩家头像：头层 + 帽子层，和原版物品栏里的一致。 */
    private void drawPlayerHead(float x, float y, float size) {
        net.minecraft.util.ResourceLocation skin = this.playerSkin();
        if (skin == null) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(skin);
        net.minecraft.client.gui.Gui.drawScaledCustomSizeModalRect((int) x, (int) y,
                8.0F, 8.0F, 8, 8, (int) size, (int) size, 64.0F, 64.0F);
        net.minecraft.client.gui.Gui.drawScaledCustomSizeModalRect((int) x, (int) y,
                40.0F, 8.0F, 8, 8, (int) size, (int) size, 64.0F, 64.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private net.minecraft.util.ResourceLocation playerSkin() {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (mc.thePlayer != null) {
                net.minecraft.client.network.NetworkPlayerInfo info =
                        mc.getNetHandler() == null ? null
                                : mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
                if (info != null && info.getLocationSkin() != null) {
                    return info.getLocationSkin();
                }
                if (mc.thePlayer.getLocationSkin() != null) {
                    return mc.thePlayer.getLocationSkin();
                }
            }
            // 单人游戏里还没有 thePlayer 时，退回默认皮肤，至少不是一片空白。
            java.util.UUID id = mc.getSession() == null || mc.getSession().getProfile() == null
                    ? java.util.UUID.nameUUIDFromBytes("Steve".getBytes("UTF-8"))
                    : net.minecraft.entity.player.EntityPlayer.getUUID(
                    mc.getSession().getProfile());
            return net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(id);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void drawStat(int index, float x, float y, float w, String value, String label) {
        this.softShadow(x, y, w, 84.0F, 12.0F, 30, 3.0F);
        this.lightGlass(x, y, w, 84.0F, 12.0F, 196, 0.88F);
        RenderUtil.drawRoundedRectOutline(x, y, w, 84.0F, 12.0F, 1.0F,
                new Color(255, 255, 255, 232).getRGB(), true, true, true, true);

        float scale = 2.2F;
        float maxW = w - 20.0F;
        if (FONT.width(value, scale) > maxW) {
            scale = Math.max(0.8F, scale * maxW / FONT.width(value, scale));
        }
        textCentered(value, x + w * 0.5F, y + 18.0F, 34.0F, scale, ACCENT);
        textCentered(label, x + w * 0.5F, y + 56.0F, 18.0F, 0.82F, INK_FAINT);
    }

    /** 配置页：列出配置目录里的文件，点一下载入，右侧可存为新配置。 */
    private void drawConfigPage(int accent) {
        text(Lang.t("Config"), contentX(), 12.0F, 1.6F, INK);
        text(Lang.t("Click a config to load"), contentX(), 36.0F, 1.0F, INK_DIM);

        float y = HEADER_H;
        // 存新配置：输入框 + 按钮
        this.lightGlass(contentX(), y, contentW(), 44.0F, 10.0F, 196, 0.88F);
        RenderUtil.drawRoundedRectOutline(contentX(), y, contentW(), 44.0F, 10.0F, 1.0F,
                new Color(255, 255, 255, 232).getRGB(), true, true, true, true);

        String shown = this.configInput.isEmpty() ? Lang.t("New config name") : this.configInput;
        int color = this.configInput.isEmpty() ? INK_FAINT : INK;
        textInRow(shown, contentX() + 14.0F, y, 44.0F, 0.9F, color);
        // 光标：一直闪在文字末尾，输入时才有反馈
        if (!this.configInput.isEmpty() || (System.currentTimeMillis() / 500L) % 2L == 0L) {
            float cx = contentX() + 14.0F + FONT.width(shown, 0.9F) + 3.0F;
            rect(cx, y + 12.0F, cx + 1.5F, y + 32.0F, ACCENT);
        }

        float btnW = 76.0F;
        float btnX = contentX() + contentW() - btnW - 8.0F;
        boolean saveHover = this.hoverConfigAction == 100;
        RenderUtil.drawRoundedRect(btnX, y + 8.0F, btnW, 28.0F, 8.0F,
                saveHover ? new Color(26, 28, 34, 236).getRGB() : new Color(26, 28, 34, 186).getRGB());
        textCentered(Lang.t("Save"), btnX + btnW * 0.5F, y + 8.0F, 28.0F, 0.86F, Color.WHITE.getRGB());

        // 配置列表
        float listY = this.configListY();
        text(Lang.t("Saved configs"), contentX(), listY - 20.0F, 0.9F, INK_DIM);

        int maxRows = this.configMaxRows();
        if (this.configNames.isEmpty()) {
            text(Lang.t("No configs yet"), contentX() + 4.0F, listY, 0.9F, INK_FAINT);
            return;
        }

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        try {
            this.applyScissor(contentX() - 2.0F, listY - 2.0F, contentW() + 4.0F,
                    Math.max(0.0F, designH() - PAD - listY + 2.0F));
            for (int i = 0; i < this.configNames.size(); i++) {
                float rowY = listY + i * 32.0F - this.scroll;
                if (rowY + 28.0F < listY - 4.0F || rowY > designH() - PAD) {
                    continue;
                }
                boolean hover = this.hoverConfig == i;
                RenderUtil.drawRoundedRect(contentX(), rowY, contentW(), 28.0F, 8.0F,
                        hover ? new Color(30, 32, 38, 26).getRGB() : new Color(30, 32, 38, 12).getRGB());
                String name = this.configNames.get(i);
                boolean current = name.equals(poorcatgirl.config.Config.lastConfig);
                float reserve = current ? FONT.width(Lang.t("Current"), 0.72F) + 16.0F : 14.0F;
                float nameMax = contentW() - 14.0F - reserve;
                textInRow(this.fit(name, 0.9F, nameMax), contentX() + 14.0F, rowY, 28.0F, 0.9F,
                        hover ? ACCENT : INK);
                if (current) {
                    float tw = FONT.width(Lang.t("Current"), 0.72F);
                    textInRow(Lang.t("Current"), contentX() + contentW() - 14.0F - tw, rowY, 28.0F,
                            0.72F, ACCENT);
                }
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }

        this.drawConfigScrollBar(accent, maxRows);
    }

    /** 文字超宽就截断加省略号，不然长配置名会压到右边的「当前」标记上。 */
    private String fit(String text, float scale, float maxWidth) {
        if (FONT.width(text, scale) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        String cut = text;
        while (cut.length() > 0 && FONT.width(cut + ellipsis, scale) > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + ellipsis;
    }

    private float configMaxScroll() {
        return Math.max(0.0F, this.configNames.size() * 32.0F
                - Math.max(0.0F, designH() - PAD - this.configListY()));
    }

    private void drawConfigScrollBar(int accent, int maxRows) {
        float max = this.configMaxScroll();
        if (max <= 0.5F || maxRows <= 0) {
            return;
        }
        float trackX = PANEL_W - 8.0F;
        float trackY = this.configListY();
        float trackH = Math.max(0.0F, designH() - PAD - trackY);
        float visible = Math.max(0.0F, designH() - PAD - trackY);
        float total = this.configNames.size() * 32.0F;
        float barH = Math.max(28.0F, trackH * Math.min(1.0F, visible / total));
        float t = this.scroll / max;
        float barY = trackY + (trackH - barH) * t;
        RenderUtil.drawRoundedRect(trackX, trackY, 3.0F, trackH, 1.5F,
                new Color(30, 32, 38, 22).getRGB());
        RenderUtil.drawRoundedRect(trackX, barY, 3.0F, barH, 1.5F,
                new Color((accent >> 16) & 255, (accent >> 8) & 255, accent & 255, 150).getRGB());
    }

    private void refreshConfigs() {
        this.configNames.clear();
        java.io.File dir = ConfigManager.configDir();
        java.io.File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (java.io.File file : files) {
            String name = file.getName();
            if (name.toLowerCase().endsWith(".json")) {
                this.configNames.add(name.substring(0, name.length() - 5));
            }
        }
        java.util.Collections.sort(this.configNames);
    }

    /** 设置页：界面自身的参数（强调色、字体缩放、语言）。 */
    private void drawGuiSettingsPage(int accent) {
        text(Lang.t("Settings"), contentX(), 12.0F, 1.6F, INK);
        text(Lang.t("Interface options"), contentX(), 36.0F, 1.0F, INK_DIM);

        if (this.guiSettings.isEmpty()) {
            this.buildGuiSettings();
        }

        float rowH = 44.0F;
        float y = HEADER_H;
        for (int i = 0; i < this.guiSettings.size(); i++) {
            float rowY = y + i * rowH;
            if (rowY + rowH > designH() - PAD) {
                break;
            }
            this.drawGuiSettingRow(i, contentX(), rowY, contentW(), rowH, accent);
        }

        // 声音自检：静音的时候直接把原因写在界面上，省得对着一堆开关猜。
        this.drawSoundCheck(y + this.guiSettings.size() * rowH + 6.0F, accent);
    }

    /**
     * 声音状态一行。
     * <p>
     * 1.8.9 有两条独立的静音路径，都会让「没声音」看起来像 bug：
     * 主音量/音乐分类被调成 0，或者 SoundSystem 加载超时切了 Silent Mode。
     * 这里把两档音量都读出来显示，静音时给一个「修复」按钮。
     */
    private void drawSoundCheck(float top, int accent) {
        Minecraft mc = Minecraft.getMinecraft();
        float x = contentX();
        float w = contentW();
        float h = 44.0F;
        if (top + h > designH() - PAD) {
            return;
        }

        boolean hover = this.mouseDX >= x && this.mouseDX <= x + w
                && this.mouseDY >= top && this.mouseDY <= top + h;

        float master = mc.gameSettings.getSoundLevel(SoundCategory.MASTER);
        float music = mc.gameSettings.getSoundLevel(SoundCategory.MUSIC);
        boolean muted = master <= 0.0F || music <= 0.0F;

        if (hover) {
            RenderUtil.drawRoundedRect(x, top, w, h - 4.0F, 10.0F, new Color(30, 32, 38, 16).getRGB());
        }

        textInRow(Lang.t("Sound check"), x + 12.0F, top, h, 0.95F, INK);

        String value;
        if (muted) {
            value = String.format("%s %d%%  %s %d%%",
                    Lang.t("Master"), Math.round(master * 100.0F),
                    Lang.t("Music"), Math.round(music * 100.0F));
        } else {
            value = String.format("%d%% / %d%%",
                    Math.round(master * 100.0F), Math.round(music * 100.0F));
        }
        int valueColor = muted ? new Color(198, 74, 74).getRGB() : INK_DIM;
        float valueW = FONT.width(value, 0.95F);
        textInRow(value, x + w - valueW - 58.0F, top, h, 0.95F, valueColor);

        float bx = x + w - 44.0F;
        float by = top + (h - 4.0F - 20.0F) * 0.5F;
        RenderUtil.drawRoundedRect(bx, by, 36.0F, 20.0F, 10.0F,
                muted ? new Color(26, 28, 34, 236).getRGB() : new Color(126, 130, 140, 40).getRGB());
        textCentered(Lang.t("Fix"), bx, by + 1.0F, 18.0F, 0.8F,
                muted ? Color.WHITE.getRGB() : INK_DIM);
    }

    /** 声音自检那一行是否被点到。 */
    private boolean soundCheckAt(float dx, float dy) {
        float x = contentX();
        float w = contentW();
        float top = HEADER_H + this.guiSettings.size() * 44.0F + 6.0F;
        return dx >= x && dx <= x + w && dy >= top && dy <= top + 44.0F;
    }

    private void buildGuiSettings() {
        GuiModule gui = Poorcatgirl.moduleManager == null ? null
                : (GuiModule) Poorcatgirl.moduleManager.getModule(GuiModule.class);
        if (gui == null) {
            return;
        }
        this.guiSettings.add(new Setting(gui.accentColor));
        this.guiSettings.add(new Setting(gui.fontScale));
        this.guiSettings.add(new Setting(gui.language));
    }

    private void drawGuiSettingRow(int index, float x, float y, float w, float h, int accent) {
        Setting setting = this.guiSettings.get(index);
        boolean hover = this.hoverGuiSetting == index;
        if (hover) {
            RenderUtil.drawRoundedRect(x, y, w, h - 4.0F, 10.0F, new Color(30, 32, 38, 16).getRGB());
        }
        String label = Lang.t(setting.property.getName(), setting.property.getName());
        textInRow(label, x + 12.0F, y, h, 0.95F, INK);

        if (setting.property instanceof ColorProperty) {
            int rgb = ((Number) setting.property.getValue()).intValue() & 0xFFFFFF;
            float sw = 22.0F;
            float sh = 14.0F;
            float swx = x + w - sw - 8.0F;
            float swy = y + (h - sh) * 0.5F;
            boolean swHover = this.guiSwatchHit(index, this.mouseDX, this.mouseDY);
            RenderUtil.drawRoundedRect(swx, swy, sw, sh, 4.0F, 0xFF000000 | rgb);
            RenderUtil.drawRoundedRectOutline(swx, swy, sw, sh, 4.0F, swHover ? 1.6F : 1.0F,
                    new Color(255, 255, 255, 246).getRGB(), true, true, true, true);
            float tw = FONT.width(String.format("#%06X", rgb), 0.9F);
            textInRow(String.format("#%06X", rgb), swx - 10.0F - tw, y, h, 0.9F, INK_DIM);
            return;
        }

        String value = setting.display();
        float valueW = FONT.width(value, 0.95F);
        float valueX = x + w - valueW - 56.0F;
        textInRow(value, valueX, y, h, 0.95F, INK_DIM);

        boolean onThis = hover && this.hoverGuiStep != 0;
        float top = y + (h - 16.0F) * 0.5F;
        this.drawStepButton(valueX + valueW + 12.0F, top, false, accent,
                onThis && this.hoverGuiStep < 0);
        this.drawStepButton(valueX + valueW + 34.0F, top, true, accent,
                onThis && this.hoverGuiStep > 0);
    }

    // ------------------------------------------------------------ 颜色选择器

    private static final float PICK_W = 300.0F;
    private static final float PICK_H = 236.0F;
    private static final float PICK_PAD = 16.0F;
    private static final float PICK_SV_H = 132.0F;
    private static final float PICK_HUE_H = 14.0F;

    private float pickX() {
        return contentX() + (contentW() - PICK_W) * 0.5F;
    }

    private float pickY() {
        return HEADER_H + (designH() - HEADER_H - PAD - PICK_H) * 0.5F;
    }

    private float svX() {
        return this.pickX() + PICK_PAD;
    }

    private float svY() {
        return this.pickY() + 46.0F;
    }

    private float svW() {
        return PICK_W - PICK_PAD * 2.0F;
    }

    private float hueY() {
        return this.svY() + PICK_SV_H + 12.0F;
    }

    private boolean pickerOpen() {
        return this.colorTarget != null;
    }

    private void openPicker(ColorProperty property) {
        this.colorTarget = property;
        this.colorTargetName = property.getName();
        int rgb = ((Number) property.getValue()).intValue() & 0xFFFFFF;
        float[] hsv = rgbToHsv(rgb);
        this.pickH = hsv[0];
        this.pickS = hsv[1];
        this.pickV = hsv[2];
        this.colorDrag = 0;
    }

    private void closePicker() {
        this.colorTarget = null;
        this.colorTargetName = "";
        this.colorDrag = 0;
    }

    private void applyPickerColor() {
        if (this.colorTarget == null) {
            return;
        }
        this.colorTarget.setValue(hsvToRgb(this.pickH, this.pickS, this.pickV) & 0xFFFFFF);
    }

    private static float[] rgbToHsv(int rgb) {
        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h = 0.0F;
        if (d > 0.0001F) {
            if (max == r) {
                h = ((g - b) / d) % 6.0F;
            } else if (max == g) {
                h = (b - r) / d + 2.0F;
            } else {
                h = (r - g) / d + 4.0F;
            }
            h /= 6.0F;
            if (h < 0.0F) {
                h += 1.0F;
            }
        }
        return new float[]{h, max <= 0.0001F ? 0.0F : d / max, max};
    }

    private static int hsvToRgb(float h, float s, float v) {
        h = ((h % 1.0F) + 1.0F) % 1.0F;
        float c = v * s;
        float x = c * (1.0F - Math.abs((h * 6.0F) % 2.0F - 1.0F));
        float m = v - c;
        float r;
        float g;
        float b;
        int seg = (int) (h * 6.0F) % 6;
        switch (seg) {
            case 0:
                r = c;
                g = x;
                b = 0.0F;
                break;
            case 1:
                r = x;
                g = c;
                b = 0.0F;
                break;
            case 2:
                r = 0.0F;
                g = c;
                b = x;
                break;
            case 3:
                r = 0.0F;
                g = x;
                b = c;
                break;
            case 4:
                r = x;
                g = 0.0F;
                b = c;
                break;
            default:
                r = c;
                g = 0.0F;
                b = x;
                break;
        }
        int ri = Math.round((r + m) * 255.0F);
        int gi = Math.round((g + m) * 255.0F);
        int bi = Math.round((b + m) * 255.0F);
        return (ri << 16) | (gi << 8) | bi;
    }

    private static int hueColor(float h) {
        return 0xFF000000 | hsvToRgb(h, 1.0F, 1.0F);
    }

    /** 色块命中：颜色项在行右侧摆一个 22×14 的色块，点它开取色面板。 */
    private boolean swatchHit(int index, float dx, float dy) {
        if (index < 0 || index >= this.settings.size()) {
            return false;
        }
        if (!(this.settings.get(index).property instanceof ColorProperty)) {
            return false;
        }
        float y = this.settingY(index);
        float h = this.settingRowH();
        float sx = this.settingX() + this.settingW() - 30.0F;
        float sy = y + (h - 16.0F) * 0.5F;
        return dx >= sx - 4.0F && dx <= sx + 26.0F && dy >= sy - 4.0F && dy <= sy + 20.0F;
    }

    private boolean guiSwatchHit(int index, float dx, float dy) {
        if (index < 0 || index >= this.guiSettings.size()) {
            return false;
        }
        if (!(this.guiSettings.get(index).property instanceof ColorProperty)) {
            return false;
        }
        float rowY = HEADER_H + index * this.guiRowH();
        float top = rowY + (this.guiRowH() - 16.0F) * 0.5F;
        float sx = contentX() + contentW() - 30.0F;
        return dx >= sx - 4.0F && dx <= sx + 26.0F && dy >= top - 4.0F && dy <= top + 20.0F;
    }

    /** 取色面板绘制：饱和度明度方块 + 色相条 + 色值预览。 */
    private void drawPicker() {
        if (this.colorTarget == null) {
            return;
        }
        float x = this.pickX();
        float y = this.pickY();

        // 背景遮一层，点外面就关
        rect(0.0F, 0.0F, PANEL_W, designH(), new Color(20, 22, 26, 66).getRGB());

        this.softShadow(x, y, PICK_W, PICK_H, 16.0F, 70, 7.0F);
        this.lightGlass(x, y, PICK_W, PICK_H, 16.0F, 226, 0.96F);
        RenderUtil.drawRoundedRectOutline(x, y, PICK_W, PICK_H, 16.0F, 1.0F,
                new Color(255, 255, 255, 240).getRGB(), true, true, true, true);

        text(Lang.t(this.colorTargetName, this.colorTargetName), x + PICK_PAD, y + 12.0F, 0.95F, INK);

        float sx = this.svX();
        float sy = this.svY();
        float sw = this.svW();
        int hue = hueColor(this.pickH);

        // 饱和度明度方块：横向白到纯色，纵向透明到黑
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        try {
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glBegin(GL11.GL_QUADS);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glVertex2f(sx, sy);
            GL11.glVertex2f(sx, sy + PICK_SV_H);
            GlStateManager.color((hue >> 16 & 255) / 255.0F, (hue >> 8 & 255) / 255.0F,
                    (hue & 255) / 255.0F, 1.0F);
            GL11.glVertex2f(sx + sw, sy + PICK_SV_H);
            GL11.glVertex2f(sx + sw, sy);
            GL11.glEnd();

            GL11.glBegin(GL11.GL_QUADS);
            GlStateManager.color(0.0F, 0.0F, 0.0F, 0.0F);
            GL11.glVertex2f(sx, sy);
            GL11.glVertex2f(sx + sw, sy);
            GlStateManager.color(0.0F, 0.0F, 0.0F, 1.0F);
            GL11.glVertex2f(sx + sw, sy + PICK_SV_H);
            GL11.glVertex2f(sx, sy + PICK_SV_H);
            GL11.glEnd();
            GL11.glShadeModel(GL11.GL_FLAT);
        } finally {
            GlStateManager.resetColor();
            GlStateManager.enableTexture2D();
        }
        RenderUtil.drawRoundedRectOutline(sx, sy, sw, PICK_SV_H, 3.0F, 1.0F,
                new Color(255, 255, 255, 190).getRGB(), true, true, true, true);

        // 选中点
        float cx = sx + this.pickS * sw;
        float cy = sy + (1.0F - this.pickV) * PICK_SV_H;
        dot(cx, cy, 6.0D, new Color(255, 255, 255, 230).getRGB());
        dot(cx, cy, 4.6D, 0xFF000000 | (hsvToRgb(this.pickH, this.pickS, this.pickV) & 0xFFFFFF));

        // 色相条：分段渐变
        float hy = this.hueY();
        int seg = 24;
        float segW = sw / seg;
        for (int i = 0; i < seg; i++) {
            int c0 = hueColor(i / (float) seg);
            int c1 = hueColor((i + 1) / (float) seg);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            try {
                GL11.glShadeModel(GL11.GL_SMOOTH);
                GL11.glBegin(GL11.GL_QUADS);
                GlStateManager.color((c0 >> 16 & 255) / 255.0F, (c0 >> 8 & 255) / 255.0F,
                        (c0 & 255) / 255.0F, 1.0F);
                GL11.glVertex2f(sx + i * segW, hy);
                GL11.glVertex2f(sx + i * segW, hy + PICK_HUE_H);
                GlStateManager.color((c1 >> 16 & 255) / 255.0F, (c1 >> 8 & 255) / 255.0F,
                        (c1 & 255) / 255.0F, 1.0F);
                GL11.glVertex2f(sx + (i + 1) * segW, hy + PICK_HUE_H);
                GL11.glVertex2f(sx + (i + 1) * segW, hy);
                GL11.glEnd();
                GL11.glShadeModel(GL11.GL_FLAT);
            } finally {
                GlStateManager.resetColor();
                GlStateManager.enableTexture2D();
            }
        }
        RenderUtil.drawRoundedRectOutline(sx, hy, sw, PICK_HUE_H, 3.0F, 1.0F,
                new Color(255, 255, 255, 190).getRGB(), true, true, true, true);

        float knobX = sx + this.pickH * sw;
        RenderUtil.drawRoundedRect(knobX - 2.5F, hy - 2.5F, 5.0F, PICK_HUE_H + 5.0F, 2.5F,
                Color.WHITE.getRGB());
        RenderUtil.drawRoundedRect(knobX - 1.5F, hy - 1.5F, 3.0F, PICK_HUE_H + 3.0F, 1.5F,
                0xFF000000 | (hsvToRgb(this.pickH, 1.0F, 1.0F) & 0xFFFFFF));

        // 底部：大色块 + 十六进制值
        float by = hy + PICK_HUE_H + 14.0F;
        int now = hsvToRgb(this.pickH, this.pickS, this.pickV) & 0xFFFFFF;
        RenderUtil.drawRoundedRect(sx, by, 46.0F, 26.0F, 7.0F, 0xFF000000 | now);
        RenderUtil.drawRoundedRectOutline(sx, by, 46.0F, 26.0F, 7.0F, 1.0F,
                new Color(255, 255, 255, 210).getRGB(), true, true, true, true);
        textInRow(String.format("#%06X", now), sx + 58.0F, by, 26.0F, 0.95F, INK);

        String done = Lang.t("Done");
        float dw = FONT.width(done, 0.86F) + 26.0F;
        float dx = x + PICK_W - PICK_PAD - dw;
        boolean hoverDone = this.insidePickDone(this.mouseDX, this.mouseDY);
        RenderUtil.drawRoundedRect(dx, by, dw, 26.0F, 13.0F,
                hoverDone ? new Color(26, 28, 34, 240).getRGB() : new Color(26, 28, 34, 190).getRGB());
        textCentered(done, dx + dw * 0.5F, by, 26.0F, 0.86F, Color.WHITE.getRGB());
    }

    private boolean insidePickDone(float dx, float dy) {
        if (this.colorTarget == null) {
            return false;
        }
        float by = this.hueY() + PICK_HUE_H + 14.0F;
        String done = Lang.t("Done");
        float dw = FONT.width(done, 0.86F) + 26.0F;
        float x = this.pickX() + PICK_W - PICK_PAD - dw;
        return dx >= x && dx <= x + dw && dy >= by && dy <= by + 26.0F;
    }

    /** 取色面板里的鼠标处理：返回 true 表示这一下被面板吃掉了。 */
    private boolean pickerMouse(float dx, float dy, int mouseButton, boolean pressed) {
        if (this.colorTarget == null) {
            return false;
        }
        if (!pressed) {
            return true;
        }
        if (mouseButton != 0) {
            return true;
        }
        float sx = this.svX();
        float sy = this.svY();
        float sw = this.svW();

        if (this.insidePickDone(dx, dy)) {
            this.applyPickerColor();
            this.closePicker();
            return true;
        }
        if (dx >= sx && dx <= sx + sw && dy >= sy && dy <= sy + PICK_SV_H) {
            this.colorDrag = 1;
            this.updateSvFromMouse(dx, dy);
            return true;
        }
        float hy = this.hueY();
        if (dx >= sx && dx <= sx + sw && dy >= hy - 4.0F && dy <= hy + PICK_HUE_H + 4.0F) {
            this.colorDrag = 2;
            this.updateHueFromMouse(dx);
            return true;
        }
        // 点到面板外：关掉
        float x = this.pickX();
        float y = this.pickY();
        if (dx < x || dx > x + PICK_W || dy < y || dy > y + PICK_H) {
            this.applyPickerColor();
            this.closePicker();
        }
        return true;
    }

    private void updateSvFromMouse(float dx, float dy) {
        float sx = this.svX();
        float sy = this.svY();
        float sw = this.svW();
        this.pickS = clamp01((dx - sx) / sw);
        this.pickV = 1.0F - clamp01((dy - sy) / PICK_SV_H);
        this.applyPickerColor();
    }

    private void updateHueFromMouse(float dx) {
        float sx = this.svX();
        float sw = this.svW();
        this.pickH = clamp01((dx - sx) / sw);
        this.applyPickerColor();
    }

    private void drawScrollBar(int accent) {
        float max = this.maxScroll();
        if (max <= 0.5F) {
            return;
        }
        float trackX = PANEL_W - 8.0F;
        float trackY = this.viewY();
        float trackH = VIEW_H;
        float ratio = VIEW_H / this.cardsH();
        float barH = Math.max(28.0F, trackH * ratio);
        float t = this.scroll / max;
        float barY = trackY + (trackH - barH) * t;

        RenderUtil.drawRoundedRect(trackX, trackY, 3.0F, trackH, 1.5F,
                new Color(30, 32, 38, 22).getRGB());
        RenderUtil.drawRoundedRect(trackX, barY, 3.0F, barH, 1.5F,
                new Color((accent >> 16) & 255, (accent >> 8) & 255, accent & 255, 150).getRGB());
    }

    private void drawRail(int accent) {
        float w = RAIL_W;
        float h = designH();
        RenderUtil.drawRoundedRect(0.0F, 0.0F, w, h, 18.0F, new Color(243, 245, 249, 214).getRGB(),
                true, false, true, true);
        RenderUtil.drawRoundedRect(w - 1.0F, 24.0F, 1.0F, h - 48.0F, 0.5F,
                new Color(255, 255, 255, 176).getRGB());

        String[] labels = {"home", "modules", "config", "settings"};
        for (int i = 0; i < labels.length; i++) {
            float y = this.railItemTop(i);
            boolean on = i == this.page;
            boolean hovered = i == this.hoverRail;

            if (on) {
                RenderUtil.drawRoundedRect(11.0F, y - 4.0F, w - 22.0F, 48.0F, 12.0F,
                        new Color(30, 32, 38, 26).getRGB());
            } else if (hovered) {
                RenderUtil.drawRoundedRect(11.0F, y - 4.0F, w - 22.0F, 48.0F, 12.0F,
                        new Color(30, 32, 38, 12).getRGB());
            }
            float icx = 11.0F + (w - 22.0F) * 0.5F;
            int color = on ? ACCENT : (hovered ? INK_DIM : ICON_IDLE);
            this.drawRailIcon(icx, y + 14.0F, i, color);
            textCentered(Lang.t(labels[i]), icx, y + 24.0F, 16.0F, 0.82F,
                    on ? ACCENT : (hovered ? INK_DIM : INK_FAINT));
        }
    }

    /**
     * 左栏图标：一律线框风。
     * 实心色块缩到 20px 就糊成一团灰，只有描边 + 留白在低分辨率下还认得出来。
     */
    private void drawRailIcon(float cx, float cy, int which, int color) {
        switch (which) {
            case 0: {
                RenderUtil.drawRoundedRectOutline(cx - 6.5F, cy - 0.5F, 13.0F, 9.5F, 2.0F, 1.7F,
                        color, false, false, true, true);
                line(cx - 8.2F, cy - 0.6F, cx, cy - 8.2F, 1.7F, color);
                line(cx, cy - 8.2F, cx + 8.2F, cy - 0.6F, 1.7F, color);
                rect(cx - 1.4F, cy + 3.6F, cx + 1.4F, cy + 8.6F, color);
                break;
            }
            case 1: {
                float s = 6.6F;
                float g = 2.0F;
                RenderUtil.drawRoundedRectOutline(cx - s - g * 0.5F, cy - s - g * 0.5F, s, s, 1.8F, 1.6F,
                        color, true, true, true, true);
                RenderUtil.drawRoundedRectOutline(cx + g * 0.5F, cy - s - g * 0.5F, s, s, 1.8F, 1.6F,
                        color, true, true, true, true);
                RenderUtil.drawRoundedRectOutline(cx - s - g * 0.5F, cy + g * 0.5F, s, s, 1.8F, 1.6F,
                        color, true, true, true, true);
                RenderUtil.drawRoundedRectOutline(cx + g * 0.5F, cy + g * 0.5F, s, s, 1.8F, 1.6F,
                        color, true, true, true, true);
                break;
            }
            case 2: {
                float[] knob = {cx - 2.5F, cx + 3.0F, cx - 4.0F};
                for (int r = 0; r < 3; r++) {
                    float ly = cy - 6.0F + r * 6.0F;
                    line(cx - 8.0F, ly, cx + 8.0F, ly, 1.5F, color);
                    dot(knob[r], ly, 2.4D, color);
                }
                break;
            }
            default: {
                this.gearGlyph(cx, cy, 6.2F, color);
                break;
            }
        }
    }

    /** 齿轮：外环 + 8 齿 + 内孔。左栏和卡片右下角共用同一套画法。 */
    private void gearGlyph(float cx, float cy, float r, int color) {
        this.ring(cx, cy, r, 1.7F, color);
        GlStateManager.disableTexture2D();
        try {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2.0 * i / 8.0;
                RenderUtil.drawLine(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r,
                        cx + (float) Math.cos(a) * (r + 2.7F), cy + (float) Math.sin(a) * (r + 2.7F),
                        2.1F, color);
            }
        } finally {
            GlStateManager.enableTexture2D();
        }
        this.ring(cx, cy, Math.max(1.8F, r * 0.34F), 1.5F, color);
    }

    /** 描边圆环：用短线段拼，比画实心再抠洞稳。 */
    private void ring(float cx, float cy, float r, float thickness, int color) {
        int seg = 28;
        GlStateManager.disableTexture2D();
        try {
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2.0 * i / seg;
                double a1 = Math.PI * 2.0 * (i + 1) / seg;
                RenderUtil.drawLine(cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r,
                        cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, thickness, color);
            }
        } finally {
            GlStateManager.enableTexture2D();
        }
    }

    private void drawCloseButton(int accent) {
        float cx = closeCX();
        float cy = closeCY();
        int bg = this.hoverClose ? new Color(255, 255, 255, 244).getRGB()
                : new Color(226, 230, 238, 224).getRGB();
        dot(cx, cy, 11.0D, bg);
        RenderUtil.drawRoundedRectOutline(cx - 11.0F, cy - 11.0F, 22.0F, 22.0F, 11.0F, 1.2F,
                new Color(255, 255, 255, 246).getRGB(), true, true, true, true);
        int color = this.hoverClose ? accent : ICON;
        line(cx - 3.2F, cy - 3.2F, cx + 3.2F, cy + 3.2F, 1.8F, color);
        line(cx + 3.2F, cy - 3.2F, cx - 3.2F, cy + 3.2F, 1.8F, color);
    }

    /** 点击速度：左右 CPS + 2 秒历史柱状图。 */
    private void drawCpsCard(int accent) {
        float x = contentX();
        float y = cpsY();
        float w = contentW();

        this.softShadow(x, y, w, CPS_H, 14.0F, 46, 4.0F);
        this.lightGlass(x, y, w, CPS_H, 14.0F, 198, 0.85F);
        RenderUtil.drawRoundedRectOutline(x, y, w, CPS_H, 14.0F, 1.0F,
                new Color(255, 255, 255, 238).getRGB(), true, true, true, true);

        text(Lang.t("Click speed"), x + 18.0F, y + 12.0F, 1.15F, INK);
        textRight(Lang.t("Click here to test"), x + w - 18.0F, y + 13.0F, 18.0F, 0.82F, INK_FAINT);

        float colW = w / 3.4F;
        this.drawCpsColumn(x + colW * 0.6F, y + 34.0F, "LMB", CpsTracker.leftCps(), accent);
        this.drawCpsColumn(x + colW * 1.6F, y + 34.0F, "RMB", CpsTracker.rightCps(), accent);
        this.drawHistory(x + colW * 2.25F, y + 38.0F, w - colW * 2.25F - 20.0F, 40.0F, accent);
    }

    private void drawCpsColumn(float centerX, float top, String label, int cps, int accent) {
        int color = cps > 0 ? accent : INK;
        textCentered(String.valueOf(cps), centerX, top, 30.0F, 2.5F, color);
        textCentered(label, centerX, top + 30.0F, 14.0F, 0.82F, INK_FAINT);
    }

    private void drawHistory(float x, float y, float w, float h, int accent) {
        int[] left = CpsTracker.history(true, HISTORY_BUCKETS, HISTORY_BUCKET_MS);
        int[] right = CpsTracker.history(false, HISTORY_BUCKETS, HISTORY_BUCKET_MS);
        int peak = 1;
        for (int i = 0; i < left.length; i++) {
            peak = Math.max(peak, Math.max(left[i], right[i]));
        }
        float slot = w / HISTORY_BUCKETS;
        float barW = Math.max(1.3F, slot - 0.7F);
        for (int i = 0; i < HISTORY_BUCKETS; i++) {
            float bx = x + i * slot;
            int l = left[i];
            int r = right[i];
            if (l == 0 && r == 0) {
                RenderUtil.drawRoundedRect(bx, y + h - 1.3F, barW, 1.3F, 0.65F,
                        new Color(30, 32, 38, 28).getRGB());
                continue;
            }
            float lh = Math.max(2.0F, h * Math.min(1.0F, l / (float) peak));
            float rh = Math.max(2.0F, h * Math.min(1.0F, r / (float) peak));
            RenderUtil.drawRoundedRect(bx, y + h - lh, barW * 0.5F, lh, 0.65F,
                    new Color((accent >> 16) & 255, (accent >> 8) & 255, accent & 255, 240).getRGB());
            RenderUtil.drawRoundedRect(bx + barW * 0.5F, y + h - rh, barW * 0.5F, rh, 0.65F,
                    new Color(120, 124, 132, 180).getRGB());
        }
    }

    /** 一张卡：图标、名字、启用/关闭胶囊、右下齿轮。 */
    private void drawCard(int index, int accent) {
        Card card = this.cards.get(index);
        float x = this.cardX(index);
        float y = this.cardY(index);
        float w = this.cardW();
        boolean on = card.module.isEnabled();

        boolean hovered = this.cardAt(this.mouseDX, this.mouseDY) == index;
        float hoverT = hovered ? this.hoverAmount : 0.0F;

        // 按下反馈：绕卡片中心缩到 0.97。
        float s = 1.0F - 0.03F * card.press;
        float cx = x + w * 0.5F;
        float cy = y + CARD_H * 0.5F;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(cx, cy, 0.0F);
            GL11.glScalef(s, s, 1.0F);
            GL11.glTranslatef(-cx, -cy, 0.0F);

            this.softShadow(x, y, w, CARD_H, 12.0F, (int) (34 + 20 * hoverT), 4.0F);
            this.lightGlass(x, y, w, CARD_H, 12.0F,
                    (int) (190 + 30 * hoverT), 0.86F + 0.14F * hoverT);
            RenderUtil.drawRoundedRectOutline(x, y, w, CARD_H, 12.0F, 1.0F,
                    new Color(255, 255, 255, (int) (212 + 34 * hoverT)).getRGB(),
                    true, true, true, true);

            // 上方图标块：白底 + 彩色图标。
            // 之前是彩色图标画在彩色底上，同色叠同色等于没有图标。
            float chip = 54.0F;
            float chipX = cx - chip * 0.5F;
            float chipY = y + 16.0F;
            int tint = on ? accent : ICON;
            RenderUtil.drawRoundedRect(chipX, chipY, chip, chip, 14.0F,
                    new Color(255, 255, 255, on ? 234 : 202).getRGB());
            RenderUtil.drawRoundedRectOutline(chipX, chipY, chip, chip, 14.0F, 1.2F,
                    new Color(255, 255, 255, 250).getRGB(), true, true, true, true);
            this.drawCardIcon(card.icon, cx, chipY + chip * 0.5F, tint);

            // 名字
            String label = Lang.t(card.module.getName(), card.module.getName());
            float scale = 0.95F;
            float maxW = w - 18.0F;
            if (FONT.width(label, scale) > maxW) {
                scale = Math.max(0.62F, scale * maxW / FONT.width(label, scale));
            }
            textCentered(label, cx, chipY + chip + 8.0F, 18.0F, scale, on ? INK : INK_DIM);

            // 左下启用/关闭胶囊
            this.drawPill(index, accent, on, card.knob);

            // 右下齿轮
            this.drawCardGear(index, accent, card.press);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** 启用/关闭胶囊：整块可点，旋钮走 spring。 */
    private void drawPill(int index, int accent, boolean on, float knob) {
        float x = this.pillX(index);
        float y = this.pillY(index);
        float w = this.pillW();
        float h = this.pillH();

        this.drawToggle(x, y, w, h, knob, on,
                this.insidePill(index, this.mouseDX, this.mouseDY));

        // 文字放旋钮的另一侧，两边都不压。
        String state = on ? Lang.t("ON") : Lang.t("OFF");
        float tw = FONT.width(state, 0.86F);
        float labelX = on ? (x + w - 10.0F - tw) : (x + 10.0F);
        textInRow(state, labelX, y, h, 0.86F, on ? INK : INK_DIM);
    }

    private void drawCardGear(int index, int accent, float press) {
        float cx = this.gearCX(index);
        float cy = this.gearCY(index);
        boolean hover = this.insideGear(index, this.mouseDX, this.mouseDY)
                && this.cardAt(this.mouseDX, this.mouseDY) == index;
        float s = 1.0F - 0.1F * press;

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(cx, cy, 0.0F);
            GL11.glScalef(s, s, 1.0F);
            GL11.glTranslatef(-cx, -cy, 0.0F);

            int bg = hover ? new Color(255, 255, 255, 250).getRGB()
                    : new Color(236, 239, 245, 244).getRGB();
            dot(cx, cy, GEAR_R, bg);
            RenderUtil.drawRoundedRectOutline(cx - GEAR_R, cy - GEAR_R, GEAR_R * 2.0F, GEAR_R * 2.0F,
                    GEAR_R, 1.2F, new Color(255, 255, 255, 250).getRGB(), true, true, true, true);
            this.gearGlyph(cx, cy, 5.4F, hover ? accent : ICON);
        } finally {
            GL11.glPopMatrix();
        }
    }

    // ------------------------------------------------------------ 卡片图标

    /**
     * 卡片图标：全部线框，线宽 1.6–2.0，尺寸控制在 30px 见方内。
     * 这样缩到 54px 的图标块里也不会糊。
     * <p>
     * 整段只开关一次纹理：一个图标要画几十条线，
     * 每条线都单独 disable/enable 会把这一帧的 GL 状态切换次数翻几倍。
     */
    private void drawCardIcon(Icon icon, float cx, float cy, int color) {
        GlStateManager.disableTexture2D();
        try {
            this.drawCardIconInner(icon, cx, cy, color);
        } finally {
            GlStateManager.enableTexture2D();
        }
    }

    private void drawCardIconInner(Icon icon, float cx, float cy, int color) {
        switch (icon) {
            case KEYBOARD: {
                float bw = 30.0F;
                float bh = 19.0F;
                RenderUtil.drawRoundedRectOutline(cx - bw * 0.5F, cy - bh * 0.5F, bw, bh, 4.0F, 1.7F,
                        color, true, true, true, true);
                float kw = 4.0F;
                float kh = 3.2F;
                for (int r = 0; r < 3; r++) {
                    int keys = r == 2 ? 3 : 4;
                    float total = keys * kw + (keys - 1) * 1.7F;
                    float kx = cx - total * 0.5F;
                    float ky = cy - 5.6F + r * 4.6F;
                    for (int i = 0; i < keys; i++) {
                        RenderUtil.drawRoundedRect(kx + i * (kw + 1.7F), ky, kw, kh, 1.0F, color);
                    }
                }
                break;
            }
            case SUN: {
                this.ring(cx, cy, 5.0F, 1.7F, color);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2.0 * i / 8.0;
                    line(cx + (float) Math.cos(a) * 7.0F, cy + (float) Math.sin(a) * 7.0F,
                            cx + (float) Math.cos(a) * 10.4F, cy + (float) Math.sin(a) * 10.4F, 1.7F, color);
                }
                break;
            }
            case ORE: {
                // 矿透：菱形矿石 + 内层刻面
                float r = 9.5F;
                line(cx, cy - r, cx + r, cy, 1.7F, color);
                line(cx + r, cy, cx, cy + r, 1.7F, color);
                line(cx, cy + r, cx - r, cy, 1.7F, color);
                line(cx - r, cy, cx, cy - r, 1.7F, color);
                line(cx - 4.0F, cy - 3.0F, cx + 4.0F, cy - 3.0F, 1.4F, color);
                line(cx - 4.0F, cy - 3.0F, cx - 2.5F, cy + 3.5F, 1.4F, color);
                line(cx + 4.0F, cy - 3.0F, cx + 2.5F, cy + 3.5F, 1.4F, color);
                break;
            }
            case BOXES: {
                // ESP：三层斜叠的方框，代表「穿透看到的实体轮廓」
                for (int i = 2; i >= 0; i--) {
                    float o = i * 3.0F;
                    RenderUtil.drawRoundedRectOutline(cx - 9.0F + o, cy - 8.0F + o * 0.6F,
                            14.0F, 12.0F, 2.0F, 1.5F, color, true, true, true, true);
                }
                // 每层四个角各补一小段，方框叠起来才不像普通方块
                line(cx - 9.0F, cy + 6.0F, cx - 9.0F, cy + 9.0F, 1.5F, color);
                line(cx - 9.0F, cy + 9.0F, cx - 6.0F, cy + 9.0F, 1.5F, color);
                break;
            }
            case CROSSHAIR: {
                this.ring(cx, cy, 7.4F, 1.7F, color);
                line(cx, cy - 12.0F, cx, cy - 5.0F, 1.7F, color);
                line(cx, cy + 5.0F, cx, cy + 12.0F, 1.7F, color);
                line(cx - 12.0F, cy, cx - 5.0F, cy, 1.7F, color);
                line(cx + 5.0F, cy, cx + 12.0F, cy, 1.7F, color);
                dot(cx, cy, 1.8D, color);
                break;
            }
            case CAMERA: {
                // 无受伤镜头：机身 + 镜头 + 斜杠
                RenderUtil.drawRoundedRectOutline(cx - 11.0F, cy - 6.0F, 22.0F, 13.0F, 3.0F, 1.7F,
                        color, true, true, true, true);
                this.ring(cx, cy + 0.5F, 3.6F, 1.6F, color);
                rect(cx - 4.0F, cy - 9.0F, cx + 4.0F, cy - 6.0F, color);
                line(cx - 10.0F, cy + 9.5F, cx + 10.0F, cy - 9.5F, 1.9F, color);
                break;
            }
            case LAYERS: {
                // HUD：三层堆叠
                float[] off = {-7.0F, 0.0F, 7.0F};
                for (int i = 0; i < 3; i++) {
                    float yy = cy + off[i];
                    line(cx - 9.5F, yy + 2.4F, cx, yy - 2.0F, 1.7F, color);
                    line(cx, yy - 2.0F, cx + 9.5F, yy + 2.4F, 1.7F, color);
                }
                break;
            }
            case SPARK: {
                // 命中粒子：中心点 + 四向短线
                dot(cx, cy, 2.2D, color);
                float[] lens = {10.0F, 6.0F};
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2.0 * i / 8.0;
                    float r0 = 4.6F;
                    float r1 = (i % 2 == 0) ? lens[0] : lens[1];
                    line(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0,
                            cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, 1.7F, color);
                }
                break;
            }
            case TAG: {
                // 伤害标签：标签牌 + 孔
                RenderUtil.drawRoundedRectOutline(cx - 10.5F, cy - 6.5F, 21.0F, 13.0F, 3.0F, 1.7F,
                        color, true, true, true, true);
                this.ring(cx - 6.5F, cy, 1.8F, 1.5F, color);
                line(cx - 2.5F, cy - 2.6F, cx + 7.0F, cy - 2.6F, 1.5F, color);
                line(cx - 2.5F, cy + 1.0F, cx + 4.0F, cy + 1.0F, 1.5F, color);
                break;
            }
            case DROP: {
                // 受伤染色：水滴
                line(cx, cy - 10.0F, cx + 7.0F, cy + 1.5F, 1.7F, color);
                line(cx, cy - 10.0F, cx - 7.0F, cy + 1.5F, 1.7F, color);
                this.ring(cx, cy + 2.5F, 6.2F, 1.7F, color);
                break;
            }
            case EYE: {
                // 自由视角：眼形 + 瞳孔
                line(cx - 11.0F, cy, cx - 6.0F, cy - 5.4F, 1.7F, color);
                line(cx - 6.0F, cy - 5.4F, cx + 6.0F, cy - 5.4F, 1.7F, color);
                line(cx + 6.0F, cy - 5.4F, cx + 11.0F, cy, 1.7F, color);
                line(cx + 11.0F, cy, cx + 6.0F, cy + 5.4F, 1.7F, color);
                line(cx + 6.0F, cy + 5.4F, cx - 6.0F, cy + 5.4F, 1.7F, color);
                line(cx - 6.0F, cy + 5.4F, cx - 11.0F, cy, 1.7F, color);
                this.ring(cx, cy, 3.4F, 1.6F, color);
                break;
            }
            case CUBE: {
                // 物品物理：等轴立方体
                float r = 7.0F;
                float up = 5.6F;
                line(cx, cy - r - up, cx + r, cy - up, 1.7F, color);
                line(cx + r, cy - up, cx + r, cy + up, 1.7F, color);
                line(cx + r, cy + up, cx, cy + r + up, 1.7F, color);
                line(cx, cy + r + up, cx - r, cy + up, 1.7F, color);
                line(cx - r, cy + up, cx - r, cy - up, 1.7F, color);
                line(cx - r, cy - up, cx, cy - r - up, 1.7F, color);
                line(cx - r, cy - up, cx, cy - up + 1.4F, 1.4F, color);
                line(cx + r, cy - up, cx, cy - up + 1.4F, 1.4F, color);
                line(cx, cy - up + 1.4F, cx, cy + r + up, 1.4F, color);
                break;
            }
            case FLASK: {
                // 药水：瓶身 + 瓶颈 + 液面
                RenderUtil.drawRoundedRectOutline(cx - 7.0F, cy - 1.0F, 14.0F, 11.0F, 3.0F, 1.7F,
                        color, true, true, true, true);
                line(cx - 3.0F, cy - 1.0F, cx - 3.0F, cy - 7.0F, 1.7F, color);
                line(cx + 3.0F, cy - 1.0F, cx + 3.0F, cy - 7.0F, 1.7F, color);
                line(cx - 4.4F, cy - 7.0F, cx + 4.4F, cy - 7.0F, 1.7F, color);
                line(cx - 5.4F, cy + 4.2F, cx + 5.4F, cy + 4.2F, 1.5F, color);
                break;
            }
            case BOMB: {
                // TNT 计时：圆 + 引线
                this.ring(cx - 1.0F, cy + 2.0F, 7.4F, 1.7F, color);
                line(cx + 3.4F, cy - 3.4F, cx + 7.0F, cy - 8.0F, 1.7F, color);
                line(cx + 7.0F, cy - 8.0F, cx + 10.5F, cy - 6.4F, 1.7F, color);
                rect(cx + 8.6F, cy - 9.6F, cx + 12.0F, cy - 6.4F, color);
                break;
            }
            case TEXT: {
                // 水印：文本框 + 三条字线
                RenderUtil.drawRoundedRectOutline(cx - 11.0F, cy - 8.0F, 22.0F, 16.0F, 2.6F, 1.7F,
                        color, true, true, true, true);
                line(cx - 7.0F, cy - 3.4F, cx + 7.0F, cy - 3.4F, 1.5F, color);
                line(cx - 7.0F, cy + 0.4F, cx + 3.0F, cy + 0.4F, 1.5F, color);
                line(cx - 7.0F, cy + 4.2F, cx + 5.0F, cy + 4.2F, 1.5F, color);
                break;
            }
            default: {
                // 音乐：八分音符
                dot(cx - 4.0F, cy + 6.0F, 3.6D, color);
                line(cx - 0.6F, cy + 6.0F, cx - 0.6F, cy - 8.5F, 1.8F, color);
                line(cx - 0.6F, cy - 8.5F, cx + 8.0F, cy - 6.0F, 1.8F, color);
                line(cx + 8.0F, cy - 6.0F, cx + 8.0F, cy + 3.4F, 1.8F, color);
                dot(cx + 4.4F, cy + 3.4F, 3.6D, color);
                break;
            }
        }
    }

    // ------------------------------------------------------------ 设置页

    private void drawSettings(int accent, float t) {
        float ease = easeOut(t);
        float slide = (1.0F - ease) * 14.0F;

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(0.0F, slide, 0.0F);

            String title = this.settingCard >= 0 && this.settingCard < this.cards.size()
                    ? Lang.t(this.cards.get(this.settingCard).module.getName())
                    : Lang.t("Settings");
            text(title, contentX() + 34.0F, 12.0F, 1.5F, INK);
            text(Lang.t("params"), contentX() + 34.0F, 36.0F, 1.0F, INK_DIM);

            int arrow = this.hoverBack ? accent : ICON;
            dot(backCX(), backCY(), 11.0D,
                    new Color(226, 230, 238, this.hoverBack ? 244 : 224).getRGB());
            RenderUtil.drawRoundedRectOutline(backCX() - 11.0F, backCY() - 11.0F, 22.0F, 22.0F, 11.0F, 1.2F,
                    new Color(255, 255, 255, 246).getRGB(), true, true, true, true);
            line(backCX() + 4.0F, backCY() - 5.2F, backCX() - 3.6F, backCY(), 1.9F, arrow);
            line(backCX() - 3.6F, backCY(), backCX() + 4.0F, backCY() + 5.2F, 1.9F, arrow);

            if (this.settings.isEmpty()) {
                text(Lang.t("No settings"), this.settingX(), this.settingTop() + 8.0F, 0.62F, INK_FAINT);
                return;
            }

            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            try {
                this.applyScissor(this.settingX() - 2.0F, this.settingTop() - 2.0F,
                        this.settingW() + 4.0F, designH() - this.settingTop() - PAD + 4.0F);
                for (int i = 0; i < this.settings.size(); i++) {
                    float y = this.settingY(i);
                    if (y + this.settingRowH() < this.settingTop()
                            || y > designH() - PAD) {
                        continue;
                    }
                    this.drawSetting(i, accent);
                }
            } finally {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }

            this.drawSettingsScrollBar(accent);
            // ESP 参数页右侧的实时预览：史蒂夫身上直接套当前模式的效果。
            this.drawEspPreview();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void drawSettingsScrollBar(int accent) {
        float max = this.settingsMaxScroll();
        if (max <= 0.5F) {
            return;
        }
        float trackX = PANEL_W - 8.0F;
        float trackY = this.settingTop();
        float trackH = designH() - this.settingTop() - PAD;
        float contentH = this.settings.size() * this.settingRowH() + 8.0F;
        float barH = Math.max(28.0F, trackH * (trackH / contentH));
        float barY = trackY + (trackH - barH) * (this.scroll / max);

        RenderUtil.drawRoundedRect(trackX, trackY, 3.0F, trackH, 1.5F,
                new Color(30, 32, 38, 22).getRGB());
        RenderUtil.drawRoundedRect(trackX, barY, 3.0F, barH, 1.5F,
                new Color((accent >> 16) & 255, (accent >> 8) & 255, accent & 255, 150).getRGB());
    }

    // ------------------------------------------------------------ ESP 预览

    /**
     * ESP 参数页右侧的实时预览。
     * <p>
     * 这里把 ESP 的「模式」和「颜色」两个属性直接读出来，套到一个用方块拼出来的
     * 史蒂夫身上：2D 是双层直角描边、圆角 2D 是双圈圆角、描边是外发光、
     * 3D 是等距立体框、假角是四角括号、假 2D 是上下两条横线。
     * 血量条按 health-bar 的值画在框左侧。
     */
    private void drawEspPreview() {
        if (!this.espPreviewActive()) {
            return;
        }
        ESP esp = (ESP) this.cards.get(this.settingCard).module;

        float x = this.espPreviewX();
        float y = this.settingTop();
        float w = ESP_PREVIEW_W;
        float h = designH() - this.settingTop() - PAD;

        this.softShadow(x, y, w, h, 14.0F, 34, 4.0F);
        this.lightGlass(x, y, w, h, 14.0F, 208, 0.9F);
        RenderUtil.drawRoundedRectOutline(x, y, w, h, 14.0F, 1.0F,
                new Color(255, 255, 255, 234).getRGB(), true, true, true, true);

        textCentered(Lang.t("Preview"), x + w * 0.5F, y + 8.0F, 20.0F, 0.86F, INK_DIM);

        int mode = esp.mode.getValue();
        int healthBar = esp.healthBar.getValue();
        Color color = this.espPreviewColor(esp);

        // 深色舞台：ESP 默认是白色描边，画在浅色玻璃上会看不见。
        float stageX = x + 12.0F;
        float stageY = y + 32.0F;
        float stageW = w - 24.0F;
        float stageH = h - 32.0F - 66.0F;
        RenderUtil.drawRoundedRect(stageX, stageY, stageW, stageH, 10.0F,
                new Color(30, 33, 41, 240).getRGB());
        // 地台：下半部分压暗一点，模型站上去才有落地感。
        RenderUtil.drawRoundedRect(stageX, stageY + stageH * 0.62F, stageW, stageH * 0.38F,
                10.0F, new Color(20, 22, 28, 110).getRGB());

        float cx = x + w * 0.5F;
        float groundY = stageY + stageH * 0.5F + stageH * 0.34F;
        float scale = Math.min(6.0F, stageH / 42.0F);

        // 地面投影
        float shadowW = 13.0F * scale;
        RenderUtil.drawRoundedRect(cx - shadowW * 0.5F, groundY - 2.0F,
                shadowW, 4.5F, 2.2F, new Color(0, 0, 0, 90).getRGB());

        float[] bbox = this.espModelBounds(cx, groundY, scale);

        // 整个预览区都关深度测试和背面剔除：2.5D 的层叠完全靠自己算的绘制顺序，
        // 开着深度缓冲 / 剔除会让后画的东西随机消失。
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        try {
            if (mode == 3) {
                // 描边：先铺一圈贴着身体轮廓的实色剪影，再把模型画上去，
                // 露出来的就是一圈很细的光边，不是方框。
                this.espDrawModel(cx, groundY, scale, 0.22F,
                        new Color(color.getRed(), color.getGreen(), color.getBlue(), 255).getRGB());
            }

            this.espDrawModel(cx, groundY, scale, 0.0F, 0);

            this.drawEspOverlay(mode, color, bbox[0], bbox[1], bbox[2], bbox[3]);
            if (healthBar != 0) {
                this.drawEspHealthBar(healthBar, bbox[0], bbox[1], bbox[3]);
            }
        } finally {
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
        if (this.espDragging) {
            textCentered(Lang.t("Drag to rotate"), cx, groundY + 10.0F, 14.0F, 0.7F,
                    new Color(255, 255, 255, 150).getRGB());
        }

        String modeName = Lang.t(esp.mode.getModeString(), esp.mode.getModeString());
        String colorName = Lang.t(esp.color.getModeString(), esp.color.getModeString());
        float labelY = y + h - 54.0F;
        textCentered(modeName, x + w * 0.5F, labelY, 20.0F, 0.92F, INK);

        // 颜色本身也用一个小圆点标出来，避免白/浅色看不出区别。
        float dotR = 4.0F;
        float nameW = FONT.width(colorName, 0.8F);
        float dotX = x + w * 0.5F - (nameW + dotR * 2.0F + 5.0F) * 0.5F + dotR;
        float dotY = labelY + 40.0F;
        RenderUtil.drawRoundedRect(dotX - dotR - 1.0F, dotY - dotR - 1.0F,
                dotR * 2.0F + 2.0F, dotR * 2.0F + 2.0F, dotR + 1.0F,
                new Color(255, 255, 255, 210).getRGB());
        RenderUtil.drawRoundedRect(dotX - dotR, dotY - dotR, dotR * 2.0F, dotR * 2.0F,
                dotR, 0xFF000000 | (color.getRGB() & 0xFFFFFF));
        textInRow(colorName, dotX + dotR + 5.0F, dotY - 8.0F, 16.0F, 0.8F, INK_DIM);
    }

    /** 预览用的取色：默认白、队伍蓝、HUD 跟随 HUD 渐变色。 */
    private Color espPreviewColor(ESP esp) {
        int index = esp.color.getValue();
        if (index == 1) {
            return new Color(86, 132, 255);
        }
        if (index == 2 && Poorcatgirl.moduleManager != null) {
            Module hud = Poorcatgirl.moduleManager.modules.get(HUD.class);
            if (hud instanceof HUD) {
                return ((HUD) hud).getColor(System.currentTimeMillis());
            }
        }
        return new Color(255, 255, 255);
    }

    // ---- 3D 模型：自己算旋转 + 透视投影，不依赖 GL 的 3D 管线 ----

    private float espCx;
    private float espGroundY;
    private float espScale;
    private float espCosYaw;
    private float espSinYaw;
    private float espCosPitch;
    private float espSinPitch;

    /** 一个要画的四边形：depth 用来排序，p 是 4 个屏幕点。 */
    private static final class EspFace {
        private float depth;
        private final float[] p = new float[8];
        private int color;
    }

    /** 把模型坐标转到屏幕坐标：绕竖轴 yaw、横轴 pitch 旋转，再做弱透视。 */
    private float[] espProject(float mx, float my, float mz) {
        float yc = my - 16.0F;
        float rx = mx * this.espCosYaw + mz * this.espSinYaw;
        float rz = -mx * this.espSinYaw + mz * this.espCosYaw;
        float ry = yc * this.espCosPitch - rz * this.espSinPitch;
        float rz2 = yc * this.espSinPitch + rz * this.espCosPitch;
        float persp = 300.0F / (300.0F + (16.0F - rz2));
        return new float[]{
                this.espCx + rx * this.espScale * persp,
                this.espGroundY - (ry + 16.0F) * this.espScale * persp,
                rz2
        };
    }

    private void espQuad(float[] p, int color) {
        if (((color >>> 24) & 255) == 0) {
            return;
        }
        RenderUtil.setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < 4; i++) {
            GL11.glVertex2f(p[i * 2], p[i * 2 + 1]);
        }
        GL11.glEnd();
    }

    private static int espShade(int rgb, float f) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 255) * f));
        int g = Math.min(255, Math.round(((rgb >> 8) & 255) * f));
        int b = Math.min(255, Math.round((rgb & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * 盒子朝向相机的三个面才画。
     * <p>
     * 之前是六个面全画、只靠深度排序，但同一个盒子的顶面 / 底面 / 侧面
     * 到相机的平均距离几乎一样（都跨整个厚度），排序会退化，顶面和侧面
     * 盖住正面，看起来就是一张扁平色块。凸盒子只要画可见面就不会互相遮挡。
     */
    private void espBox(java.util.List<EspFace> out,
                        float x0, float y0, float z0, float x1, float y1, float z1,
                        float inflate, int top, int side, int front, int back, int bottom,
                        boolean solid) {
        x0 -= inflate; y0 -= inflate; z0 -= inflate;
        x1 += inflate; y1 += inflate; z1 += inflate;

        // 顶面 +Y
        if (solid || this.espFaceVisible(0.0F, 1.0F, 0.0F)) {
            this.espAddFace(out, solid, espShade(top, 1.0F),
                    x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        }
        // 底面 -Y
        if (solid || this.espFaceVisible(0.0F, -1.0F, 0.0F)) {
            this.espAddFace(out, solid, espShade(bottom, 0.62F),
                    x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        }
        // 正面 +Z
        if (solid || this.espFaceVisible(0.0F, 0.0F, 1.0F)) {
            this.espAddFace(out, solid, espShade(front, 1.0F),
                    x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1);
        }
        // 背面 -Z
        if (solid || this.espFaceVisible(0.0F, 0.0F, -1.0F)) {
            this.espAddFace(out, solid, espShade(back, 0.72F),
                    x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0);
        }
        // 左面 -X
        if (solid || this.espFaceVisible(-1.0F, 0.0F, 0.0F)) {
            this.espAddFace(out, solid, espShade(side, 0.84F),
                    x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0);
        }
        // 右面 +X
        if (solid || this.espFaceVisible(1.0F, 0.0F, 0.0F)) {
            this.espAddFace(out, solid, espShade(side, 0.92F),
                    x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1);
        }
    }

    /** 模型空间法线转到视空间后，z 分量为正就是朝向相机。 */
    private boolean espFaceVisible(float nx, float ny, float nz) {
        float rz = -nx * this.espSinYaw + nz * this.espCosYaw;
        float rz2 = ny * this.espSinPitch + rz * this.espCosPitch;
        return rz2 > 0.0F;
    }

    private void espAddFace(java.util.List<EspFace> out, boolean solid, int color,
                            float ax, float ay, float az, float bx, float by, float bz,
                            float cx2, float cy2, float cz, float dx, float dy, float dz) {
        EspFace f = new EspFace();
        float[] a = this.espProject(ax, ay, az);
        float[] b = this.espProject(bx, by, bz);
        float[] c = this.espProject(cx2, cy2, cz);
        float[] d = this.espProject(dx, dy, dz);
        f.p[0] = a[0]; f.p[1] = a[1];
        f.p[2] = b[0]; f.p[3] = b[1];
        f.p[4] = c[0]; f.p[5] = c[1];
        f.p[6] = d[0]; f.p[7] = d[1];
        f.depth = (a[2] + b[2] + c[2] + d[2]) * 0.25F;
        f.color = color;
        // 不做背面剔除：盒子是实心不透明的，按深度从远到近画就能正确遮挡。
        // 之前用屏幕绕向剔除，因为屏幕 Y 轴是反的，所有面都被当成背面剔光了。
        out.add(f);
    }

    private float espSignedArea(float[] p) {
        float s = 0.0F;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            s += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1];
        }
        return s * 0.5F;
    }

    /**
     * 画整个史蒂夫模型。
     * inflate 把整体放大一圈，solidColor 非 0 时画成单色实心剪影（描边模式用）。
     */
    private void espDrawModel(float cx, float groundY, float scale,
                              float inflate, int solidColor) {
        this.espCx = cx;
        this.espGroundY = groundY;
        this.espScale = scale;
        double yaw = Math.toRadians(this.espYaw);
        double pitch = Math.toRadians(this.espPitch);
        this.espCosYaw = (float) Math.cos(yaw);
        this.espSinYaw = (float) Math.sin(yaw);
        this.espCosPitch = (float) Math.cos(pitch);
        this.espSinPitch = (float) Math.sin(pitch);

        boolean solid = solidColor != 0;
        int hair = 0xFF2B1B10;
        int skin = 0xFFC68C66;
        int shirt = 0xFF00A0A0;
        int pants = 0xFF3E3E9C;
        int shoe = 0xFF4A4A4A;

        java.util.List<EspFace> faces = new ArrayList<EspFace>();
        if (solid) {
            this.espBox(faces, -4, 24, -4, 4, 32, 4, inflate, solidColor, solidColor,
                    solidColor, solidColor, solidColor, true);
            this.espBox(faces, -4, 12, -2, 4, 24, 2, inflate, solidColor, solidColor,
                    solidColor, solidColor, solidColor, true);
            this.espBox(faces, -8, 12, -2, -4, 24, 2, inflate, solidColor, solidColor,
                    solidColor, solidColor, solidColor, true);
            this.espBox(faces, 4, 12, -2, 8, 24, 2, inflate, solidColor, solidColor,
                    solidColor, solidColor, solidColor, true);
            this.espBox(faces, -4, 0, -2, 0, 12, 2, inflate, solidColor, solidColor,
                    solidColor, solidColor, solidColor, true);
            this.espBox(faces, 0, 0, -2, 4, 12, 2, inflate, solidColor, solidColor,
                    solidColor, solidColor, solidColor, true);
        } else {
            // 头：正面是脸，顶和后脑是头发，两侧是皮肤。
            this.espBox(faces, -4, 24, -4, 4, 32, 4, 0.0F, hair, skin, skin, hair, skin, false);
            // 身体
            this.espBox(faces, -4, 12, -2, 4, 24, 2, 0.0F, shirt, shirt, shirt, shirt, shirt, false);
            // 双臂
            this.espBox(faces, -8, 12, -2, -4, 24, 2, 0.0F, skin, skin, skin, skin, skin, false);
            this.espBox(faces, 4, 12, -2, 8, 24, 2, 0.0F, skin, skin, skin, skin, skin, false);
            // 双腿
            this.espBox(faces, -4, 0, -2, 0, 12, 2, 0.0F, pants, pants, pants, pants, pants, false);
            this.espBox(faces, 0, 0, -2, 4, 12, 2, 0.0F, pants, pants, pants, pants, pants, false);
            // 鞋：稍微外扩一点，避免和裤腿同一平面打架。
            this.espBox(faces, -4, 0, -2, 0, 2.5F, 2, 0.02F, shoe, shoe, shoe, shoe, shoe, false);
            this.espBox(faces, 0, 0, -2, 4, 2.5F, 2, 0.02F, shoe, shoe, shoe, shoe, shoe, false);
        }

        java.util.Collections.sort(faces, new java.util.Comparator<EspFace>() {
            @Override
            public int compare(EspFace a, EspFace b) {
                return Float.compare(a.depth, b.depth);
            }
        });

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        // 必须直接调 GL 关纹理：GlStateManager 的状态缓存可能和实际 GL 状态不一致，
        // 之前模型画出来全白就是纹理还在采样白图。
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glShadeModel(GL11.GL_FLAT);
        // 深度测试必须关掉：前面几层（毛玻璃 / 字体）留下过深度写入，
        // 不关的话先画的描边剪影会占住深度，紧随其后的彩色模型直接被丢弃，
        // 结果就是只剩一个白剪影或者一个空线框。
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        // 背面剔除必须关！RenderUtil.disableRenderState() 里会 enableCull()，
        // 界面上画过圆角矩形之后剔除就一直是开的。每个盒子只画朝向相机的 3 个面，
        // 从 GL 看绕向是反的，于是全部被剔掉，模型直接消失（只剩描边那层 6 面全画的剪影）。
        GL11.glDisable(GL11.GL_CULL_FACE);
        try {
            for (EspFace face : faces) {
                this.espQuad(face.p, face.color);
            }
            if (!solid) {
                this.espDrawFaceArt();
            }
        } finally {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GlStateManager.enableTexture2D();
        }
    }

    /** 脸部 8×8 像素画，只在正面朝向镜头时画，贴在 z=4.02 上。 */
    private void espDrawFaceArt() {
        // 正面法线转一下，背对镜头就不画。
        float nz = this.espCosYaw * this.espCosPitch;
        if (nz <= 0.05F) {
            return;
        }
        int hair = 0xFF2B1B10;
        int skin = 0xFFC68C66;
        int white = 0xFFF2F2F2;
        int eye = 0xFF2D3A8C;
        int mouth = 0xFF8C5A42;
        int[] px = new int[]{
                hair, hair, hair, hair, hair, hair, hair, hair,
                hair, hair, hair, hair, hair, hair, hair, hair,
                hair, skin, skin, skin, skin, skin, skin, hair,
                hair, skin, skin, skin, skin, skin, skin, hair,
                skin, white, eye, skin, skin, eye, white, skin,
                skin, skin, skin, skin, skin, skin, skin, skin,
                skin, skin, skin, mouth, mouth, skin, skin, skin,
                skin, skin, skin, skin, skin, skin, skin, skin
        };
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                float mx0 = -4.0F + col;
                float mx1 = mx0 + 1.0F;
                float my1 = 32.0F - row;
                float my0 = my1 - 1.0F;
                float[] a = this.espProject(mx0, my1, 4.02F);
                float[] b = this.espProject(mx1, my1, 4.02F);
                float[] c = this.espProject(mx1, my0, 4.02F);
                float[] d = this.espProject(mx0, my0, 4.02F);
                float[] q = new float[]{a[0], a[1], b[0], b[1], c[0], c[1], d[0], d[1]};
                this.espQuad(q, px[row * 8 + col]);
            }
        }
    }

    /** 模型在屏幕上占的矩形：给 2D 框类模式当外框用。 */
    private float[] espModelBounds(float cx, float groundY, float scale) {
        this.espCx = cx;
        this.espGroundY = groundY;
        this.espScale = scale;
        double yaw = Math.toRadians(this.espYaw);
        double pitch = Math.toRadians(this.espPitch);
        this.espCosYaw = (float) Math.cos(yaw);
        this.espSinYaw = (float) Math.sin(yaw);
        this.espCosPitch = (float) Math.cos(pitch);
        this.espSinPitch = (float) Math.sin(pitch);

        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            float mx = (i & 1) == 0 ? -8.0F : 8.0F;
            float my = (i & 2) == 0 ? 0.0F : 32.0F;
            float mz = (i & 4) == 0 ? -4.0F : 4.0F;
            float[] p = this.espProject(mx, my, mz);
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
        }
        return new float[]{minX, minY, maxX, maxY};
    }

    /** 3D 模式：绕着模型画一圈真正立体的线框盒，跟着鼠标一起转。 */
    private void espDrawWireBox(float cx, float groundY, float scale, Color color) {
        this.espCx = cx;
        this.espGroundY = groundY;
        this.espScale = scale;
        double yaw = Math.toRadians(this.espYaw);
        double pitch = Math.toRadians(this.espPitch);
        this.espCosYaw = (float) Math.cos(yaw);
        this.espSinYaw = (float) Math.sin(yaw);
        this.espCosPitch = (float) Math.cos(pitch);
        this.espSinPitch = (float) Math.sin(pitch);

        int rgb = 0xFF000000 | (color.getRGB() & 0xFFFFFF);
        int faint = 0x80000000 | (color.getRGB() & 0xFFFFFF);
        float[][] c = new float[8][];
        for (int i = 0; i < 8; i++) {
            float mx = (i & 1) == 0 ? -9.0F : 9.0F;
            float my = (i & 2) == 0 ? -1.0F : 33.0F;
            float mz = (i & 4) == 0 ? -5.0F : 5.0F;
            c[i] = this.espProject(mx, my, mz);
        }
        // 竖边
        line(c[0][0], c[0][1], c[2][0], c[2][1], 1.4F, rgb);
        line(c[1][0], c[1][1], c[3][0], c[3][1], 1.4F, rgb);
        line(c[4][0], c[4][1], c[6][0], c[6][1], 1.2F, faint);
        line(c[5][0], c[5][1], c[7][0], c[7][1], 1.2F, faint);
        // 上下圈
        line(c[2][0], c[2][1], c[3][0], c[3][1], 1.4F, rgb);
        line(c[3][0], c[3][1], c[7][0], c[7][1], 1.2F, faint);
        line(c[7][0], c[7][1], c[6][0], c[6][1], 1.2F, faint);
        line(c[6][0], c[6][1], c[2][0], c[2][1], 1.2F, faint);
        line(c[0][0], c[0][1], c[1][0], c[1][1], 1.2F, faint);
        line(c[1][0], c[1][1], c[5][0], c[5][1], 1.2F, faint);
        line(c[5][0], c[5][1], c[4][0], c[4][1], 1.2F, faint);
        line(c[4][0], c[4][1], c[0][0], c[0][1], 1.2F, faint);
    }

    private void drawEspOverlay(int mode, Color color, float x1, float y1, float x2, float y2) {
        int rgb = 0xFF000000 | (color.getRGB() & 0xFFFFFF);
        int shadow = ((color.getRGB() & 0xFCFCFC) >> 2) | 0xC0000000;
        float w = x2 - x1;
        float h = y2 - y1;

        switch (mode) {
            case 1: {
                // 2D：外层暗一点、内层纯色，双层直角描边。
                GlStateManager.disableTexture2D();
                try {
                    RenderUtil.drawOutlineRect(x1, y1, x2, y2, 3.0F, 0, shadow);
                    RenderUtil.drawOutlineRect(x1, y1, x2, y2, 1.5F, 0, rgb);
                } finally {
                    GlStateManager.enableTexture2D();
                }
                break;
            }
            case 6: {
                // 圆角 2D：两圈圆角描边 + 一圈纯色。
                float radius = Math.min(6.0F, Math.min(w, h) * 0.25F);
                RenderUtil.drawRoundedRectOutline(x1, y1, w, h, radius, 1.2F, 0x66000000,
                        true, true, true, true);
                RenderUtil.drawRoundedRectOutline(x1 + 1.0F, y1 + 1.0F, w - 2.0F, h - 2.0F,
                        Math.max(radius - 1.0F, 0.0F), 1.0F, 0x66000000, true, true, true, true);
                RenderUtil.drawRoundedRectOutline(x1 + 0.5F, y1 + 0.5F, w - 1.0F, h - 1.0F,
                        Math.max(radius - 0.5F, 0.0F), 1.4F, rgb, true, true, true, true);
                break;
            }
            case 2: {
                // 3D：真正立体的线框，跟着模型一起转。
                this.espDrawWireBox(this.espCx, this.espGroundY, this.espScale, color);
                break;
            }
            case 4: {
                // 假角：只画四个 L 形角。
                float len = Math.min(w, h) * 0.22F;
                line(x1, y1, x1 + len, y1, 2.0F, rgb);
                line(x1, y1, x1, y1 + len, 2.0F, rgb);
                line(x2, y1, x2 - len, y1, 2.0F, rgb);
                line(x2, y1, x2, y1 + len, 2.0F, rgb);
                line(x1, y2, x1 + len, y2, 2.0F, rgb);
                line(x1, y2, x1, y2 - len, 2.0F, rgb);
                line(x2, y2, x2 - len, y2, 2.0F, rgb);
                line(x2, y2, x2, y2 - len, 2.0F, rgb);
                break;
            }
            case 5: {
                // 假 2D：上下两条横线。
                line(x1, y1, x2, y1, 1.6F, rgb);
                line(x1, y2, x2, y2, 1.6F, rgb);
                break;
            }
            default:
                break;
        }
    }

    private void drawEspHealthBar(int kind, float x1, float y1, float y2) {
        float percent = 0.72F;
        Color health = new Color(
                Math.round(255.0F * (1.0F - percent) + 90.0F * percent),
                Math.round(90.0F * (1.0F - percent) + 210.0F * percent),
                Math.round(90.0F * (1.0F - percent) + 96.0F * percent));
        int bg = new Color(24, 26, 32, 150).getRGB();
        int fg = 0xFF000000 | (health.getRGB() & 0xFFFFFF);

        float barW = kind == 2 ? 5.0F : 3.0F;
        float bx = x1 - 6.0F - barW;
        float fullH = y2 - y1;
        RenderUtil.drawRoundedRect(bx - 1.0F, y1 - 1.0F, barW + 2.0F, fullH + 2.0F, 2.0F, bg);
        RenderUtil.drawRoundedRect(bx, y2 - fullH * percent, barW, fullH * percent, 1.5F, fg);
    }

    private void drawSetting(int index, int accent) {
        Setting setting = this.settings.get(index);
        float x = this.settingX();
        float y = this.settingY(index);
        float w = this.settingW();
        float h = this.settingRowH();
        boolean hover = this.hoverSetting == index;
        boolean pressed = this.pressSetting == index;

        if (hover) {
            RenderUtil.drawRoundedRect(x - 4.0F, y + 1.0F, w + 8.0F, h - 5.0F, 8.0F,
                    new Color(255, 255, 255, pressed ? 214 : 170).getRGB());
        }

        String label = Lang.t(setting.property.getName(), setting.property.getName());

        if (setting.property instanceof BooleanProperty) {
            boolean on = Boolean.TRUE.equals(setting.property.getValue());
            // 胶囊在左，小圆点靠右为开、靠左为关。
            float sw = 44.0F;
            float sh = 22.0F;
            float sx = x + 4.0F;
            float sy = y + (h - sh) * 0.5F;
            this.drawToggle(sx, sy, sw, sh, setting.knob, on, hover);
            textInRow(label, sx + sw + 12.0F, y, h, 0.9F, on ? INK : INK_DIM);
            return;
        }

        // 数值 / 模式：左边名字，右边值 + 加减
        textInRow(label, x + 4.0F, y, h, 0.9F, INK_DIM);

        if (setting.property instanceof ColorProperty) {
            // 颜色：值旁边直接摆一块颜色，点它开取色面板。
            int rgb = ((Number) setting.property.getValue()).intValue() & 0xFFFFFF;
            float sw = 22.0F;
            float sh = 14.0F;
            float swx = x + w - sw - 8.0F;
            float swy = y + (h - sh) * 0.5F;
            boolean swHover = this.swatchHit(index, this.mouseDX, this.mouseDY);
            RenderUtil.drawRoundedRect(swx, swy, sw, sh, 4.0F, 0xFF000000 | rgb);
            RenderUtil.drawRoundedRectOutline(swx, swy, sw, sh, 4.0F, swHover ? 1.6F : 1.0F,
                    new Color(255, 255, 255, 246).getRGB(), true, true, true, true);
            float tw = FONT.width(String.format("#%06X", rgb), 0.86F);
            textInRow(String.format("#%06X", rgb), swx - 10.0F - tw, y, h, 0.86F, INK);
            return;
        }

        String value = setting.display();
        float valueW = FONT.width(value, 0.9F);
        float valueX = x + w - valueW - 52.0F;
        textInRow(value, valueX, y, h, 0.9F, INK);

        float top = y + (h - 16.0F) * 0.5F;
        this.drawStepButton(valueX + valueW + 10.0F, top, false, accent, setting.minusHover);
        this.drawStepButton(valueX + valueW + 32.0F, top, true, accent, setting.plusHover);
    }

    /**
     * 统一开关：一条胶囊 + 一个小圆点。
     * 圆点靠右是开、靠左是关，knob 走 spring 所以切换时是滑过去的。
     * <p>
     * 圆点用「半径 = 半宽的圆角矩形」画，不用 fillCircle：
     * 三角扇在这套 GL 状态下会被吃掉，画出来是空的。
     */
    private void drawToggle(float x, float y, float w, float h, float knob, boolean on, boolean hover) {
        int bg = on
                ? new Color(30, 32, 38, 46).getRGB()
                : new Color(126, 130, 140, 54).getRGB();
        RenderUtil.drawRoundedRect(x, y, w, h, h * 0.5F, bg);
        RenderUtil.drawRoundedRectOutline(x, y, w, h, h * 0.5F, 1.0F,
                new Color(255, 255, 255, hover ? 226 : (on ? 200 : 160)).getRGB(),
                true, true, true, true);

        float d = h - 6.0F;
        float kx = x + 3.0F + clamp01(knob) * (w - d - 6.0F);
        float ky = y + 3.0F;
        // 开的圆点是黑的，关的圆点是白的，一眼就能分。
        int knobColor = on ? new Color(26, 28, 34, 250).getRGB() : Color.WHITE.getRGB();
        RenderUtil.drawRoundedRect(kx, ky, d, d, d * 0.5F, knobColor);
        // 白圆点补一圈极淡的描边，不然在浅灰胶囊上会糊在一起。
        if (!on) {
            RenderUtil.drawRoundedRectOutline(kx, ky, d, d, d * 0.5F, 1.0F,
                    new Color(150, 155, 165, 90).getRGB(), true, true, true, true);
        }
    }

    private void drawStepButton(float x, float y, boolean plus, int accent, boolean hover) {
        float s = 16.0F;
        int bg = hover ? new Color(255, 255, 255, 244).getRGB()
                : new Color(226, 230, 238, 208).getRGB();
        RenderUtil.drawRoundedRect(x, y, s, s, 5.0F, bg);
        RenderUtil.drawRoundedRectOutline(x, y, s, s, 5.0F, 1.0F,
                new Color(255, 255, 255, 236).getRGB(), true, true, true, true);
        int c = hover ? accent : ICON;
        line(x + 4.5F, y + s * 0.5F, x + s - 4.5F, y + s * 0.5F, 1.8F, c);
        if (plus) {
            line(x + s * 0.5F, y + 4.5F, x + s * 0.5F, y + s - 4.5F, 1.8F, c);
        }
    }

    // ------------------------------------------------------------ 材质

    private void lightGlass(float x, float y, float w, float h, float radius,
                            int whiteAlpha, float thickness) {
        ScaledResolution sr = new ScaledResolution(mc);
        boolean blurred = FrostedGlass.drawGuiBlur(x, y, w, h, radius,
                sr.getScaledWidth(), sr.getScaledHeight(), 1.0F);
        // 乳白底：模糊只负责把背景糊掉，不负责压亮度。
        // 少了这层，明亮的草地会直接透上来，字就浮在草上了。
        RenderUtil.drawRoundedRect(x, y, w, h, radius,
                new Color(246, 248, 251, blurred ? 176 : 238).getRGB());
        RenderUtil.drawRoundedRect(x, y, w, h, radius,
                new Color(255, 255, 255, Math.min(255, (int) (whiteAlpha * thickness))).getRGB());
    }

    /** 柔和投影：叠几层逐渐外扩、逐渐变淡的圆角矩形，比单层硬阴影更像真实光照。 */
    private void softShadow(float x, float y, float w, float h, float radius,
                            int alpha, float spread) {
        if (alpha <= 0) {
            return;
        }
        int layers = 6;
        for (int i = layers; i >= 1; i--) {
            float t = i / (float) layers;
            float grow = spread * t * 2.2F;
            float dy = 1.0F + spread * t * 0.9F;
            int a = (int) (alpha * (1.0F - t) * 0.34F);
            if (a <= 1) {
                continue;
            }
            RenderUtil.drawRoundedRect(x - grow, y - grow + dy, w + grow * 2.0F, h + grow * 2.0F,
                    radius + grow, new Color(18, 20, 26, a).getRGB());
        }
    }

    // ------------------------------------------------------------ 文字

    private float density() {
        ScaledResolution sr = new ScaledResolution(mc);
        float d = mc.displayWidth / (float) Math.max(1, sr.getScaledWidth());
        return d > 0.0F ? d : 1.0F;
    }

    private static void text(String s, float x, float top, float scale, int color) {
        FONT.draw(s, x, top, color, scale);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void textInRow(String s, float x, float rowTop, float rowH, float scale, int color) {
        FONT.draw(s, x, rowTop + (rowH - FONT.height(scale)) * 0.5F, color, scale);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void textCentered(String s, float centerX, float rowTop, float rowH,
                                     float scale, int color) {
        FONT.draw(s, centerX - FONT.width(s, scale) * 0.5F,
                rowTop + (rowH - FONT.height(scale)) * 0.5F, color, scale);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void textRight(String s, float right, float rowTop, float rowH,
                                  float scale, int color) {
        textInRow(s, right - FONT.width(s, scale), rowTop, rowH, scale, color);
    }

    // ------------------------------------------------------------ 动效

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    /** 强 ease-out：cubic-bezier(0.23, 1, 0.32, 1)，UI 进场只用这条。 */
    private static float easeOut(float t) {
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    private void stepSprings() {
        long now = System.nanoTime();
        float dt = this.lastFrameNanos == 0L ? 1.0F / 60.0F
                : (now - this.lastFrameNanos) / 1_000_000_000.0F;
        this.lastFrameNanos = now;
        if (dt <= 0.0F) {
            dt = 1.0F / 60.0F;
        }
        if (dt > 1.0F / 30.0F) {
            dt = 1.0F / 30.0F;
        }

        float[] out = spring(this.appear, this.appearVelocity, 1.0F,
                SPRING_RESPONSE, SPRING_DAMPING, dt);
        this.appear = out[0];
        this.appearVelocity = out[1];

        out = spring(this.settingsAppear, this.settingsVelocity,
                this.settingsOpen ? 1.0F : 0.0F, SPRING_RESPONSE, SPRING_DAMPING, dt);
        this.settingsAppear = out[0];
        this.settingsVelocity = out[1];

        this.hoverAmount = approach(this.hoverAmount,
                this.cardAt(this.mouseDX, this.mouseDY) >= 0 ? 1.0F : 0.0F, dt, 0.16F);
        this.scroll = approach(this.scroll, this.scrollTarget, dt, 0.18F);

        if (this.toastLife > 0.0F) {
            this.toastLife -= dt;
            if (this.toastLife <= 0.0F) {
                this.toastLife = 0.0F;
                this.toast = "";
            }
        }

        for (Card card : this.cards) {
            card.step(dt);
        }
        for (Setting setting : this.settings) {
            setting.step(dt);
        }
    }

    private static float approach(float value, float target, float dt, float duration) {
        if (duration <= 0.0F) {
            return target;
        }
        float k = 1.0F - (float) Math.exp(-dt / (duration * 0.35F));
        return value + (target - value) * k;
    }

    private static float[] spring(float value, float velocity, float target,
                                  float response, float damping, float dt) {
        float omega = (float) (2.0 * Math.PI / response);
        float accel = -omega * omega * (value - target) - 2.0F * damping * omega * velocity;
        float nextVelocity = velocity + accel * dt;
        float nextValue = value + nextVelocity * dt;
        return new float[]{nextValue, nextVelocity};
    }

    // ------------------------------------------------------------ 输入

    private void updateHover(float dx, float dy) {
        this.hoverClose = this.insideClose(dx, dy);
        if (this.pickerOpen()) {
            this.hoverRail = -1;
            this.hoverBack = false;
            this.hoverSetting = -1;
            this.hoverConfig = -1;
            this.hoverConfigAction = -1;
            this.hoverGuiSetting = -1;
            this.hoverGuiStep = 0;
            for (Card card : this.cards) {
                card.hover = false;
            }
            return;
        }
        this.hoverRail = this.railAt(dx, dy);
        if (this.settingsOpen) {
            this.hoverBack = this.insideBack(dx, dy);
            this.hoverSetting = this.settingAt(dx, dy);
            for (int i = 0; i < this.settings.size(); i++) {
                Setting setting = this.settings.get(i);
                int step = this.stepHit(i, dx, dy);
                setting.minusHover = step < 0;
                setting.plusHover = step > 0;
            }
            return;
        }
        this.hoverBack = false;
        this.hoverSetting = -1;

        // 配置页：保存按钮和列表行都要有悬停反馈。
        if (this.page == 2) {
            this.hoverConfigAction = this.insideSaveButton(dx, dy) ? 100 : -1;
            this.hoverConfig = this.configRowAt(dx, dy);
        } else {
            this.hoverConfig = -1;
            this.hoverConfigAction = -1;
        }

        // 设置页：整行悬停 + 加减钮悬停。
        if (this.page == 3) {
            this.hoverGuiSetting = this.guiSettingRowAt(dx, dy);
            this.hoverGuiStep = this.guiStepAt(this.hoverGuiSetting, dx, dy);
        } else {
            this.hoverGuiSetting = -1;
            this.hoverGuiStep = 0;
        }

        int hit = this.cardAt(dx, dy);
        for (int i = 0; i < this.cards.size(); i++) {
            Card card = this.cards.get(i);
            card.hover = hit == i;
            if (hit != i) {
                card.press = approach(card.press, 0.0F, 1.0F / 60.0F, 0.12F);
            }
        }
    }

    // ------------------------------------------------------------ 配置页命中

    private float configListY() {
        return HEADER_H + 44.0F + GAP + 20.0F;
    }

    private int configMaxRows() {
        return (int) ((designH() - PAD - this.configListY()) / 32.0F);
    }

    private boolean insideSaveButton(float dx, float dy) {
        float btnW = 76.0F;
        float btnX = contentX() + contentW() - btnW - 8.0F;
        return dx >= btnX && dx <= btnX + btnW
                && dy >= HEADER_H + 8.0F && dy <= HEADER_H + 36.0F;
    }

    private int configRowAt(float dx, float dy) {
        if (dx < contentX() || dx > contentX() + contentW()) {
            return -1;
        }
        float listY = this.configListY();
        if (dy < listY || dy > designH() - PAD) {
            return -1;
        }
        int index = (int) ((dy - listY + this.scroll) / 32.0F);
        if (index < 0 || index >= this.configNames.size()) {
            return -1;
        }
        // 行高 28、间距 4：落在缝里不算命中。
        float rowTop = listY + index * 32.0F - this.scroll;
        return dy >= rowTop && dy <= rowTop + 28.0F ? index : -1;
    }

    // ------------------------------------------------------------ 设置页命中

    private float guiRowH() {
        return 44.0F;
    }

    private int guiSettingRowAt(float dx, float dy) {
        if (dx < contentX() || dx > contentX() + contentW()) {
            return -1;
        }
        if (dy < HEADER_H) {
            return -1;
        }
        int index = (int) ((dy - HEADER_H) / this.guiRowH());
        if (index < 0 || index >= this.guiSettings.size()) {
            return -1;
        }
        return dy <= HEADER_H + index * this.guiRowH() + this.guiRowH() - 4.0F ? index : -1;
    }

    /** 加减钮命中：0 没命中、-1 减、+1 加。坐标必须和 drawGuiSettingRow 完全一致。 */
    private int guiStepAt(int index, float dx, float dy) {
        if (index < 0 || index >= this.guiSettings.size()) {
            return 0;
        }
        float rowY = HEADER_H + index * this.guiRowH();
        float top = rowY + (this.guiRowH() - 16.0F) * 0.5F;
        if (dy < top - 3.0F || dy > top + 19.0F) {
            return 0;
        }
        float valueW = FONT.width(this.guiSettings.get(index).display(), 0.95F);
        float valueX = contentX() + contentW() - valueW - 56.0F;
        float minusX = valueX + valueW + 12.0F;
        float plusX = valueX + valueW + 34.0F;
        if (dx >= minusX - 3.0F && dx <= minusX + 19.0F) {
            return -1;
        }
        if (dx >= plusX - 3.0F && dx <= plusX + 19.0F) {
            return 1;
        }
        return 0;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        float dx = this.toDesignX(mouseX);
        float dy = this.toDesignY(mouseY);

        if (mouseButton == 0 && this.insideClose(dx, dy)) {
            this.pressClose = true;
            return;
        }

        // 取色面板是模态的：开着的时候只认它。
        if (this.pickerOpen()) {
            this.pickerMouse(dx, dy, mouseButton, true);
            return;
        }

        // ESP 预览：在模型上按下就进入拖拽旋转。
        if (mouseButton == 0 && this.espPreviewActive() && this.insideEspPreview(dx, dy)) {
            this.espDragging = true;
            this.espDragX = mouseX;
            this.espDragY = mouseY;
            return;
        }

        // 左栏切页：任何页面都先判，优先级最高。
        if (mouseButton == 0) {
            int rail = this.railAt(dx, dy);
            if (rail >= 0) {
                this.switchPage(rail);
                return;
            }
        }

        if (this.settingsOpen) {
            if (mouseButton == 0 && this.insideBack(dx, dy)) {
                this.closeSettings();
                return;
            }
            int index = this.settingAt(dx, dy);
            if (index >= 0) {
                this.pressSetting = index;
                Setting setting = this.settings.get(index);
                // 颜色项：点色块开取色面板，点别处不做事。
                if (setting.property instanceof ColorProperty) {
                    if (this.swatchHit(index, dx, dy)) {
                        this.openPicker((ColorProperty) setting.property);
                    }
                    return;
                }
                if (setting.property instanceof BooleanProperty) {
                    // pointer-down 立刻翻转，不等抬起
                    setting.property.setValue(!Boolean.TRUE.equals(setting.property.getValue()));
                    return;
                }
                int step = this.stepHit(index, dx, dy);
                if (step != 0) {
                    setting.adjust(step);
                }
                return;
            }
            return;
        }

        if (this.page == 2) {
            this.clickConfigPage(dx, dy, mouseButton);
            return;
        }
        if (this.page == 3) {
            this.clickGuiSettingsPage(dx, dy, mouseButton);
            return;
        }
        if (this.page == 0) {
            // 主页只展示，不接交互。
            return;
        }

        int hit = this.cardAt(dx, dy);
        if (hit < 0) {
            if (this.insideCps(dx, dy)) {
                if (mouseButton == 0) {
                    CpsTracker.recordLeft();
                } else if (mouseButton == 1) {
                    CpsTracker.recordRight();
                }
            }
            return;
        }

        Card card = this.cards.get(hit);
        if (mouseButton == 0 && this.insideGear(hit, dx, dy)) {
            this.openSettings(hit);
            return;
        }
        if (this.insidePill(hit, dx, dy) || this.insideChip(hit, dx, dy)) {
            // pointer-down 立刻切换，按下就要有回应。
            card.module.toggle();
            card.press = 1.0F;
            return;
        }
        card.press = 1.0F;
    }

    private void switchPage(int target) {
        if (this.page == target) {
            return;
        }
        this.page = target;
        this.settingsOpen = false;
        this.settingsAppear = 0.0F;
        this.settingsVelocity = 0.0F;
        this.scroll = 0.0F;
        this.scrollTarget = 0.0F;
        this.hoverSetting = -1;
        this.hoverConfig = -1;
        this.hoverConfigAction = -1;
        this.hoverGuiSetting = -1;
        this.hoverGuiStep = 0;
        if (target == 2) {
            this.refreshConfigs();
        }
    }

    private void clickConfigPage(float dx, float dy, int mouseButton) {
        if (mouseButton != 0) {
            return;
        }
        if (this.insideSaveButton(dx, dy)) {
            String name = ConfigManager.sanitize(this.configInput);
            if (name != null && !name.isEmpty()) {
                ConfigManager.saveAs(name);
                this.configInput = "";
                this.refreshConfigs();
                this.showToast(Lang.t("config-saved-toast") + " " + name);
            }
            return;
        }
        int row = this.configRowAt(dx, dy);
        if (row >= 0 && row < this.configNames.size()) {
            String name = this.configNames.get(row);
            ConfigManager.load(name);
            this.refreshConfigs();
            this.showToast(Lang.t("config-loaded-toast") + " " + name);
        }
    }

    private void clickGuiSettingsPage(float dx, float dy, int mouseButton) {
        if (mouseButton != 0) {
            return;
        }
        // 声音自检那行优先：它不在 guiSettings 列表里，是单独画出来的。
        if (this.soundCheckAt(dx, dy)) {
            Minecraft mc = Minecraft.getMinecraft();
            boolean fixed = poorcatgirl.util.SoundUtil.repairMutedCategories();
            if (fixed) {
                this.showToast(Lang.t("sound-repaired-toast"));
            } else {
                this.showToast(Lang.t("sound-ok-toast"));
            }
            return;
        }
        int row = this.guiSettingRowAt(dx, dy);
        if (row < 0) {
            return;
        }
        Setting setting = this.guiSettings.get(row);
        if (setting.property instanceof ColorProperty) {
            if (this.guiSwatchHit(row, dx, dy)) {
                this.openPicker((ColorProperty) setting.property);
            }
            return;
        }
        if (setting.property instanceof BooleanProperty) {
            setting.property.setValue(!Boolean.TRUE.equals(setting.property.getValue()));
            return;
        }
        int step = this.guiStepAt(row, dx, dy);
        if (step != 0) {
            setting.adjust(step);
        }
    }

    private void showToast(String message) {
        this.toast = message == null ? "" : message;
        this.toastLife = 1.6F;
    }

    /** 卡片上方图标块：也算开关热区，点哪都能开。 */
    private boolean insideChip(int index, float dx, float dy) {
        float chip = 54.0F;
        float chipX = this.cardX(index) + this.cardW() * 0.5F - chip * 0.5F;
        float chipY = this.cardY(index) + 16.0F;
        return dx >= chipX && dx <= chipX + chip && dy >= chipY && dy <= chipY + chip;
    }

    private boolean insideCps(float dx, float dy) {
        return dx >= contentX() && dx <= contentX() + contentW()
                && dy >= cpsY() && dy <= cpsY() + CPS_H;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton,
                                  long timeSinceLastClick) {
        if (this.espDragging && clickedMouseButton == 0) {
            // 用屏幕像素算增量，模型转多少只跟手移动多少有关，不受面板缩放影响。
            int ddx = mouseX - this.espDragX;
            int ddy = mouseY - this.espDragY;
            this.espDragX = mouseX;
            this.espDragY = mouseY;
            this.espYaw += ddx * 1.1F;
            this.espPitch = clamp(this.espPitch + ddy * 0.8F, -60.0F, 60.0F);
            return;
        }
        if (this.pickerOpen() && this.colorDrag != 0 && clickedMouseButton == 0) {
            float dx = this.toDesignX(mouseX);
            float dy = this.toDesignY(mouseY);
            if (this.colorDrag == 1) {
                this.updateSvFromMouse(dx, dy);
            } else {
                this.updateHueFromMouse(dx);
            }
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        this.pressSetting = -1;
        if (this.espDragging) {
            this.espDragging = false;
            return;
        }
        if (this.pickerOpen()) {
            this.colorDrag = 0;
            return;
        }
        if (this.pressClose && this.insideClose(this.toDesignX(mouseX), this.toDesignY(mouseY))) {
            this.pressClose = false;
            this.back();
            return;
        }
        this.pressClose = false;
        for (Card card : this.cards) {
            card.press = 0.0F;
        }
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        int wheel = org.lwjgl.input.Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        float step = wheel > 0 ? -34.0F : 34.0F;
        if (this.settingsOpen) {
            this.scrollTarget = clamp(this.scrollTarget + step, 0.0F, this.settingsMaxScroll());
        } else if (this.page == 1) {
            this.scrollTarget = clamp(this.scrollTarget + step, 0.0F, this.maxScroll());
        } else if (this.page == 2) {
            this.scrollTarget = clamp(this.scrollTarget + step, 0.0F, this.configMaxScroll());
        }
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (this.pickerOpen()) {
                this.applyPickerColor();
                this.closePicker();
                return;
            }
            if (this.settingsOpen) {
                this.closeSettings();
                return;
            }
            // 配置页 ESC：先清掉输入，再退一层，避免一按就把整页关了。
            if (this.page == 2 && !this.configInput.isEmpty()) {
                this.configInput = "";
                return;
            }
            this.back();
            return;
        }

        // 配置页输入：只接受可打印字符，长度上限 24。
        if (this.page == 2 && !this.settingsOpen) {
            if (keyCode == Keyboard.KEY_BACK) {
                if (!this.configInput.isEmpty()) {
                    this.configInput = this.configInput.substring(0, this.configInput.length() - 1);
                }
                return;
            }
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                String name = ConfigManager.sanitize(this.configInput);
                if (name != null && !name.isEmpty()) {
                    ConfigManager.saveAs(name);
                    this.configInput = "";
                    this.refreshConfigs();
                    this.showToast(Lang.t("config-saved-toast") + " " + name);
                }
                return;
            }
            if (typedChar >= 32 && typedChar != 127 && this.configInput.length() < 24) {
                // 文件名里不允许出现的字符直接丢掉，省得存完找不到。
                if ("\\/:*?\"<>|".indexOf(typedChar) < 0) {
                    this.configInput += typedChar;
                }
                return;
            }
        }

        GuiModule gui = Poorcatgirl.moduleManager == null ? null
                : (GuiModule) Poorcatgirl.moduleManager.getModule(GuiModule.class);
        if (gui != null && keyCode != 0 && keyCode == gui.getKey()) {
            this.back();
        }
    }

    private void openSettings(int index) {
        this.settingCard = index;
        this.settings.clear();
        Module module = this.cards.get(index).module;
        List<Property<?>> list = Poorcatgirl.propertyManager == null ? null
                : Poorcatgirl.propertyManager.properties.get(module.getClass());
        if (list != null) {
            for (Property<?> property : list) {
                if (property.isVisible()) {
                    this.settings.add(new Setting(property));
                }
            }
        }
        this.settingsOpen = true;
        this.scroll = 0.0F;
        this.scrollTarget = 0.0F;
    }

    private void closeSettings() {
        this.settingsOpen = false;
        this.scroll = 0.0F;
        this.scrollTarget = 0.0F;
        this.hoverSetting = -1;
    }

    private void back() {
        this.mc.displayGuiScreen(this.parent);
    }

    // ------------------------------------------------------------ 内部类

    /** 卡片图标种类。 */
    private enum Icon {
        KEYBOARD, SUN, ORE, BOXES, CROSSHAIR, CAMERA, LAYERS, SPARK, TAG, DROP,
        EYE, CUBE, FLASK, BOMB, TEXT, NOTE
    }

    /** 一张卡 = 一个模块。 */
    private static final class Card {
        private final Module module;
        private final Icon icon;
        private float knob;
        private float velocity;
        private float press;
        private boolean hover;

        private Card(Module module, Icon icon) {
            this.module = module;
            this.icon = icon;
            this.knob = module.isEnabled() ? 1.0F : 0.0F;
        }

        private void step(float dt) {
            float target = this.module.isEnabled() ? 1.0F : 0.0F;
            float[] out = spring(this.knob, this.velocity, target, KNOB_RESPONSE, SPRING_DAMPING, dt);
            this.knob = out[0];
            this.velocity = out[1];
            this.press = approach(this.press, 0.0F, dt, 0.12F);
        }
    }

    /** 一条设置：布尔走开关，数值 / 模式走加减。 */
    private static final class Setting {
        private final Property<?> property;
        private float knob;
        private float velocity;
        private boolean plusHover;
        private boolean minusHover;

        private Setting(Property<?> property) {
            this.property = property;
            this.knob = property instanceof BooleanProperty
                    && Boolean.TRUE.equals(property.getValue()) ? 1.0F : 0.0F;
        }

        private String display() {
            Object value = this.property.getValue();
            if (this.property instanceof ColorProperty) {
                return String.format("#%06X", ((Number) value).intValue() & 0xFFFFFF);
            }
            if (this.property instanceof PercentProperty) {
                return value + "%";
            }
            if (this.property instanceof FloatProperty) {
                return String.format("%.2f", ((Number) value).floatValue());
            }
            if (this.property instanceof ModeProperty) {
                String mode = ((ModeProperty) this.property).getModeString();
                // 模式值也要过词表，不然参数页里一堆 ROUND2D / DEFAULT。
                return Lang.t(mode, mode);
            }
            if (this.property instanceof BooleanProperty) {
                return Boolean.TRUE.equals(value) ? "ON" : "OFF";
            }
            return String.valueOf(value);
        }

        /** 步进：浮点 0.05、百分比 1、整数 1、模式循环。 */
        private void adjust(int dir) {
            try {
                if (this.property instanceof FloatProperty) {
                    FloatProperty f = (FloatProperty) this.property;
                    float next = f.getValue() + dir * 0.05F;
                    next = Math.max(f.getMinimum(), Math.min(f.getMaximum(), next));
                    f.setValue(next);
                    return;
                }
                if (this.property instanceof PercentProperty) {
                    PercentProperty p = (PercentProperty) this.property;
                    int next = p.getValue() + dir;
                    next = Math.max(p.getMinimum(), Math.min(p.getMaximum(), next));
                    p.setValue(next);
                    return;
                }
                if (this.property instanceof IntProperty) {
                    IntProperty i = (IntProperty) this.property;
                    int next = i.getValue() + dir;
                    next = Math.max(i.getMinimum(), Math.min(i.getMaximum(), next));
                    i.setValue(next);
                    return;
                }
                if (this.property instanceof ModeProperty) {
                    ModeProperty m = (ModeProperty) this.property;
                    if (dir > 0) {
                        m.nextMode();
                    } else {
                        m.previousMode();
                    }
                    return;
                }
                if (this.property instanceof ColorProperty) {
                    // 颜色没有加减的概念，就在一组预设里循环，按一下换一个。
                    ColorProperty c = (ColorProperty) this.property;
                    int[] palette = {
                            0x1A1C22, 0x2F6BFF, 0x18B37E, 0xE0503F,
                            0xE0A31B, 0x8A5CF6, 0x12A8C4, 0xE052A0
                    };
                    int now = ((Number) c.getValue()).intValue() & 0xFFFFFF;
                    int at = 0;
                    for (int i = 0; i < palette.length; i++) {
                        if (palette[i] == now) {
                            at = i;
                            break;
                        }
                    }
                    at = (at + (dir > 0 ? 1 : palette.length - 1)) % palette.length;
                    c.setValue(0xFF000000 | palette[at]);
                }
            } catch (Exception ignored) {
            }
        }

        private void step(float dt) {
            if (!(this.property instanceof BooleanProperty)) {
                return;
            }
            float target = Boolean.TRUE.equals(this.property.getValue()) ? 1.0F : 0.0F;
            float[] out = spring(this.knob, this.velocity, target, KNOB_RESPONSE, SPRING_DAMPING, dt);
            this.knob = out[0];
            this.velocity = out[1];
        }
    }
}
