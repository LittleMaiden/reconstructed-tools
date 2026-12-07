package com.reconstructiontools.tools;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Any Tinkers-style tool. Behaviour comes from its {@link ToolDefinition}, its parts' materials and its modifiers. */
public class ModifiableItem extends Item {
    private final ToolDefinition definition;

    public ModifiableItem(ToolDefinition definition, Properties properties) {
        super(properties);
        this.definition = definition;
    }

    public ToolDefinition definition() {
        return definition;
    }

    public static ResourceLocation attackDamageId() {
        return BASE_ATTACK_DAMAGE_ID;
    }

    public static ResourceLocation attackSpeedId() {
        return BASE_ATTACK_SPEED_ID;
    }

    private int trait(ItemStack stack, String trait) {
        ToolData data = ToolStats.data(stack);
        return data == null ? 0 : Traits.level(definition, data, trait);
    }

    @Override
    public Component getName(ItemStack stack) {
        ToolData data = ToolStats.data(stack);
        if (data == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.reconstructiontools.tool.named", Component.translatable(data.head().translationKey()), super.getName(stack));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return !ToolStats.isBroken(stack) && definition.actions().contains(ItemAbilities.AXE_DIG);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility action) {
        if (ToolStats.isBroken(stack)) {
            return false;
        }
        if (definition.actions().contains(action)) {
            return true;
        }
        if (trait(stack, Traits.STRIPPING) > 0 && (action == ItemAbilities.AXE_STRIP || action == ItemAbilities.AXE_SCRAPE || action == ItemAbilities.AXE_WAX_OFF)) {
            return true;
        }
        if (trait(stack, Traits.TILLING) > 0 && action == ItemAbilities.HOE_TILL) {
            return true;
        }
        if (trait(stack, Traits.PATHING) > 0 && (action == ItemAbilities.SHOVEL_FLATTEN || action == ItemAbilities.SHOVEL_DOUSE)) {
            return true;
        }
        return isShears(stack) && ItemAbilities.DEFAULT_SHEARS_ACTIONS.contains(action);
    }

    public boolean isShears(ItemStack stack) {
        ToolData data = ToolStats.data(stack);
        if (data == null) {
            return false;
        }
        return Traits.level(definition, data, Traits.SHEARS) > 0
                || (Traits.level(definition, data, Traits.SILKY_SHEARS) > 0 && data.level(Modifiers.SILKY) > 0);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (ToolStats.isBroken(stack)) {
            return 0.3F;
        }
        float speed = super.getDestroySpeed(stack, state);
        if (isShears(stack) && (state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL))) {
            speed = Math.max(speed, state.is(BlockTags.LEAVES) ? 15.0F : 5.0F);
        }
        ToolData data = ToolStats.data(stack);
        if (data == null || speed <= 1.0F) {
            return speed;
        }
        float wear = Mth.sqrt(stack.getDamageValue() / definition.durabilityMultiplier());
        int stonebound = Traits.level(definition, data, Traits.STONEBOUND);
        if (stonebound > 0) {
            speed *= 1.0F + 0.01F * stonebound * wear;
        }
        int jagged = Traits.level(definition, data, Traits.JAGGED);
        if (jagged > 0) {
            speed *= Math.max(0.1F, 1.0F - 0.01F * jagged * wear);
        }
        int searing = Traits.level(definition, data, Traits.SEARING);
        if (searing > 0 && state.is(Tags.Blocks.ORES)) {
            speed += 6.0F * searing;
        }
        return speed;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (ToolStats.isBroken(stack)) {
            return false;
        }
        if (isShears(stack) && (state.is(BlockTags.LEAVES) || state.is(net.minecraft.world.level.block.Blocks.COBWEB) || state.is(BlockTags.WOOL))) {
            return true;
        }
        return super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.mineBlock(stack, level, state, pos, miner);
        if (!level.isClientSide && miner instanceof Player player) {
            ToolData data = ToolStats.data(stack);
            if (data != null) {
                int magnet = Traits.level(definition, data, Traits.MAGNETIC) + data.level(Modifiers.MAGNETIC);
                if (magnet > 0) {
                    ToolEvents.activateMagnet(player, magnet);
                }
            }
        }
        return result;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean weapon = definition.actions().contains(ItemAbilities.SWORD_DIG);
        stack.hurtAndBreak(weapon ? 1 : 2, attacker, EquipmentSlot.MAINHAND);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        ToolData data = ToolStats.data(stack);
        if (data != null && entity != null) {
            int reinforced = data.level(Modifiers.REINFORCED);
            float skip = reinforced > 0 ? (reinforced <= 5 ? 0.025F * reinforced * (11 - reinforced) : 0.5F + 0.05F * reinforced) : 0.0F;
            int solar = Traits.level(definition, data, Traits.SOLAR_POWERED);
            if (solar > 0) {
                int light = entity.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, entity.blockPosition());
                skip = 1.0F - (1.0F - skip) * (1.0F - Math.min(1.0F, (0.04F + 0.01F * solar) * light));
            }
            if (skip > 0) {
                int kept = 0;
                for (int i = 0; i < amount; i++) {
                    if (entity.getRandom().nextFloat() >= skip) {
                        kept++;
                    }
                }
                amount = kept;
            }
            if (Traits.level(definition, data, Traits.TANNED) > 0) {
                amount = Math.min(amount, 1);
            }
        }
        // tools never break, they stop working at 1 durability until repaired
        int left = stack.getMaxDamage() - 1 - stack.getDamageValue();
        return Math.max(0, Math.min(amount, left));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && ToolStats.data(stack) != null && !stack.has(DataComponents.TOOL)) {
            ToolStats.rebuild(stack, level.registryAccess());
        }
    }

    // ---- right click actions ----

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (ToolStats.isBroken(stack)) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();

        if (trait(stack, Traits.HARVEST) > 0 && state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            if (level instanceof ServerLevel server) {
                List<ItemStack> drops = Block.getDrops(state, server, pos, null, player, stack);
                boolean replanted = false;
                for (ItemStack drop : drops) {
                    if (!replanted && drop.getItem() == crop.getCloneItemStack(level, pos, state).getItem()) {
                        drop.shrink(1);
                        replanted = true;
                    }
                    Block.popResource(level, pos, drop);
                }
                level.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_ALL);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                damage(stack, player, context.getHand());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (trait(stack, Traits.STRIPPING) > 0) {
            InteractionResult result = transform(context, state, ItemAbilities.AXE_STRIP, SoundEvents.AXE_STRIP);
            if (result == null) result = transform(context, state, ItemAbilities.AXE_SCRAPE, SoundEvents.AXE_SCRAPE);
            if (result == null) result = transform(context, state, ItemAbilities.AXE_WAX_OFF, SoundEvents.AXE_WAX_OFF);
            if (result != null) return result;
        }
        if (trait(stack, Traits.TILLING) > 0) {
            InteractionResult result = transform(context, state, ItemAbilities.HOE_TILL, SoundEvents.HOE_TILL);
            if (result != null) return result;
        }
        if (trait(stack, Traits.PATHING) > 0) {
            if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
                InteractionResult result = transform(context, state, ItemAbilities.SHOVEL_DOUSE, SoundEvents.GENERIC_EXTINGUISH_FIRE);
                if (result != null) return result;
            } else if (context.getClickedFace() != net.minecraft.core.Direction.DOWN && level.getBlockState(pos.above()).isAir()) {
                InteractionResult result = transform(context, state, ItemAbilities.SHOVEL_FLATTEN, SoundEvents.SHOVEL_FLATTEN);
                if (result != null) return result;
            }
        }
        return InteractionResult.PASS;
    }

    @Nullable
    private InteractionResult transform(UseOnContext context, BlockState state, ItemAbility ability, SoundEvent sound) {
        BlockState modified = state.getToolModifiedState(context, ability, false);
        if (modified == null || modified == state) {
            return null;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        level.playSound(context.getPlayer(), pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!level.isClientSide) {
            level.setBlock(pos, modified, Block.UPDATE_ALL_IMMEDIATE);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(context.getPlayer(), modified));
            damage(context.getItemInHand(), context.getPlayer(), context.getHand());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void damage(ItemStack stack, @Nullable Player player, InteractionHand hand) {
        if (player != null) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!isShears(stack) || ToolStats.isBroken(stack) || !(target instanceof IShearable shearable)) {
            return InteractionResult.PASS;
        }
        BlockPos pos = target.blockPosition();
        if (!shearable.isShearable(player, stack, target.level(), pos)) {
            return InteractionResult.PASS;
        }
        if (!target.level().isClientSide) {
            for (ItemStack drop : shearable.onSheared(player, stack, target.level(), pos)) {
                shearable.spawnShearedDrop(target.level(), pos, drop);
            }
            target.gameEvent(GameEvent.SHEAR, player);
            damage(stack, player, hand);
        }
        return InteractionResult.sidedSuccess(target.level().isClientSide);
    }

    // ---- tooltip ----

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ToolData data = ToolStats.data(stack);
        if (data == null) {
            return;
        }
        ToolStats stats = ToolStats.of(definition, data);
        if (ToolStats.isBroken(stack)) {
            tooltip.add(Component.translatable("tooltip.reconstructiontools.broken").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        for (int i = 0; i < definition.parts().size(); i++) {
            ToolPart part = definition.parts().get(i).part();
            tooltip.add(Component.translatable("tooltip.reconstructiontools.part_line",
                    Component.translatable(data.material(i).translationKey()),
                    Component.translatable("item.reconstructiontools." + part.id())).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(stat("durability", (stack.getMaxDamage() - stack.getDamageValue()) + " / " + stack.getMaxDamage()));
        if (!definition.effective().isEmpty() && !definition.actions().contains(ItemAbilities.SWORD_DIG)) {
            tooltip.add(stat("tier", Component.translatable("tier.reconstructiontools." + ToolStats.tierName(stats.tier())).getString()));
            tooltip.add(stat("mining_speed", format(stats.miningSpeed())));
        }
        tooltip.add(stat("attack_damage", format(stats.attackDamage() + 1.0F)));
        tooltip.add(stat("attack_speed", format(stats.attackSpeed())));

        tooltip.add(Component.translatable("tooltip.reconstructiontools.traits").withStyle(ChatFormatting.GOLD));
        for (Map.Entry<String, Integer> trait : Traits.of(definition, data).entrySet()) {
            tooltip.add(Component.literal("  ").append(levelName("trait.reconstructiontools." + trait.getKey(), trait.getValue())).withStyle(ChatFormatting.YELLOW));
        }

        List<Modifiers.Modifier> applied = Modifiers.applied(data);
        if (!applied.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.reconstructiontools.modifiers").withStyle(ChatFormatting.AQUA));
            for (Modifiers.Modifier modifier : applied) {
                MutableComponent line = Component.literal("  ").append(levelName(modifier.translationKey(), data.level(modifier.id())));
                int progress = data.progress(modifier.id());
                if (progress > 0) {
                    line.append(Component.literal(" (" + progress + " / " + Modifiers.perLevel(modifier.id()) + ")").withStyle(ChatFormatting.DARK_GRAY));
                }
                tooltip.add(line.withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        tooltip.add(Component.translatable("tooltip.reconstructiontools.slots",
                Modifiers.free(definition, data, Modifiers.SlotType.UPGRADE),
                Modifiers.free(definition, data, Modifiers.SlotType.ABILITY)).withStyle(ChatFormatting.GRAY));
    }

    private static Component stat(String key, String value) {
        return Component.translatable("stat.reconstructiontools." + key, value).withStyle(ChatFormatting.GRAY);
    }

    public static String format(float value) {
        return value == (int) value ? String.valueOf((int) value) : String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static MutableComponent levelName(String key, int level) {
        MutableComponent name = Component.translatable(key);
        if (level > 1) {
            name.append(" ").append(Component.translatable("enchantment.level." + level));
        }
        return name;
    }
}
