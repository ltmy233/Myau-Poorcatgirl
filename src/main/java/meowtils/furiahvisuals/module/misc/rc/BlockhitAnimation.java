package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.Block
 *  net.minecraft.block.material.Material
 *  net.minecraft.block.state.IBlockState
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.entity.AbstractClientPlayer
 *  net.minecraft.client.entity.EntityPlayerSP
 *  net.minecraft.client.renderer.ActiveRenderInfo
 *  net.minecraft.client.renderer.EntityRenderer
 *  net.minecraft.client.renderer.GlStateManager
 *  net.minecraft.client.renderer.ItemModelMesher
 *  net.minecraft.client.renderer.ItemRenderer
 *  net.minecraft.client.renderer.OpenGlHelper
 *  net.minecraft.client.renderer.RenderGlobal
 *  net.minecraft.client.renderer.RenderHelper
 *  net.minecraft.client.renderer.Tessellator
 *  net.minecraft.client.renderer.WorldRenderer
 *  net.minecraft.client.renderer.block.model.BakedQuad
 *  net.minecraft.client.renderer.block.model.ItemCameraTransforms$TransformType
 *  net.minecraft.client.renderer.entity.Render
 *  net.minecraft.client.renderer.entity.RenderItem
 *  net.minecraft.client.renderer.entity.RenderManager
 *  net.minecraft.client.renderer.entity.RenderPlayer
 *  net.minecraft.client.renderer.texture.TextureManager
 *  net.minecraft.client.renderer.texture.TextureMap
 *  net.minecraft.client.renderer.texture.TextureUtil
 *  net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer
 *  net.minecraft.client.renderer.vertex.DefaultVertexFormats
 *  net.minecraft.client.resources.model.IBakedModel
 *  net.minecraft.client.resources.model.ModelResourceLocation
 *  net.minecraft.client.settings.GameSettings
 *  net.minecraft.entity.Entity
 *  net.minecraft.entity.EntityLivingBase
 *  net.minecraft.entity.passive.EntityAnimal
 *  net.minecraft.entity.player.EntityPlayer
 *  net.minecraft.init.Items
 *  net.minecraft.item.EnumAction
 *  net.minecraft.item.Item
 *  net.minecraft.item.ItemFishingRod
 *  net.minecraft.item.ItemMap
 *  net.minecraft.item.ItemStack
 *  net.minecraft.potion.Potion
 *  net.minecraft.util.AxisAlignedBB
 *  net.minecraft.util.BlockPos
 *  net.minecraft.util.EnumFacing
 *  net.minecraft.util.EnumWorldBlockLayer
 *  net.minecraft.util.MathHelper
 *  net.minecraft.util.MovingObjectPosition
 *  net.minecraft.util.MovingObjectPosition$MovingObjectType
 *  net.minecraft.util.ResourceLocation
 *  net.minecraft.util.Vec3
 *  net.minecraft.world.IBlockAccess
 *  net.minecraft.world.World
 *  net.minecraft.world.storage.MapData
 *  net.minecraftforge.client.ForgeHooksClient
 *  net.minecraftforge.client.event.RenderHandEvent
 *  net.minecraftforge.client.model.pipeline.LightUtil
 *  net.minecraftforge.fml.common.eventhandler.SubscribeEvent
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.util.glu.Project
 */

import java.util.List;
import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.hud.HudGlint;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

public class BlockhitAnimation {
    private static final RcFieldAccess<Float> prevEquippedProgress = new RcFieldAccess(ItemRenderer.class, "prevEquippedProgress", new String[]{"field_78451_d"}, Float.TYPE);
    private static final RcFieldAccess<Float> equippedProgress = new RcFieldAccess(ItemRenderer.class, "equippedProgress", new String[]{"field_78454_c"}, Float.TYPE);
    private static final RcFieldAccess<Float> fovModifierHandPrev = new RcFieldAccess(EntityRenderer.class, "fovModifierHandPrev", new String[]{"field_78506_S"}, Float.TYPE);
    private static final RcFieldAccess<Float> fovModifierHand = new RcFieldAccess(EntityRenderer.class, "fovModifierHand", new String[]{"field_78507_R"}, Float.TYPE);
    private static final RcFieldAccess<Boolean> cloudFog = new RcFieldAccess(EntityRenderer.class, "cloudFog", new String[]{"field_78500_U"}, Boolean.TYPE);
    private static final RcFieldAccess<ItemModelMesher> modelMesher = new RcFieldAccess(RenderItem.class, "itemModelMesher", new String[]{"field_175059_m"}, ItemModelMesher.class);
    private static final ResourceLocation RES_ITEM_GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");
    private int farPlaneDistance;
    private ItemStack itemToRender;
    private Minecraft mc = Minecraft.getMinecraft();
    private GameSettings gameSettings;
    private EntityRenderer entityRenderer;
    private ItemRenderer itemRenderer;
    private RenderManager renderManager;
    private ItemModelMesher itemModelMesher;
    private boolean init;
    private float glintSwing;
    private static long diagTick;

    public BlockhitAnimation() {
        this.gameSettings = this.mc.gameSettings;
    }

    private void init() {
        if (!this.init) {
            this.init = true;
            this.entityRenderer = this.mc.entityRenderer;
            this.itemRenderer = this.mc.getItemRenderer();
            this.renderManager = this.mc.getRenderManager();
        }
        this.itemModelMesher = modelMesher.get(this.mc.getRenderItem());
        this.farPlaneDistance = this.gameSettings.renderDistanceChunks << 4;
        this.itemToRender = this.mc.thePlayer.getCurrentEquippedItem();
    }

