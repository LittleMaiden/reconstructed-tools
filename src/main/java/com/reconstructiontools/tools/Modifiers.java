package com.reconstructiontools.tools;

import com.reconstructiontools.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Tinker Station modifiers and the recipes that apply them. */
public final class Modifiers {
    public enum SlotType { UPGRADE, ABILITY, NONE }

    /**
     * @param firstLevelSlotOnly only the first level costs a slot (luck)
     */
    public record Modifier(String id, SlotType slot, int maxLevel, boolean firstLevelSlotOnly, @Nullable String requires, Set<String> incompatible) {
        public String translationKey() {
            return "modifier.reconstructiontools." + id;
        }
    }

    public static final String HASTE = "haste";
    public static final String DIAMOND = "diamond";
    public static final String EMERALD = "emerald";
    public static final String NETHERITE = "netherite";
    public static final String REINFORCED = "reinforced";
    public static final String MAGNETIC = "magnetic";
    public static final String SOULBOUND = "soulbound";
    public static final String EXPERIENCED = "experienced";
    public static final String LUCK = "luck";
    public static final String SILKY = "silky";
    public static final String WRITABLE = "writable";

    
    public static final Map<String, Modifier> ALL = new LinkedHashMap<>();

    static {
        add(new Modifier(HASTE, SlotType.UPGRADE, 5, false, null, Set.of()));
        add(new Modifier(DIAMOND, SlotType.UPGRADE, 1, false, null, Set.of()));
        add(new Modifier(EMERALD, SlotType.UPGRADE, 1, false, null, Set.of()));
        add(new Modifier(NETHERITE, SlotType.UPGRADE, 1, false, DIAMOND, Set.of()));
        add(new Modifier(REINFORCED, SlotType.UPGRADE, 5, false, null, Set.of()));
        add(new Modifier(MAGNETIC, SlotType.UPGRADE, 5, false, null, Set.of()));
        add(new Modifier(SOULBOUND, SlotType.UPGRADE, 1, false, null, Set.of()));
        add(new Modifier(EXPERIENCED, SlotType.UPGRADE, 5, false, null, Set.of()));
        add(new Modifier(LUCK, SlotType.ABILITY, 3, true, null, Set.of(SILKY)));
        add(new Modifier(SILKY, SlotType.ABILITY, 1, false, null, Set.of(LUCK)));
        add(new Modifier(WRITABLE, SlotType.NONE, 1, false, null, Set.of()));
    }

    private static void add(Modifier modifier) {
        ALL.put(modifier.id(), modifier);
    }

    // ---- recipes ----

    public record Req(Predicate<ItemStack> matcher, int count, java.util.function.Supplier<List<ItemStack>> display) {
    }

    /** All listed items must be present. exactLevel > 0 means the recipe only gives that level. */
    public record FixedRecipe(String modifier, List<Req> reqs, int exactLevel) {
    }

    /** Each item adds value toward perLevel; a level is gained when it is reached. */
    public record IncrementalRecipe(String modifier, List<ToolMaterial.Value> values, int perLevel) {
        int valueOf(ItemStack stack) {
            for (ToolMaterial.Value value : values) {
                if (value.matcher().test(stack)) {
                    return value.amount();
                }
            }
            return 0;
        }
    }

    private static TagKey<Item> c(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static Req item(Item item, int count) {
        return new Req(stack -> stack.is(item), count, () -> List.of(new ItemStack(item, count)));
    }

    private static Req tag(TagKey<Item> tag, int count) {
        return new Req(stack -> stack.is(tag), count, () -> tagItems(tag, count));
    }

    public static List<ItemStack> tagItems(TagKey<Item> tag, int count) {
        List<ItemStack> list = new ArrayList<>();
        for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            list.add(new ItemStack(holder, count));
        }
        return list;
    }

    public static final List<IncrementalRecipe> INCREMENTAL = List.of(
            new IncrementalRecipe(HASTE, List.of(
                    new ToolMaterial.Value(stack -> stack.is(c("dusts/redstone")), 1, () -> new ItemStack(Items.REDSTONE)),
                    new ToolMaterial.Value(stack -> stack.is(c("storage_blocks/redstone")), 9, () -> new ItemStack(Items.REDSTONE_BLOCK))), 45),
            new IncrementalRecipe(REINFORCED, List.of(
                    new ToolMaterial.Value(stack -> stack.is(c("obsidians")), 1, () -> new ItemStack(Items.OBSIDIAN))), 4)
    );

