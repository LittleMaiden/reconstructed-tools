package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.fluid.CustomFluids;
import com.reconstructiontools.tools.ModifiableItem;
import com.reconstructiontools.tools.ToolBuilding;
import com.reconstructiontools.tools.ToolData;
import com.reconstructiontools.tools.ToolDefinition;
import com.reconstructiontools.tools.ToolMaterial;
import com.reconstructiontools.tools.ToolPart;
import com.reconstructiontools.tools.ToolPartItem;
import com.reconstructiontools.tools.ToolStats;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReconstructionTools.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.reconstructiontools"))
            .icon(() -> new ItemStack(ModItems.SMELTERY_CONTROLLER.get()))
            .displayItems((parameters, output) -> {
                ModItems.ITEMS.getEntries().forEach(entry -> {
                    if (!(entry.get() instanceof ToolPartItem) && !(entry.get() instanceof ModifiableItem)) {
                        output.accept(entry.get());
                    }
                });
                CustomFluids.entries().forEach(entry -> output.accept(entry.bucket()));
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PARTS = TABS.register("parts", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.reconstructiontools.parts"))
            .icon(() -> ModItems.part(ToolPart.PICK_HEAD).withMaterial(ToolMaterial.IRON))
            .withTabsBefore(MAIN.getKey())
            .displayItems((parameters, output) -> {
                for (ToolPart part : ToolPart.values()) {
                    for (ToolMaterial material : ToolMaterial.ALL.values()) {
                        if (part.accepts(material)) {
                            output.accept(ModItems.part(part).withMaterial(material));
                        }
                    }
                }
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TOOLS = TABS.register("tools", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.reconstructiontools.tools"))
            .icon(() -> ToolStats.create(ModItems.tool("pickaxe"), ToolData.of(ToolBuilding.uniform(ToolDefinition.get("pickaxe"), ToolMaterial.IRON)), null))
            .withTabsBefore(PARTS.getKey())
            .displayItems((parameters, output) -> {
                for (ToolDefinition definition : ToolDefinition.ALL.values()) {
                    for (ToolMaterial material : ToolBuilding.headMaterials()) {
                        output.accept(ToolStats.create(ModItems.tool(definition.id()), ToolData.of(ToolBuilding.uniform(definition, material)), parameters.holders()));
                    }
                }
            })
            .build());

    private ModCreativeTabs() {
    }
}
