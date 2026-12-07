package com.reconstructiontools;

import com.reconstructiontools.fluid.CustomFluids;
import com.reconstructiontools.network.SmelteryActionPayload;
import com.reconstructiontools.registry.ModBlockEntities;
import com.reconstructiontools.registry.ModBlocks;
import com.reconstructiontools.registry.ModComponents;
import com.reconstructiontools.registry.ModCreativeTabs;
import com.reconstructiontools.registry.ModFluids;
import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.registry.ModMenus;
import com.reconstructiontools.registry.ModRecipes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(ReconstructionTools.MOD_ID)
public class ReconstructionTools {
    public static final String MOD_ID = "reconstructiontools";

    public ReconstructionTools(IEventBus modEventBus, ModContainer modContainer) {
        ModComponents.COMPONENTS.register(modEventBus);
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.TYPES.register(modEventBus);
        ModRecipes.SERIALIZERS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        CustomFluids.define("Iron", "thick", 0xFFFFFF);
        CustomFluids.define("Gold", "thick", 0xFDF55F);
        CustomFluids.define("Copper", "thick", 0xE77C56);
        modEventBus.addListener(CustomFluids::register);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::registerPayloads);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.SMELTERY_TANK.get(), (be, side) -> be.getTank());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.SMELTERY_DRAIN.get(), (be, side) -> be.getFluidHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CASTING.get(), (be, side) -> be.getFluidHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CASTING.get(), (be, side) -> be.getOutputHandler());
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SmelteryActionPayload.TYPE, SmelteryActionPayload.STREAM_CODEC, SmelteryActionPayload::handle);
    }
}