    public static final List<FixedRecipe> FIXED = List.of(
            new FixedRecipe(DIAMOND, List.of(tag(c("gems/diamond"), 1)), 0),
            new FixedRecipe(EMERALD, List.of(tag(c("gems/emerald"), 1)), 0),
            new FixedRecipe(NETHERITE, List.of(item(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1), tag(c("ingots/netherite"), 1)), 0),
            new FixedRecipe(MAGNETIC, List.of(item(Items.COMPASS, 1)), 0),
            new FixedRecipe(SOULBOUND, List.of(item(Items.ECHO_SHARD, 1)), 0),
            new FixedRecipe(EXPERIENCED, List.of(item(Items.EXPERIENCE_BOTTLE, 3)), 0),
            new FixedRecipe(LUCK, List.of(tag(c("ingots/copper"), 2),
                    new Req(stack -> stack.is(Items.CORNFLOWER) || stack.is(Items.BLUE_ORCHID), 1, () -> List.of(new ItemStack(Items.CORNFLOWER), new ItemStack(Items.BLUE_ORCHID))),
                    tag(c("storage_blocks/lapis"), 2)), 1),
            new FixedRecipe(LUCK, List.of(tag(c("ingots/gold"), 2), item(Items.GOLDEN_CARROT, 1), item(Items.ENDER_PEARL, 2)), 2),
            new FixedRecipe(LUCK, List.of(tag(c("ingots/copper"), 1), tag(c("ingots/gold"), 1), item(Items.RABBIT_FOOT, 1),
                    tag(c("gems/diamond"), 1), item(Items.NAME_TAG, 1)), 3),
            new FixedRecipe(SILKY, List.of(new Req(stack -> stack.is(ModItems.SILKY_CLOTH.get()), 5, () -> List.of(new ItemStack(ModItems.SILKY_CLOTH.get(), 5)))), 0),
            new FixedRecipe(WRITABLE, List.of(item(Items.WRITABLE_BOOK, 1)), 0)
    );

    // ---- slots ----

    public static int upgradesTotal(ToolDefinition definition, ToolData data) {
        return definition.upgrades() + data.level(WRITABLE);
    }

    public static int abilitiesTotal(ToolDefinition definition, ToolData data) {
        return definition.abilities();
    }

    public static int used(ToolData data, SlotType type) {
        int used = 0;
        for (Modifier modifier : ALL.values()) {
            if (modifier.slot() != type) {
                continue;
            }
            int level = data.level(modifier.id()) + (data.progress(modifier.id()) > 0 ? 1 : 0);
            used += modifier.firstLevelSlotOnly() ? Math.min(1, level) : level;
        }
        return used;
    }

    public static int free(ToolDefinition definition, ToolData data, SlotType type) {
        return switch (type) {
            case UPGRADE -> upgradesTotal(definition, data) - used(data, type);
            case ABILITY -> abilitiesTotal(definition, data) - used(data, type);
            case NONE -> Integer.MAX_VALUE;
        };
    }

    // ---- applying ----

    /** Result of trying to apply items to a tool: either new data plus how many to take from each input, or an error key. */
    public record Result(@Nullable ToolData data, int[] consume, @Nullable String error) {
        static Result error(String key) {
            return new Result(null, new int[0], key);
        }

        public boolean success() {
            return data != null;
        }
    }

    public static final String ERROR_NO_RECIPE = "gui.reconstructiontools.station.no_recipe";
    public static final String ERROR_MAX_LEVEL = "gui.reconstructiontools.station.max_level";
    public static final String ERROR_NO_UPGRADES = "gui.reconstructiontools.station.no_upgrades";
    public static final String ERROR_NO_ABILITIES = "gui.reconstructiontools.station.no_abilities";
    public static final String ERROR_REQUIRES = "gui.reconstructiontools.station.requires_diamond";
    public static final String ERROR_INCOMPATIBLE = "gui.reconstructiontools.station.incompatible";
    public static final String ERROR_WRONG_LEVEL = "gui.reconstructiontools.station.wrong_level";
    public static final String ERROR_NOT_ENOUGH = "gui.reconstructiontools.station.not_enough";
    public static final String ERROR_FULL_DURABILITY = "gui.reconstructiontools.station.full_durability";
    public static final String ERROR_MIXED = "gui.reconstructiontools.station.mixed";
    public static final List<String> ERRORS = List.of("", ERROR_NO_RECIPE, ERROR_MAX_LEVEL, ERROR_NO_UPGRADES, ERROR_NO_ABILITIES,
            ERROR_REQUIRES, ERROR_INCOMPATIBLE, ERROR_WRONG_LEVEL, ERROR_NOT_ENOUGH, ERROR_FULL_DURABILITY, ERROR_MIXED);

