package com.reconstructiontools.tables;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Crafting Station, Part Builder and Tinker Station. They keep their items when closed. */
public class TableBlock extends BaseEntityBlock {
    public enum Type {
        CRAFTING_STATION(9),
        PART_BUILDER(2),
        TINKER_STATION(5);

        private final int size;

        Type(int size) {
            this.size = size;
        }

        public int size() {
            return size;
        }
    }

    private static final VoxelShape SHAPE = Shapes.or(
            box(0, 12, 0, 16, 16, 16),
            box(0, 0, 0, 4, 12, 4),
            box(12, 0, 0, 16, 12, 4),
            box(0, 0, 12, 4, 12, 16),
            box(12, 0, 12, 16, 12, 16));

    private final Type type;
    private final MapCodec<TableBlock> codec;

    public TableBlock(Type type, Properties properties) {
        super(properties);
        this.type = type;
        this.codec = simpleCodec(props -> new TableBlock(type, props));
    }

    public Type type() {
        return type;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TableBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof TableBlockEntity table) {
            Component title = Component.translatable(getDescriptionId());
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) -> switch (type) {
                case CRAFTING_STATION -> new CraftingStationMenu(id, inventory, table);
                case PART_BUILDER -> new PartBuilderMenu(id, inventory, table);
                case TINKER_STATION -> new TinkerStationMenu(id, inventory, table);
            }, title), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TableBlockEntity table) {
            Containers.dropContents(level, pos, table.getContainer());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
