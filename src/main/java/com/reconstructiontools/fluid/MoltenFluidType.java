package com.reconstructiontools.fluid;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

public class MoltenFluidType extends FluidType {
    public MoltenFluidType() {
        super(Properties.create()
                .descriptionId("fluid.reconstructiontools.molten")
                .temperature(1300)
                .lightLevel(15)
                .density(3000)
                .viscosity(6000));
    }

    @Override
    public Component getDescription(FluidStack stack) {
        Item item = Molten.getItem(stack);
        if (item == null) {
            return super.getDescription(stack);
        }
        return Component.translatable("fluid.reconstructiontools.molten_item", item.getDescription());
    }
}