    /** Checks max level, requirements, incompatibilities and slots for gaining one more level (or starting progress). */
    @Nullable
    private static String canAddLevel(ToolDefinition definition, ToolData data, Modifier modifier, boolean newSlotNeeded) {
        int level = data.level(modifier.id());
        if (level >= modifier.maxLevel()) {
            return ERROR_MAX_LEVEL;
        }
        if (modifier.requires() != null && data.level(modifier.requires()) <= 0) {
            return ERROR_REQUIRES;
        }
        for (String other : modifier.incompatible()) {
            if (data.level(other) > 0 || data.progress(other) > 0) {
                return ERROR_INCOMPATIBLE;
            }
        }
        if (newSlotNeeded && !(modifier.firstLevelSlotOnly() && level > 0)) {
            if (modifier.slot() == SlotType.UPGRADE && free(definition, data, SlotType.UPGRADE) <= 0) {
                return ERROR_NO_UPGRADES;
            }
            if (modifier.slot() == SlotType.ABILITY && free(definition, data, SlotType.ABILITY) <= 0) {
                return ERROR_NO_ABILITIES;
            }
        }
        return null;
    }

    public static Result apply(ToolDefinition definition, ToolData data, List<ItemStack> inputs) {
        boolean any = inputs.stream().anyMatch(stack -> !stack.isEmpty());
        if (!any) {
            return Result.error(ERROR_NO_RECIPE);
        }
        String firstError = null;
        for (IncrementalRecipe recipe : INCREMENTAL) {
            Result result = applyIncremental(definition, data, inputs, recipe);
            if (result != null) {
                if (result.success()) {
                    return result;
                }
                firstError = firstError == null ? result.error() : firstError;
            }
        }
        for (FixedRecipe recipe : FIXED) {
            Result result = applyFixed(definition, data, inputs, recipe);
            if (result != null) {
                if (result.success()) {
                    return result;
                }
                firstError = firstError == null || ERROR_WRONG_LEVEL.equals(firstError) ? result.error() : firstError;
            }
        }
        return Result.error(firstError == null ? ERROR_NO_RECIPE : firstError);
    }

    /** Null if the inputs are not for this recipe. */
    @Nullable
    private static Result applyIncremental(ToolDefinition definition, ToolData data, List<ItemStack> inputs, IncrementalRecipe recipe) {
        for (ItemStack stack : inputs) {
            if (!stack.isEmpty() && recipe.valueOf(stack) <= 0) {
                return null;
            }
        }
        Modifier modifier = ALL.get(recipe.modifier());
        int progress = data.progress(modifier.id());
        String error = canAddLevel(definition, data, modifier, progress == 0);
        if (error != null) {
            return Result.error(error);
        }
        int needed = recipe.perLevel() - progress;
        int[] consume = new int[inputs.size()];
        int added = 0;
        for (int i = 0; i < inputs.size() && added < needed; i++) {
            ItemStack stack = inputs.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            int value = recipe.valueOf(stack);
            int take = Math.min(stack.getCount(), (needed - added + value - 1) / value);
            consume[i] = take;
            added += take * value;
        }
        ToolData result;
        if (progress + added >= recipe.perLevel()) {
            result = data.withProgress(modifier.id(), 0).withLevel(modifier.id(), data.level(modifier.id()) + 1);
        } else {
            result = data.withProgress(modifier.id(), progress + added);
        }
        return new Result(result, consume, null);
    }

    @Nullable
    private static Result applyFixed(ToolDefinition definition, ToolData data, List<ItemStack> inputs, FixedRecipe recipe) {
        // every non-empty input must match some requirement
        for (ItemStack stack : inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            boolean matched = recipe.reqs().stream().anyMatch(req -> req.matcher().test(stack));
            if (!matched) {
                return null;
            }
        }
        // every requirement must be matched by some input
        for (Req req : recipe.reqs()) {
            if (inputs.stream().noneMatch(stack -> !stack.isEmpty() && req.matcher().test(stack))) {
                return null;
            }
        }
        Modifier modifier = ALL.get(recipe.modifier());
        if (recipe.exactLevel() > 0 && data.level(modifier.id()) + 1 != recipe.exactLevel()) {
            return Result.error(ERROR_WRONG_LEVEL);
        }
        String error = canAddLevel(definition, data, modifier, true);
        if (error != null) {
            return Result.error(error);
        }
        int[] remaining = new int[inputs.size()];
        for (int i = 0; i < inputs.size(); i++) {
            remaining[i] = inputs.get(i).getCount();
        }
        int[] consume = new int[inputs.size()];
        for (Req req : recipe.reqs()) {
            int needed = req.count();
            for (int i = 0; i < inputs.size() && needed > 0; i++) {
                ItemStack stack = inputs.get(i);
                if (stack.isEmpty() || !req.matcher().test(stack)) {
                    continue;
                }
                int take = Math.min(needed, remaining[i]);
                remaining[i] -= take;
                consume[i] += take;
                needed -= take;
            }
            if (needed > 0) {
                return Result.error(ERROR_NOT_ENOUGH);
            }
        }
        return new Result(data.withLevel(modifier.id(), data.level(modifier.id()) + 1), consume, null);
    }

