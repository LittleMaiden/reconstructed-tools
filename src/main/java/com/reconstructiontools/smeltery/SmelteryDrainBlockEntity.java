package com.reconstructiontools.smeltery;

import com.reconstructiontools.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.EmptyFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class SmelteryDrainBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos controller;

    private final IFluidHandler handler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return target().getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return target().getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return target().getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return target().isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return target().fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return target().drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return target().drain(maxDrain, action);
        }
    };

    public SmelteryDrainBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTERY_DRAIN.get(), pos, state);
    }

    private IFluidHandler target() {
        if (controller != null && level != null
                && level.getBlockEntity(controller) instanceof SmelteryControllerBlockEntity smeltery
                && smeltery.isFormed()) {
            return smeltery.getFluidHandler();
        }
        return EmptyFluidHandler.INSTANCE;
    }

    public IFluidHandler getFluidHandler() {
        return handler;
    }

    @Nullable
    public BlockPos getController() {
        return controller;
    }

    public void setController(@Nullable BlockPos pos) {
        if (!Objects.equals(controller, pos)) {
            controller = pos;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controller != null) {
            tag.putLong("Controller", controller.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controller = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
    }
}