    @SubscribeEvent
    public void onRenderFirstHand(RenderHandEvent e) {
        // 诊断：确认旧版动画这条 RenderHandEvent 路径到底有没有被触发。
        if (diagTick++ % 240 == 0) {
            boolean held = this.mc.thePlayer != null && this.mc.thePlayer.getHeldItem() != null;
            boolean effect = held && this.mc.thePlayer.getHeldItem().hasEffect();
            FuriahsVisuals.LOG.info("RC diag hand: oldAnim={} held={} effect={} canceled={}",
                    new Object[]{RcOptions.oldAnimations, held, effect, e.isCanceled()});
        }
        // FuriahVisuals 的主开关：旧版动画那页关着就不接管手部渲染。
        if (!RcOptions.oldAnimations) {
            return;
        }
        this.init();
        if (this.mc.thePlayer == null || this.mc.thePlayer.getHeldItem() == null || e.isCanceled()) {
            return;
        }
        e.setCanceled(true);
        this.attemptSwing();
        this.renderHand(e.partialTicks, e.renderPass);
        this.renderWorldDirections(e.partialTicks);
    }

    private void renderHand(float partialTicks, int renderPass) {
        GlStateManager.matrixMode((int)5889);
        GlStateManager.loadIdentity();
        float f1 = 0.07f;
        if (this.gameSettings.anaglyph) {
            GlStateManager.translate((float)((float)(-((renderPass << 1) - 1)) * f1), (float)0.0f, (float)0.0f);
        }
        Project.gluPerspective((float)this.getFOVModifier(partialTicks, false), (float)((float)this.mc.displayWidth / (float)this.mc.displayHeight), (float)0.05f, (float)(this.farPlaneDistance << 1));
        GlStateManager.matrixMode((int)5888);
        GlStateManager.loadIdentity();
        if (this.gameSettings.anaglyph) {
            GlStateManager.translate((float)((float)((renderPass << 1) - 1) * 0.1f), (float)0.0f, (float)0.0f);
        }
        GlStateManager.pushMatrix();
        this.hurtCameraEffect(partialTicks);
        if (this.gameSettings.viewBobbing) {
            this.setupViewBobbing(partialTicks);
        }
        boolean flag = this.mc.getRenderViewEntity() instanceof EntityLivingBase && ((EntityLivingBase)this.mc.getRenderViewEntity()).isPlayerSleeping();
        boolean bl = flag;
        if (!(this.gameSettings.thirdPersonView != 0 || flag || this.gameSettings.hideGUI || this.mc.playerController.isSpectator())) {
            this.entityRenderer.enableLightmap();
            this.renderItemInFirstPerson(partialTicks);
            this.entityRenderer.disableLightmap();
        }
        GlStateManager.popMatrix();
        if (this.gameSettings.thirdPersonView == 0 && !flag) {
            this.itemRenderer.renderOverlays(partialTicks);
            this.hurtCameraEffect(partialTicks);
        }
        if (this.gameSettings.viewBobbing) {
            this.setupViewBobbing(partialTicks);
        }
    }

    private void renderWorldDirections(float partialTicks) {
        if (this.gameSettings.showDebugInfo && !this.gameSettings.hideGUI && !this.mc.thePlayer.hasReducedDebug() && !this.gameSettings.reducedDebugInfo) {
            Entity entity = this.mc.getRenderViewEntity();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
            GL11.glLineWidth((float)1.0f);
            GlStateManager.disableTexture2D();
            GlStateManager.depthMask((boolean)false);
            GlStateManager.pushMatrix();
            GlStateManager.matrixMode((int)5888);
            GlStateManager.loadIdentity();
            this.orientCamera(partialTicks);
            GlStateManager.translate((float)0.0f, (float)entity.getEyeHeight(), (float)0.0f);
            RenderGlobal.drawOutlinedBoundingBox((AxisAlignedBB)new AxisAlignedBB(0.0, 0.0, 0.0, 0.005, 1.0E-4, 1.0E-4), (int)255, (int)0, (int)0, (int)255);
            RenderGlobal.drawOutlinedBoundingBox((AxisAlignedBB)new AxisAlignedBB(0.0, 0.0, 0.0, 1.0E-4, 1.0E-4, 0.005), (int)0, (int)0, (int)255, (int)255);
            RenderGlobal.drawOutlinedBoundingBox((AxisAlignedBB)new AxisAlignedBB(0.0, 0.0, 0.0, 1.0E-4, 0.0033, 1.0E-4), (int)0, (int)255, (int)0, (int)255);
            GlStateManager.popMatrix();
            GlStateManager.depthMask((boolean)true);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
        }
    }

