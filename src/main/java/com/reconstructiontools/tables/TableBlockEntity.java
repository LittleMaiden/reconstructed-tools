package com.reconstructiontools.tables;

import com.reconstructiontools.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TableBlockEntity extends BlockEntity {
    private final SimpleContainer container;

    public TableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TABLE.get(), pos, state);
        int size = state.getBlock() instanceof TableBlock table ? table.type().size() : 9;
        this.container = new SimpleContainer(size) {
            @Override
            public void setChanged() {
                super.setChanged();
                TableBlockEntity.this.setChanged();
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                return !isRemoved() && player.distanceToSqr(worldPosition.getCenter()) <= 64.0;
            }
        };
    }

    public SimpleContainer getContainer() {
        return container;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        NonNullList<ItemStack> items = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, container.getItem(i));
        }
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        NonNullList<ItemStack> items = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int i = 0; i < items.size(); i++) {
            container.setItem(i, items.get(i));
        }
    }
}