    /** One repair input: which material it counts as and how many units one item is worth. */
    private record RepairUnit(ToolMaterial material, float perItem) {
    }

    @Nullable
    private static RepairUnit repairUnit(ToolDefinition definition, ToolData data, ItemStack stack) {
        // repair kits repair any tool with a head of their material, worth the kit's cost
        if (stack.getItem() instanceof ToolPartItem kit && kit.part() == ToolPart.REPAIR_KIT) {
            ToolMaterial material = ToolPartItem.material(stack);
            return material != null && hasHead(definition, data, material) ? new RepairUnit(material, ToolPart.REPAIR_KIT.cost()) : null;
        }
        for (int i = 0; i < definition.parts().size(); i++) {
            ToolMaterial material = data.material(i);
            if (definition.parts().get(i).part().statType() == ToolPart.StatType.HEAD && material.valueOf(stack) > 0) {
                return new RepairUnit(material, material.valueOf(stack));
            }
        }
        // stringy: string repairs 140 durability per item, counted against the first head material
        if (Traits.level(definition, data, Traits.STRINGY) > 0 && ToolMaterial.STRING.valueOf(stack) > 0) {
            ToolMaterial head = data.head();
            float perUnit = head.head() == null ? 1 : head.head().durability() / 3.0F;
            return new RepairUnit(ToolMaterial.STRING, 140.0F / perUnit);
        }
        return null;
    }

    private static boolean hasHead(ToolDefinition definition, ToolData data, ToolMaterial material) {
        for (int i = 0; i < definition.parts().size(); i++) {
            if (definition.parts().get(i).part().statType() == ToolPart.StatType.HEAD && data.material(i) == material) {
                return true;
            }
        }
        return false;
    }

    /** Repairs the tool with its head materials or repair kits. Null if the inputs are not repair items for this tool. */
    @Nullable
    public static RepairResult repair(ToolDefinition definition, ItemStack tool, ToolData data, List<ItemStack> inputs) {
        ToolMaterial material = null;
        RepairUnit[] units = new RepairUnit[inputs.size()];
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack stack = inputs.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            RepairUnit unit = repairUnit(definition, data, stack);
            if (unit == null) {
                return null;
            }
            if (material != null && material != unit.material()) {
                return new RepairResult(0, new int[0], ERROR_MIXED);
            }
            material = unit.material();
            units[i] = unit;
        }
        if (material == null) {
            return null;
        }
        int damage = tool.getDamageValue();
        if (damage <= 0) {
            return new RepairResult(0, new int[0], ERROR_FULL_DURABILITY);
        }
        float factor = 1.0F + 0.5F * Traits.level(definition, data, Traits.CULTIVATED) + 0.5F * data.level(EMERALD);
        // one material unit repairs a third of the head durability (scaled by the tool's durability multiplier)
        ToolMaterial durabilitySource = material == ToolMaterial.STRING ? data.head() : material;
        float headDurability = durabilitySource.head() == null ? 1 : durabilitySource.head().durability();
        float perUnit = headDurability / 3.0F * definition.durabilityMultiplier() * factor;
        int[] consume = new int[inputs.size()];
        int repaired = 0;
        for (int i = 0; i < inputs.size() && repaired < damage; i++) {
            if (units[i] == null) {
                continue;
            }
            float perItem = perUnit * units[i].perItem();
            int take = Math.min(inputs.get(i).getCount(), Math.max(1, (int) Math.ceil((damage - repaired) / perItem)));
            consume[i] = take;
            repaired += (int) (take * perItem);
        }
        return new RepairResult(Math.min(damage, repaired), consume, null);
    }
    public record RepairResult(int amount, int[] consume, @Nullable String error) {
    }

    public static List<Modifier> applied(ToolData data) {
        List<Modifier> list = new ArrayList<>();
        for (Modifier modifier : ALL.values()) {
            if (data.level(modifier.id()) > 0 || data.progress(modifier.id()) > 0) {
                list.add(modifier);
            }
        }
        return list;
    }

    public static int perLevel(String modifier) {
        for (IncrementalRecipe recipe : INCREMENTAL) {
            if (recipe.modifier().equals(modifier)) {
                return recipe.perLevel();
            }
        }
        return 0;
    }

    private Modifiers() {
    }
}
