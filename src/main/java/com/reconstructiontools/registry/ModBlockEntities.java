package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.smeltery.CastingBlockEntity;
import com.reconstructiontools.smeltery.FaucetBlockEntity;
import com.reconstructiontools.smeltery.SmelteryControllerBlockEntity;
import com.reconstructiontools.smeltery.SmelteryDrainBlockEntity;
import com.reconstructiontools.smeltery.SmelteryTankBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ReconstructionTools.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmelteryControllerBlockEntity>> SMELTERY_CONTROLLER = BLOCK_ENTITIES.register("smeltery_controller",
            () -> BlockEntityType.Builder.of(SmelteryControllerBlockEntity::new, ModBlocks.SMELTERY_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmelteryTankBlockEntity>> SMELTERY_TANK = BLOCK_ENTITIES.register("smeltery_tank",
            () -> BlockEntityType.Builder.of(SmelteryTankBlockEntity::new, ModBlocks.SMELTERY_TANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmelteryDrainBlockEntity>> SMELTERY_DRAIN = BLOCK_ENTITIES.register("smeltery_drain",
            () -> BlockEntityType.Builder.of(SmelteryDrainBlockEntity::new, ModBlocks.SMELTERY_DRAIN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FaucetBlockEntity>> SMELTERY_FAUCET = BLOCK_ENTITIES.register("smeltery_faucet",
            () -> BlockEntityType.Builder.of(FaucetBlockEntity::new, ModBlocks.SMELTERY_FAUCET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CastingBlockEntity>> CASTING = BLOCK_ENTITIES.register("casting",
            () -> BlockEntityType.Builder.of(CastingBlockEntity::new, ModBlocks.CASTING_TABLE.get(), ModBlocks.CASTING_BASIN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.reconstructiontools.tables.TableBlockEntity>> TABLE = BLOCK_ENTITIES.register("table",
            () -> BlockEntityType.Builder.of(com.reconstructiontools.tables.TableBlockEntity::new,
                    ModBlocks.CRAFTING_STATION.get(), ModBlocks.PART_BUILDER.get(), ModBlocks.TINKER_STATION.get()).build(null));

    private ModBlockEntities() {
    }
}
