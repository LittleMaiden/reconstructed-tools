package com.reconstructiontools.smeltery;

import com.reconstructiontools.Config;
import com.reconstructiontools.fluid.CustomFluids;
import com.reconstructiontools.registry.ModBlockEntities;
import com.reconstructiontools.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class SmelteryTankBlockEntity extends BlockEntity {
    public static final int CAPACITY = 16000;

    private final FluidTank tank = new FluidTank(CAPACITY, SmelteryTankBlockEntity::isFuel) {
        @Override
        protected void onContentsChanged() {
            changed();
        }
    };

    public SmelteryTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTERY_TANK.get(), pos, state);
    }

    public static int heatOf(FluidStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(FluidTags.LAVA)) {
            return Config.LAVA_HEAT.get();
        }
        return stack.getFluidType().getTemperature(stack);
    }

    public static boolean isFuel(FluidStack stack) {
        if (stack.isEmpty() || stack.getFluid() == ModFluids.MOLTEN.get() || stack.getFluid() == ModFluids.BLOOD.get() || CustomFluids.isCustom(stack.getFluid())) {
            return false;
        }
        return stack.is(FluidTags.LAVA) || heatOf(stack) >= Config.MIN_FUEL_HEAT.get();
    }

    public int getHeat() {
        return heatOf(tank.getFluid());
    }

    public FluidTank getTank() {
        return tank;
    }

    public FluidStack getFuelStack() {
        return tank.getFluid();
    }

    public int getFuel() {
        return tank.getFluidAmount();
    }

    public boolean consumeFuel(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (tank.getFluidAmount() < amount) {
            return false;
        }
        tank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tank.writeToNBT(registries, tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tank.writeToNBT(registries, tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
