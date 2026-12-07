package com.reconstructiontools.smeltery;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

public class SmelteryInventory extends ItemStackHandler {
    private final Runnable onChange;
    private int[] progress = new int[0];

    public SmelteryInventory(Runnable onChange) {
        super(0);
        this.onChange = onChange;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        if (slot >= 0 && slot < progress.length) {
            progress[slot] = 0;
        }
        onChange.run();
    }

    @Override
    protected void onLoad() {
        progress = new int[getSlots()];
    }

    public int getProgress(int slot) {
        return slot >= 0 && slot < progress.length ? progress[slot] : 0;
    }

    public void setProgress(int slot, int value) {
        if (slot >= 0 && slot < progress.length) {
            progress[slot] = value;
        }
    }

    public List<ItemStack> resize(int size) {
        if (size == stacks.size()) {
            return List.of();
        }
        NonNullList<ItemStack> next = NonNullList.withSize(size, ItemStack.EMPTY);
        int[] nextProgress = new int[size];
        List<ItemStack> moved = new ArrayList<>();
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (i < size) {
                next.set(i, stack);
                nextProgress[i] = progress[i];
            } else if (!stack.isEmpty()) {
                moved.add(stack);
            }
        }
        List<ItemStack> overflow = new ArrayList<>();
        int free = 0;
        for (ItemStack stack : moved) {
            while (free < size && !next.get(free).isEmpty()) {
                free++;
            }
            if (free < size) {
                next.set(free, stack);
            } else {
                overflow.add(stack);
            }
        }
        stacks = next;
        progress = nextProgress;
        onChange.run();
        return overflow;
    }
}
