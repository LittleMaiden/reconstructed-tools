package com.reconstructiontools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.reconstructiontools.smeltery.SmelteryControllerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class SmelteryControllerRenderer implements BlockEntityRenderer<SmelteryControllerBlockEntity> {
    public SmelteryControllerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SmelteryControllerBlockEntity controller, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (!controller.isFormed()) {
            return;
        }
        List<FluidStack> fluids = controller.getFluids();
        if (fluids.isEmpty()) {
            return;
        }
        BlockPos min = controller.getMin();
        BlockPos max = controller.getMax();
        BlockPos pos = controller.getBlockPos();
        int width = max.getX() - min.getX() + 1;
        int depth = max.getZ() - min.getZ() + 1;
        int height = max.getY() - min.getY() + 1;
        double perLayer = (double) width * depth * SmelteryControllerBlockEntity.MB_PER_ITEM;
        float level = (float) Math.min(height - 0.002, controller.getFluidAmount() / perLayer);
        level = Math.max(level, 0.02F);

        FluidStack top = fluids.get(fluids.size() - 1);
        TextureAtlasSprite sprite = FluidRenderUtil.sprite(top);
        int color = FluidRenderUtil.color(top);
        int light = FluidRenderUtil.light(top, packedLight);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));

        poseStack.pushPose();
        poseStack.translate(min.getX() - pos.getX(), min.getY() - pos.getY(), min.getZ() - pos.getZ());
        PoseStack.Pose pose = poseStack.last();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                FluidRenderUtil.face(consumer, pose, Direction.UP, x, 0, z, x + 1, level, z + 1, sprite, color, light);
            }
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(SmelteryControllerBlockEntity controller) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(SmelteryControllerBlockEntity controller) {
        BlockPos pos = controller.getBlockPos();
        if (!controller.isFormed()) {
            return new AABB(pos);
        }
        BlockPos min = controller.getMin();
        BlockPos max = controller.getMax();
        return new AABB(
                Math.min(min.getX(), pos.getX()), Math.min(min.getY(), pos.getY()), Math.min(min.getZ(), pos.getZ()),
                Math.max(max.getX(), pos.getX()) + 1, Math.max(max.getY(), pos.getY()) + 1, Math.max(max.getZ(), pos.getZ()) + 1);
    }
}
