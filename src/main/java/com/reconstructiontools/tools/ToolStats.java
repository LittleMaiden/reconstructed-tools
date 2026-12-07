package com.reconstructiontools.tools;

import com.reconstructiontools.registry.ModComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ItemAbilities;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Computes a tool's stats the way Tinkers' Construct does: head stats are averaged across head parts by their scale,
 * handle bonuses are averaged across handles, then the tool's multipliers apply. Stats are written onto the stack as
 * vanilla components.
 */
public record ToolStats(int durability, float miningSpeed, float attackDamage, float attackSpeed, Tier tier, float durabilityMultiplier) {
    private static final List<Tier> TIER_ORDER = List.of(Tiers.WOOD, Tiers.GOLD, Tiers.STONE, Tiers.IRON, Tiers.DIAMOND, Tiers.NETHERITE);

    public static ToolStats of(ToolDefinition definition, ToolData data) {
        float headWeight = 0, headDurability = 0, headSpeed = 0, headAttack = 0;
        Tier tier = Tiers.WOOD;
        int handles = 0;
        float handleDurability = 0, handleSpeed = 0, handleAttack = 0, handleAttackSpeed = 0;
        for (int i = 0; i < definition.parts().size(); i++) {
            ToolDefinition.Slot slot = definition.parts().get(i);
            ToolMaterial material = data.material(i);
            switch (slot.part().statType()) {
                case HEAD -> {
                    ToolMaterial.Head head = material.head();
                    if (head != null) {
                        float weight = slot.scale();
                        headWeight += weight;
                        headDurability += head.durability() * weight;
                        headSpeed += head.speed() * weight;
                        headAttack += head.attack() * weight;
                        tier = max(tier, head.tier());
                    }
                }
                case HANDLE -> {
                    ToolMaterial.Handle handle = material.handle();
                    if (handle != null) {
                        handles++;
                        handleDurability += handle.durability();
                        handleSpeed += handle.speed();
                        handleAttack += handle.attack();
                        handleAttackSpeed += handle.attackSpeed();
                    }
                }
                case BINDING -> {
                }
            }
        }
        if (headWeight > 0) {
            headDurability /= headWeight;
            headSpeed /= headWeight;
            headAttack /= headWeight;
        }
        if (handles > 0) {
            handleDurability /= handles;
            handleSpeed /= handles;
            handleAttack /= handles;
            handleAttackSpeed /= handles;
        }

        float baseDurability = headDurability * (1.0F + handleDurability) * definition.durabilityMultiplier();
        float durability = baseDurability
                + 500.0F * data.level(Modifiers.DIAMOND)
                + baseDurability * 0.5F * data.level(Modifiers.EMERALD)
                + baseDurability * 0.2F * data.level(Modifiers.NETHERITE);

        float baseSpeed = headSpeed * (1.0F + handleSpeed) * definition.speedMultiplier();
        float speed = baseSpeed
                + 4.0F * data.level(Modifiers.HASTE)
                + 2.0F * data.level(Modifiers.DIAMOND)
                + baseSpeed * 0.25F * data.level(Modifiers.NETHERITE);

        float baseAttack = (definition.baseAttack() + headAttack) * (1.0F + handleAttack) * definition.attackMultiplier();
        float attack = baseAttack
                + 0.5F * Traits.level(definition, data, Traits.PIERCE)
                + 0.5F * data.level(Modifiers.DIAMOND)
                + baseAttack * 0.2F * data.level(Modifiers.NETHERITE);

        float attackSpeed = definition.baseAttackSpeed() * (1.0F + handleAttackSpeed);

        if (data.level(Modifiers.EMERALD) > 0) {
            tier = max(tier, Tiers.IRON);
        }
        if (data.level(Modifiers.DIAMOND) > 0) {
            tier = max(tier, Tiers.DIAMOND);
        }
        if (data.level(Modifiers.NETHERITE) > 0) {
            tier = max(tier, Tiers.NETHERITE);
        }
        if (definition.maxTier() != null && TIER_ORDER.indexOf(tier) > TIER_ORDER.indexOf(definition.maxTier())) {
            tier = definition.maxTier();
        }
        return new ToolStats(Math.max(1, Math.round(durability)), speed, attack, attackSpeed, tier, definition.durabilityMultiplier());
    }

    private static Tier max(Tier a, Tier b) {
        return TIER_ORDER.indexOf(a) >= TIER_ORDER.indexOf(b) ? a : b;
    }

    public static String tierName(Tier tier) {
        if (tier instanceof Tiers tiers) {
            return tiers.name().toLowerCase(java.util.Locale.ROOT);
        }
        return tier.toString();
    }

    @Nullable
    public static ToolData data(ItemStack stack) {
        return stack.get(ModComponents.TOOL_DATA.get());
    }

    @Nullable
    public static ToolDefinition definition(ItemStack stack) {
        return stack.getItem() instanceof ModifiableItem item ? item.definition() : null;
    }

    /** Builds a fresh tool stack with stats applied. */
    public static ItemStack create(Item item, ToolData data, @Nullable HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.TOOL_DATA.get(), data);
        rebuild(stack, registries);
        return stack;
    }

    /** Re-applies stats from the stack's tool data onto vanilla components. */
    public static void rebuild(ItemStack stack, @Nullable HolderLookup.Provider registries) {
        ToolData data = data(stack);
        ToolDefinition definition = definition(stack);
        if (data == null || definition == null) {
            return;
        }
        ToolStats stats = of(definition, data);
        stack.set(DataComponents.MAX_DAMAGE, stats.durability());
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        if (stack.getDamageValue() > stats.durability() - 1) {
            stack.setDamageValue(stats.durability() - 1);
        }
        List<Tool.Rule> rules = new ArrayList<>();
        rules.add(Tool.Rule.deniesDrops(stats.tier().getIncorrectBlocksForDrops()));
        if (definition.actions().contains(ItemAbilities.SWORD_DIG)) {
            rules.add(Tool.Rule.minesAndDrops(List.of(Blocks.COBWEB), 15.0F));
        }
        for (var tag : definition.effective()) {
            rules.add(Tool.Rule.minesAndDrops(tag, stats.miningSpeed()));
        }
        stack.set(DataComponents.TOOL, new Tool(rules, 1.0F, 1));
        ItemAttributeModifiers.Builder attributes = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(ModifiableItem.attackDamageId(), stats.attackDamage(), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(ModifiableItem.attackSpeedId(), stats.attackSpeed() - 4.0F, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        int knockback = Traits.level(definition, data, Traits.KNOCKBACK);
        if (knockback > 0) {
            attributes.add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(com.reconstructiontools.ReconstructionTools.id("knockback"), knockback, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes.build());
        if (data.level(Modifiers.NETHERITE) > 0) {
            stack.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
        } else {
            stack.remove(DataComponents.FIRE_RESISTANT);
        }
        if (registries != null) {
            var enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            int luck = data.level(Modifiers.LUCK);
            if (luck > 0) {
                mutable.set(enchantments.getOrThrow(Enchantments.FORTUNE), luck);
                mutable.set(enchantments.getOrThrow(Enchantments.LOOTING), luck);
            }
            if (data.level(Modifiers.SILKY) > 0) {
                mutable.set(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
            }
            stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable().withTooltip(false));
        }
    }

    public static boolean isBroken(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }
}
