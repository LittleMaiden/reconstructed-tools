package com.reconstructiontools.tables;

import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.registry.ModMenus;
import com.reconstructiontools.tools.ToolMaterial;
import com.reconstructiontools.tools.ToolPart;
import com.reconstructiontools.tools.ToolPartItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Pattern + material -> tool part. The part is picked with buttons. */
public class PartBuilderMenu extends AbstractTableMenu {
    public static final int PATTERN = 0;
    public static final int MATERIAL = 1;

    private final ResultContainer result = new ResultContainer();
    private final DataSlot selected = DataSlot.standalone();

    public PartBuilderMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, read(inventory, buf));
    }

    public PartBuilderMenu(int containerId, Inventory inventory, @Nullable TableBlockEntity table) {
        super(ModMenus.PART_BUILDER.get(), containerId, inventory, table, 2);
        tableSlots = 2;
        selected.set(-1);
        addSlot(new Slot(container, PATTERN, 17, 22) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.PATTERN.get());
            }
        });
        addSlot(new Slot(container, MATERIAL, 17, 48));
        addSlot(new Slot(result, 0, 150, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                craft();
                super.onTake(player, stack);
            }
        });
        addPlayerInventory(inventory, 8, 84);
        addDataSlot(selected);
        slotsChanged(container);
    }

    @Override
    protected int inventoryStart() {
        return 3;
    }

    @Override
    protected int resultSlot() {
        return 2;
    }

    public int getSelected() {
        return selected.get();
    }

    public ItemStack getMaterialStack() {
        return slots.get(MATERIAL).getItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= ToolPart.values().length) {
            return false;
        }
        selected.set(id);
        slotsChanged(container);
        return true;
    }

    @Nullable
    private ToolPart part() {
        int index = selected.get();
        return index >= 0 && index < ToolPart.values().length ? ToolPart.values()[index] : null;
    }

    /** Items of the material slot needed for the selected part, or 0 if it can't be made. */
    private int materialNeeded() {
        ToolPart part = part();
        ItemStack pattern = container.getItem(PATTERN);
        ItemStack material = container.getItem(MATERIAL);
        if (part == null || !pattern.is(ModItems.PATTERN.get()) || material.isEmpty()) {
            return 0;
        }
        ToolMaterial toolMaterial = ToolMaterial.fromItem(material);
        if (toolMaterial == null || !part.accepts(toolMaterial)) {
            return 0;
        }
        int value = toolMaterial.valueOf(material);
        int needed = (part.cost() + value - 1) / value;
        return material.getCount() >= needed ? needed : 0;
    }

    @Override
    public void slotsChanged(Container changed) {
        if (!level.isClientSide) {
            ToolPart part = part();
            ItemStack stack = ItemStack.EMPTY;
            if (part != null && materialNeeded() > 0) {
                ToolMaterial material = ToolMaterial.fromItem(container.getItem(MATERIAL));
                stack = ModItems.part(part).withMaterial(material);
            }
            result.setItem(0, stack);
        }
        super.slotsChanged(changed);
    }

    private void craft() {
        int needed = materialNeeded();
        if (needed <= 0) {
            return;
        }
        container.removeItem(MATERIAL, needed);
        container.removeItem(PATTERN, 1);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    /** The part item for a button, for the screen. */
    public static ToolPartItem partItem(int index) {
        return ModItems.part(ToolPart.values()[index]);
    }
}