    private void orientCamera(float p_78467_1_) {
        Entity entity = this.mc.getRenderViewEntity();
        float f1 = entity.getEyeHeight();
        double d0 = entity.prevPosX + (entity.posX - entity.prevPosX) * (double)p_78467_1_;
        double d1 = entity.prevPosY + (entity.posY - entity.prevPosY) * (double)p_78467_1_ + (double)f1;
        double d2 = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * (double)p_78467_1_;
        if (entity instanceof EntityLivingBase && ((EntityLivingBase)entity).isPlayerSleeping()) {
            f1 = (float)((double)f1 + 1.0);
            GlStateManager.translate((float)0.0f, (float)0.3f, (float)0.0f);
            if (!this.gameSettings.debugCamEnable) {
                BlockPos blockpos = new BlockPos(entity);
                IBlockState iblockstate = this.mc.theWorld.getBlockState(blockpos);
                ForgeHooksClient.orientBedCamera((IBlockAccess)this.mc.theWorld, (BlockPos)blockpos, (IBlockState)iblockstate, (Entity)entity);
                GlStateManager.rotate((float)(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * p_78467_1_ + 180.0f), (float)0.0f, (float)-1.0f, (float)0.0f);
                GlStateManager.rotate((float)(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * p_78467_1_), (float)-1.0f, (float)0.0f, (float)0.0f);
            }
        } else if (this.gameSettings.thirdPersonView > 0) {
            double d3 = 4.0;
            if (this.gameSettings.debugCamEnable) {
                GlStateManager.translate((float)0.0f, (float)0.0f, (float)((float)(-d3)));
            } else {
                float f2 = entity.rotationYaw;
                float f3 = entity.rotationPitch;
                if (this.gameSettings.thirdPersonView == 2) {
                    f3 += 180.0f;
                }
                double d4 = (double)(-MathHelper.sin((float)(f2 / 180.0f * (float)Math.PI))) * (double)MathHelper.cos((float)(f3 / 180.0f * (float)Math.PI)) * d3;
                double d5 = (double)MathHelper.cos((float)(f2 / 180.0f * (float)Math.PI)) * (double)MathHelper.cos((float)(f3 / 180.0f * (float)Math.PI)) * d3;
                double d6 = (double)(-MathHelper.sin((float)(f3 / 180.0f * (float)Math.PI))) * d3;
                for (int i = 0; i < 8; ++i) {
                    double d7;
                    MovingObjectPosition movingobjectposition;
                    float f4 = (i & 1) * 2 - 1;
                    float f5 = (i >> 1 & 1) * 2 - 1;
                    float f6 = (i >> 2 & 1) * 2 - 1;
                    if ((movingobjectposition = this.mc.theWorld.rayTraceBlocks(new Vec3(d0 + (double)(f4 *= 0.1f), d1 + (double)(f5 *= 0.1f), d2 + (double)(f6 *= 0.1f)), new Vec3(d0 - d4 + (double)f4 + (double)f6, d1 - d6 + (double)f5, d2 - d5 + (double)f6))) == null || !((d7 = movingobjectposition.hitVec.distanceTo(new Vec3(d0, d1, d2))) < d3)) continue;
                    d3 = d7;
                }
                if (this.gameSettings.thirdPersonView == 2) {
                    GlStateManager.rotate((float)180.0f, (float)0.0f, (float)1.0f, (float)0.0f);
                }
                GlStateManager.rotate((float)(entity.rotationPitch - f3), (float)1.0f, (float)0.0f, (float)0.0f);
                GlStateManager.rotate((float)(entity.rotationYaw - f2), (float)0.0f, (float)1.0f, (float)0.0f);
                GlStateManager.translate((float)0.0f, (float)0.0f, (float)((float)(-d3)));
                GlStateManager.rotate((float)(f2 - entity.rotationYaw), (float)0.0f, (float)1.0f, (float)0.0f);
                GlStateManager.rotate((float)(f3 - entity.rotationPitch), (float)1.0f, (float)0.0f, (float)0.0f);
            }
        } else {
            GlStateManager.translate((float)0.0f, (float)0.0f, (float)-0.1f);
        }
        if (!this.gameSettings.debugCamEnable) {
            GlStateManager.rotate((float)(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * p_78467_1_), (float)1.0f, (float)0.0f, (float)0.0f);
            if (entity instanceof EntityAnimal) {
                EntityAnimal entityanimal = (EntityAnimal)entity;
                GlStateManager.rotate((float)(entityanimal.prevRotationYawHead + (entityanimal.rotationYawHead - entityanimal.prevRotationYawHead) * p_78467_1_ + 180.0f), (float)0.0f, (float)1.0f, (float)0.0f);
            } else {
                GlStateManager.rotate((float)(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * p_78467_1_ + 180.0f), (float)0.0f, (float)1.0f, (float)0.0f);
            }
        }
        GlStateManager.translate((float)0.0f, (float)(-f1), (float)0.0f);
        d0 = entity.prevPosX + (entity.posX - entity.prevPosX) * (double)p_78467_1_;
        d1 = entity.prevPosY + (entity.posY - entity.prevPosY) * (double)p_78467_1_ + (double)f1;
        d2 = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * (double)p_78467_1_;
        cloudFog.set(this.entityRenderer, this.mc.renderGlobal.hasCloudFog(d0, d1, d2, p_78467_1_));
    }

    private float getFOVModifier(float partialTicks, boolean p_78481_2_) {
        Block block;
        Entity entity = this.mc.getRenderViewEntity();
        float f1 = 70.0f;
        if (p_78481_2_) {
            f1 = this.gameSettings.fovSetting;
            float fovModifierHand = BlockhitAnimation.fovModifierHand.get(this.entityRenderer).floatValue();
            float fovModifierHandPrev = BlockhitAnimation.fovModifierHandPrev.get(this.entityRenderer).floatValue();
            f1 *= fovModifierHandPrev + (fovModifierHand - fovModifierHandPrev) * partialTicks;
        }
        if (entity instanceof EntityLivingBase && ((EntityLivingBase)entity).getHealth() <= 0.0f) {
            float f2 = (float)((EntityLivingBase)entity).deathTime + partialTicks;
            f1 /= (1.0f - 500.0f / (f2 + 500.0f)) * 2.0f + 1.0f;
        }
        if ((block = ActiveRenderInfo.getBlockAtEntityViewpoint((World)this.mc.theWorld, (Entity)entity, (float)partialTicks)).getMaterial() == Material.water) {
            f1 = f1 * 60.0f / 70.0f;
        }
        return f1;
    }

    private void hurtCameraEffect(float p_78482_1_) {
        if (this.mc.getRenderViewEntity() instanceof EntityLivingBase) {
            float f2;
            EntityLivingBase entitylivingbase = (EntityLivingBase)this.mc.getRenderViewEntity();
            float f1 = (float)entitylivingbase.hurtTime - p_78482_1_;
            if (entitylivingbase.getHealth() <= 0.0f) {
                f2 = (float)entitylivingbase.deathTime + p_78482_1_;
                GlStateManager.rotate((float)(40.0f - 8000.0f / (f2 + 200.0f)), (float)0.0f, (float)0.0f, (float)1.0f);
            }
            if (f1 < 0.0f) {
                return;
            }
            f1 /= (float)entitylivingbase.maxHurtTime;
            f1 = MathHelper.sin((float)(f1 * f1 * f1 * f1 * (float)Math.PI));
            f2 = entitylivingbase.attackedAtYaw;
            GlStateManager.rotate((float)(-f2), (float)0.0f, (float)1.0f, (float)0.0f);
            GlStateManager.rotate((float)(-f1 * 14.0f), (float)0.0f, (float)0.0f, (float)1.0f);
            GlStateManager.rotate((float)f2, (float)0.0f, (float)1.0f, (float)0.0f);
        }
    }

