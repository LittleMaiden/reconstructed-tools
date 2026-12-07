package com.reconstructiontools.smeltery;

import com.reconstructiontools.Config;
import com.reconstructiontools.fluid.Molten;
import com.reconstructiontools.recipe.AlloyRecipe;
import com.reconstructiontools.recipe.MeltingRecipe;
import com.reconstructiontools.registry.ModBlockEntities;
import com.reconstructiontools.registry.ModFluids;
import com.reconstructiontools.registry.ModRecipes;
import com.reconstructiontools.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class SmelteryControllerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MB_PER_ITEM = 1000;
    public static final int PROGRESS_SCALE = 1000;

    private record Melt(FluidStack output, int heat, int fuel) {
    }

    private final Map<Item, Optional<Melt>> meltCache = new HashMap<>();
    private int meltCacheTick = -1;

    private final SmelteryInventory items = new SmelteryInventory(this::setChanged);
    private final List<FluidStack> fluids = new ArrayList<>();
    private final IFluidHandler fluidHandler = new FluidHandler();
    private Set<BlockPos> drains = new HashSet<>();
    private boolean formed;
    private BlockPos min = BlockPos.ZERO;
    private BlockPos max = BlockPos.ZERO;
    private int slotCount;
    private int capacity;
    private Component status = Component.empty();
    private int ticks;
    private boolean syncPending;

    public SmelteryControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTERY_CONTROLLER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmelteryControllerBlockEntity controller) {
        controller.tick();
    }

    private void tick() {
        ticks++;
        if (ticks % 20 == 1) {
            refreshStructure();
        }
        if (formed) {
            melt();
            alloy();
            if (ticks % Config.DAMAGE_INTERVAL.get() == 0) {
                hurtPlayersInside();
            }
        }
        if (syncPending && ticks % 4 == 0) {
            syncPending = false;
            sync();
        }
    }

    public void refreshStructure() {
        if (level == null || level.isClientSide) {
            return;
        }
        Direction facing = getBlockState().getValue(SmelteryControllerBlock.FACING);
        SmelteryStructure.Result result = SmelteryStructure.detect(level, worldPosition, facing, Config.MAX_HEIGHT.get());
        status = result.message();
        apply(result.structure());
    }

    private void apply(@Nullable SmelteryStructure structure) {
        Set<BlockPos> next = structure == null ? new HashSet<>() : new HashSet<>(structure.drains());
        for (BlockPos old : drains) {
            if (!next.contains(old)) {
                linkDrain(old, null);
            }
        }
        for (BlockPos pos : next) {
            linkDrain(pos, worldPosition);
        }
        drains = next;

        boolean changed;
        if (structure == null) {
            changed = formed;
            formed = false;
        } else {
            changed = !formed || !structure.min().equals(min) || !structure.max().equals(max);
            formed = true;
            min = structure.min();
            max = structure.max();
            if (structure.volume() != slotCount) {
                slotCount = structure.volume();
                capacity = slotCount * MB_PER_ITEM;
                dropAll(items.resize(slotCount));
            }
        }
        if (changed) {
            updateLit();
            markForSync();
        }
    }

    private void linkDrain(BlockPos pos, @Nullable BlockPos controller) {
        if (level != null && level.getBlockEntity(pos) instanceof SmelteryDrainBlockEntity drain) {
            if (controller == null && !worldPosition.equals(drain.getController())) {
                return;
            }
            drain.setController(controller);
        }
    }

    private void updateLit() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (state.getValue(SmelteryControllerBlock.LIT) != formed) {
            level.setBlock(worldPosition, state.setValue(SmelteryControllerBlock.LIT, formed), Block.UPDATE_ALL);
        }
    }

    private void dropAll(List<ItemStack> stacks) {
        if (level == null || stacks.isEmpty()) {
            return;
        }
        BlockPos out = worldPosition.relative(getBlockState().getValue(SmelteryControllerBlock.FACING));
        for (ItemStack stack : stacks) {
            Containers.dropItemStack(level, out.getX() + 0.5, out.getY() + 0.5, out.getZ() + 0.5, stack);
        }
    }

    @Nullable
    private Melt meltFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return null;
        }
        if (meltCacheTick != ticks / 200) {
            meltCacheTick = ticks / 200;
            meltCache.clear();
        }
        return meltCache.computeIfAbsent(stack.getItem(), item -> {
            Optional<RecipeHolder<MeltingRecipe>> recipe = level.getRecipeManager().getRecipeFor(ModRecipes.MELTING.get(), new SingleRecipeInput(stack), level);
            if (recipe.isPresent()) {
                MeltingRecipe value = recipe.get().value();
                FluidStack result = value.result();
                if (value.multiply()) {
                    if (stack.is(ModTags.ORES)) {
                        result.setAmount(result.getAmount() * Config.ORE_MULTIPLIER.get());
                    } else if (stack.is(ModTags.RAW_ORES)) {
                        result.setAmount(result.getAmount() * Config.RAW_ORE_MULTIPLIER.get());
                    }
                }
                return Optional.of(new Melt(result, value.heat(), value.fuel()));
            }
            if (Config.MELT_ANY_ITEM.get()) {
                return Optional.of(new Melt(Molten.of(item, MB_PER_ITEM), 0, Config.FUEL_PER_ITEM.get()));
            }
            return Optional.empty();
        }).orElse(null);
    }

    private static int requiredWork(Melt melt) {
        long work = (long) melt.fuel() * Config.TICKS_PER_10MB.get() * Config.BASE_HEAT.get() / 10L;
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, work));
    }

    private void melt() {
        SmelteryTankBlockEntity tank = getTank();
        if (tank == null) {
            return;
        }
        int heat = tank.getHeat();
        if (heat <= 0) {
            return;
        }
        int slots = Math.min(slotCount, items.getSlots());
        for (int i = 0; i < slots; i++) {
            ItemStack stack = items.getStackInSlot(i);
            Melt melt = meltFor(stack);
            if (melt == null || heat < melt.heat() || tank.getFuel() < melt.fuel()) {
                continue;
            }
            int required = requiredWork(melt);
            int progress = items.getProgress(i);
            if (progress < required) {
                items.setProgress(i, (int) Math.min(required, (long) progress + heat));
                continue;
            }
            FluidStack result = melt.output();
            if (fillFluid(result, IFluidHandler.FluidAction.SIMULATE) < result.getAmount()) {
                continue;
            }
            if (!tank.consumeFuel(melt.fuel())) {
                continue;
            }
            fillFluid(result.copy(), IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(i, ItemStack.EMPTY);
            heat = tank.getHeat();
            if (heat <= 0) {
                return;
            }
        }
    }

    private void alloy() {
        if (level == null || fluids.size() < 2) {
            return;
        }
        SmelteryTankBlockEntity tank = getTank();
        int heat = tank == null ? 0 : tank.getHeat();
        for (RecipeHolder<AlloyRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.ALLOY.get())) {
            AlloyRecipe recipe = holder.value();
            if (heat < recipe.heat()) {
                continue;
            }
            List<FluidStack> matched = new ArrayList<>();
            int used = 0;
            for (AlloyRecipe.Input input : recipe.inputs()) {
                FluidStack found = null;
                for (FluidStack fluid : fluids) {
                    if (matched.stream().noneMatch(used2 -> used2 == fluid) && fluid.getAmount() >= input.amount() && input.test(fluid)) {
                        found = fluid;
                        break;
                    }
                }
                if (found == null) {
                    break;
                }
                matched.add(found);
                used += input.amount();
            }
            if (matched.size() != recipe.inputs().size()) {
                continue;
            }
            if (totalFluid() - used + recipe.amount() > capacity) {
                continue;
            }
            for (int i = 0; i < matched.size(); i++) {
                FluidStack fluid = matched.get(i);
                fluid.shrink(recipe.inputs().get(i).amount());
            }
            fluids.removeIf(FluidStack::isEmpty);
            fillFluid(recipe.result(), IFluidHandler.FluidAction.EXECUTE);
            markForSync();
        }
    }

    private double fluidHeight() {
        int width = max.getX() - min.getX() + 1;
        int depth = max.getZ() - min.getZ() + 1;
        return totalFluid() / (double) (width * depth * MB_PER_ITEM);
    }

    private void hurtPlayersInside() {
        if (level == null || fluids.isEmpty()) {
            return;
        }
        float damage = Config.DAMAGE_AMOUNT.get().floatValue();
        int blood = Config.BLOOD_PER_HIT.get();
        double surface = min.getY() + fluidHeight();
        AABB inside = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1);
        for (Player player : level.getEntitiesOfClass(Player.class, inside)) {
            if (player.getY() >= surface) {
                continue;
            }
            if (player.hurt(level.damageSources().hotFloor(), damage) && blood > 0) {
                fillFluid(new FluidStack(ModFluids.BLOOD.get(), blood), IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    @Nullable
    public SmelteryTankBlockEntity getTank() {
        if (level != null && level.getBlockEntity(worldPosition.below()) instanceof SmelteryTankBlockEntity tank) {
            return tank;
        }
        return null;
    }

    private int totalFluid() {
        int total = 0;
        for (FluidStack fluid : fluids) {
            total += fluid.getAmount();
        }
        return total;
    }

    private int fillFluid(FluidStack resource, IFluidHandler.FluidAction action) {
        if (!formed || resource.isEmpty()) {
            return 0;
        }
        int amount = Math.min(capacity - totalFluid(), resource.getAmount());
        if (amount <= 0) {
            return 0;
        }
        if (action.execute()) {
            boolean merged = false;
            for (FluidStack fluid : fluids) {
                if (FluidStack.isSameFluidSameComponents(fluid, resource)) {
                    fluid.grow(amount);
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                fluids.add(resource.copyWithAmount(amount));
            }
            markForSync();
        }
        return amount;
    }

    private FluidStack drainFluid(FluidStack resource, IFluidHandler.FluidAction action) {
        if (!formed || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        for (int i = 0; i < fluids.size(); i++) {
            FluidStack fluid = fluids.get(i);
            if (FluidStack.isSameFluidSameComponents(fluid, resource)) {
                int amount = Math.min(fluid.getAmount(), resource.getAmount());
                FluidStack result = fluid.copyWithAmount(amount);
                if (action.execute()) {
                    fluid.shrink(amount);
                    if (fluid.isEmpty()) {
                        fluids.remove(i);
                    }
                    markForSync();
                }
                return result;
            }
        }
        return FluidStack.EMPTY;
    }

    public void moveFluidToBottom(int index) {
        if (index > 0 && index < fluids.size()) {
            fluids.add(0, fluids.remove(index));
            markForSync();
        }
    }

    private void markForSync() {
        setChanged();
        syncPending = true;
    }

    private void sync() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void onBroken() {
        if (level == null || level.isClientSide) {
            return;
        }
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, stack.copy());
            }
        }
        for (BlockPos pos : drains) {
            linkDrain(pos, null);
        }
        drains = new HashSet<>();
    }

    public SmelteryInventory getItems() {
        return items;
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public List<FluidStack> getFluids() {
        return Collections.unmodifiableList(fluids);
    }

    public int getFluidAmount() {
        return totalFluid();
    }

    public int getCapacity() {
        return capacity;
    }

    public int getSlotCount() {
        return slotCount;
    }

    public int getProgress(int slot) {
        if (slot >= slotCount) {
            return 0;
        }
        Melt melt = meltFor(items.getStackInSlot(slot));
        if (melt == null) {
            return 0;
        }
        return (int) Math.min(PROGRESS_SCALE, (long) items.getProgress(slot) * PROGRESS_SCALE / requiredWork(melt));
    }

    public boolean isFormed() {
        return formed;
    }

    public BlockPos getMin() {
        return min;
    }

    public BlockPos getMax() {
        return max;
    }

    public Component getStatus() {
        return status;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.reconstructiontools.smeltery");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SmelteryMenu(containerId, inventory, this);
    }

    private ListTag saveFluids(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (FluidStack fluid : fluids) {
            if (!fluid.isEmpty()) {
                list.add(fluid.save(registries));
            }
        }
        return list;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.put("Fluids", saveFluids(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            items.deserializeNBT(registries, tag.getCompound("Items"));
            slotCount = items.getSlots();
            capacity = slotCount * MB_PER_ITEM;
        }
        fluids.clear();
        ListTag list = tag.getList("Fluids", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            FluidStack fluid = FluidStack.parseOptional(registries, list.getCompound(i));
            if (!fluid.isEmpty()) {
                fluids.add(fluid);
            }
        }
        if (tag.contains("Formed")) {
            formed = tag.getBoolean("Formed");
            slotCount = tag.getInt("Slots");
            capacity = slotCount * MB_PER_ITEM;
            min = BlockPos.of(tag.getLong("Min"));
            max = BlockPos.of(tag.getLong("Max"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Fluids", saveFluids(registries));
        tag.putBoolean("Formed", formed);
        tag.putInt("Slots", slotCount);
        tag.putLong("Min", min.asLong());
        tag.putLong("Max", max.asLong());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private class FluidHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return Math.max(1, fluids.size());
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank >= 0 && tank < fluids.size() ? fluids.get(tank) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return capacity;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fillFluid(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return drainFluid(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (fluids.isEmpty() || maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            return drainFluid(fluids.get(0).copyWithAmount(maxDrain), action);
        }
    }
}
