package com.reconstructiontools.tools;

import com.reconstructiontools.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Matches a set of parts to a tool definition and builds the tool. */
public final class ToolBuilding {
    private ToolBuilding() {
    }

    /**
     * @param consume how many of each input to use (one per part)
     */
    public record Result(ToolDefinition definition, List<ToolMaterial> materials, int[] consume) {
        public ItemStack build(@Nullable HolderLookup.Provider registries) {
            return ToolStats.create(ModItems.tool(definition.id()), ToolData.of(materials), registries);
        }
    }

    @Nullable
    public static Result match(List<ItemStack> inputs) {
        Map<ToolPart, Integer> counts = new EnumMap<>(ToolPart.class);
        for (ItemStack stack : inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!(stack.getItem() instanceof ToolPartItem item) || !item.part().isToolPart() || ToolPartItem.material(stack) == null) {
                return null;
            }
            counts.merge(item.part(), 1, Integer::sum);
        }
        if (counts.isEmpty()) {
            return null;
        }
        for (ToolDefinition definition : ToolDefinition.ALL.values()) {
            if (!definition.partCounts().equals(counts)) {
                continue;
            }
            // assign inputs to the definition's part slots in order
            List<ToolMaterial> materials = new ArrayList<>();
            boolean[] used = new boolean[inputs.size()];
            int[] consume = new int[inputs.size()];
            for (ToolDefinition.Slot slot : definition.parts()) {
                for (int i = 0; i < inputs.size(); i++) {
                    ItemStack stack = inputs.get(i);
                    if (!used[i] && !stack.isEmpty() && ((ToolPartItem) stack.getItem()).part() == slot.part()) {
                        used[i] = true;
                        consume[i] = 1;
                        materials.add(ToolPartItem.material(stack));
                        break;
                    }
                }
            }
            return new Result(definition, materials, consume);
        }
        return null;
    }

    /** Example materials for a tool: the given material where its parts allow it, else wood. */
    public static List<ToolMaterial> uniform(ToolDefinition definition, ToolMaterial material) {
        List<ToolMaterial> materials = new ArrayList<>();
        for (ToolDefinition.Slot slot : definition.parts()) {
            materials.add(slot.part().accepts(material) ? material : ToolMaterial.WOOD);
        }
        return materials;
    }

    /** Materials that can be the head of a tool. */
    public static List<ToolMaterial> headMaterials() {
        return ToolMaterial.ALL.values().stream().filter(material -> material.head() != null).toList();
    }
}