    private void setupViewBobbing(float p_78475_1_) {
        if (this.mc.getRenderViewEntity() instanceof EntityPlayer) {
            EntityPlayer entityplayer = (EntityPlayer)this.mc.getRenderViewEntity();
            float f1 = entityplayer.distanceWalkedModified - entityplayer.prevDistanceWalkedModified;
            float f2 = -(entityplayer.distanceWalkedModified + f1 * p_78475_1_);
            float f3 = entityplayer.prevCameraYaw + (entityplayer.cameraYaw - entityplayer.prevCameraYaw) * p_78475_1_;
            float f4 = entityplayer.prevCameraPitch + (entityplayer.cameraPitch - entityplayer.prevCameraPitch) * p_78475_1_;
            GlStateManager.translate((float)(MathHelper.sin((float)(f2 * (float)Math.PI)) * f3 * 0.5f), (float)(-Math.abs(MathHelper.cos((float)(f2 * (float)Math.PI)) * f3)), (float)0.0f);
            GlStateManager.rotate((float)(MathHelper.sin((float)(f2 * (float)Math.PI)) * f3 * 3.0f), (float)0.0f, (float)0.0f, (float)1.0f);
            GlStateManager.rotate((float)(Math.abs(MathHelper.cos((float)(f2 * (float)Math.PI - 0.2f)) * f3) * 5.0f), (float)1.0f, (float)0.0f, (float)0.0f);
            GlStateManager.rotate((float)f4, (float)1.0f, (float)0.0f, (float)0.0f);
        }
    }

    public void renderItemInFirstPerson(float p_78440_1_) {
        // 旧版动画开着时剑由这里接管（辉光走与剑同步的 swing 曲线），不再让给 Weapons。
        // 只有旧版动画关闭时才把第一人称视图模型让给 Weapons，避免两套手部渲染叠在一起。
        if (!RcOptions.oldAnimations && meowtils.furiahvisuals.module.weapons.WeaponHooks.firstPerson(this.itemToRender, p_78440_1_)) {
            RenderHelper.disableStandardItemLighting();
            return;
        }
        float equippedProgress = BlockhitAnimation.equippedProgress.get(this.itemRenderer).floatValue();
        float prevEquippedProgress = BlockhitAnimation.prevEquippedProgress.get(this.itemRenderer).floatValue();
        float f1 = 1.0f - (prevEquippedProgress + (equippedProgress - prevEquippedProgress) * p_78440_1_);
        EntityPlayerSP entityplayersp = this.mc.thePlayer;
        float f2 = entityplayersp.getSwingProgress(p_78440_1_);
        this.glintSwing = f2;
        // FuriahVisuals 的 HUD 辉光跟随剑的挥动：挥剑时用 swing 进度驱动扫光，
        // 剑停下（swing 归零）时交还 HudGlint 自己的时间驱动，避免辉光卡住。
        if (RcOptions.oldAnimations && entityplayersp.isSwingInProgress) {
            HudGlint.progressOverride = f2;
        } else {
            HudGlint.progressOverride = Float.NaN;
        }
        float f3 = entityplayersp.prevRotationPitch + (entityplayersp.rotationPitch - entityplayersp.prevRotationPitch) * p_78440_1_;
        float f4 = entityplayersp.prevRotationYaw + (entityplayersp.rotationYaw - entityplayersp.prevRotationYaw) * p_78440_1_;
        this.rotateArroundXAndY(f3, f4);
        this.setLightMapFromPlayer((AbstractClientPlayer)entityplayersp);
        this.rotateWithPlayerRotations(entityplayersp, p_78440_1_);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        if (this.itemToRender != null) {
            boolean rod = this.itemToRender.getItem() instanceof ItemFishingRod && RcOptions.oldRod;
            boolean bl = rod;
            if (this.itemToRender.getItem() instanceof ItemMap) {
                this.renderItemMap((AbstractClientPlayer)entityplayersp, f3, f1, f2);
            } else if (entityplayersp.getItemInUseCount() > 0) {
                EnumAction enumaction = this.itemToRender.getItemUseAction();
                float prevF2 = f2;
                switch (enumaction) {
                    case NONE: {
                        this.transformFirstPersonItem(f1, 0.0f, rod);
                        break;
                    }
                    case EAT: 
                    case DRINK: {
                        f2 = RcOptions.oldPunching ? f2 : 0.0f;
                        this.performDrinking((AbstractClientPlayer)entityplayersp, p_78440_1_);
                        this.transformFirstPersonItem(f1, f2, rod);
                        break;
                    }
                    case BLOCK: {
                        f2 = RcOptions.oldBlockhit ? f2 : 0.0f;
                        this.transformFirstPersonItem(f1, f2, rod);
                        this.doBlockTransformations();
                        break;
                    }
                    case BOW: {
                        f2 = RcOptions.oldPunching ? prevF2 : f2;
                        this.transformFirstPersonItem(f1, f2, rod);
                        this.doBowTransformations(p_78440_1_, (AbstractClientPlayer)entityplayersp);
                    }
                }
            } else {
                this.doItemUsedTransformations(f2);
                this.transformFirstPersonItem(f1, f2, rod);
            }
            this.renderItem((EntityLivingBase)entityplayersp, this.itemToRender, ItemCameraTransforms.TransformType.FIRST_PERSON);
        } else if (!entityplayersp.isInvisible()) {
            this.renderPlayerArm((AbstractClientPlayer)entityplayersp, f1, f2);
        }
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
    }

