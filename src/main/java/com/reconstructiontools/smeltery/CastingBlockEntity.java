package com.reconstructiontools.smeltery;

import com.reconstructiontools.Config;
import com.reconstructiontools.fluid.Molten;
import com.reconstructiontools.recipe.CastingRecipe;
import com.reconstructiontools.recipe.CastingTableRecipe;
import com.reconstructiontools.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public class CastingBlockEntity extends BlockEntity {
    public static final int CAPACITY = SmelteryControllerBlockEntity.MB_PER_ITEM;

    private FluidStack fluid = FluidStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private ItemStack cast = ItemStack.EMPTY;
    private int cooling;

    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return fluid;
        }

        @Override
        public int getTankCapacity(int tank) {
            int required = required(fluid);
            return required > 0 ? required : CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return accepts(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!accepts(resource)) {
                return 0;
            }
            int amount = Math.min(required(resource) - fluid.getAmount(), resource.getAmount());
            if (amount <= 0) {
                return 0;
            }
            if (action.execute()) {
                if (fluid.isEmpty()) {
                    fluid = resource.copyWithAmount(amount);
                } else {
                    fluid.grow(amount);
                }
                cooling = 0;
                changed();
            }
            return amount;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private final IItemHandler outputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return output;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (output.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack result = output.copyWithCount(Math.min(amount, output.getCount()));
            if (!simulate) {
                output.shrink(result.getCount());
                if (output.isEmpty()) {
                    output = ItemStack.EMPTY;
                }
                changed();
            }
            return result;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    public CastingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CASTING.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CastingBlockEntity casting) {
        casting.tick();
    }

    private void tick() {
        int required = required(fluid);
        if (fluid.isEmpty() || required <= 0 || fluid.getAmount() < required || !output.isEmpty()) {
            return;
        }
        CastingTableRecipe tableRecipe = findTableRecipe(fluid);
        Item item = tableRecipe == null ? Molten.getItem(fluid) : null;
        CastingRecipe recipe = tableRecipe == null && item == null ? CastingRecipe.find(level, fluid, isBasin()) : null;
        int recipeCool = tableRecipe != null ? tableRecipe.coolingTime() : recipe != null ? recipe.coolingTime() : 0;
        int coolTime = recipeCool > 0 ? recipeCool : Config.COOL_TICKS.get();
        cooling++;
        if (cooling >= coolTime) {
            if (tableRecipe != null) {
                output = tableRecipe.output().copy();
                if (tableRecipe.consume()) {
                    cast = ItemStack.EMPTY;
                }
            } else if (item != null) {
                output = new ItemStack(item);
            } else {
                output = recipe == null ? ItemStack.EMPTY : recipe.result().copy();
            }
            fluid = FluidStack.EMPTY;
            cooling = 0;
            changed();
        }
    }

    private int required(FluidStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        CastingTableRecipe tableRecipe = findTableRecipe(stack);
        if (tableRecipe != null) {
            return tableRecipe.amountFor(stack);
        }
        if (!cast.isEmpty()) {
            return 0;
        }
        if (Molten.getItem(stack) != null) {
            return CAPACITY;
        }
        CastingRecipe recipe = CastingRecipe.find(level, stack, isBasin());
        return recipe == null ? 0 : Math.max(1, recipe.amount());
    }

    @org.jetbrains.annotations.Nullable
    private CastingTableRecipe findTableRecipe(FluidStack stack) {
        return isBasin() ? null : CastingTableRecipe.find(level, cast, stack);
    }

    /** Places one of the held item as a cast. Returns true if it was placed. */
    public boolean placeCast(Player player, ItemStack held) {
        if (isBasin() || !cast.isEmpty() || !fluid.isEmpty() || !output.isEmpty() || !CastingTableRecipe.isCast(level, held)) {
            return false;
        }
        cast = held.copyWithCount(1);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        changed();
        return true;
    }

    public void takeCast(Player player) {
        if (cast.isEmpty() || !fluid.isEmpty()) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, cast.copy());
        cast = ItemStack.EMPTY;
        changed();
    }

    public ItemStack getCast() {
        return cast;
    }

    public boolean isBasin() {
        return getBlockState().getBlock() instanceof CastingBlock block && block.isBasin();
    }

    private boolean accepts(FluidStack stack) {
        if (!output.isEmpty() || stack.isEmpty()) {
            return false;
        }
        if (!fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(fluid, stack)) {
            return false;
        }
        return required(stack) > fluid.getAmount();
    }

    public void takeOutput(Player player) {
        if (output.isEmpty()) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, output.copy());
        output = ItemStack.EMPTY;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public IItemHandler getOutputHandler() {
        return outputHandler;
    }

    public FluidStack getFluid() {
        return fluid;
    }

    public ItemStack getOutput() {
        return output;
    }

    public float getFillFraction() {
        int required = required(fluid);
        return required <= 0 ? 0.0F : Math.min(1.0F, fluid.getAmount() / (float) required);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Fluid", fluid.saveOptional(registries));
        tag.put("Output", output.saveOptional(registries));
        tag.put("Cast", cast.saveOptional(registries));
        tag.putInt("Cooling", cooling);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fluid = FluidStack.parseOptional(registries, tag.getCompound("Fluid"));
        output = ItemStack.parseOptional(registries, tag.getCompound("Output"));
        cast = ItemStack.parseOptional(registries, tag.getCompound("Cast"));
        cooling = tag.getInt("Cooling");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Fluid", fluid.saveOptional(registries));
        tag.put("Output", output.saveOptional(registries));
        tag.put("Cast", cast.saveOptional(registries));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
