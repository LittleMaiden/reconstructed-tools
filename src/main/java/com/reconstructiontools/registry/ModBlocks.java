package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.smeltery.CastingBasinBlock;
import com.reconstructiontools.smeltery.CastingTableBlock;
import com.reconstructiontools.smeltery.FaucetBlock;
import com.reconstructiontools.smeltery.SmelteryControllerBlock;
import com.reconstructiontools.smeltery.SmelteryDrainBlock;
import com.reconstructiontools.smeltery.SmelteryTankBlock;
import com.reconstructiontools.tables.TableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReconstructionTools.MOD_ID);

    public static final DeferredBlock<Block> SMELTERY_BRICKS = BLOCKS.register("smeltery_bricks", () -> new Block(bricks()));
    public static final DeferredBlock<SmelteryControllerBlock> SMELTERY_CONTROLLER = BLOCKS.register("smeltery_controller",
            () -> new SmelteryControllerBlock(bricks().lightLevel(state -> state.getValue(SmelteryControllerBlock.LIT) ? 13 : 0)));
    public static final DeferredBlock<SmelteryTankBlock> SMELTERY_TANK = BLOCKS.register("smeltery_tank", () -> new SmelteryTankBlock(bricks().noOcclusion()));
    public static final DeferredBlock<SmelteryDrainBlock> SMELTERY_DRAIN = BLOCKS.register("smeltery_drain", () -> new SmelteryDrainBlock(bricks()));
    public static final DeferredBlock<FaucetBlock> SMELTERY_FAUCET = BLOCKS.register("smeltery_faucet", () -> new FaucetBlock(bricks().noOcclusion()));
    public static final DeferredBlock<CastingTableBlock> CASTING_TABLE = BLOCKS.register("casting_table", () -> new CastingTableBlock(bricks().noOcclusion()));
    public static final DeferredBlock<CastingBasinBlock> CASTING_BASIN = BLOCKS.register("casting_basin", () -> new CastingBasinBlock(bricks().noOcclusion()));

    public static final DeferredBlock<TableBlock> CRAFTING_STATION = BLOCKS.register("crafting_station", () -> new TableBlock(TableBlock.Type.CRAFTING_STATION, wood()));
    public static final DeferredBlock<TableBlock> PART_BUILDER = BLOCKS.register("part_builder", () -> new TableBlock(TableBlock.Type.PART_BUILDER, wood()));
    public static final DeferredBlock<TableBlock> TINKER_STATION = BLOCKS.register("tinker_station", () -> new TableBlock(TableBlock.Type.TINKER_STATION, wood()));

    private ModBlocks() {
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.5F)
                .sound(SoundType.WOOD)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties bricks() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .strength(3.0F, 9.0F)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops();
    }
}