    public void swingItem(EntityPlayerSP entityplayersp) {
        int swingAnimationEnd = entityplayersp.isPotionActive(Potion.digSpeed) ? 6 - (1 + entityplayersp.getActivePotionEffect(Potion.digSpeed).getAmplifier()) * 1 : (entityplayersp.isPotionActive(Potion.digSlowdown) ? 6 + (1 + entityplayersp.getActivePotionEffect(Potion.digSlowdown).getAmplifier()) * 2 : 6);
        if (!entityplayersp.isSwingInProgress || entityplayersp.swingProgressInt >= swingAnimationEnd / 2 || entityplayersp.swingProgressInt < 0) {
            entityplayersp.swingProgressInt = -1;
            entityplayersp.isSwingInProgress = true;
        }
    }

    private void attemptSwing() {
        if (RcOptions.oldPunching && this.mc.thePlayer.getItemInUseCount() > 0) {
            boolean mouseDown = this.mc.gameSettings.keyBindAttack.isKeyDown() && this.mc.gameSettings.keyBindUseItem.isKeyDown();
            boolean bl = mouseDown;
            if (mouseDown && this.mc.objectMouseOver != null && this.mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                this.swingItem(this.mc.thePlayer);
            }
        }
    }

    private void rotateArroundXAndY(float p_178101_1_, float p_178101_2_) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate((float)p_178101_1_, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)p_178101_2_, (float)0.0f, (float)1.0f, (float)0.0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void setLightMapFromPlayer(AbstractClientPlayer p_178109_1_) {
        int i = this.mc.theWorld.getCombinedLight(new BlockPos(p_178109_1_.posX, p_178109_1_.posY + (double)p_178109_1_.getEyeHeight(), p_178109_1_.posZ), 0);
        float f = i & 0xFFFF;
        float f1 = i >> 16;
        OpenGlHelper.setLightmapTextureCoords((int)OpenGlHelper.lightmapTexUnit, (float)f, (float)f1);
    }

    private void rotateWithPlayerRotations(EntityPlayerSP p_178110_1_, float p_178110_2_) {
        float f1 = p_178110_1_.prevRenderArmPitch + (p_178110_1_.renderArmPitch - p_178110_1_.prevRenderArmPitch) * p_178110_2_;
        float f2 = p_178110_1_.prevRenderArmYaw + (p_178110_1_.renderArmYaw - p_178110_1_.prevRenderArmYaw) * p_178110_2_;
        GlStateManager.rotate((float)((p_178110_1_.rotationPitch - f1) * 0.1f), (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)((p_178110_1_.rotationYaw - f2) * 0.1f), (float)0.0f, (float)1.0f, (float)0.0f);
    }

