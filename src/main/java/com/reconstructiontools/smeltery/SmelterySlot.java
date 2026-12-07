package com.reconstructiontools.smeltery;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

public class SmelterySlot extends Slot {
    private static final Container DUMMY = new SimpleContainer(1);

    private final IItemHandler handler;
    private final IntSupplier index;
    private final BooleanSupplier active;

    public SmelterySlot(IItemHandler handler, IntSupplier index, BooleanSupplier active, int x, int y) {
        super(DUMMY, 0, x, y);
        this.handler = handler;
        this.index = index;
        this.active = active;
    }

    private int index() {
        int i = index.getAsInt();
        return i >= 0 && i < handler.getSlots() ? i : -1;
    }

    @Override
    public boolean isActive() {
        return active.getAsBoolean();
    }

    @Override
    public ItemStack getItem() {
        int i = index();
        return i < 0 ? ItemStack.EMPTY : handler.getStackInSlot(i);
    }

    @Override
    public void set(ItemStack stack) {
        int i = index();
        if (i >= 0 && handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(i, stack);
        }
    }

    @Override
    public void setChanged() {
    }

    @Override
    public ItemStack remove(int amount) {
        int i = index();
        return i < 0 ? ItemStack.EMPTY : handler.extractItem(i, amount, false);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 1;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && isActive() && index() >= 0;
    }

    @Override
    public boolean mayPickup(Player player) {
        return isActive() && index() >= 0;
    }
}
