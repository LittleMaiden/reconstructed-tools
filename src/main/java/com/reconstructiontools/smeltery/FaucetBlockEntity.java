package com.reconstructiontools.smeltery;

import com.reconstructiontools.Config;
import com.reconstructiontools.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class FaucetBlockEntity extends BlockEntity {
    private boolean pouring;
    private boolean powered;
    private boolean checkedPower;
    private FluidStack stream = FluidStack.EMPTY;

    public FaucetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTERY_FAUCET.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FaucetBlockEntity faucet) {
        faucet.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        if (!checkedPower) {
            checkedPower = true;
            onRedstone(level.hasNeighborSignal(pos));
        }
        if (!pouring && !powered) {
            return;
        }
        FluidStack moved = transfer(level, pos, state);
        if (moved.isEmpty()) {
            if (pouring) {
                pouring = false;
                setChanged();
            }
            if (!stream.isEmpty()) {
                stream = FluidStack.EMPTY;
                sync();
            }
            return;
        }
        if (!FluidStack.isSameFluidSameComponents(stream, moved)) {
            stream = moved.copyWithAmount(1);
            sync();
        }
    }

    private FluidStack transfer(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FaucetBlock.FACING);
        IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(facing.getOpposite()), facing);
        IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.below(), Direction.UP);
        if (source == null || target == null) {
            return FluidStack.EMPTY;
        }
        int rate = Config.FAUCET_RATE.get();
        for (int tank = 0; tank < source.getTanks(); tank++) {
            FluidStack contained = source.getFluidInTank(tank);
            if (contained.isEmpty()) {
                continue;
            }
            FluidStack request = contained.copyWithAmount(Math.min(rate, contained.getAmount()));
            int accepted = target.fill(request, IFluidHandler.FluidAction.SIMULATE);
            if (accepted <= 0) {
                continue;
            }
            FluidStack moved = source.drain(request.copyWithAmount(accepted), IFluidHandler.FluidAction.EXECUTE);
            if (moved.isEmpty()) {
                continue;
            }
            target.fill(moved, IFluidHandler.FluidAction.EXECUTE);
            return moved;
        }
        return FluidStack.EMPTY;
    }

    public void toggle() {
        if (pouring) {
            stop();
        } else {
            pouring = true;
            setChanged();
        }
    }

    public void onRedstone(boolean signal) {
        if (signal != powered) {
            powered = signal;
            setChanged();
        }
    }

    private void stop() {
        pouring = false;
        stream = FluidStack.EMPTY;
        sync();
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public FluidStack getStream() {
        return stream;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Pouring", pouring);
        tag.putBoolean("Powered", powered);
        tag.put("Stream", stream.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pouring = tag.getBoolean("Pouring");
        powered = tag.getBoolean("Powered");
        stream = FluidStack.parseOptional(registries, tag.getCompound("Stream"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Stream", stream.saveOptional(registries));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
