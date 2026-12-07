package com.reconstructiontools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.reconstructiontools.fluid.Molten;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

public final class FluidRenderUtil {
    private FluidRenderUtil() {
    }

    public static TextureAtlasSprite sprite(FluidStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        Item item = Molten.getItem(stack);
        if (item != null) {
            if (item instanceof BlockItem blockItem) {
                return minecraft.getBlockRenderer().getBlockModelShaper().getParticleIcon(blockItem.getBlock().defaultBlockState());
            }
            return minecraft.getItemRenderer().getModel(new ItemStack(item), null, null, 0).getParticleIcon();
        }
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(stack.getFluid());
        return minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(extensions.getStillTexture(stack));
    }

    public static int color(FluidStack stack) {
        if (Molten.getItem(stack) != null) {
            return 0xFFFFFFFF;
        }
        int color = IClientFluidTypeExtensions.of(stack.getFluid()).getTintColor(stack);
        return (color >>> 24) == 0 ? color | 0xFF000000 : color;
    }

    public static int light(FluidStack stack, int packedLight) {
        return stack.getFluid().getFluidType().getLightLevel(stack) > 0 ? LightTexture.FULL_BRIGHT : packedLight;
    }

    public static void face(VertexConsumer consumer, PoseStack.Pose pose, Direction direction,
                            float x0, float y0, float z0, float x1, float y1, float z1,
                            TextureAtlasSprite sprite, int color, int light) {
        float u0 = sprite.getU0();
        float v0 = sprite.getV0();
        float du = sprite.getU1() - u0;
        float dv = sprite.getV1() - v0;
        float spanU;
        float spanV;
        switch (direction) {
            case UP, DOWN -> {
                spanU = x1 - x0;
                spanV = z1 - z0;
            }
            case NORTH, SOUTH -> {
                spanU = x1 - x0;
                spanV = y1 - y0;
            }
            default -> {
                spanU = z1 - z0;
                spanV = y1 - y0;
            }
        }
        float ua = u0;
        float ub = u0 + du * Math.min(1.0F, Math.abs(spanU));
        float va = v0;
        float vb = v0 + dv * Math.min(1.0F, Math.abs(spanV));
        float nx = direction.getStepX();
        float ny = direction.getStepY();
        float nz = direction.getStepZ();
        switch (direction) {
            case UP -> quad(consumer, pose, color, light, nx, ny, nz,
                    x0, y1, z0, ua, va, x0, y1, z1, ua, vb, x1, y1, z1, ub, vb, x1, y1, z0, ub, va);
            case DOWN -> quad(consumer, pose, color, light, nx, ny, nz,
                    x0, y0, z1, ua, vb, x0, y0, z0, ua, va, x1, y0, z0, ub, va, x1, y0, z1, ub, vb);
            case NORTH -> quad(consumer, pose, color, light, nx, ny, nz,
                    x1, y1, z0, ub, va, x1, y0, z0, ub, vb, x0, y0, z0, ua, vb, x0, y1, z0, ua, va);
            case SOUTH -> quad(consumer, pose, color, light, nx, ny, nz,
                    x0, y1, z1, ua, va, x0, y0, z1, ua, vb, x1, y0, z1, ub, vb, x1, y1, z1, ub, va);
            case WEST -> quad(consumer, pose, color, light, nx, ny, nz,
                    x0, y1, z0, ua, va, x0, y0, z0, ua, vb, x0, y0, z1, ub, vb, x0, y1, z1, ub, va);
            case EAST -> quad(consumer, pose, color, light, nx, ny, nz,
                    x1, y1, z1, ua, va, x1, y0, z1, ua, vb, x1, y0, z0, ub, vb, x1, y1, z0, ub, va);
        }
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int color, int light, float nx, float ny, float nz,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3,
                             float x4, float y4, float z4, float u4, float v4) {
        vertex(consumer, pose, x1, y1, z1, u1, v1, color, light, nx, ny, nz);
        vertex(consumer, pose, x2, y2, z2, u2, v2, color, light, nx, ny, nz);
        vertex(consumer, pose, x3, y3, z3, u3, v3, color, light, nx, ny, nz);
        vertex(consumer, pose, x4, y4, z4, u4, v4, color, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               int color, int light, float nx, float ny, float nz) {
        consumer.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
