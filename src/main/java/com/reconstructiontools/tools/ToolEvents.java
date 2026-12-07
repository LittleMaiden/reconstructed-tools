package com.reconstructiontools.tools;

import com.reconstructiontools.ReconstructionTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Game events for traits and modifiers. */
@EventBusSubscriber(modid = ReconstructionTools.MOD_ID)
public final class ToolEvents {
    private static final int MAGNET_TICKS = 40;
    private static final int TREE_LIMIT = 256;
    private static final Map<UUID, int[]> MAGNETS = new HashMap<>();
    private static final Map<UUID, List<ItemStack>> SOULBOUND = new HashMap<>();
    private static final Map<LivingEntity, Integer> PADDED_HITS = new WeakHashMap<>();
    private static final String ENDERFERENCE_TAG = ReconstructionTools.MOD_ID + ":enderference_until";
    private static boolean breakingArea;

    private ToolEvents() {
    }

    public static void activateMagnet(Player player, int level) {
        MAGNETS.put(player.getUUID(), new int[]{MAGNET_TICKS, level});
    }

    private record Held(ItemStack stack, ToolDefinition definition, ToolData data) {
        int trait(String trait) {
            return Traits.level(definition, data, trait);
        }
    }

    @Nullable
    private static Held held(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return null;
        }
        ItemStack stack = living.getMainHandItem();
        ToolData data = ToolStats.data(stack);
        ToolDefinition definition = ToolStats.definition(stack);
        return data == null || definition == null ? null : new Held(stack, definition, data);
    }

    // ---- magnetic ----

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        int[] magnet = MAGNETS.get(player.getUUID());
        if (magnet == null) {
            return;
        }
        if (--magnet[0] <= 0) {
            MAGNETS.remove(player.getUUID());
        }
        int level = magnet[1];
        double range = 3.0 + level;
        Vec3 target = player.position().add(0, player.getBbHeight() / 2.0, 0);
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(range))) {
            Vec3 pull = target.subtract(item.position());
            if (pull.lengthSqr() < 0.25) {
                continue;
            }
            item.setDeltaMovement(item.getDeltaMovement().add(pull.normalize().scale(0.05 + 0.02 * level)));
        }
    }

    // ---- mining ----

    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        Held held = held(event.getEntity());
        if (held == null || ToolStats.isBroken(held.stack()) || event.getNewSpeed() <= 1.0F) {
            return;
        }
        int dwarven = held.trait(Traits.DWARVEN);
        if (dwarven > 0) {
            // copper: up to +6 speed per level, scaling from sea level down to the bottom of the world
            Level level = event.getEntity().level();
            int y = event.getPosition().map(BlockPos::getY).orElse(event.getEntity().getBlockY());
            int sea = level.getSeaLevel();
            if (y < sea) {
                float depth = Mth.clamp((sea - y) / (float) (sea - level.getMinBuildHeight()), 0.0F, 1.0F);
                event.setNewSpeed(event.getNewSpeed() + 6.0F * dwarven * depth);
            }
        }
    }

    @SubscribeEvent
    public static void blockBreak(BlockEvent.BreakEvent event) {
        if (breakingArea || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        Held held = held(player);
        if (held == null || ToolStats.isBroken(held.stack()) || held.definition().aoe().type() == ToolDefinition.AoeType.NONE) {
            return;
        }
        BlockState origin = event.getState();
        if (!held.stack().isCorrectToolForDrops(origin) && held.stack().getDestroySpeed(origin) <= 1.0F) {
            return;
        }
        List<BlockPos> extra = area(player, held.definition().aoe(), event.getPos(), origin);
        if (extra.isEmpty()) {
            return;
        }
        breakingArea = true;
        try {
            float originHardness = origin.getDestroySpeed(player.level(), event.getPos());
            for (BlockPos pos : extra) {
                if (ToolStats.isBroken(held.stack()) || player.getMainHandItem() != held.stack()) {
                    break;
                }
                BlockState state = player.level().getBlockState(pos);
                float hardness = state.getDestroySpeed(player.level(), pos);
                if (state.isAir() || hardness < 0 || hardness > originHardness + 3.0F) {
                    continue;
                }
                if (!held.stack().isCorrectToolForDrops(state) && held.stack().getDestroySpeed(state) <= 1.0F) {
                    continue;
                }
                player.gameMode.destroyBlock(pos);
            }
        } finally {
            breakingArea = false;
        }
    }

    private static List<BlockPos> area(ServerPlayer player, ToolDefinition.Aoe aoe, BlockPos origin, BlockState state) {
        List<BlockPos> list = new ArrayList<>();
        switch (aoe.type()) {
            case BOX -> {
                Direction face = hitFace(player, origin);
                Direction widthDir;
                Direction heightDir;
                if (face.getAxis() == Direction.Axis.Y) {
                    widthDir = player.getDirection().getClockWise();
                    heightDir = player.getDirection();
                } else {
                    widthDir = face.getClockWise();
                    heightDir = Direction.UP;
                }
                Direction depthDir = face.getOpposite();
                for (int d = 0; d <= aoe.depth(); d++) {
                    for (int w = -aoe.width(); w <= aoe.width(); w++) {
                        for (int h = -aoe.height(); h <= aoe.height(); h++) {
                            if (d == 0 && w == 0 && h == 0) {
                                continue;
                            }
                            list.add(origin.relative(widthDir, w).relative(heightDir, h).relative(depthDir, d));
                        }
                    }
                }
            }
            case CIRCLE -> {
                int r = aoe.width();
                for (int x = -r; x <= r; x++) {
                    for (int z = -r; z <= r; z++) {
                        for (int y = aoe.threeD() ? -r : 0; y <= (aoe.threeD() ? r : 0); y++) {
                            if ((x != 0 || y != 0 || z != 0) && x * x + y * y + z * z <= r * r + r) {
                                list.add(origin.offset(x, y, z));
                            }
                        }
                    }
                }
            }
            case VEIN -> list.addAll(flood(player.level(), origin, s -> s.is(state.getBlock()), aoe.width(), 64));
            case TREE -> {
                if (state.is(BlockTags.LOGS)) {
                    list.addAll(flood(player.level(), origin, s -> s.is(BlockTags.LOGS), Integer.MAX_VALUE, TREE_LIMIT));
                }
            }
            case NONE -> {
            }
        }
        return list;
    }

    /** Connected blocks (including diagonals) matching the predicate, up to a step distance and a count. */
    private static List<BlockPos> flood(Level level, BlockPos origin, java.util.function.Predicate<BlockState> match, int maxSteps, int limit) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        ArrayDeque<Integer> steps = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        steps.add(0);
        while (!queue.isEmpty() && found.size() < limit) {
            BlockPos pos = queue.poll();
            int step = steps.poll();
            if (step >= maxSteps) {
                continue;
            }
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                BlockPos immutable = next.immutable();
                if (seen.add(immutable) && match.test(level.getBlockState(immutable))) {
                    found.add(immutable);
                    queue.add(immutable);
                    steps.add(step + 1);
                }
            }
        }
        return found;
    }

    private static Direction hitFace(Player player, BlockPos origin) {
        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(reach + 1));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(origin)) {
            return hit.getDirection();
        }
        Vec3 offset = eye.subtract(origin.getCenter());
        return Direction.getNearest(offset.x, offset.y, offset.z);
    }

    // ---- combat ----

    @SubscribeEvent
    public static void incomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || event.getSource().getDirectEntity() != attacker) {
            return;
        }
        Held held = held(attacker);
        if (held == null) {
            return;
        }
        if (ToolStats.isBroken(held.stack())) {
            event.setAmount(Math.min(event.getAmount(), 1.0F));
            return;
        }
        LivingEntity target = event.getEntity();
        float amount = event.getAmount();
        float wear = Mth.sqrt(held.stack().getDamageValue() / held.definition().durabilityMultiplier());
        int stonebound = held.trait(Traits.STONEBOUND);
        if (stonebound > 0) {
            amount *= Math.max(0.0F, 1.0F - 0.005F * stonebound * wear);
        }
        int jagged = held.trait(Traits.JAGGED);
        if (jagged > 0) {
            amount *= 1.0F + 0.005F * jagged * wear;
        }
        int smite = held.trait(Traits.SMITE);
        if (smite > 0 && target.getType().is(EntityTypeTags.UNDEAD)) {
            amount += 2.0F * smite;
        }
        event.setAmount(amount);
        int padded = held.trait(Traits.PADDED);
        if (padded > 0) {
            PADDED_HITS.put(target, padded);
        }
        if (held.trait(Traits.ENDERFERENCE) > 0) {
            target.getPersistentData().putLong(ENDERFERENCE_TAG, target.level().getGameTime() + 100);
        }
    }

    @SubscribeEvent
    public static void knockback(LivingKnockBackEvent event) {
        Integer padded = PADDED_HITS.remove(event.getEntity());
        if (padded != null) {
            event.setStrength(event.getStrength() / (float) Math.pow(2, padded));
        }
    }

    @SubscribeEvent
    public static void enderTeleport(EntityTeleportEvent.EnderEntity event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.getPersistentData().getLong(ENDERFERENCE_TAG) > entity.level().getGameTime()) {
            event.setCanceled(true);
        }
    }

    // ---- drops and experience ----

    @SubscribeEvent
    public static void blockDrops(BlockDropsEvent event) {
        ToolData data = ToolStats.data(event.getTool());
        int level = data == null ? 0 : data.level(Modifiers.EXPERIENCED);
        if (level > 0 && event.getDroppedExperience() > 0) {
            event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1.0F + 0.5F * level)));
        }
    }

    @SubscribeEvent
    public static void experienceDrop(LivingExperienceDropEvent event) {
        Held held = held(event.getAttackingPlayer());
        int level = held == null ? 0 : held.data().level(Modifiers.EXPERIENCED);
        if (level > 0) {
            event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1.0F + 0.5F * level)));
        }
    }

    @SubscribeEvent
    public static void severing(LivingDropsEvent event) {
        Held held = held(event.getSource().getEntity());
        if (held == null || !event.isRecentlyHit()) {
            return;
        }
        int severing = held.trait(Traits.SEVERING);
        LivingEntity entity = event.getEntity();
        if (severing <= 0 || entity.getRandom().nextFloat() >= 0.1F * severing) {
            return;
        }
        ItemStack head = headFor(entity);
        if (!head.isEmpty()) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), head));
        }
    }

    private static ItemStack headFor(LivingEntity entity) {
        EntityType<?> type = entity.getType();
        if (type == EntityType.ZOMBIE || type == EntityType.HUSK || type == EntityType.DROWNED) return new ItemStack(Items.ZOMBIE_HEAD);
        if (type == EntityType.SKELETON || type == EntityType.STRAY) return new ItemStack(Items.SKELETON_SKULL);
        if (type == EntityType.WITHER_SKELETON) return new ItemStack(Items.WITHER_SKELETON_SKULL);
        if (type == EntityType.CREEPER) return new ItemStack(Items.CREEPER_HEAD);
        if (type == EntityType.PIGLIN || type == EntityType.PIGLIN_BRUTE || type == EntityType.ZOMBIFIED_PIGLIN) return new ItemStack(Items.PIGLIN_HEAD);
        if (entity instanceof Player player) {
            ItemStack skull = new ItemStack(Items.PLAYER_HEAD);
            skull.set(net.minecraft.core.component.DataComponents.PROFILE, new net.minecraft.world.item.component.ResolvableProfile(player.getGameProfile()));
            return skull;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void soulboundDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        List<ItemStack> kept = new ArrayList<>();
        event.getDrops().removeIf(drop -> {
            ToolData data = ToolStats.data(drop.getItem());
            if (data != null && data.level(Modifiers.SOULBOUND) > 0) {
                kept.add(drop.getItem().copy());
                return true;
            }
            return false;
        });
        if (!kept.isEmpty()) {
            SOULBOUND.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).addAll(kept);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        List<ItemStack> kept = SOULBOUND.remove(event.getOriginal().getUUID());
        if (kept != null) {
            for (ItemStack stack : kept) {
                if (!event.getEntity().getInventory().add(stack)) {
                    event.getEntity().drop(stack, false);
                }
            }
        }
    }
}
