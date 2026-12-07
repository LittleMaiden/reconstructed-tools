package com.reconstructiontools.tools;

import com.reconstructiontools.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ToolPartItem extends Item {
    private final ToolPart part;

    public ToolPartItem(ToolPart part, Properties properties) {
        super(properties);
        this.part = part;
    }

    public ToolPart part() {
        return part;
    }

    public ItemStack withMaterial(ToolMaterial material) {
        ItemStack stack = new ItemStack(this);
        stack.set(ModComponents.MATERIAL.get(), material.id());
        return stack;
    }

    @Nullable
    public static ToolMaterial material(ItemStack stack) {
        return ToolMaterial.get(stack.get(ModComponents.MATERIAL.get()));
    }

    @Override
    public Component getName(ItemStack stack) {
        ToolMaterial material = material(stack);
        Component base = super.getName(stack);
        if (material == null) {
            return base;
        }
        return Component.translatable("item.reconstructiontools.part.named", Component.translatable(material.translationKey()), base);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ToolMaterial material = material(stack);
        if (material == null) {
            tooltip.add(Component.translatable("tooltip.reconstructiontools.no_material").withStyle(ChatFormatting.RED));
            return;
        }
        if (part == ToolPart.REPAIR_KIT) {
            tooltip.add(Component.translatable("tooltip.reconstructiontools.repair_kit").withStyle(ChatFormatting.GRAY));
            return;
        }
        switch (part.statType()) {
            case HEAD -> {
                ToolMaterial.Head head = material.head();
                if (head != null) {
                    tooltip.add(Component.translatable("tooltip.reconstructiontools.head_stats").withStyle(ChatFormatting.WHITE));
                    tooltip.add(stat("durability", String.valueOf(head.durability())));
                    tooltip.add(stat("tier", Component.translatable("tier.reconstructiontools." + ToolStats.tierName(head.tier())).getString()));
                    tooltip.add(stat("mining_speed", ModifiableItem.format(head.speed())));
                    tooltip.add(stat("attack_damage", ModifiableItem.format(head.attack())));
                }
            }
            case HANDLE -> {
                ToolMaterial.Handle handle = material.handle();
                if (handle != null) {
                    tooltip.add(Component.translatable("tooltip.reconstructiontools.handle_stats").withStyle(ChatFormatting.WHITE));
                    tooltip.add(stat("durability", percent(handle.durability())));
                    tooltip.add(stat("mining_speed", percent(handle.speed())));
                    tooltip.add(stat("attack_damage", percent(handle.attack())));
                    tooltip.add(stat("attack_speed", percent(handle.attackSpeed())));
                }
            }
            case BINDING -> tooltip.add(Component.translatable("tooltip.reconstructiontools.binding_stats").withStyle(ChatFormatting.WHITE));
        }
        for (String trait : material.traits()) {
            tooltip.add(Component.translatable("tooltip.reconstructiontools.trait",
                    Component.translatable("trait.reconstructiontools." + trait)).withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("trait.reconstructiontools." + trait + ".desc").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }

    private static String percent(float value) {
        return (value >= 0 ? "+" : "") + Math.round(value * 100) + "%";
    }

    private static Component stat(String key, String value) {
        return Component.translatable("stat.reconstructiontools." + key, value).withStyle(ChatFormatting.GRAY);
    }
}
