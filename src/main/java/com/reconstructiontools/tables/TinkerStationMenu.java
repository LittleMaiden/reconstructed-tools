package com.reconstructiontools.tables;

import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.registry.ModMenus;
import com.reconstructiontools.tools.Modifiers;
import com.reconstructiontools.tools.ModifiableItem;
import com.reconstructiontools.tools.ToolBuilding;
import com.reconstructiontools.tools.ToolDefinition;
import com.reconstructiontools.tools.ToolData;
import com.reconstructiontools.tools.ToolMaterial;
import com.reconstructiontools.tools.ToolPart;
import com.reconstructiontools.tools.ToolPartItem;
import com.reconstructiontools.tools.ToolStats;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Tool slot plus four input slots.
 * <ul>
 *   <li>Empty tool slot: a pickaxe head, binding and tool rod in the inputs build a pickaxe.</li>
 *   <li>Tool in the tool slot: material items repair it, other items apply modifiers.</li>
 * </ul>
 */
public class TinkerStationMenu extends AbstractTableMenu {
    public static final int TOOL = 0;
    public static final int INPUTS = 4;
    public static final int[][] INPUT_POS = {{18, 18}, {62, 18}, {18, 54}, {62, 54}};

    private final ResultContainer result = new ResultContainer();
    private final DataSlot error = DataSlot.standalone();
    /** How many items to take from each table slot when the result is taken. */
    private int[] plan = new int[5];
    private boolean consumesTool;

    public TinkerStationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, read(inventory, buf));
    }

    public TinkerStationMenu(int containerId, Inventory inventory, @Nullable TableBlockEntity table) {
        super(ModMenus.TINKER_STATION.get(), containerId, inventory, table, 5);
        tableSlots = 5;
        addSlot(new Slot(container, TOOL, 40, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ModifiableItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < INPUTS; i++) {
            addSlot(new Slot(container, 1 + i, INPUT_POS[i][0], INPUT_POS[i][1]));
        }
        addSlot(new Slot(result, 0, 134, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                consume();
                super.onTake(player, stack);
            }
        });
        addPlayerInventory(inventory, 8, 98);
        addDataSlot(error);
        slotsChanged(container);
    }

    @Override
    protected int inventoryStart() {
        return 6;
    }

    @Override
    protected int resultSlot() {
        return 5;
    }

    /** Translation key of the current error, or empty. */
    public String getError() {
        int index = error.get();
        return index > 0 && index < Modifiers.ERRORS.size() ? Modifiers.ERRORS.get(index) : "";
    }

    private List<ItemStack> inputs() {
        List<ItemStack> list = new ArrayList<>(INPUTS);
        for (int i = 0; i < INPUTS; i++) {
            list.add(container.getItem(1 + i));
        }
        return list;
    }

    @Override
    public void slotsChanged(Container changed) {
        if (!level.isClientSide) {
            compute();
        }
        super.slotsChanged(changed);
    }

    private void setError(@Nullable String key) {
        error.set(key == null ? 0 : Math.max(0, Modifiers.ERRORS.indexOf(key)));
    }

    private void compute() {
        plan = new int[5];
        consumesTool = false;
        setError(null);
        result.setItem(0, ItemStack.EMPTY);
        ItemStack tool = container.getItem(TOOL);
        List<ItemStack> inputs = inputs();
        boolean anyInput = inputs.stream().anyMatch(stack -> !stack.isEmpty());
        if (!anyInput) {
            return;
        }
        if (tool.isEmpty()) {
            build(inputs);
            return;
        }
        ToolData data = ToolStats.data(tool);
        ToolDefinition definition = ToolStats.definition(tool);
        if (data == null || definition == null) {
            return;
        }
        Modifiers.RepairResult repair = Modifiers.repair(definition, tool, data, inputs);
        if (repair != null) {
            if (repair.error() != null) {
                setError(repair.error());
                return;
            }
            ItemStack repaired = tool.copy();
            repaired.setDamageValue(tool.getDamageValue() - repair.amount());
            finish(repaired, repair.consume());
            return;
        }
        Modifiers.Result modified = Modifiers.apply(definition, data, inputs);
        if (!modified.success()) {
            setError(modified.error());
            return;
        }
        ItemStack stack = tool.copy();
        stack.set(com.reconstructiontools.registry.ModComponents.TOOL_DATA.get(), modified.data());
        ToolStats.rebuild(stack, level.registryAccess());
        finish(stack, modified.consume());
    }

    private void finish(ItemStack output, int[] consume) {
        consumesTool = true;
        plan[TOOL] = 1;
        for (int i = 0; i < consume.length && i < INPUTS; i++) {
            plan[1 + i] = consume[i];
        }
        result.setItem(0, output);
    }

    private void build(List<ItemStack> inputs) {
        ToolBuilding.Result built = ToolBuilding.match(inputs);
        if (built == null) {
            setError(Modifiers.ERROR_NO_RECIPE);
            return;
        }
        for (int i = 0; i < INPUTS; i++) {
            plan[1 + i] = built.consume()[i];
        }
        result.setItem(0, built.build(level.registryAccess()));
    }

    private void consume() {
        int[] current = plan;
        boolean tool = consumesTool;
        // copy first: each removal recomputes the plan
        for (int i = 1; i < current.length; i++) {
            if (current[i] > 0) {
                container.removeItem(i, current[i]);
            }
        }
        if (tool) {
            container.setItem(TOOL, ItemStack.EMPTY);
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }
}
