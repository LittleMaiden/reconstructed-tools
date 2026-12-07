package com.reconstructiontools.fluid;

import com.reconstructiontools.registry.ModComponents;
import com.reconstructiontools.registry.ModFluids;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class Molten {
    private Molten() {
    }

    public static FluidStack of(Item item, int amount) {
        FluidStack stack = new FluidStack(ModFluids.MOLTEN.get(), amount);
        stack.set(ModComponents.MOLTEN_ITEM.get(), BuiltInRegistries.ITEM.wrapAsHolder(item));
        return stack;
    }

    @Nullable
    public static Item getItem(FluidStack stack) {
        if (stack.isEmpty() || !stack.is(ModFluids.MOLTEN.get())) {
            return null;
        }
        Holder<Item> holder = stack.get(ModComponents.MOLTEN_ITEM.get());
        return holder == null ? null : holder.value();
    }
}
