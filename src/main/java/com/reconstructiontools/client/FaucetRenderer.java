package com.reconstructiontools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.reconstructiontools.smeltery.CastingBlockEntity;
import com.reconstructiontools.smeltery.FaucetBlock;
import com.reconstructiontools.smeltery.FaucetBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.fluids.FluidStack;

public class FaucetRenderer implements BlockEntityRenderer<FaucetBlockEntity> {
    public FaucetRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FaucetBlockEntity faucet, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        FluidStack stream = faucet.getStream();
        if (stream.isEmpty() || faucet.getLevel() == null) {
            return;
        }
        Direction facing = faucet.getBlockState().getValue(FaucetBlock.FACING);
        float cx = (8.0F + facing.getStepX() * 0.5F) / 16.0F;
        float cz = (8.0F + facing.getStepZ() * 0.5F) / 16.0F;
        float r = 1.5F / 16.0F;
        float top = 6.0F / 16.0F;
        float bottom = -12.0F / 16.0F;
        if (faucet.getLevel().getBlockEntity(faucet.getBlockPos().below()) instanceof CastingBlockEntity casting) {
            bottom = casting.isBasin()
                    ? -1.0F + (4.0F + 11.5F * casting.getFillFraction()) / 16.0F
                    : -1.0F + 15.0F / 16.0F;
        }
        TextureAtlasSprite sprite = FluidRenderUtil.sprite(stream);
        int color = FluidRenderUtil.color(stream);
        int light = FluidRenderUtil.light(stream, packedLight);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();
        for (Direction direction : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN}) {
            FluidRenderUtil.face(consumer, pose, direction, cx - r, bottom, cz - r, cx + r, top, cz + r, sprite, color, light);
        }
    }
}
