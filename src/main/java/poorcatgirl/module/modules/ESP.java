package poorcatgirl.module.modules;

import poorcatgirl.Poorcatgirl;
import poorcatgirl.enums.ChatColors;
import poorcatgirl.event.EventTarget;
import poorcatgirl.event.types.Priority;
import poorcatgirl.events.Render2DEvent;
import poorcatgirl.events.Render3DEvent;
import poorcatgirl.events.ResizeEvent;
import poorcatgirl.mixin.IAccessorEntityRenderer;
import poorcatgirl.mixin.IAccessorRenderManager;
import poorcatgirl.module.Module;
import poorcatgirl.util.ColorUtil;
import poorcatgirl.util.RenderUtil;
import poorcatgirl.util.TeamUtil;
import poorcatgirl.util.shader.GlowShader;
import poorcatgirl.util.shader.OutlineShader;
import poorcatgirl.property.properties.BooleanProperty;
import poorcatgirl.property.properties.ModeProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import javax.vecmath.Vector4d;
import java.awt.*;
import java.util.List;

public class ESP extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private final OutlineShader outlineRenderer = new OutlineShader();
    private final GlowShader glowShader = new GlowShader();
    private Framebuffer framebuffer = null;
    private boolean outline = true;
    private boolean glow = true;
    /** visiblePlayers 的一帧缓存，避免两个渲染回调重复过滤。 */
    private List<EntityPlayer> cachedPlayers;
    private long cacheSeq;
    public final ModeProperty mode = new ModeProperty("mode", 6, new String[]{"NONE", "2D", "3D", "OUTLINE", "FAKECORNER", "FAKE2D", "ROUND2D"});
    public final ModeProperty color = new ModeProperty("color", 0, new String[]{"DEFAULT", "TEAMS", "HUD"});
    public final ModeProperty healthBar = new ModeProperty("health-bar", 0, new String[]{"NONE", "2D", "RAVEN"});
    public final BooleanProperty players = new BooleanProperty("players", true);
    public final BooleanProperty friends = new BooleanProperty("friends", true);
    public final BooleanProperty enemies = new BooleanProperty("enemies", true);
    public final BooleanProperty self = new BooleanProperty("self", false);
    public final BooleanProperty bots = new BooleanProperty("bots", false);

    private boolean shouldRenderPlayer(EntityPlayer entityPlayer) {
        if (entityPlayer.deathTime > 0) {
            return false;
        } else if (mc.getRenderViewEntity().getDistanceToEntity(entityPlayer) > 512.0F) {
            return false;
        } else if (!entityPlayer.ignoreFrustumCheck && !RenderUtil.isInViewFrustum(entityPlayer.getEntityBoundingBox(), 0.1F)) {
            return false;
        } else if (entityPlayer != mc.thePlayer && entityPlayer != mc.getRenderViewEntity()) {
            if (TeamUtil.isBot(entityPlayer)) {
                return this.bots.getValue();
            } else if (TeamUtil.isFriend(entityPlayer)) {
                return this.friends.getValue();
            } else {
                return TeamUtil.isTarget(entityPlayer) ? this.enemies.getValue() : this.players.getValue();
            }
        } else {
            return this.self.getValue() && mc.gameSettings.thirdPersonView != 0;
        }
    }

    private Color getEntityColor(EntityPlayer entityPlayer) {
        if (TeamUtil.isFriend(entityPlayer)) {
            return Poorcatgirl.friendManager.getColor();
        } else if (TeamUtil.isTarget(entityPlayer)) {
            return Poorcatgirl.targetManager.getColor();
        } else {
            switch (this.color.getValue()) {
                case 0:
                    return TeamUtil.getTeamColor(entityPlayer, 1.0F);
                case 1:
                    int teamColor = TeamUtil.isSameTeam(entityPlayer) ? ChatColors.BLUE.toAwtColor() : ChatColors.RED.toAwtColor();
                    return new Color(teamColor);
                case 2:
                    int hudColor = ((HUD) Poorcatgirl.moduleManager.modules.get(HUD.class)).getColor(System.currentTimeMillis()).getRGB();
                    return new Color(hudColor);
                default:
                    return new Color(-1);
            }
        }
    }

    public ESP() {
        super("ESP", false);
    }

    public boolean isOutlineEnabled() {
        return this.outline;
    }

    /**
     * 取出这一帧需要画 ESP 的玩家。
     * <p>
     * 原来每个渲染回调都重新 stream 一遍 {@code getLoadedEntitiesSorted()}，
     * 一次渲染里被调两次、加上排序本身，就是纯重复劳动。
     * 这里按 {@code frameSeq} 缓存一帧的结果，两个回调共用。
     */
    private List<EntityPlayer> visiblePlayers() {
        long seq = this.cacheSeq;
        long now = System.nanoTime();
        if (this.cachedPlayers != null && now - seq < 1_000_000L) {
            return this.cachedPlayers;
        }
        List<Entity> loaded = TeamUtil.getLoadedEntitiesSorted();
        List<EntityPlayer> out = new java.util.ArrayList<EntityPlayer>(loaded.size());
        for (int i = 0; i < loaded.size(); i++) {
            Entity e = loaded.get(i);
            if (e instanceof EntityPlayer && this.shouldRenderPlayer((EntityPlayer) e)) {
                out.add((EntityPlayer) e);
            }
        }
        this.cachedPlayers = out;
        this.cacheSeq = now;
        return out;
    }

    public boolean isGlowEnabled() {
        return this.glow;
    }

    @EventTarget
    public void onResize(ResizeEvent event) {
        if (this.framebuffer != null) {
            this.framebuffer.deleteFramebuffer();
            this.framebuffer = null;
        }
        // 与渲染路径一致：带深度缓冲，否则重渲染实体时深度测试会失效。
        this.framebuffer = new Framebuffer(mc.displayWidth, mc.displayHeight, true);
    }

    @EventTarget(Priority.HIGH)
    public void onRender(Render2DEvent event) {
        if (this.isEnabled() && (this.mode.getValue() == 1 || this.mode.getValue() == 3 || this.mode.getValue() == 6 || this.healthBar.getValue() == 1)) {
            List<EntityPlayer> renderedEntities = this.visiblePlayers();
            if (!renderedEntities.isEmpty()) {
                if (this.mode.getValue() == 3) {
                    GlStateManager.pushMatrix();
                    GlStateManager.pushAttrib();
                    if (this.framebuffer == null
                            || this.framebuffer.framebufferWidth != mc.displayWidth
                            || this.framebuffer.framebufferHeight != mc.displayHeight) {
                        if (this.framebuffer != null) {
                            this.framebuffer.deleteFramebuffer();
                        }
                        this.framebuffer = new Framebuffer(mc.displayWidth, mc.displayHeight, true);
                    }
                    // 带深度的 FBO 必须连深度一起清，否则上一帧的深度残留
                    // 会让这一帧的实体被整片剔除，表现出来就是 ESP 闪烁 / 不显示。
                    this.framebuffer.framebufferClear();
                    this.framebuffer.bindFramebuffer(false);
                    ((IAccessorEntityRenderer) mc.entityRenderer).callSetupCameraTransform(event.getPartialTicks(), 0);
                    boolean shadow = mc.gameSettings.entityShadows;
                    mc.gameSettings.entityShadows = false;
                    this.outline = false;
                    this.glow = false;
                    this.glowShader.use();
                    for (int i = 0; i < renderedEntities.size(); i++) {
                        EntityPlayer player = renderedEntities.get(i);
                        Color entityColor = this.getEntityColor(player);
                        this.glowShader.W(entityColor);
                        boolean invisible = player.isInvisible();
                        player.setInvisible(false);
                        mc.getRenderManager().renderEntityStatic(player, event.getPartialTicks(), true);
                        player.setInvisible(invisible);
                    }
                    this.glowShader.stop();
                    this.glow = true;
                    this.outline = true;
                    mc.gameSettings.entityShadows = shadow;
                    mc.entityRenderer.disableLightmap();
                    mc.entityRenderer.setupOverlayRendering();
                    mc.getFramebuffer().bindFramebuffer(false);
                    this.outlineRenderer.use();
                    RenderUtil.drawFramebuffer(this.framebuffer);
                    this.outlineRenderer.stop();
                    mc.getFramebuffer().bindFramebuffer(false);
                    GlStateManager.popAttrib();
                    GlStateManager.popMatrix();
                }
                if (this.mode.getValue() == 1 || this.mode.getValue() == 6 || this.healthBar.getValue() == 1) {
                    RenderUtil.enableRenderState();
                    double scaleFactor = new ScaledResolution(mc).getScaleFactor();
                    double scale = scaleFactor / Math.pow(scaleFactor, 2.0);
                    GlStateManager.pushMatrix();
                    GlStateManager.scale(scale, scale, scale);
                    for (EntityPlayer player : renderedEntities) {
                        ((IAccessorEntityRenderer) mc.entityRenderer).callSetupCameraTransform(event.getPartialTicks(), 0);
                        Vector4d screenPosition = RenderUtil.projectToScreen(player, scaleFactor);
                        mc.entityRenderer.setupOverlayRendering();
                        if (screenPosition != null) {
                            float x = (float) screenPosition.x;
                            float y = (float) screenPosition.y;
                            float z = (float) screenPosition.z;
                            float w = (float) screenPosition.w;
                            if (this.mode.getValue() == 1) {
                                int color = this.getEntityColor(player).getRGB();
                                RenderUtil.drawOutlineRect(x, y, z, w, 3.0F, 0, (color & 16579836) >> 2 | color & 0xFF000000);
                                RenderUtil.drawOutlineRect(x, y, z, w, 1.5F, 0, color);
                            }
                            if (this.mode.getValue() == 6) {
                                int color = this.getEntityColor(player).getRGB();
                                float boxWidth = z - x;
                                float boxHeight = w - y;
                                if (boxWidth > 2.0F && boxHeight > 2.0F) {
                                    float radius = Math.min(6.0F, Math.min(boxWidth, boxHeight) * 0.25F);
                                    int shadow = 0x66000000;
                                    RenderUtil.drawRoundedRectOutline(x, y, boxWidth, boxHeight, radius, 1.0F, shadow, true, true, true, true);
                                    if (boxWidth > 4.0F && boxHeight > 4.0F) {
                                        RenderUtil.drawRoundedRectOutline(x + 1.0F, y + 1.0F, boxWidth - 2.0F, boxHeight - 2.0F, Math.max(radius - 1.0F, 0.0F), 1.0F, shadow, true, true, true, true);
                                    }
                                    RenderUtil.drawRoundedRectOutline(x + 0.5F, y + 0.5F, boxWidth - 1.0F, boxHeight - 1.0F, Math.max(radius - 0.5F, 0.0F), 1.0F, color, true, true, true, true);
                                }
                            }
                            if (this.healthBar.getValue() == 1) {
                                float heal = player.getHealth() + player.getAbsorptionAmount();
                                float percent = Math.min(Math.max(heal / player.getMaxHealth(), 0.0F), 1.0F);
                                float box = (z - x) * 0.08F;
                                Color healthColor = ColorUtil.getHealthBlend(percent);
                                RenderUtil.drawLine(x - box, y, x - box, w, 3.0F, ColorUtil.darker(healthColor, 0.2F).getRGB());
                                RenderUtil.drawLine(x - box, w, x - box, w + (y - w) * percent, 1.5F, healthColor.getRGB());
                            }
                        }
                    }
                    GlStateManager.popMatrix();
                    RenderUtil.disableRenderState();
                }
            }
        }
    }

    @EventTarget
    public void onRender(Render3DEvent event) {
        if (this.isEnabled() && (this.mode.getValue() == 2 || this.mode.getValue() == 4 || this.mode.getValue() == 5 || this.healthBar.getValue() == 2)) {
            RenderUtil.enableRenderState();
            for (EntityPlayer player : this.visiblePlayers()) {
                if (player.ignoreFrustumCheck || RenderUtil.isInViewFrustum(player.getEntityBoundingBox(), 0.1F)) {
                    if (this.mode.getValue() == 2) {
                        Color color = this.getEntityColor(player);
                        RenderUtil.drawEntityBoundingBox(player, color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha(), 1.5F, 0.1F);
                        GlStateManager.resetColor();
                    }
                    if (this.mode.getValue() == 4) {
                        Color color = this.getEntityColor(player);
                        RenderUtil.drawCornerESP(player, color.getRed() / 255.0F, color.getGreen() / 255.0F, color.getBlue() / 255.0F);
                    }
                    if (this.mode.getValue() == 5) {
                        Color color = this.getEntityColor(player);
                        RenderUtil.drawFake2DESP(player, color.getRed() / 255.0F, color.getGreen() / 255.0F, color.getBlue() / 255.0F);
                    }
                    if (this.healthBar.getValue() == 2) {
                        double x = RenderUtil.lerpDouble(player.posX, player.lastTickPosX, event.getPartialTicks())
                                - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
                        double y = RenderUtil.lerpDouble(player.posY, player.lastTickPosY, event.getPartialTicks())
                                - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY()
                                - 0.1F;
                        double z = RenderUtil.lerpDouble(player.posZ, player.lastTickPosZ, event.getPartialTicks())
                                - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
                        GlStateManager.pushMatrix();
                        GlStateManager.translate(x, y, z);
                        GlStateManager.rotate(mc.getRenderManager().playerViewY * -1.0F, 0.0F, 1.0F, 0.0F);
                        float heal = player.getHealth() + player.getAbsorptionAmount();
                        float percent = Math.min(Math.max(heal / player.getMaxHealth(), 0.0F), 1.0F);
                        Color healthColor = ColorUtil.getHealthBlend(percent);
                        float height = player.height + 0.2F;
                        RenderUtil.drawRect3D(0.57250005F, -0.027500002F, 0.7275F, height + 0.027500002F, Color.black.getRGB());
                        RenderUtil.drawRect3D(0.6F, 0.0F, 0.70000005F, height, Color.darkGray.getRGB());
                        RenderUtil.drawRect3D(0.6F, 0.0F, 0.70000005F, height * percent, healthColor.getRGB());
                        GlStateManager.popMatrix();
                    }
                }
            }
            RenderUtil.disableRenderState();
        }
    }
}