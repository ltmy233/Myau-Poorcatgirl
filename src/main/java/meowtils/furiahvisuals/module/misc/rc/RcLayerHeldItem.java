package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.Block
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.model.ModelBiped
 *  net.minecraft.client.renderer.GlStateManager
 *  net.minecraft.client.renderer.block.model.ItemCameraTransforms$TransformType
 *  net.minecraft.client.renderer.entity.RendererLivingEntity
 *  net.minecraft.client.renderer.entity.layers.LayerRenderer
 *  net.minecraft.entity.EntityLivingBase
 *  net.minecraft.entity.player.EntityPlayer
 *  net.minecraft.init.Items
 *  net.minecraft.item.Item
 *  net.minecraft.item.ItemBlock
 *  net.minecraft.item.ItemStack
 */

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class RcLayerHeldItem
implements LayerRenderer<EntityLivingBase> {
    private final RendererLivingEntity<?> renderer;

    public RcLayerHeldItem(RendererLivingEntity<?> renderer) {
        this.renderer = renderer;
    }

    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        boolean blocking;
        ItemStack itemstack = entity.getHeldItem();
        if (itemstack == null) {
            return;
        }
        GlStateManager.pushMatrix();
        ModelBiped model = (ModelBiped)this.renderer.getMainModel();
        boolean bl = blocking = model.heldItemRight == 3;
        if (model.isChild) {
            float childScale = 0.5f;
            GlStateManager.translate((float)0.0f, (float)0.625f, (float)0.0f);
            GlStateManager.rotate((float)-20.0f, (float)-1.0f, (float)0.0f, (float)0.0f);
            GlStateManager.scale((float)childScale, (float)childScale, (float)childScale);
        }
        model.postRenderArm(0.0625f);
        GlStateManager.translate((float)-0.0625f, (float)0.4375f, (float)0.0625f);
        if (entity instanceof EntityPlayer && ((EntityPlayer)entity).fishEntity != null) {
            itemstack = new ItemStack((Item)Items.fishing_rod, 0);
        }
        Item item = itemstack.getItem();
        Minecraft mc = Minecraft.getMinecraft();
        if (item instanceof ItemBlock && Block.getBlockFromItem((Item)item).getRenderType() == 2) {
            GlStateManager.translate((float)0.0f, (float)0.1875f, (float)-0.3125f);
            GlStateManager.rotate((float)20.0f, (float)1.0f, (float)0.0f, (float)0.0f);
            GlStateManager.rotate((float)45.0f, (float)0.0f, (float)1.0f, (float)0.0f);
            float blockScale = 0.375f;
            GlStateManager.scale((float)(-blockScale), (float)(-blockScale), (float)blockScale);
        }
        if (entity.isSneaking()) {
            GlStateManager.translate((float)0.0f, (float)0.203125f, (float)0.0f);
        }
        if (blocking && RcOptions.oldThirdPersonBlocking) {
            GlStateManager.rotate((float)-45.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            GlStateManager.rotate((float)20.0f, (float)1.0f, (float)1.0f, (float)0.0f);
            GlStateManager.rotate((float)-20.0f, (float)0.0f, (float)1.0f, (float)0.0f);
            GlStateManager.rotate((float)-30.0f, (float)0.0f, (float)0.0f, (float)1.0f);
        }
        mc.getItemRenderer().renderItem(entity, itemstack, ItemCameraTransforms.TransformType.THIRD_PERSON);
        GlStateManager.popMatrix();
    }

    public boolean shouldCombineTextures() {
        return false;
    }
}

