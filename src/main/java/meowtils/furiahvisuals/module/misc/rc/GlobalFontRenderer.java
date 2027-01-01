package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.FontRenderer
 *  net.minecraft.util.ResourceLocation
 */

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;

public class GlobalFontRenderer
extends FontRenderer {
    public static final int LINE_BOX = 9;
    private static final int AWT_SIZE = 7;
    private static final int OWN_ATLAS = 0;
    private static final int OWN_VANILLA = 1;
    private final RcFontRenderer impl = new RcFontRenderer(9, 7);

    public GlobalFontRenderer() {
        super(Minecraft.getMinecraft().gameSettings, new ResourceLocation("textures/font/ascii.png"), Minecraft.getMinecraft().getTextureManager(), false);
        this.loadVanillaMetrics();
    }

    private void loadVanillaMetrics() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.getResourceManager() == null) {
                return;
            }
            this.onResourceManagerReload(mc.getResourceManager());
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public boolean fitsLineBox() {
        return this.impl.getDescent() <= 2;
    }

    public int drawString(String text, float x, float y, int color, boolean dropShadow) {
        return Math.round(this.drawMixed(text, x, y, color, dropShadow));
    }

    public int drawStringWithShadow(String text, float x, float y, int color) {
        return Math.round(this.drawMixed(text, x, y, color, true));
    }

    public int drawString(String text, int x, int y, int color) {
        return Math.round(this.drawMixed(text, x, y, color, true));
    }

    public int getStringWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return super.getStringWidth(text);
    }

    public int getCharWidth(char character) {
        if (character == '\u00a7') {
            return -1;
        }
        if (character == '\n') {
            return 0;
        }
        if (this.owns(character) == 0) {
            return this.impl.charAdvance(character);
        }
        return super.getCharWidth(character);
    }

    public String trimStringToWidth(String text, int width, boolean reverse) {
        String out = super.trimStringToWidth(text, width, reverse);
        if (out.length() == text.length() && text.length() > 1 && this.getStringWidth(text) > width) {
            int keep;
            for (keep = text.length() - 1; keep > 0 && this.getStringWidth(text.substring(0, keep)) > width; --keep) {
            }
            out = text.substring(0, keep);
        }
        return out;
    }

    private float drawMixed(String text, float x, float y, int color, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return x;
        }
        float startX = x;
        float lineY = y;
        StringBuilder run = new StringBuilder();
        int owner = -1;
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (GlobalFontRenderer.isFormatStart(text, i)) {
                run.append(c).append(text.charAt(++i));
                continue;
            }
            if (c == '\n') {
                if (owner != -1) {
                    x = this.flush(run.toString(), x, lineY, color, shadow, owner);
                    run.setLength(0);
                    owner = -1;
                }
                x = startX;
                lineY += 9.0f;
                continue;
            }
            int want = this.owns(c);
            if (owner == -1) {
                owner = want;
            } else if (want != owner) {
                x = this.flush(run.toString(), x, lineY, color, shadow, owner);
                run.setLength(0);
                owner = want;
            }
            run.append(c);
        }
        if (run.length() > 0) {
            x = this.flush(run.toString(), x, lineY, color, shadow, owner);
        }
        return x;
    }

    private float flush(String run, float x, float y, int color, boolean shadow, int owner) {
        if (run.isEmpty()) {
            return x;
        }
        if (owner == 0) {
            return this.impl.drawText(run, x, y, color, shadow, true);
        }
        return super.drawString(run, x, y, color, shadow);
    }

    private int owns(char c) {
        return this.impl.canDisplay(c) ? 0 : 1;
    }

    private static boolean isFormatStart(String text, int i) {
        return text.charAt(i) == '\u00a7' && i + 1 < text.length();
    }
}

