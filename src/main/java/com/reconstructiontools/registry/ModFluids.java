package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.fluid.MoltenFluidType;
import com.reconstructiontools.fluid.SimpleFluid;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ReconstructionTools.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ReconstructionTools.MOD_ID);

    public static final DeferredHolder<FluidType, MoltenFluidType> MOLTEN_TYPE = FLUID_TYPES.register("molten", MoltenFluidType::new);
    public static final DeferredHolder<FluidType, FluidType> BLOOD_TYPE = FLUID_TYPES.register("blood", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("fluid.reconstructiontools.blood")
            .temperature(310)
            .density(1060)
            .viscosity(1500)));

    public static final DeferredHolder<Fluid, SimpleFluid> MOLTEN = FLUIDS.register("molten", () -> new SimpleFluid(MOLTEN_TYPE));
    public static final DeferredHolder<Fluid, SimpleFluid> BLOOD = FLUIDS.register("blood", () -> new SimpleFluid(BLOOD_TYPE, true));

    private ModFluids() {
    }
}
