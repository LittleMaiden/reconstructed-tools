package com.reconstructiontools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.reconstructiontools.smeltery.CastingBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class CastingRenderer implements BlockEntityRenderer<CastingBlockEntity> {
    private final BlockRenderDispatcher blockRenderer;
    private final ItemRenderer itemRenderer;

    public CastingRenderer(BlockEntityRendererProvider.Context context) {
        this.blockRenderer = context.getBlockRenderDispatcher();
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(CastingBlockEntity casting, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        boolean basin = casting.isBasin();
        ItemStack output = casting.getOutput();
        ItemStack cast = casting.getCast();
        if (!basin && !cast.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 15.25F / 16.0F, 0.5F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.75F, 0.75F, 0.75F);
            itemRenderer.renderStatic(cast, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffers, casting.getLevel(), 1);
            poseStack.popPose();
        }
        if (!output.isEmpty()) {
            poseStack.pushPose();
            if (basin && output.getItem() instanceof BlockItem blockItem) {
                poseStack.translate(2.0F / 16.0F, 4.0F / 16.0F, 2.0F / 16.0F);
                poseStack.scale(0.75F, 0.75F, 0.75F);
                blockRenderer.renderSingleBlock(blockItem.getBlock().defaultBlockState(), poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
            } else {
                poseStack.translate(0.5F, basin ? 0.5F : (cast.isEmpty() ? 15.5F : 15.75F) / 16.0F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.scale(0.75F, 0.75F, 0.75F);
                itemRenderer.renderStatic(output, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffers, casting.getLevel(), 0);
            }
            poseStack.popPose();
            return;
        }
        FluidStack fluid = casting.getFluid();
        if (fluid.isEmpty()) {
            return;
        }
        float fill = casting.getFillFraction();
        float inset = basin ? 2.0F / 16.0F : 1.0F / 16.0F;
        float y = basin ? (4.0F + 11.5F * fill) / 16.0F : (15.0F + 0.9F * fill) / 16.0F;
        TextureAtlasSprite sprite = FluidRenderUtil.sprite(fluid);
        int color = FluidRenderUtil.color(fluid);
        int light = FluidRenderUtil.light(fluid, packedLight);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        FluidRenderUtil.face(consumer, poseStack.last(), Direction.UP, inset, 0, inset, 1 - inset, y, 1 - inset, sprite, color, light);
    }
}
