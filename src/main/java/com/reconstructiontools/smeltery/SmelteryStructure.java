package com.reconstructiontools.smeltery;

import com.reconstructiontools.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public record SmelteryStructure(BlockPos min, BlockPos max, List<BlockPos> drains) {
    public static final int MIN_INNER = 3;
    public static final int MAX_INNER = 19;

    public int volume() {
        return (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
    }

    public record Result(@Nullable SmelteryStructure structure, Component message) {
    }

    private record Bounds(int minX, int maxX, int minZ, int maxZ) {
    }

    public static Result detect(Level level, BlockPos controller, Direction facing, int maxHeight) {
        BlockPos start = controller.relative(facing.getOpposite());
        if (!level.getBlockState(start).isAir()) {
            return fail("interior", start);
        }
        int minX = extent(level, start, Direction.WEST);
        int maxX = extent(level, start, Direction.EAST);
        int minZ = extent(level, start, Direction.NORTH);
        int maxZ = extent(level, start, Direction.SOUTH);
        if (minX == Integer.MIN_VALUE || maxX == Integer.MIN_VALUE || minZ == Integer.MIN_VALUE || maxZ == Integer.MIN_VALUE) {
            return fail("too_big");
        }
        int width = maxX - minX + 1;
        int depth = maxZ - minZ + 1;
        if (width > MAX_INNER || depth > MAX_INNER) {
            return fail("too_big");
        }
        if (width < MIN_INNER || depth < MIN_INNER) {
            return fail("too_small");
        }
        Bounds bounds = new Bounds(minX, maxX, minZ, maxZ);
        int y = controller.getY();

        List<BlockPos> drains = new ArrayList<>();
        BlockPos bad = checkLayer(level, bounds, y, controller, drains);
        if (bad != null) {
            return fail("invalid_block", bad);
        }

        int bottom = y;
        while (true) {
            int below = bottom - 1;
            if (below < level.getMinBuildHeight()) {
                return fail("no_floor");
            }
            if (isFloor(level, bounds, below)) {
                break;
            }
            bad = checkLayer(level, bounds, below, controller, null);
            if (bad != null) {
                return fail("invalid_block", bad);
            }
            bottom = below;
            if (y - bottom + 1 > maxHeight) {
                return fail("too_tall", maxHeight);
            }
        }

        int top = y;
        while (top - bottom + 1 < maxHeight && top + 1 < level.getMaxBuildHeight()
                && checkLayer(level, bounds, top + 1, controller, null) == null) {
            top++;
        }

        BlockPos tankPos = controller.below();
        if (!level.getBlockState(tankPos).is(ModBlocks.SMELTERY_TANK.get())) {
            return fail("missing_tank", tankPos);
        }

        SmelteryStructure structure = new SmelteryStructure(new BlockPos(minX, bottom, minZ), new BlockPos(maxX, top, maxZ), List.copyOf(drains));
        return new Result(structure, Component.translatable("message.reconstructiontools.smeltery.formed",
                width + 2, depth + 2, top - bottom + 1, structure.volume()));
    }

    private static int extent(Level level, BlockPos start, Direction dir) {
        BlockPos.MutableBlockPos pos = start.mutable();
        for (int i = 0; i < MAX_INNER; i++) {
            pos.move(dir);
            if (!level.getBlockState(pos).isAir()) {
                pos.move(dir.getOpposite());
                return dir.getAxis() == Direction.Axis.X ? pos.getX() : pos.getZ();
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isFloor(Level level, Bounds b, int y) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = b.minX(); x <= b.maxX(); x++) {
            for (int z = b.minZ(); z <= b.maxZ(); z++) {
                if (!level.getBlockState(pos.set(x, y, z)).is(ModBlocks.SMELTERY_BRICKS.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    @Nullable
    private static BlockPos checkLayer(Level level, Bounds b, int y, BlockPos controller, @Nullable List<BlockPos> drains) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = b.minX(); x <= b.maxX(); x++) {
            for (int z = b.minZ(); z <= b.maxZ(); z++) {
                if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
                    return pos.immutable();
                }
            }
        }
        BlockPos tankPos = controller.below();
        for (int x = b.minX() - 1; x <= b.maxX() + 1; x++) {
            for (int z = b.minZ() - 1; z <= b.maxZ() + 1; z++) {
                boolean edgeX = x == b.minX() - 1 || x == b.maxX() + 1;
                boolean edgeZ = z == b.minZ() - 1 || z == b.maxZ() + 1;
                if (edgeX == edgeZ) {
                    continue;
                }
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.SMELTERY_BRICKS.get())) {
                    continue;
                }
                if (state.is(ModBlocks.SMELTERY_CONTROLLER.get()) && pos.equals(controller)) {
                    continue;
                }
                if (state.is(ModBlocks.SMELTERY_TANK.get()) && pos.equals(tankPos)) {
                    continue;
                }
                if (state.is(ModBlocks.SMELTERY_DRAIN.get()) && drains != null) {
                    drains.add(pos.immutable());
                    continue;
                }
                return pos.immutable();
            }
        }
        return null;
    }

    private static Result fail(String key, BlockPos pos) {
        return new Result(null, Component.translatable("message.reconstructiontools.smeltery." + key, pos.getX(), pos.getY(), pos.getZ()));
    }

    private static Result fail(String key, Object... args) {
        return new Result(null, Component.translatable("message.reconstructiontools.smeltery." + key, args));
    }
}
