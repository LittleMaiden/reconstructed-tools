package com.reconstructiontools.tools;

import com.reconstructiontools.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A tool material with Tinkers' Construct stats. Head stats are absolute; handle stats are bonuses (0.1 = +10%).
 * Every material can be a binding. Traits apply once per part made of the material.
 *
 * @param fluid molten fluid id that casts parts of this material, or null
 */
public record ToolMaterial(
        String id,
        int color,
        @Nullable Head head,
        @Nullable Handle handle,
        List<String> traits,
        List<Value> values,
        @Nullable String fluid) {

    public record Head(int durability, float speed, float attack, Tier tier) {
    }

    public record Handle(float durability, float speed, float attack, float attackSpeed) {
    }

    /** An item that counts as some amount of this material (1 = one ingot / plank). */
    public record Value(Predicate<ItemStack> matcher, int amount, Supplier<ItemStack> display) {
        static Value item(Item item, int amount) {
            return new Value(stack -> stack.is(item), amount, () -> new ItemStack(item));
        }

        static Value tag(TagKey<Item> tag, Item display, int amount) {
            return new Value(stack -> stack.is(tag), amount, () -> new ItemStack(display));
        }
    }

    private static TagKey<Item> c(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    public static final Map<String, ToolMaterial> ALL = new LinkedHashMap<>();

    // values from Tinkers' Construct tinkering/materials/stats and traits
    public static final ToolMaterial WOOD = register(new ToolMaterial("wood", 0x9C7A4C,
            new Head(60, 2.0F, 0.0F, Tiers.WOOD), new Handle(0.0F, 0.0F, 0.0F, 0.0F),
            List.of(Traits.CULTIVATED),
            List.of(Value.tag(ItemTags.PLANKS, Items.OAK_PLANKS, 1), Value.tag(ItemTags.LOGS, Items.OAK_LOG, 4)), null));
    public static final ToolMaterial STONE = register(new ToolMaterial("stone", 0x8C8C8C,
            new Head(130, 4.0F, 1.0F, Tiers.STONE), new Handle(-0.1F, 0.05F, 0.0F, 0.0F),
            List.of(Traits.STONEBOUND),
            List.of(Value.tag(ItemTags.STONE_TOOL_MATERIALS, Items.COBBLESTONE, 1)), null));
    public static final ToolMaterial FLINT = register(new ToolMaterial("flint", 0x3D3D3D,
            new Head(85, 3.5F, 1.25F, Tiers.STONE), new Handle(-0.15F, 0.0F, 0.1F, 0.0F),
            List.of(Traits.JAGGED),
            List.of(Value.item(Items.FLINT, 1)), null));
    public static final ToolMaterial BONE = register(new ToolMaterial("bone", 0xE8E5D2,
            new Head(100, 2.5F, 1.25F, Tiers.STONE), new Handle(-0.25F, 0.0F, 0.0F, 0.1F),
            List.of(Traits.PIERCE),
            List.of(Value.item(Items.BONE, 1), Value.item(Items.BONE_BLOCK, 3)), null));
    public static final ToolMaterial COPPER = register(new ToolMaterial("copper", 0xE77C56,
            new Head(210, 5.0F, 0.5F, Tiers.IRON), new Handle(-0.2F, 0.1F, 0.05F, 0.0F),
            List.of(Traits.DWARVEN),
            List.of(Value.tag(c("ingots/copper"), Items.COPPER_INGOT, 1), Value.tag(c("storage_blocks/copper"), Items.COPPER_BLOCK, 9)),
            "reconstructiontools:molten_copper"));
    public static final ToolMaterial CHORUS = register(new ToolMaterial("chorus", 0x8E658E,
            new Head(180, 3.0F, 1.0F, Tiers.STONE), new Handle(0.1F, -0.05F, 0.0F, -0.1F),
            List.of(Traits.ENDERFERENCE),
            List.of(Value.item(Items.POPPED_CHORUS_FRUIT, 1)), null));
    public static final ToolMaterial SEARED_STONE = register(new ToolMaterial("seared_stone", 0x5A5250,
            new Head(225, 6.5F, 1.5F, Tiers.IRON), new Handle(-0.15F, 0.1F, 0.05F, 0.0F),
            List.of(Traits.SEARING),
            List.of(new Value(stack -> stack.is(ModItems.SMELTERY_BRICKS.get()), 4, () -> new ItemStack(ModItems.SMELTERY_BRICKS.get()))), null));
    public static final ToolMaterial IRON = register(new ToolMaterial("iron", 0xD8D8D8,
            new Head(250, 6.0F, 2.0F, Tiers.IRON), new Handle(0.1F, 0.0F, 0.0F, 0.0F),
            List.of(Traits.MAGNETIC),
            List.of(Value.tag(c("ingots/iron"), Items.IRON_INGOT, 1), Value.tag(c("storage_blocks/iron"), Items.IRON_BLOCK, 9)),
            "reconstructiontools:molten_iron"));
    public static final ToolMaterial LEATHER = register(new ToolMaterial("leather", 0x8D4E33,
            null, null, List.of(Traits.TANNED),
            List.of(Value.item(Items.LEATHER, 1), Value.item(Items.RABBIT_HIDE, 1)), null));
    public static final ToolMaterial STRING = register(new ToolMaterial("string", 0xEEEEEE,
            null, null, List.of(Traits.STRINGY),
            List.of(Value.tag(c("strings"), Items.STRING, 1)), null));
    public static final ToolMaterial VINE = register(new ToolMaterial("vine", 0x3F7A1E,
            null, null, List.of(Traits.SOLAR_POWERED),
            List.of(Value.item(Items.VINE, 1)), null));

    private static ToolMaterial register(ToolMaterial material) {
        ALL.put(material.id, material);
        return material;
    }

    @Nullable
    public static ToolMaterial get(@Nullable String id) {
        return id == null ? null : ALL.get(id);
    }

    public static ToolMaterial getOrDefault(@Nullable String id) {
        ToolMaterial material = get(id);
        return material == null ? WOOD : material;
    }

    public int index() {
        int i = 0;
        for (ToolMaterial material : ALL.values()) {
            if (material == this) {
                return i;
            }
            i++;
        }
        return -1;
    }

    /** How much of this material one of the stack's items is worth, 0 if none. */
    public int valueOf(ItemStack stack) {
        for (Value value : values) {
            if (value.matcher().test(stack)) {
                return value.amount();
            }
        }
        return 0;
    }

    @Nullable
    public static ToolMaterial fromItem(ItemStack stack) {
        for (ToolMaterial material : ALL.values()) {
            if (material.valueOf(stack) > 0) {
                return material;
            }
        }
        return null;
    }

    public String translationKey() {
        return "material.reconstructiontools." + id;
    }
}
