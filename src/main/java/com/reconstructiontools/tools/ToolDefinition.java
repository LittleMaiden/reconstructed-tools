package com.reconstructiontools.tools;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A tool and its parts, stats, traits and abilities, ported from Tinkers' Construct tool_definitions.
 *
 * @param layers texture layers bottom to top: texture name, which part's material it shows, and whether a broken texture exists
 */
public record ToolDefinition(
        String id,
        List<Slot> parts,
        float baseAttack,
        float baseAttackSpeed,
        float durabilityMultiplier,
        float speedMultiplier,
        float attackMultiplier,
        int upgrades,
        int abilities,
        Map<String, Integer> traits,
        Set<ItemAbility> actions,
        List<TagKey<Block>> effective,
        Aoe aoe,
        boolean large,
        @Nullable net.minecraft.world.item.Tier maxTier,
        List<Layer> layers) {

    public record Slot(ToolPart part, float scale) {
    }

    public record Layer(String texture, int part, boolean broken) {
    }

    public enum AoeType { NONE, BOX, VEIN, TREE, CIRCLE }

    /** Area of effect. Box: width, height, depth extra blocks around the mined one. Vein: max distance. Circle: radius. */
    public record Aoe(AoeType type, int width, int height, int depth, boolean threeD) {
        static final Aoe NONE = new Aoe(AoeType.NONE, 0, 0, 0, false);

        static Aoe box(int width, int height, int depth) {
            return new Aoe(AoeType.BOX, width, height, depth, false);
        }
    }

    public static final Map<String, ToolDefinition> ALL = new LinkedHashMap<>();

    private static TagKey<Block> tag(String id) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.parse(id));
    }

    public static final TagKey<Block> MINEABLE_SWORD = tag("reconstructiontools:mineable/sword");
    public static final TagKey<Block> MINEABLE_SCYTHE = tag("reconstructiontools:mineable/scythe");
    public static final TagKey<Block> MINEABLE_HAND_AXE = tag("reconstructiontools:mineable/hand_axe");


    static {
        ToolPart PICK = ToolPart.PICK_HEAD, HAMMER = ToolPart.HAMMER_HEAD, SAXE = ToolPart.SMALL_AXE_HEAD, BAXE = ToolPart.BROAD_AXE_HEAD,
                SBLADE = ToolPart.SMALL_BLADE, BBLADE = ToolPart.BROAD_BLADE, ADZE = ToolPart.ADZE_HEAD, PLATE = ToolPart.LARGE_PLATE,
                BIND = ToolPart.TOOL_BINDING, TBIND = ToolPart.TOUGH_BINDING, HANDLE = ToolPart.TOOL_HANDLE, THANDLE = ToolPart.TOUGH_HANDLE;
        Set<ItemAbility> pick = Set.copyOf(ItemAbilities.DEFAULT_PICKAXE_ACTIONS);
        Set<ItemAbility> axe = Set.copyOf(ItemAbilities.DEFAULT_AXE_ACTIONS);
        Set<ItemAbility> shovel = Set.copyOf(ItemAbilities.DEFAULT_SHOVEL_ACTIONS);
        Set<ItemAbility> hoe = Set.copyOf(ItemAbilities.DEFAULT_HOE_ACTIONS);
        Set<ItemAbility> sword = Set.copyOf(ItemAbilities.DEFAULT_SWORD_ACTIONS);

        new Builder("pickaxe", 0.5F, 1.2F).parts(PICK, 1, HANDLE, 1, BIND, 1)
                .traits(Traits.PIERCE, 1).actions(pick).effective(BlockTags.MINEABLE_WITH_PICKAXE)
                .layers("handle", 1, false, "head", 0, true, "binding", 2, false).register();
        new Builder("sledge_hammer", 3.0F, 0.75F).parts(HAMMER, 0.5F, THANDLE, 1, PLATE, 0.25F, PLATE, 0.25F)
                .mult(4.0F, 0.4F, 1.35F).slots(2, 1).traits(Traits.SMITE, 2).actions(pick).effective(BlockTags.MINEABLE_WITH_PICKAXE)
                .aoe(Aoe.box(1, 1, 0)).large()
                .layers("handle", 1, false, "head", 0, true, "back", 2, true, "front", 3, true).register();
        new Builder("vein_hammer", 3.0F, 0.85F).parts(HAMMER, 0.75F, THANDLE, 1, TBIND, 1, PLATE, 0.25F)
                .mult(5.0F, 0.3F, 1.25F).slots(2, 1).traits(Traits.PIERCE, 2).actions(pick).effective(BlockTags.MINEABLE_WITH_PICKAXE)
                .aoe(new Aoe(AoeType.VEIN, 2, 0, 0, false)).large()
                .layers("handle", 1, false, "head", 0, true, "grip", 2, false, "front", 3, true).register();
        new Builder("mattock", 1.5F, 0.9F).parts(SAXE, 0.5F, HANDLE, 1, ADZE, 0.5F)
                .mult(1.25F, 1.1F, 1.1F).traits(Traits.TILLING, 1).actions(union(axe, shovel))
                .effective(BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_SHOVEL)
                .layers("handle", 1, false, "axe", 0, true, "pick", 2, true).register();
        new Builder("pickadze", 0.5F, 1.3F).parts(PICK, 0.5F, HANDLE, 1, ADZE, 0.5F)
                .mult(1.3F, 0.75F, 1.15F).traits(Traits.PATHING, 1).actions(union(pick, shovel))
                .effective(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.MINEABLE_WITH_SHOVEL).maxTier(net.minecraft.world.item.Tiers.IRON)
                .aoe(Aoe.box(0, 1, 0))
                .layers("handle", 1, false, "pick", 0, true, "adze", 2, false).register();
        new Builder("excavator", 1.5F, 1.0F).parts(PLATE, 1, THANDLE, 0.5F, TBIND, 1, THANDLE, 0.5F)
                .mult(3.75F, 0.3F, 1.2F).slots(2, 1).traits(Traits.KNOCKBACK, 2, Traits.PATHING, 1).actions(shovel)
                .effective(BlockTags.MINEABLE_WITH_SHOVEL).aoe(Aoe.box(1, 1, 0)).large()
                .layers("handle", 1, false, "head", 0, true, "grip", 3, false, "binding", 2, false).register();
        new Builder("hand_axe", 6.0F, 0.9F).parts(SAXE, 1, HANDLE, 1, BIND, 1)
                .traits(Traits.STRIPPING, 1).actions(axe)
                .effective(BlockTags.MINEABLE_WITH_AXE, MINEABLE_HAND_AXE).aoe(new Aoe(AoeType.CIRCLE, 1, 0, 0, false))
                .layers("handle", 1, false, "head", 0, true, "binding", 2, false).register();
        new Builder("broad_axe", 5.0F, 0.6F).parts(BAXE, 0.75F, THANDLE, 1, PICK, 0.25F, TBIND, 1)
                .mult(4.25F, 0.3F, 1.65F).slots(2, 1).traits(Traits.STRIPPING, 1).actions(axe)
                .effective(BlockTags.MINEABLE_WITH_AXE).aoe(new Aoe(AoeType.TREE, 0, 0, 0, false)).large()
                .layers("handle", 1, false, "blade", 0, true, "back", 2, true, "binding", 3, false).register();
        new Builder("kama", 1.0F, 1.6F).parts(SBLADE, 1, HANDLE, 1, BIND, 1)
                .mult(1.0F, 1.0F, 0.5F).traits(Traits.TILLING, 1, Traits.SHEARS, 1, Traits.HARVEST, 1).actions(union(hoe, Set.of(ItemAbilities.SHEARS_DIG)))
                .effective(MINEABLE_SCYTHE).aoe(new Aoe(AoeType.CIRCLE, 1, 0, 0, true))
                .layers("handle", 1, false, "head", 0, true, "binding", 2, false).register();
        new Builder("scythe", 1.0F, 0.7F).parts(BBLADE, 1, THANDLE, 0.5F, TBIND, 1, THANDLE, 0.5F)
                .mult(2.5F, 0.45F, 1.0F).slots(2, 1).traits(Traits.TILLING, 1, Traits.SILKY_SHEARS, 2, Traits.HARVEST, 1).actions(hoe)
                .effective(MINEABLE_SCYTHE).aoe(Aoe.box(1, 1, 2)).large()
                .layers("accessory", 3, false, "handle", 1, false, "head", 0, true, "binding", 2, false).register();
        new Builder("dagger", 3.0F, 2.0F).parts(SBLADE, 1, HANDLE, 1)
                .mult(0.75F, 0.75F, 0.65F).traits(Traits.PADDED, 1, Traits.SILKY_SHEARS, 1).actions(union(sword, hoe))
                .effective(MINEABLE_SWORD, BlockTags.MINEABLE_WITH_HOE)
                .layers("blade", 0, true, "crossguard", 1, false).register();
        new Builder("sword", 3.0F, 1.6F).parts(SBLADE, 1, HANDLE, 0.5F, HANDLE, 0.5F)
                .mult(1.1F, 0.5F, 1.0F).traits(Traits.SILKY_SHEARS, 1).actions(sword).effective(MINEABLE_SWORD)
                .layers("handle", 1, false, "blade", 0, true, "guard", 2, false).register();
        new Builder("cleaver", 3.0F, 1.0F).parts(BBLADE, 0.75F, THANDLE, 0.5F, THANDLE, 0.5F, PLATE, 0.25F)
                .mult(3.5F, 0.25F, 1.5F).slots(2, 1).traits(Traits.SEVERING, 2, Traits.SILKY_SHEARS, 2).actions(sword)
                .effective(MINEABLE_SWORD).large()
                .layers("handle", 1, false, "head", 0, true, "shield", 3, true, "guard", 2, false).register();
    }

    private static Set<ItemAbility> union(Set<ItemAbility> a, Set<ItemAbility> b) {
        Set<ItemAbility> set = new java.util.HashSet<>(a);
        set.addAll(b);
        return Set.copyOf(set);
    }

    @Nullable
    public static ToolDefinition get(String id) {
        return ALL.get(id);
    }

    public String translationKey() {
        return "item.reconstructiontools." + id;
    }

    /** Count of each part type, for matching the Tinker Station inputs. */
    public Map<ToolPart, Integer> partCounts() {
        Map<ToolPart, Integer> counts = new EnumMap<>(ToolPart.class);
        for (Slot slot : parts) {
            counts.merge(slot.part(), 1, Integer::sum);
        }
        return counts;
    }

    /** Whether the material can be used in the given part slot. */
    public boolean accepts(int slot, ToolMaterial material) {
        return parts.get(slot).part().accepts(material);
    }

    private static final class Builder {
        private final String id;
        private final float attack;
        private final float attackSpeed;
        private final List<Slot> parts = new ArrayList<>();
        private float durability = 1, speed = 1, damage = 1;
        private int upgrades = 3, abilities = 1;
        private final Map<String, Integer> traits = new LinkedHashMap<>();
        private Set<ItemAbility> actions = Set.of();
        private final List<TagKey<Block>> effective = new ArrayList<>();
        private Aoe aoe = Aoe.NONE;
        private boolean large;
        private net.minecraft.world.item.Tier maxTier;
        private final List<Layer> layers = new ArrayList<>();

        Builder(String id, float attack, float attackSpeed) {
            this.id = id;
            this.attack = attack;
            this.attackSpeed = attackSpeed;
        }

        Builder parts(Object... pairs) {
            for (int i = 0; i < pairs.length; i += 2) {
                parts.add(new Slot((ToolPart) pairs[i], ((Number) pairs[i + 1]).floatValue()));
            }
            return this;
        }

        Builder mult(float durability, float speed, float damage) {
            this.durability = durability;
            this.speed = speed;
            this.damage = damage;
            return this;
        }

        Builder slots(int upgrades, int abilities) {
            this.upgrades = upgrades;
            this.abilities = abilities;
            return this;
        }

        Builder traits(Object... pairs) {
            for (int i = 0; i < pairs.length; i += 2) {
                traits.put((String) pairs[i], (Integer) pairs[i + 1]);
            }
            return this;
        }

        Builder actions(Set<ItemAbility> actions) {
            this.actions = actions;
            return this;
        }

        @SafeVarargs
        final Builder effective(TagKey<Block>... tags) {
            effective.addAll(List.of(tags));
            return this;
        }

        Builder aoe(Aoe aoe) {
            this.aoe = aoe;
            return this;
        }

        Builder large() {
            this.large = true;
            return this;
        }

        Builder maxTier(net.minecraft.world.item.Tier tier) {
            this.maxTier = tier;
            return this;
        }

        Builder layers(Object... triples) {
            for (int i = 0; i < triples.length; i += 3) {
                layers.add(new Layer((String) triples[i], (Integer) triples[i + 1], (Boolean) triples[i + 2]));
            }
            return this;
        }

        void register() {
            ALL.put(id, new ToolDefinition(id, List.copyOf(parts), attack, attackSpeed, durability, speed, damage,
                    upgrades, abilities, Map.copyOf(traits), actions, List.copyOf(effective), aoe, large, maxTier, List.copyOf(layers)));
        }
    }
}
