package com.reconstructiontools.compat.jei;

import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.tools.Modifiers;
import com.reconstructiontools.tools.ToolBuilding;
import com.reconstructiontools.tools.ToolDefinition;
import com.reconstructiontools.tools.ToolMaterial;
import com.reconstructiontools.tools.ToolPart;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Display-only recipes for the JEI part builder, tool building and modifier categories. */
public final class ToolJeiRecipes {
    private ToolJeiRecipes() {
    }

    public record PartRecipe(ToolPart part, ToolMaterial material, List<ItemStack> inputs, ItemStack output) {
    }

    public record ToolRecipe(ToolDefinition definition, List<ItemStack> parts, ItemStack output) {
    }

    /** inputs: one list of alternatives per slot. amount: "per level" text for incremental modifiers, else null. */
    public record ModifierRecipe(String modifier, List<List<ItemStack>> inputs, int perLevel, int level, List<ItemStack> tools) {
    }

    public static List<PartRecipe> parts() {
        List<PartRecipe> list = new ArrayList<>();
        for (ToolPart part : ToolPart.values()) {
            for (ToolMaterial material : ToolMaterial.ALL.values()) {
                if (!part.accepts(material) || material.values().isEmpty()) {
                    continue;
                }
                List<ItemStack> inputs = new ArrayList<>();
                for (ToolMaterial.Value value : material.values()) {
                    ItemStack stack = value.display().get().copy();
                    stack.setCount((part.cost() + value.amount() - 1) / value.amount());
                    inputs.add(stack);
                }
                list.add(new PartRecipe(part, material, inputs, ModItems.part(part).withMaterial(material)));
            }
        }
        return list;
    }

    public static List<ToolRecipe> tools(HolderLookup.Provider registries) {
        List<ToolRecipe> list = new ArrayList<>();
        for (ToolDefinition definition : ToolDefinition.ALL.values()) {
            for (ToolMaterial head : ToolBuilding.headMaterials()) {
                List<ToolMaterial> materials = ToolBuilding.uniform(definition, head);
                List<ItemStack> parts = new ArrayList<>();
                for (int i = 0; i < definition.parts().size(); i++) {
                    parts.add(ModItems.part(definition.parts().get(i).part()).withMaterial(materials.get(i)));
                }
                ItemStack output = com.reconstructiontools.tools.ToolStats.create(ModItems.tool(definition.id()),
                        com.reconstructiontools.tools.ToolData.of(materials), registries);
                list.add(new ToolRecipe(definition, parts, output));
            }
        }
        return list;
    }

    public static List<ModifierRecipe> modifiers(HolderLookup.Provider registries) {
        List<ItemStack> tools = new ArrayList<>();
        for (ToolDefinition definition : ToolDefinition.ALL.values()) {
            tools.add(com.reconstructiontools.tools.ToolStats.create(ModItems.tool(definition.id()),
                    com.reconstructiontools.tools.ToolData.of(ToolBuilding.uniform(definition, ToolMaterial.IRON)), registries));
        }
        List<ModifierRecipe> list = new ArrayList<>();
        for (Modifiers.IncrementalRecipe recipe : Modifiers.INCREMENTAL) {
            List<List<ItemStack>> inputs = new ArrayList<>();
            for (ToolMaterial.Value value : recipe.values()) {
                inputs.add(List.of(value.display().get()));
            }
            list.add(new ModifierRecipe(recipe.modifier(), inputs, recipe.perLevel(), 0, tools));
        }
        for (Modifiers.FixedRecipe recipe : Modifiers.FIXED) {
            List<List<ItemStack>> inputs = new ArrayList<>();
            for (Modifiers.Req req : recipe.reqs()) {
                inputs.add(req.display().get());
            }
            list.add(new ModifierRecipe(recipe.modifier(), inputs, 0, recipe.exactLevel(), tools));
        }
        return list;
    }
}
