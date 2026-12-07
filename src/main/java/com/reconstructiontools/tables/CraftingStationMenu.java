package com.reconstructiontools.tables;

import com.reconstructiontools.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A crafting table that keeps its grid. */
public class CraftingStationMenu extends AbstractTableMenu {
    private final GridContainer grid;
    private final ResultContainer result = new ResultContainer();

    public CraftingStationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, read(inventory, buf));
    }

    public CraftingStationMenu(int containerId, Inventory inventory, @Nullable TableBlockEntity table) {
        super(ModMenus.CRAFTING_STATION.get(), containerId, inventory, table, 9);
        this.grid = new GridContainer(container);
        tableSlots = 9;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(grid, col + row * 3, 30 + col * 18, 17 + row * 18));
            }
        }
        addSlot(new ResultSlot(inventory.player, grid, result, 0, 124, 35));
        addPlayerInventory(inventory, 8, 84);
        slotsChanged(container);
    }

    @Override
    protected int inventoryStart() {
        return 10;
    }

    @Override
    protected int resultSlot() {
        return 9;
    }

    @Override
    public void slotsChanged(Container changed) {
        if (!level.isClientSide && player instanceof ServerPlayer) {
            CraftingInput input = grid.asCraftInput();
            ItemStack stack = ItemStack.EMPTY;
            Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            if (recipe.isPresent() && result.setRecipeUsed(level, (ServerPlayer) player, recipe.get())) {
                ItemStack assembled = recipe.get().value().assemble(input, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) {
                    stack = assembled;
                }
            }
            result.setItem(0, stack);
        }
        super.slotsChanged(changed);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    /** Exposes the table's 9 slots as a 3x3 crafting grid. */
    private static final class GridContainer implements CraftingContainer {
        private final SimpleContainer delegate;

        GridContainer(SimpleContainer delegate) {
            this.delegate = delegate;
        }

        @Override
        public int getWidth() {
            return 3;
        }

        @Override
        public int getHeight() {
            return 3;
        }

        @Override
        public List<ItemStack> getItems() {
            List<ItemStack> items = new ArrayList<>(9);
            for (int i = 0; i < 9; i++) {
                items.add(delegate.getItem(i));
            }
            return items;
        }

        @Override
        public int getContainerSize() {
            return 9;
        }

        @Override
        public boolean isEmpty() {
            return delegate.isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return delegate.getItem(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return delegate.removeItem(slot, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return delegate.removeItemNoUpdate(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            delegate.setItem(slot, stack);
        }

        @Override
        public void setChanged() {
            delegate.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return delegate.stillValid(player);
        }

        @Override
        public void clearContent() {
            delegate.clearContent();
        }

        @Override
        public void fillStackedContents(StackedContents contents) {
            for (int i = 0; i < 9; i++) {
                contents.accountSimpleStack(delegate.getItem(i));
            }
        }
    }
}