    private void renderPlayerArm(AbstractClientPlayer p_178095_1_, float p_178095_2_, float p_178095_3_) {
        GL11.glDisable((int)2929);
        float f2 = -0.3f * MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178095_3_) * (float)Math.PI));
        float f3 = 0.4f * MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178095_3_) * (float)Math.PI * 2.0f));
        float f4 = -0.4f * MathHelper.sin((float)(p_178095_3_ * (float)Math.PI));
        GlStateManager.translate((float)f2, (float)f3, (float)f4);
        GlStateManager.translate((float)0.64000005f, (float)-0.6f, (float)-0.71999997f);
        GlStateManager.translate((float)0.0f, (float)(p_178095_2_ * -0.6f), (float)0.0f);
        GlStateManager.rotate((float)45.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        float f5 = MathHelper.sin((float)(p_178095_3_ * p_178095_3_ * (float)Math.PI));
        float f6 = MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178095_3_) * (float)Math.PI));
        GlStateManager.rotate((float)(f6 * 70.0f), (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)(f5 * -20.0f), (float)0.0f, (float)0.0f, (float)1.0f);
        this.mc.getTextureManager().bindTexture(p_178095_1_.getLocationSkin());
        GlStateManager.translate((float)-1.0f, (float)3.6f, (float)3.5f);
        GlStateManager.rotate((float)120.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)200.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)-135.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.scale((float)1.0f, (float)1.0f, (float)1.0f);
        GlStateManager.translate((float)5.6f, (float)0.0f, (float)0.0f);
        Render render = this.renderManager.getEntityRenderObject((Entity)this.mc.thePlayer);
        RenderPlayer renderplayer = (RenderPlayer)render;
        renderplayer.renderRightArm((AbstractClientPlayer)this.mc.thePlayer);
        GlStateManager.enableCull();
    }

    private void renderPlayerArms(AbstractClientPlayer p_178102_1_) {
        this.mc.getTextureManager().bindTexture(p_178102_1_.getLocationSkin());
        Render render = this.renderManager.getEntityRenderObject((Entity)this.mc.thePlayer);
        RenderPlayer renderplayer = (RenderPlayer)render;
        if (!p_178102_1_.isInvisible()) {
            this.renderRightArm(renderplayer);
            this.renderLeftArm(renderplayer);
        }
    }

    private float getMapAngleFromPitch(float p_178100_1_) {
        float f1 = 1.0f - p_178100_1_ / 45.0f + 0.1f;
        f1 = MathHelper.clamp_float((float)f1, (float)0.0f, (float)1.0f);
        f1 = -MathHelper.cos((float)(f1 * (float)Math.PI)) * 0.5f + 0.5f;
        return f1;
    }

    private void renderRightArm(RenderPlayer p_180534_1_) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate((float)54.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)64.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)-62.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.translate((float)0.25f, (float)-0.85f, (float)0.75f);
        p_180534_1_.renderRightArm((AbstractClientPlayer)this.mc.thePlayer);
        GlStateManager.popMatrix();
    }

    private void renderLeftArm(RenderPlayer p_178106_1_) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate((float)92.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)45.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)41.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.translate((float)-0.3f, (float)-1.1f, (float)0.45f);
        p_178106_1_.renderLeftArm((AbstractClientPlayer)this.mc.thePlayer);
        GlStateManager.popMatrix();
    }

    private void performDrinking(AbstractClientPlayer p_178104_1_, float p_178104_2_) {
        float f1 = (float)p_178104_1_.getItemInUseCount() - p_178104_2_ + 1.0f;
        float f2 = f1 / (float)this.itemToRender.getMaxItemUseDuration();
        float f3 = MathHelper.abs((float)(MathHelper.cos((float)(f1 / 4.0f * (float)Math.PI)) * 0.1f));
        if (f2 >= 0.8f) {
            f3 = 0.0f;
        }
        GlStateManager.translate((float)0.0f, (float)f3, (float)0.0f);
        float f4 = 1.0f - (float)Math.pow(f2, 27.0);
        GlStateManager.translate((float)(f4 * 0.6f), (float)(f4 * -0.5f), (float)(f4 * 0.0f));
        GlStateManager.rotate((float)(f4 * 90.0f), (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)(f4 * 10.0f), (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)(f4 * 30.0f), (float)0.0f, (float)0.0f, (float)1.0f);
    }

    private void doBlockTransformations() {
        GlStateManager.translate((float)-0.5f, (float)0.2f, (float)0.0f);
        GlStateManager.rotate((float)30.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)-80.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)60.0f, (float)0.0f, (float)1.0f, (float)0.0f);
    }

    private void doBowTransformations(float p_178098_1_, AbstractClientPlayer p_178098_2_) {
        GlStateManager.rotate((float)-18.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)-12.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)-8.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.translate((float)-0.9f, (float)0.2f, (float)0.0f);
        float f1 = (float)this.itemToRender.getMaxItemUseDuration() - ((float)p_178098_2_.getItemInUseCount() - p_178098_1_ + 1.0f);
        float f2 = f1 / 20.0f;
        f2 = (f2 * f2 + f2 * 2.0f) / 3.0f;
        if (f2 > 1.0f) {
            f2 = 1.0f;
        }
        if (f2 > 0.1f) {
            float f3 = MathHelper.sin((float)((f1 - 0.1f) * 1.3f));
            float f4 = f2 - 0.1f;
            float f5 = f3 * f4;
            GlStateManager.translate((float)(f5 * 0.0f), (float)(f5 * 0.01f), (float)(f5 * 0.0f));
        }
        GlStateManager.translate((float)(f2 * 0.0f), (float)(f2 * 0.0f), (float)(f2 * 0.1f));
        GlStateManager.scale((float)1.0f, (float)1.0f, (float)(1.0f + f2 * 0.2f));
    }

    private void doItemUsedTransformations(float p_178105_1_) {
        float f1 = -0.4f * MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178105_1_) * (float)Math.PI));
        float f2 = 0.2f * MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178105_1_) * (float)Math.PI * 2.0f));
        float f3 = -0.2f * MathHelper.sin((float)(p_178105_1_ * (float)Math.PI));
        GlStateManager.translate((float)f1, (float)f2, (float)f3);
    }

    private void transformFirstPersonItem(float p_178096_1_, float p_178096_2_, boolean rod) {
        if (rod) {
            GlStateManager.translate((float)0.4f, (float)-0.42f, (float)-0.71999997f);
        } else {
            GlStateManager.translate((float)0.56f, (float)-0.52f, (float)-0.71999997f);
        }
        GlStateManager.translate((float)0.0f, (float)(p_178096_1_ * -0.6f), (float)0.0f);
        GlStateManager.rotate((float)(rod ? 50.0f : 45.0f), (float)0.0f, (float)1.0f, (float)0.0f);
        float f2 = MathHelper.sin((float)(p_178096_2_ * p_178096_2_ * (float)Math.PI));
        float f3 = MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178096_2_) * (float)Math.PI));
        GlStateManager.rotate((float)(f2 * -20.0f), (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)(f3 * -20.0f), (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)(f3 * -80.0f), (float)1.0f, (float)0.0f, (float)0.0f);
        if (rod) {
            GlStateManager.scale((float)0.3f, (float)0.3f, (float)0.3f);
        } else {
            GlStateManager.scale((float)0.4f, (float)0.4f, (float)0.4f);
        }
    }

    private static void enableStencil() {
        GL11.glEnable((int)2960);
        GL11.glClear((int)1024);
        GL11.glStencilFunc((int)519, (int)1, (int)255);
        GL11.glDepthRange((double)-0.5, (double)0.5);
    }

    private static void disableStencil() {
        GL11.glDepthRange((double)0.0, (double)1.0);
        GL11.glDisable((int)2960);
    }

    public void renderItem(EntityLivingBase entityIn, ItemStack heldStack, ItemCameraTransforms.TransformType transform) {
        GL11.glDisable((int)2929);
        if (heldStack != null) {
            Item item = heldStack.getItem();
            Block block = Block.getBlockFromItem((Item)item);
            GlStateManager.pushMatrix();
            if (this.shouldRenderItemIn3D(heldStack)) {
                GlStateManager.scale((float)2.0f, (float)2.0f, (float)2.0f);
                if (this.isBlockTranslucent(block)) {
                    GlStateManager.depthMask((boolean)false);
                }
            }
            this.renderItemModelForEntity(heldStack, entityIn, transform);
            if (this.isBlockTranslucent(block)) {
                GlStateManager.depthMask((boolean)true);
            }
            GlStateManager.popMatrix();
        }
        GL11.glEnable((int)2929);
    }

    public boolean shouldRenderItemIn3D(ItemStack stack) {
        IBakedModel ibakedmodel = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(stack);
        return ibakedmodel == null ? false : ibakedmodel.isGui3d();
    }

    public void renderItemModelForEntity(ItemStack stack, EntityLivingBase entityToRenderFor, ItemCameraTransforms.TransformType cameraTransformType) {
        if (stack != null && entityToRenderFor != null) {
            IBakedModel ibakedmodel = this.itemModelMesher.getItemModel(stack);
            if (entityToRenderFor instanceof EntityPlayer) {
                EntityPlayer entityplayer = (EntityPlayer)entityToRenderFor;
                Item item = stack.getItem();
                ModelResourceLocation modelresourcelocation = null;
                if (item == Items.fishing_rod && entityplayer.fishEntity != null) {
                    modelresourcelocation = new ModelResourceLocation("fishing_rod_cast", "inventory");
                } else if (item == Items.bow && entityplayer.getItemInUse() != null) {
                    int i = stack.getMaxItemUseDuration() - entityplayer.getItemInUseCount();
                    if (i >= 18) {
                        modelresourcelocation = new ModelResourceLocation("bow_pulling_2", "inventory");
                    } else if (i > 13) {
                        modelresourcelocation = new ModelResourceLocation("bow_pulling_1", "inventory");
                    } else if (i > 0) {
                        modelresourcelocation = new ModelResourceLocation("bow_pulling_0", "inventory");
                    }
                } else {
                    modelresourcelocation = item.getModel(stack, entityplayer, entityplayer.getItemInUseCount());
                }
                if (modelresourcelocation != null) {
                    ibakedmodel = this.itemModelMesher.getModelManager().getModel(modelresourcelocation);
                }
            }
            this.renderItemModelTransform(stack, ibakedmodel, cameraTransformType);
        }
    }

    protected void renderItemModelTransform(ItemStack stack, IBakedModel model, ItemCameraTransforms.TransformType cameraTransformType) {
        TextureManager textureManager = this.mc.getTextureManager();
        textureManager.bindTexture(TextureMap.locationBlocksTexture);
        textureManager.getTexture(TextureMap.locationBlocksTexture).setBlurMipmap(false, false);
        this.preTransform(stack);
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc((int)516, (float)0.1f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        GlStateManager.pushMatrix();
        model = ForgeHooksClient.handleCameraTransforms((IBakedModel)model, (ItemCameraTransforms.TransformType)cameraTransformType);
        this.renderItem(stack, model);
        GlStateManager.cullFace((int)1029);
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
        textureManager.bindTexture(TextureMap.locationBlocksTexture);
        textureManager.getTexture(TextureMap.locationBlocksTexture).restoreLastBlurMipmap();
    }

    public void renderItem(ItemStack stack, IBakedModel model) {
        GL11.glEnable((int)2929);
        if (stack != null) {
            GlStateManager.pushMatrix();
            GlStateManager.scale((float)0.5f, (float)0.5f, (float)0.5f);
            if (model.isBuiltInRenderer()) {
                GlStateManager.rotate((float)180.0f, (float)0.0f, (float)1.0f, (float)0.0f);
                GlStateManager.translate((float)-0.5f, (float)-0.5f, (float)-0.5f);
                GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
                GlStateManager.enableRescaleNormal();
                TileEntityItemStackRenderer.instance.renderByItem(stack);
            } else {
                GlStateManager.translate((float)-0.5f, (float)-0.5f, (float)-0.5f);
                this.renderModel(model, stack);
                if (stack.hasEffect()) {
                    // 旧版光辉必须附在「旧版动画」主开关下，否则关了旧版动画光辉还旧版，跟动画不一致。
                    // 辉光跟随剑的摆动：用当前帧插值后的挥剑进度 glintSwing，并套用和剑
                    // transformFirstPersonItem 完全相同的摆动曲线 sin(sqrt(swing)*PI)，
                    // 这样剑怎么摆辉光就怎么流，不再用独立系统时间自顾自滚动。
                    float swing = MathHelper.sin((float)(MathHelper.sqrt_float((float)this.glintSwing) * (float)Math.PI));
                    if (diagTick % 240 == 0) {
                        FuriahsVisuals.LOG.info("RC diag glint: oldAnim={} oaGlint={} effect={} glintSwing={} swing={}",
                                new Object[]{RcOptions.oldAnimations, RcOptions.oldEnchantGlint, stack.hasEffect(),
                                        this.glintSwing, swing});
                    }
                    if (RcOptions.oldAnimations && RcOptions.oldEnchantGlint) {
                        this.renderOldEffect(model, swing);
                    } else {
                        this.renderEffect(model, swing);
                    }
                }
            }
            GlStateManager.popMatrix();
        }
        GL11.glDisable((int)2929);
    }

    private void renderModel(IBakedModel model, ItemStack stack) {
        this.renderModel(model, -1, stack);
    }

    private void renderOldEffect(IBakedModel model, float equipProgress) {
        GlStateManager.depthMask((boolean)false);
        GlStateManager.depthFunc((int)516);
        GlStateManager.disableLighting();
        GlStateManager.blendFunc((int)768, (int)1);
        this.renderManager.renderEngine.bindTexture(RES_ITEM_GLINT);
        GlStateManager.matrixMode((int)5890);
        GL11.glPushMatrix();
        GL11.glEnable((int)3042);
        GL11.glBlendFunc((int)768, (int)1);
        float var21 = 0.76f;
        GL11.glColor4f((float)(0.5f * var21), (float)(0.25f * var21), (float)(0.8f * var21), (float)1.0f);
        GL11.glPushMatrix();
        float var22 = 0.125f;
        GL11.glScalef((float)var22, (float)var22, (float)var22);
        float var23 = equipProgress * 8.0f;
        GL11.glTranslatef((float)var23, (float)0.0f, (float)0.0f);
        GL11.glRotatef((float)-50.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.depthFunc((int)514);
        this.renderModel(model, -8372020);
        GlStateManager.depthFunc((int)516);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        GL11.glScalef((float)var22, (float)var22, (float)var22);
        var23 = equipProgress * 8.0f;
        GL11.glTranslatef((float)(-var23), (float)0.0f, (float)0.0f);
        GL11.glRotatef((float)10.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.depthFunc((int)514);
        this.renderModel(model, -8372020);
        GlStateManager.depthFunc((int)516);
        GL11.glPopMatrix();
        GL11.glPopMatrix();
        GlStateManager.matrixMode((int)5888);
        GlStateManager.blendFunc((int)770, (int)771);
        GlStateManager.enableLighting();
        GlStateManager.depthFunc((int)515);
        GlStateManager.depthMask((boolean)true);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
    }

    private void renderEffect(IBakedModel model, float equipProgress) {
        GlStateManager.depthMask((boolean)false);
        GlStateManager.depthFunc((int)516);
        GlStateManager.disableLighting();
        GlStateManager.blendFunc((int)768, (int)1);
        Minecraft.getMinecraft().getTextureManager().bindTexture(RES_ITEM_GLINT);
        GlStateManager.matrixMode((int)5890);
        GlStateManager.pushMatrix();
        GlStateManager.scale((float)8.0f, (float)8.0f, (float)8.0f);
        float f = equipProgress / 8.0f;
        GlStateManager.translate((float)f, (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)-50.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.depthFunc((int)514);
        this.renderModel(model, -8372020);
        GlStateManager.depthFunc((int)516);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.scale((float)8.0f, (float)8.0f, (float)8.0f);
        float f1 = equipProgress / 8.0f;
        GlStateManager.translate((float)(-f1), (float)0.0f, (float)0.0f);
        GlStateManager.rotate((float)10.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.depthFunc((int)514);
        this.renderModel(model, -8372020);
        GlStateManager.depthFunc((int)516);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode((int)5888);
        GlStateManager.blendFunc((int)770, (int)771);
        GlStateManager.enableLighting();
        GlStateManager.depthFunc((int)515);
        GlStateManager.depthMask((boolean)true);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
    }

    private void renderModel(IBakedModel model, int color) {
        this.renderModel(model, color, null);
    }

    private void renderModel(IBakedModel model, int color, ItemStack stack) {
        BlockhitAnimation.enableStencil();
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer worldrenderer = tessellator.getWorldRenderer();
        worldrenderer.begin(7, DefaultVertexFormats.ITEM);
        for (EnumFacing enumfacing : EnumFacing.values()) {
            this.renderQuads(worldrenderer, model.getFaceQuads(enumfacing), color, stack);
        }
        this.renderQuads(worldrenderer, model.getGeneralQuads(), color, stack);
        tessellator.draw();
        BlockhitAnimation.disableStencil();
    }

    private void renderQuads(WorldRenderer renderer, List<BakedQuad> quads, int color, ItemStack stack) {
        boolean flag = color == -1 && stack != null;
        int j = quads.size();
        for (int i = 0; i < j; ++i) {
            BakedQuad bakedquad = quads.get(i);
            int k = color;
            if (flag && bakedquad.hasTintIndex()) {
                k = stack.getItem().getColorFromItemStack(stack, bakedquad.getTintIndex());
                if (EntityRenderer.anaglyphEnable) {
                    k = TextureUtil.anaglyphColor((int)k);
                }
                k |= 0xFF000000;
            }
            LightUtil.renderQuadColor((WorldRenderer)renderer, (BakedQuad)bakedquad, (int)k);
        }
    }

    private void preTransform(ItemStack stack) {
        IBakedModel ibakedmodel = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(stack);
        Item item = stack.getItem();
        if (item != null) {
            boolean flag = ibakedmodel.isGui3d();
            if (!flag) {
                GlStateManager.scale((float)2.0f, (float)2.0f, (float)2.0f);
            }
            GlStateManager.color((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        }
    }

    private boolean isBlockTranslucent(Block blockIn) {
        return blockIn != null && blockIn.getBlockLayer() == EnumWorldBlockLayer.TRANSLUCENT;
    }

    private void renderItemMap(AbstractClientPlayer p_178097_1_, float p_178097_2_, float p_178097_3_, float p_178097_4_) {
        float f3 = -0.4f * MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178097_4_) * (float)Math.PI));
        float f4 = 0.2f * MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178097_4_) * (float)Math.PI * 2.0f));
        float f5 = -0.2f * MathHelper.sin((float)(p_178097_4_ * (float)Math.PI));
        GlStateManager.translate((float)f3, (float)f4, (float)f5);
        float f6 = this.getMapAngleFromPitch(p_178097_2_);
        GlStateManager.translate((float)0.0f, (float)0.04f, (float)-0.72f);
        GlStateManager.translate((float)0.0f, (float)(p_178097_3_ * -1.2f), (float)0.0f);
        GlStateManager.translate((float)0.0f, (float)(f6 * -0.5f), (float)0.0f);
        GlStateManager.rotate((float)90.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)(f6 * -85.0f), (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)0.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        this.renderPlayerArms(p_178097_1_);
        float f7 = MathHelper.sin((float)(p_178097_4_ * p_178097_4_ * (float)Math.PI));
        float f8 = MathHelper.sin((float)(MathHelper.sqrt_float((float)p_178097_4_) * (float)Math.PI));
        GlStateManager.rotate((float)(f7 * -20.0f), (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)(f8 * -20.0f), (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)(f8 * -80.0f), (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.scale((float)0.38f, (float)0.38f, (float)0.38f);
        GlStateManager.rotate((float)90.0f, (float)0.0f, (float)1.0f, (float)0.0f);
        GlStateManager.rotate((float)180.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        GlStateManager.rotate((float)0.0f, (float)1.0f, (float)0.0f, (float)0.0f);
        GlStateManager.translate((float)-1.0f, (float)-1.0f, (float)0.0f);
        GlStateManager.scale((float)0.015625f, (float)0.015625f, (float)0.015625f);
        this.mc.getTextureManager().bindTexture(new ResourceLocation("textures/map/map_background.png"));
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer worldrenderer = tessellator.getWorldRenderer();
        GL11.glNormal3f((float)0.0f, (float)0.0f, (float)-1.0f);
        worldrenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldrenderer.pos(-7.0, 135.0, 0.0).tex(0.0, 1.0).endVertex();
        worldrenderer.pos(135.0, 135.0, 0.0).tex(1.0, 1.0).endVertex();
        worldrenderer.pos(135.0, -7.0, 0.0).tex(1.0, 0.0).endVertex();
        worldrenderer.pos(-7.0, -7.0, 0.0).tex(0.0, 0.0).endVertex();
        tessellator.draw();
        MapData mapdata = Items.filled_map.getMapData(this.itemToRender, (World)this.mc.theWorld);
        if (mapdata != null) {
            this.mc.entityRenderer.getMapItemRenderer().renderMap(mapdata, false);
        }
    }
}

