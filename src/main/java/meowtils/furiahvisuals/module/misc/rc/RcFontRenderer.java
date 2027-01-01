package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.ScaledResolution
 *  net.minecraft.client.renderer.GlStateManager
 *  net.minecraft.client.renderer.OpenGlHelper
 *  net.minecraft.client.renderer.Tessellator
 *  net.minecraft.client.renderer.WorldRenderer
 *  net.minecraft.client.renderer.texture.DynamicTexture
 *  net.minecraft.client.renderer.vertex.DefaultVertexFormats
 *  org.lwjgl.BufferUtils
 *  org.lwjgl.opengl.GL11
 */

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public class RcFontRenderer {
    private static final int ATLAS_SIZE = 1024;
    private static final int SUPERSAMPLE = 3;
    private static final int WHITE = 0xFFFFFF;
    private static final int MAX_MAG = 4;
    private final int logicalSize;
    private final int baseSize;
    private final ArrayList<DynamicTexture> pages = new ArrayList();
    private final ArrayList<int[]> pageData = new ArrayList();
    private static final int MAX_PAGES = 6;
    private int page = 0;
    private DynamicTexture texture;
    private int[] data;
    private int boundPage = -1;
    private final FontMetrics logicalMetrics;
    private final Map<Integer, Glyph> glyphs = new HashMap<Integer, Glyph>();
    private final Map<Integer, Font> fontCache = new HashMap<Integer, Font>();
    private final Map<Integer, FontMetrics> metricsCache = new HashMap<Integer, FontMetrics>();
    private final Map<Integer, int[]> inkCache = new HashMap<Integer, int[]>();
    private final int rowHeight;
    public static final int BASELINE = 7;
    private int guiScale = 1;
    private int mag = 1;
    private int cursorX = 2;
    private int shelfTop;
    private int shelfH;
    private int shelfRatio = -1;
    private int shelfAscent;
    private static final FloatBuffer MATRIX;
    private static final Font[] FALLBACK_FONTS;
    private static final int[] PALETTE;

    public RcFontRenderer(int logicalSize) {
        this(logicalSize, logicalSize);
    }

    public RcFontRenderer(int logicalSize, int baseSize) {
        this.logicalSize = logicalSize;
        this.baseSize = Math.max(1, baseSize);
        this.allocPage();
        BufferedImage metricsImage = new BufferedImage(8, 8, 2);
        Graphics2D mg = metricsImage.createGraphics();
        mg.setFont(RcFontRenderer.pickFont(this.baseSize));
        this.logicalMetrics = mg.getFontMetrics();
        mg.dispose();
        this.rowHeight = 9;
        this.guiScale = RcFontRenderer.probeGuiScale();
        this.fontForRatio(this.guiScale);
        this.bindPage(0);
        GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
        GL11.glTexParameteri((int)3553, (int)10242, (int)10496);
        GL11.glTexParameteri((int)3553, (int)10243, (int)10496);
    }

    private void allocPage() {
        if (this.page < this.pages.size()) {
            this.texture = this.pages.get(this.page);
            this.data = this.pageData.get(this.page);
            return;
        }
        DynamicTexture t = new DynamicTexture(1024, 1024);
        this.pages.add(t);
        this.pageData.add(t.getTextureData());
        this.texture = t;
        this.data = this.pageData.get(this.page);
    }

    private int ratio() {
        return this.guiScale * this.mag;
    }

    private static int probeGuiScale() {
        try {
            int s;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.displayWidth > 0 && (s = new ScaledResolution(mc).getScaleFactor()) > 0) {
                return s;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return 1;
    }

    private static int probeMag(int scaledWidth, int scaledHeight) {
        if (scaledWidth <= 0 || scaledHeight <= 0) {
            return 1;
        }
        try {
            int mode = GL11.glGetInteger((int)2976);
            if (mode != 5888) {
                return 1;
            }
            MATRIX.clear();
            GL11.glGetFloat((int)2982, (FloatBuffer)MATRIX);
            float m00 = Math.abs(MATRIX.get(0));
            float m11 = Math.abs(MATRIX.get(5));
            if (Math.abs(m00 - m11) > 0.02f * Math.max(1.0f, m00)) {
                return 1;
            }
            if (m00 < 0.95f || m00 > 4.05f) {
                return 1;
            }
            int m = (int)Math.ceil(m00 - 0.05f);
            if (m < 1) {
                m = 1;
            }
            if (m > 4) {
                m = 4;
            }
            return m;
        }
        catch (Throwable t) {
            return 1;
        }
    }

    public void ensureScale() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.displayWidth <= 0) {
            return;
        }
        try {
            ScaledResolution sr = new ScaledResolution(mc);
            int s = sr.getScaleFactor();
            if (s > 0) {
                this.guiScale = s;
            }
            this.mag = RcFontRenderer.probeMag(sr.getScaledWidth(), sr.getScaledHeight());
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static Font pickFont(int size) {
        // 项目自带的 TTF 优先（Lexend + Noto Sans SC，和界面同一套），找不到再退回系统字体。
        for (String path : new String[]{"/assets/poorcatgirl/fonts/NotoSansSC-ExtraBold.ttf", "/assets/poorcatgirl/fonts/Lexend-SemiBold.ttf"}) {
            try {
                java.io.InputStream in = RcFontRenderer.class.getResourceAsStream(path);
                if (in == null) continue;
                try {
                    Font f = Font.createFont(Font.TRUETYPE_FONT, in);
                    if (!f.canDisplay('\u4e2d')) continue;
                    return f.deriveFont(0, size);
                }
                finally {
                    in.close();
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        String[] names;
        for (String name : names = new String[]{"Microsoft YaHei UI", "\u5fae\u8f6f\u96c5\u9ed1", "Microsoft YaHei", "SimHei", "PingFang SC", "Dialog"}) {
            try {
                Font f = new Font(name, 0, size);
                if (!f.canDisplay('\u4e2d')) continue;
                return f;
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return new Font("SansSerif", 0, size);
    }

    private Font fontForRatio(int ratio) {
        Integer key = ratio;
        Font f = this.fontCache.get(key);
        if (f == null) {
            f = RcFontRenderer.pickFont(Math.max(1, this.baseSize * ratio));
            this.fontCache.put(key, f);
        }
        return f;
    }

    private FontMetrics metricsForRatio(int ratio) {
        Integer key = ratio;
        FontMetrics m = this.metricsCache.get(key);
        if (m == null) {
            Graphics2D g = new BufferedImage(1, 1, 2).createGraphics();
            g.setFont(this.fontForRatio(ratio));
            m = g.getFontMetrics();
            g.dispose();
            this.metricsCache.put(key, m);
        }
        return m;
    }

    private static Font[] streamAllFamilies() {
        String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        ArrayList<Font> list = new ArrayList<Font>(names.length);
        for (String n : names) {
            try {
                Font f = new Font(n, 0, 12);
                if (!f.canDisplay('A')) continue;
                list.add(f);
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return list.toArray(new Font[list.size()]);
    }

    public int getHeight() {
        return this.logicalMetrics.getHeight();
    }

    private int[] inkBox(int ratio) {
        Integer key = ratio;
        int[] cached = this.inkCache.get(key);
        if (cached != null) {
            return cached;
        }
        int[] box = null;
        try {
            Font f = this.fontForRatio(ratio).deriveFont((float)Math.max(1, this.baseSize * ratio));
            int w = 96;
            int h = 96;
            BufferedImage img = new BufferedImage(w, h, 2);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(f);
            g.setColor(Color.WHITE);
            int ascent = g.getFontMetrics().getAscent();
            g.drawString("H", 0, ascent);
            g.dispose();
            int top = h;
            int bot = -1;
            for (int y = 0; y < h; ++y) {
                for (int x = 0; x < w; ++x) {
                    if ((img.getRGB(x, y) >>> 24 & 0xFF) <= 40) continue;
                    if (y < top) {
                        top = y;
                    }
                    if (y <= bot) continue;
                    bot = y;
                }
            }
            if (bot >= top) {
                box = new int[]{top, bot, Math.max(1, ascent)};
            }
        }
        catch (Throwable t) {
            box = null;
        }
        if (box == null) {
            box = new int[]{2 * ratio, 8 * ratio, 10 * ratio};
        }
        this.inkCache.put(key, box);
        return box;
    }

    public int inkTopOffset() {
        this.ensureScale();
        int r = this.ratio();
        int[] box = this.inkBox(r);
        float off = 7.0f - (float)box[2] / (float)r + (float)box[0] / (float)r;
        return Math.round(off);
    }

    public int capHeight() {
        this.ensureScale();
        int r = this.ratio();
        int[] box = this.inkBox(r);
        return Math.max(1, Math.round((float)(box[1] - box[0] + 1) / (float)r));
    }

    public int drawStringCenteredY(String text, int x, int centerY, int color) {
        int y = centerY - this.capHeight() / 2 - this.inkTopOffset();
        return this.drawString(text, x, y, color);
    }

    public int drawCenteredStringY(String text, int centerX, int centerY, int color) {
        return this.drawStringCenteredY(text, centerX - this.getStringWidth(text) / 2, centerY, color);
    }

    public void drawRightStringCenteredY(String text, int right, int centerY, int color) {
        this.drawStringCenteredY(text, right - this.getStringWidth(text), centerY, color);
    }

    public int getDescent() {
        return this.logicalMetrics.getDescent();
    }

    public int getLineHeight() {
        return this.rowHeight;
    }

    public boolean canDisplay(char c) {
        Font f = this.fontForRatio(Math.max(1, this.guiScale));
        if (f == null || f.canDisplay(c)) {
            return true;
        }
        for (int i = 0; i < FALLBACK_FONTS.length; ++i) {
            if (!FALLBACK_FONTS[i].canDisplay(c)) continue;
            return true;
        }
        return false;
    }

    private Font fontFor(char c, int ratio) {
        Font base = this.fontForRatio(ratio);
        if (base == null || base.canDisplay(c)) {
            return base;
        }
        for (int i = 0; i < FALLBACK_FONTS.length; ++i) {
            Font f = FALLBACK_FONTS[i];
            if (!f.canDisplay(c)) continue;
            return f;
        }
        return base;
    }

    private Glyph getGlyph(char c) {
        float slack;
        int natural;
        int topPx;
        int ratio = this.ratio();
        int key = ratio << 16 | c & 0xFFFF;
        Integer boxed = key;
        Glyph cached = this.glyphs.get(boxed);
        if (cached != null) {
            return cached;
        }
        float r = ratio;
        Font base = this.fontForRatio(ratio);
        FontMetrics baseMetrics = this.metricsForRatio(ratio);
        int logicalW = Math.max(this.logicalMetrics.charWidth(c), 2);
        Font glyphFont = this.fontFor(c, ratio);
        if (glyphFont == null) {
            glyphFont = base;
        }
        Font sized = glyphFont.deriveFont((float)base.getSize());
        Graphics2D measureG = new BufferedImage(1, 1, 2).createGraphics();
        measureG.setFont(sized);
        FontMetrics glyphMetrics = measureG.getFontMetrics();
        measureG.dispose();
        int pxW = Math.max(3, glyphMetrics.charWidth(c) + 2);
        int pxH = Math.max(1, baseMetrics.getHeight());
        int ascentPx = glyphMetrics.getAscent();
        if (ascentPx + glyphMetrics.getDescent() > pxH) {
            pxH = ascentPx + glyphMetrics.getDescent();
        }
        if (this.shelfRatio != ratio || ascentPx > this.shelfAscent) {
            this.shelfTop += this.shelfH + 2;
            this.cursorX = 2;
            this.shelfH = 0;
            this.shelfRatio = ratio;
            this.shelfAscent = ascentPx;
        }
        if (this.cursorX + pxW + 2 > 1024) {
            this.cursorX = 2;
            this.shelfTop += this.shelfH + 2;
            this.shelfH = 0;
        }
        if ((topPx = this.shelfTop) + pxH > 1024) {
            if (this.page + 1 < 6) {
                ++this.page;
                this.allocPage();
            } else {
                for (int i = 0; i < this.pageData.size(); ++i) {
                    Arrays.fill(this.pageData.get(i), 0);
                }
                this.glyphs.clear();
                this.page = 0;
                this.allocPage();
            }
            this.cursorX = 2;
            this.shelfTop = 0;
            this.shelfH = 0;
            topPx = 0;
        }
        int glyphPage = this.page;
        int box = 3;
        BufferedImage big = new BufferedImage(pxW * box, pxH * box, 2);
        Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(glyphFont.deriveFont((float)base.getSize() * (float)box));
        g.setColor(Color.WHITE);
        g.drawString(String.valueOf(c), 0, ascentPx * box);
        g.dispose();
        int inkL = pxW;
        int inkR = -1;
        int samples = box * box;
        for (int y = 0; y < pxH; ++y) {
            int ay = topPx + y;
            if (ay < 0 || ay >= 1024) continue;
            int rowBase = ay * 1024;
            for (int x = 0; x < pxW; ++x) {
                int ax = this.cursorX + x;
                if (ax < 0 || ax >= 1024) continue;
                int sum = 0;
                for (int dy = 0; dy < box; ++dy) {
                    int sy = y * box + dy;
                    for (int dx = 0; dx < box; ++dx) {
                        sum += big.getRGB(x * box + dx, sy) >>> 24 & 0xFF;
                    }
                }
                int alpha = sum / samples;
                if (alpha > 0) {
                    if (x < inkL) {
                        inkL = x;
                    }
                    if (x > inkR) {
                        inkR = x;
                    }
                }
                this.data[rowBase + ax] = alpha << 24 | 0xFFFFFF;
            }
        }
        this.texture.updateDynamicTexture();
        Glyph glyph = new Glyph();
        glyph.page = glyphPage;
        glyph.v0 = (float)topPx / 1024.0f;
        glyph.v1 = (float)(topPx + pxH) / 1024.0f;
        glyph.height = (float)pxH / r;
        glyph.yOff = 7.0f - (float)ascentPx / r;
        if (inkR >= inkL) {
            glyph.u0 = (float)(this.cursorX + inkL) / 1024.0f;
            glyph.u1 = (float)(this.cursorX + inkR + 1) / 1024.0f;
            glyph.width = Math.max(1.0f, (float)(inkR - inkL + 1) / r);
            glyph.xOff = (float)inkL / r;
            natural = Math.max(1, Math.round((float)(inkR + 1) / r)) + 1;
        } else {
            glyph.u1 = glyph.u0 = (float)this.cursorX / 1024.0f;
            glyph.width = logicalW;
            glyph.xOff = 0.0f;
            natural = Math.max(1, logicalW + 1);
        }
        glyph.advance = natural;
        if (inkR >= inkL && (slack = (float)glyph.advance - (glyph.xOff + glyph.width)) > 0.0f) {
            glyph.xOff += slack * 0.5f;
        }
        this.glyphs.put(boxed, glyph);
        this.cursorX += pxW + 2;
        this.shelfH = Math.max(this.shelfH, pxH);
        return glyph;
    }

    private float snap(float v) {
        int r = this.ratio();
        return (float)Math.round(v * (float)r) / (float)r;
    }

    private float shadowOffset() {
        return 1.0f / (float)Math.max(1, this.ratio());
    }

    private void drawGlyph(Glyph g, float x, float y, int argb) {
        this.bindPage(g.page);
        int a = argb >>> 24 & 0xFF;
        if (a == 0) {
            a = 255;
        }
        GlStateManager.color((float)((float)(argb >> 16 & 0xFF) / 255.0f), (float)((float)(argb >> 8 & 0xFF) / 255.0f), (float)((float)(argb & 0xFF) / 255.0f), (float)((float)a / 255.0f));
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        float sx = this.snap(x + g.xOff);
        float sy = this.snap(y + g.yOff);
        float ex = sx + g.width;
        float ey = sy + g.height;
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos((double)sx, (double)sy, 0.0).tex((double)g.u0, (double)g.v0).endVertex();
        wr.pos((double)sx, (double)ey, 0.0).tex((double)g.u0, (double)g.v1).endVertex();
        wr.pos((double)ex, (double)ey, 0.0).tex((double)g.u1, (double)g.v1).endVertex();
        wr.pos((double)ex, (double)sy, 0.0).tex((double)g.u1, (double)g.v0).endVertex();
        tess.draw();
    }

    private void bindPage(int p) {
        if (p < 0 || p >= this.pages.size() || this.boundPage == p) {
            return;
        }
        GlStateManager.setActiveTexture((int)OpenGlHelper.defaultTexUnit);
        GlStateManager.bindTexture((int)this.pages.get(p).getGlTextureId());
        this.boundPage = p;
    }

    private void bindAtlas() {
        this.boundPage = -1;
        this.bindPage(this.page);
    }

    private static void restorePipeline(boolean blendWasOn) {
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        if (blendWasOn) {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        } else {
            GlStateManager.disableBlend();
        }
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    public int drawString(String text, int x, int y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return x;
        }
        this.ensureScale();
        color = RcFontRenderer.normalize(color);
        boolean blendWasOn = GL11.glIsEnabled((int)3042);
        if (!blendWasOn) {
            color |= 0xFF000000;
        }
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((int)770, (int)771);
        GlStateManager.disableAlpha();
        this.bindAtlas();
        int cy = y;
        if (shadow) {
            int shadowColor = RcFontRenderer.shadowOf(color);
            float so = this.shadowOffset();
            int sx = x;
            for (int i = 0; i < text.length(); ++i) {
                char ch = text.charAt(i);
                if (ch == '\n') {
                    cy += this.rowHeight;
                    sx = x;
                    continue;
                }
                Glyph g = this.getGlyph(ch);
                this.drawGlyph(g, (float)sx + so, (float)cy + so, shadowColor);
                sx += g.advance;
            }
            cy = y;
        }
        int cur = x;
        for (int i = 0; i < text.length(); ++i) {
            char ch = text.charAt(i);
            if (ch == '\n') {
                cy += this.rowHeight;
                cur = x;
                continue;
            }
            Glyph g = this.getGlyph(ch);
            this.drawGlyph(g, cur, cy, color);
            cur += g.advance;
        }
        RcFontRenderer.restorePipeline(blendWasOn);
        return cur;
    }

    public int drawString(String text, int x, int y, int color) {
        return this.drawString(text, x, y, color, true);
    }

    public int drawCenteredString(String text, int x, int y, int color) {
        return this.drawString(text, x - this.getStringWidth(text) / 2, y, color);
    }

    public void drawRightString(String text, int right, int y, int color) {
        this.drawString(text, right - this.getStringWidth(text), y, color);
    }

    public int getStringWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        this.ensureScale();
        int w = 0;
        for (int i = 0; i < text.length(); ++i) {
            w += this.getGlyph((char)text.charAt((int)i)).advance;
        }
        return w;
    }

    public int getLogicalSize() {
        return this.logicalSize;
    }

    public int charAdvance(char c) {
        if (c == '\u00a7') {
            return -1;
        }
        if (c == '\n') {
            return 0;
        }
        this.ensureScale();
        return this.getGlyph((char)c).advance;
    }

    public float drawText(String text, float x, float y, int color, boolean shadow, boolean formats) {
        if (text == null || text.isEmpty()) {
            return x;
        }
        this.ensureScale();
        color = RcFontRenderer.normalize(color);
        boolean blendWasOn = GL11.glIsEnabled((int)3042);
        if (!blendWasOn) {
            color |= 0xFF000000;
        }
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc((int)770, (int)771);
        GlStateManager.disableAlpha();
        this.bindAtlas();
        if (shadow) {
            float so = this.shadowOffset();
            this.drawRun(text, x + so, y + so, color, formats, true);
        }
        float end = this.drawRun(text, x, y, color, formats, false);
        RcFontRenderer.restorePipeline(blendWasOn);
        return end;
    }

    private float drawRun(String text, float x0, float y0, int baseColor, boolean formats, boolean shadow) {
        int base;
        int cur = base = shadow ? RcFontRenderer.shadowOf(baseColor) : baseColor;
        float x = x0;
        float y = y0;
        boolean bold = false;
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        boolean open = false;
        for (int i = 0; i < text.length(); ++i) {
            char ch = text.charAt(i);
            if (ch == '\n') {
                if (open) {
                    tess.draw();
                    open = false;
                }
                x = x0;
                y += (float)this.rowHeight;
                continue;
            }
            if (formats && ch == '\u00a7' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(++i));
                int idx = "0123456789abcdef".indexOf(code);
                int next = cur;
                if (idx >= 0) {
                    int rgb = (shadow ? RcFontRenderer.shadowOf(PALETTE[idx]) : PALETTE[idx]) & 0xFFFFFF;
                    next = base & 0xFF000000 | rgb;
                } else if (code == 'r') {
                    next = base;
                    bold = false;
                } else if (code == 'l') {
                    bold = true;
                }
                if (next == cur) continue;
                if (open) {
                    tess.draw();
                    open = false;
                }
                cur = next;
                continue;
            }
            Glyph g = this.getGlyph(ch);
            if (g.page != this.boundPage) {
                if (open) {
                    tess.draw();
                    open = false;
                }
                this.bindPage(g.page);
            }
            if (!open) {
                RcFontRenderer.setColor(cur);
                wr.begin(7, DefaultVertexFormats.POSITION_TEX);
                open = true;
            }
            float sx = this.snap(x + g.xOff);
            float sy = this.snap(y + g.yOff);
            wr.pos((double)sx, (double)sy, 0.0).tex((double)g.u0, (double)g.v0).endVertex();
            wr.pos((double)sx, (double)(sy + g.height), 0.0).tex((double)g.u0, (double)g.v1).endVertex();
            wr.pos((double)(sx + g.width), (double)(sy + g.height), 0.0).tex((double)g.u1, (double)g.v1).endVertex();
            wr.pos((double)(sx + g.width), (double)sy, 0.0).tex((double)g.u1, (double)g.v0).endVertex();
            x += (float)g.advance;
            if (!bold || g.advance <= 0) continue;
            x += 1.0f;
        }
        if (open) {
            tess.draw();
        }
        return x;
    }

    private static int shadowOf(int argb) {
        return (argb & 0xFCFCFC) >> 2 | argb & 0xFF000000;
    }

    private static int normalize(int argb) {
        if ((argb & 0xFC000000) == 0) {
            argb |= 0xFF000000;
        }
        return argb;
    }

    private static void setColor(int argb) {
        int a = (argb = RcFontRenderer.normalize(argb)) >>> 24 & 0xFF;
        if (a == 0) {
            a = 255;
        }
        GlStateManager.color((float)((float)(argb >> 16 & 0xFF) / 255.0f), (float)((float)(argb >> 8 & 0xFF) / 255.0f), (float)((float)(argb & 0xFF) / 255.0f), (float)((float)a / 255.0f));
    }

    public int width(String text, boolean formats) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        this.ensureScale();
        int w = 0;
        int widest = 0;
        boolean bold = false;
        for (int i = 0; i < text.length(); ++i) {
            char ch = text.charAt(i);
            if (ch == '\n') {
                widest = Math.max(widest, w);
                w = 0;
                continue;
            }
            if (formats && ch == '\u00a7' && i + 1 < text.length()) {
                char code;
                if ((code = Character.toLowerCase(text.charAt(++i))) == 'l') {
                    bold = true;
                    continue;
                }
                if (code != 'r') continue;
                bold = false;
                continue;
            }
            int adv = this.getGlyph((char)ch).advance;
            w += adv;
            if (!bold || adv <= 0) continue;
            ++w;
        }
        widest = Math.max(widest, w);
        return widest;
    }

    public String fit(String text, int maxWidth) {
        int cw;
        if (text == null) {
            return "";
        }
        if (this.getStringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "\u2026";
        int ellipsisWidth = this.getStringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        int width = 0;
        for (int i = 0; i < text.length() && width + (cw = this.getGlyph((char)text.charAt((int)i)).advance) + ellipsisWidth <= maxWidth; ++i) {
            sb.append(text.charAt(i));
            width += cw;
        }
        return sb.append(ellipsis).toString();
    }

    static {
        Font[] all;
        MATRIX = BufferUtils.createFloatBuffer((int)16);
        try {
            all = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames() == null ? new Font[]{} : RcFontRenderer.streamAllFamilies();
        }
        catch (Throwable t) {
            all = new Font[]{};
        }
        FALLBACK_FONTS = all;
        PALETTE = new int[]{0, 170, 43520, 43690, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    }

    private static class Glyph {
        float u0;
        float v0;
        float u1;
        float v1;
        float width;
        float height;
        float xOff;
        int advance;
        float yOff;
        int page;

        private Glyph() {
        }
    }
}

