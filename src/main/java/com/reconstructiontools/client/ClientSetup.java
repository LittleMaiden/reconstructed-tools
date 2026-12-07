package com.reconstructiontools.client;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.fluid.CustomFluids;
import com.reconstructiontools.registry.ModBlockEntities;
import com.reconstructiontools.registry.ModFluids;
import com.reconstructiontools.registry.ModMenus;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = ReconstructionTools.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SMELTERY.get(), SmelteryScreen::new);
        event.register(ModMenus.CRAFTING_STATION.get(), CraftingStationScreen::new);
        event.register(ModMenus.PART_BUILDER.get(), PartBuilderScreen::new);
        event.register(ModMenus.TINKER_STATION.get(), TinkerStationScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SMELTERY_CONTROLLER.get(), SmelteryControllerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SMELTERY_FAUCET.get(), FaucetRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CASTING.get(), CastingRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SMELTERY_TANK.get(), TankRenderer::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        net.neoforged.neoforge.client.extensions.common.IClientItemExtensions tools = new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return ToolItemRenderer.get();
            }
        };
        for (com.reconstructiontools.tools.ToolPart part : com.reconstructiontools.tools.ToolPart.values()) {
            event.registerItem(tools, com.reconstructiontools.registry.ModItems.part(part));
        }
        for (var tool : com.reconstructiontools.registry.ModItems.tools()) {
            event.registerItem(tools, tool.get());
        }
        event.registerFluidType(texture("block/molten_still"), ModFluids.MOLTEN_TYPE.get());
        event.registerFluidType(texture("block/blood_still"), ModFluids.BLOOD_TYPE.get());
        for (CustomFluids.Entry entry : CustomFluids.entries()) {
            event.registerFluidType(customFluid(entry), entry.type());
        }
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (CustomFluids.Entry entry : CustomFluids.entries()) {
                if (!entry.thick()) {
                    ItemBlockRenderTypes.setRenderLayer(entry.source(), RenderType.translucent());
                    ItemBlockRenderTypes.setRenderLayer(entry.flowing(), RenderType.translucent());
                }
            }
        });
    }


    @SubscribeEvent
    public static void registerAdditionalModels(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional event) {
        for (var model : ToolItemRenderer.allLayerModels(Minecraft.getInstance().getResourceManager())) {
            event.register(model);
        }
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        for (CustomFluids.Entry entry : CustomFluids.entries()) {
            event.register(new DynamicFluidContainerModel.Colors(), entry.bucket());
        }
    }

    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES || CustomFluids.entries().isEmpty()) {
            return;
        }
        event.addRepositorySource(consumer -> {
            Pack pack = GeneratedFluidPack.create();
            if (pack != null) {
                consumer.accept(pack);
            }
        });
    }

    private static final Map<ResourceLocation, Boolean> TEXTURES = new ConcurrentHashMap<>();

    private static boolean textureExists(ResourceLocation sprite) {
        return TEXTURES.computeIfAbsent(sprite, key -> {
            ResourceLocation file = key.withPath(path -> "textures/" + path + ".png");
            return Minecraft.getInstance().getResourceManager().getResource(file).isPresent();
        });
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> TEXTURES.clear());
    }

    private static IClientFluidTypeExtensions customFluid(CustomFluids.Entry entry) {
        ResourceLocation defaultStill = entry.thick() ? ReconstructionTools.id("block/molten_thick_still") : ResourceLocation.withDefaultNamespace("block/water_still");
        ResourceLocation defaultFlowing = entry.thick() ? ReconstructionTools.id("block/molten_thick_flow") : ResourceLocation.withDefaultNamespace("block/water_flow");
        ResourceLocation customStill = ReconstructionTools.id("block/" + entry.id() + "_still");
        ResourceLocation customFlowing = ReconstructionTools.id("block/" + entry.id() + "_flow");
        ResourceLocation overlay = entry.thick() ? null : ResourceLocation.withDefaultNamespace("block/water_overlay");
        int tint = 0xFF000000 | entry.color();
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return textureExists(customStill) ? customStill : defaultStill;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                if (textureExists(customFlowing)) {
                    return customFlowing;
                }
                return textureExists(customStill) ? customStill : defaultFlowing;
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return overlay;
            }

            @Override
            public int getTintColor() {
                return tint;
            }
        };
    }

    private static IClientFluidTypeExtensions texture(String path) {
        ResourceLocation location = ReconstructionTools.id(path);
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return location;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return location;
            }
        };
    }
}