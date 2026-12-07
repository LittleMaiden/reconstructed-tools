package com.reconstructiontools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.reconstructiontools.smeltery.SmelteryTankBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.fluids.FluidStack;

public class TankRenderer implements BlockEntityRenderer<SmelteryTankBlockEntity> {
    private static final float MIN = 1.05F / 16.0F;
    private static final float MAX = 14.95F / 16.0F;

    public TankRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SmelteryTankBlockEntity tank, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        FluidStack fluid = tank.getFuelStack();
        if (fluid.isEmpty()) {
            return;
        }
        float fill = Math.min(1.0F, fluid.getAmount() / (float) SmelteryTankBlockEntity.CAPACITY);
        float bottom = MIN;
        float top = MIN + (MAX - MIN) * Math.max(fill, 0.02F);
        TextureAtlasSprite sprite = FluidRenderUtil.sprite(fluid);
        int color = FluidRenderUtil.color(fluid);
        int light = FluidRenderUtil.light(fluid, packedLight);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();
        for (Direction direction : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN}) {
            FluidRenderUtil.face(consumer, pose, direction, MIN, bottom, MIN, MAX, top, MAX, sprite, color, light);
        }
    }
}
