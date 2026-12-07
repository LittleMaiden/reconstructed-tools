package com.reconstructiontools.smeltery;

import com.reconstructiontools.network.SmelteryActionPayload;
import com.reconstructiontools.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntSupplier;

public class SmelteryMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 4;
    public static final int ROWS = 3;
    public static final int VISIBLE = COLUMNS * ROWS;
    public static final int GRID_X = 86;
    public static final int GRID_Y = 16;

    @Nullable
    private final SmelteryControllerBlockEntity blockEntity;
    private final ContainerData data;
    private int offset;

    public SmelteryMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, find(inventory, buf.readBlockPos()), true);
    }

    public SmelteryMenu(int containerId, Inventory inventory, SmelteryControllerBlockEntity blockEntity) {
        this(containerId, inventory, blockEntity, false);
    }

    private SmelteryMenu(int containerId, Inventory inventory, @Nullable SmelteryControllerBlockEntity blockEntity, boolean client) {
        super(ModMenus.SMELTERY.get(), containerId);
        this.blockEntity = blockEntity;
        boolean local = client || blockEntity == null;
        IItemHandler handler = local ? new ItemStackHandler(VISIBLE) : blockEntity.getItems();
        for (int i = 0; i < VISIBLE; i++) {
            int slot = i;
            IntSupplier index = local ? () -> slot : () -> offset * COLUMNS + slot;
            addSlot(new SmelterySlot(handler, index, () -> isSlotActive(slot),
                    GRID_X + 1 + (i % COLUMNS) * 18, GRID_Y + 1 + (i / COLUMNS) * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        if (local) {
            data = new SimpleContainerData(VISIBLE + 1);
        } else {
            data = new ContainerData() {
                @Override
                public int get(int index) {
                    if (index < VISIBLE) {
                        return blockEntity.getProgress(offset * COLUMNS + index);
                    }
                    return SmelteryControllerBlockEntity.PROGRESS_SCALE;
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return VISIBLE + 1;
                }
            };
        }
        addDataSlots(data);
    }

    @Nullable
    private static SmelteryControllerBlockEntity find(Inventory inventory, BlockPos pos) {
        return inventory.player.level().getBlockEntity(pos) instanceof SmelteryControllerBlockEntity be ? be : null;
    }

    @Nullable
    public SmelteryControllerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Nullable
    public SmelteryTankBlockEntity getTank() {
        return blockEntity == null ? null : blockEntity.getTank();
    }

    public int getSlotCount() {
        return blockEntity == null ? 0 : blockEntity.getSlotCount();
    }

    public boolean isSlotActive(int visibleIndex) {
        return offset * COLUMNS + visibleIndex < getSlotCount();
    }

    public int getOffset() {
        return offset;
    }

    public int maxOffset() {
        int rows = (getSlotCount() + COLUMNS - 1) / COLUMNS;
        return Math.max(0, rows - ROWS);
    }

    public void setOffset(int value) {
        offset = Mth.clamp(value, 0, maxOffset());
    }

    public int getProgress(int visibleIndex) {
        return data.get(visibleIndex);
    }

    public int getMeltTicks() {
        return data.get(VISIBLE);
    }

    public void handleAction(int action, int value) {
        if (action == SmelteryActionPayload.SCROLL) {
            setOffset(value);
        } else if (action == SmelteryActionPayload.SELECT_FLUID && blockEntity != null) {
            blockEntity.moveFluidToBottom(value);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (player.level().isClientSide || blockEntity == null) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < VISIBLE) {
            ItemStack stack = slot.getItem().copy();
            if (moveItemStackTo(stack, VISIBLE, slots.size(), true)) {
                slot.set(ItemStack.EMPTY);
            }
            return ItemStack.EMPTY;
        }
        if (!blockEntity.isFormed()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        SmelteryInventory items = blockEntity.getItems();
        int count = Math.min(blockEntity.getSlotCount(), items.getSlots());
        for (int i = 0; i < count && !stack.isEmpty(); i++) {
            if (items.getStackInSlot(i).isEmpty()) {
                items.setStackInSlot(i, stack.split(1));
            }
        }
        slot.setChanged();
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity != null
                && !blockEntity.isRemoved()
                && blockEntity.isFormed()
                && player.distanceToSqr(Vec3.atCenterOf(blockEntity.getBlockPos())) <= 64.0;
    }
}
