package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.GlStateManager
 *  net.minecraft.client.renderer.OpenGlHelper
 *  net.minecraft.client.renderer.Tessellator
 *  net.minecraft.client.renderer.WorldRenderer
 *  net.minecraft.client.renderer.vertex.DefaultVertexFormats
 *  net.minecraft.client.shader.Framebuffer
 *  org.lwjgl.opengl.GL11
 */

import meowtils.furiahvisuals.core.FuriahsVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.opengl.GL11;

public final class MenuBlur {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static Framebuffer scene;
    private static Framebuffer ping;
    private static Framebuffer pong;
    private static GlShader shader;
    private static boolean unavailable;
    private static int bufW;
    private static int bufH;

    private MenuBlur() {
    }

    public static void reset() {
        MenuBlur.delete(scene);
        MenuBlur.delete(ping);
        MenuBlur.delete(pong);
        scene = null;
        ping = null;
        pong = null;
        bufW = -1;
        bufH = -1;
        unavailable = false;
    }

    private static void delete(Framebuffer fb) {
        if (fb != null) {
            fb.deleteFramebuffer();
        }
    }

    public static boolean isAvailable() {
        return !unavailable && OpenGlHelper.shadersSupported && !MenuBlur.mc.gameSettings.anaglyph;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static boolean draw(float alpha, int radius) {
        int hh;
        int hw;
        if (alpha <= 0.01f || !MenuBlur.isAvailable()) {
            return false;
        }
        Framebuffer main = mc.getFramebuffer();
        if (main == null || main.framebufferWidth <= 0 || main.framebufferHeight <= 0) {
            return false;
        }
        int w = main.framebufferWidth;
        int h = main.framebufferHeight;
        if (shader == null && (shader = GlShader.load("menublur")).isErrored()) {
            unavailable = true;
            return false;
        }
        if (scene == null || bufW != w || bufH != h) {
            MenuBlur.delete(scene);
            MenuBlur.delete(ping);
            MenuBlur.delete(pong);
            scene = new Framebuffer(w, h, false);
            scene.setFramebufferFilter(9729);
            hw = Math.max(1, w / 2);
            hh = Math.max(1, h / 2);
            ping = new Framebuffer(hw, hh, false);
            ping.setFramebufferFilter(9729);
            pong = new Framebuffer(hw, hh, false);
            pong.setFramebufferFilter(9729);
            bufW = w;
            bufH = h;
        }
        hw = Math.max(1, w / 2);
        hh = Math.max(1, h / 2);
        float sigma = Math.max(0.5f, (float)radius * 0.25f);
        GlStateManager.matrixMode((int)5889);
        GlStateManager.pushMatrix();
        GlStateManager.matrixMode((int)5888);
        GlStateManager.pushMatrix();
        GlStateManager.disableBlend();
        GlStateManager.disableDepth();
        GlStateManager.depthMask((boolean)false);
        GlStateManager.enableTexture2D();
        GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.setActiveTexture((int)33984);
        try {
            MenuBlur.bindTarget(scene, w, h);
            main.bindFramebufferTexture();
            MenuBlur.quad(w, h);
            shader.bind();
            shader.set1i("DiffuseSampler", 0);
            shader.set2f("TexelSize", 1.0f / (float)hw, 1.0f / (float)hh);
            shader.set1f("Sigma", sigma);
            for (int pass = 0; pass < 2; ++pass) {
                MenuBlur.bindTarget(ping, hw, hh);
                (pass == 0 ? scene : pong).bindFramebufferTexture();
                shader.set2f("Direction", 1.0f, 0.0f);
                MenuBlur.quad(hw, hh);
                MenuBlur.bindTarget(pong, hw, hh);
                ping.bindFramebufferTexture();
                shader.set2f("Direction", 0.0f, 1.0f);
                MenuBlur.quad(hw, hh);
            }
            shader.unbind();
            MenuBlur.bindTarget(main, w, h);
            pong.bindFramebufferTexture();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)alpha);
            MenuBlur.quad(w, h);
        }
        catch (Throwable t) {
            unavailable = true;
            FuriahsVisuals.LOG.error("RC Client: menu blur failed, falling back: " + t);
            boolean bl = false;
            return bl;
        }
        finally {
            if (shader != null) {
                shader.unbind();
            }
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            GlStateManager.enableTexture2D();
            GlStateManager.enableDepth();
            GlStateManager.depthMask((boolean)true);
            main.bindFramebuffer(true);
            GlStateManager.matrixMode((int)5889);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode((int)5888);
            GlStateManager.popMatrix();
        }
        return true;
    }

    private static void bindTarget(Framebuffer fb, int w, int h) {
        fb.framebufferClear();
        fb.bindFramebuffer(true);
        GlStateManager.matrixMode((int)5889);
        GlStateManager.loadIdentity();
        GlStateManager.ortho((double)0.0, (double)w, (double)h, (double)0.0, (double)1000.0, (double)3000.0);
        GlStateManager.matrixMode((int)5888);
        GlStateManager.loadIdentity();
        GlStateManager.translate((float)0.0f, (float)0.0f, (float)-2000.0f);
    }

    private static void quad(int w, int h) {
        GlStateManager.enableTexture2D();
        GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_TEX);
        wr.pos(0.0, (double)h, 0.0).tex(0.0, 1.0).endVertex();
        wr.pos((double)w, (double)h, 0.0).tex(1.0, 1.0).endVertex();
        wr.pos((double)w, 0.0, 0.0).tex(1.0, 0.0).endVertex();
        wr.pos(0.0, 0.0, 0.0).tex(0.0, 0.0).endVertex();
        tess.draw();
        GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
    }

    static {
        bufW = -1;
        bufH = -1;
    }
}

