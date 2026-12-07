package com.reconstructiontools.tables;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerListener;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Base for table menus backed by the table's container, with the player inventory below. */
public abstract class AbstractTableMenu extends AbstractContainerMenu {
    protected final SimpleContainer container;
    protected final Player player;
    protected final Level level;
    @Nullable
    protected final TableBlockEntity table;
    private final ContainerListener listener = this::onContainerChanged;
    protected int tableSlots;

    protected AbstractTableMenu(MenuType<?> type, int containerId, Inventory inventory, @Nullable TableBlockEntity table, int size) {
        super(type, containerId);
        this.player = inventory.player;
        this.level = inventory.player.level();
        this.table = table;
        this.container = table != null && !level.isClientSide ? table.getContainer() : new SimpleContainer(size);
        this.container.addListener(listener);
    }

    @Nullable
    protected static TableBlockEntity read(Inventory inventory, RegistryFriendlyByteBuf buf) {
        return inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof TableBlockEntity be ? be : null;
    }

    private void onContainerChanged(Container changed) {
        slotsChanged(changed);
    }

    protected void addPlayerInventory(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, x + col * 18, y + 58));
        }
    }

    /** Index of the first player inventory slot. */
    protected abstract int inventoryStart();

    /** Index of the result slot, or -1. */
    protected abstract int resultSlot();

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.removeListener(listener);
    }

    @Override
    public boolean stillValid(Player player) {
        return table == null ? true : container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int invStart = inventoryStart();
        int invEnd = invStart + 36;
        if (index == resultSlot()) {
            if (!moveItemStackTo(stack, invStart, invEnd, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else if (index >= invStart) {
            if (!moveItemStackTo(stack, 0, tableSlots, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, invStart, invEnd, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return index == resultSlot() ? ItemStack.EMPTY : copy;
    }
}
