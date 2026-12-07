package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.tools.ModifiableItem;
import com.reconstructiontools.tools.ToolDefinition;
import com.reconstructiontools.tools.ToolPart;
import com.reconstructiontools.tools.ToolPartItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReconstructionTools.MOD_ID);

    public static final DeferredItem<BlockItem> SMELTERY_BRICKS = ITEMS.registerSimpleBlockItem("smeltery_bricks", ModBlocks.SMELTERY_BRICKS);
    public static final DeferredItem<BlockItem> SMELTERY_CONTROLLER = ITEMS.registerSimpleBlockItem("smeltery_controller", ModBlocks.SMELTERY_CONTROLLER);
    public static final DeferredItem<BlockItem> SMELTERY_TANK = ITEMS.registerSimpleBlockItem("smeltery_tank", ModBlocks.SMELTERY_TANK);
    public static final DeferredItem<BlockItem> SMELTERY_DRAIN = ITEMS.registerSimpleBlockItem("smeltery_drain", ModBlocks.SMELTERY_DRAIN);
    public static final DeferredItem<BlockItem> SMELTERY_FAUCET = ITEMS.registerSimpleBlockItem("smeltery_faucet", ModBlocks.SMELTERY_FAUCET);
    public static final DeferredItem<BlockItem> CASTING_TABLE = ITEMS.registerSimpleBlockItem("casting_table", ModBlocks.CASTING_TABLE);
    public static final DeferredItem<BlockItem> CASTING_BASIN = ITEMS.registerSimpleBlockItem("casting_basin", ModBlocks.CASTING_BASIN);

    public static final DeferredItem<BlockItem> CRAFTING_STATION = ITEMS.registerSimpleBlockItem("crafting_station", ModBlocks.CRAFTING_STATION);
    public static final DeferredItem<BlockItem> PART_BUILDER = ITEMS.registerSimpleBlockItem("part_builder", ModBlocks.PART_BUILDER);
    public static final DeferredItem<BlockItem> TINKER_STATION = ITEMS.registerSimpleBlockItem("tinker_station", ModBlocks.TINKER_STATION);

    public static final DeferredItem<Item> PATTERN = ITEMS.registerSimpleItem("pattern");
    public static final DeferredItem<Item> SILKY_CLOTH = ITEMS.registerSimpleItem("silky_cloth");
    public static final DeferredItem<Item> BLANK_CAST = ITEMS.registerSimpleItem("blank_cast");

    private static final Map<ToolPart, DeferredItem<ToolPartItem>> PARTS = new EnumMap<>(ToolPart.class);
    private static final Map<ToolPart, DeferredItem<Item>> CASTS = new EnumMap<>(ToolPart.class);
    private static final Map<String, DeferredItem<ModifiableItem>> TOOLS = new LinkedHashMap<>();

    static {
        for (ToolPart part : ToolPart.values()) {
            PARTS.put(part, ITEMS.register(part.id(), () -> new ToolPartItem(part, new Item.Properties())));
        }
        for (ToolDefinition definition : ToolDefinition.ALL.values()) {
            TOOLS.put(definition.id(), ITEMS.register(definition.id(), () -> new ModifiableItem(definition, new Item.Properties().stacksTo(1))));
        }
        for (ToolPart part : ToolPart.values()) {
            CASTS.put(part, ITEMS.registerSimpleItem(part.id() + "_cast"));
        }
    }

    public static ToolPartItem part(ToolPart part) {
        return PARTS.get(part).get();
    }

    public static Item cast(ToolPart part) {
        return CASTS.get(part).get();
    }

    public static ModifiableItem tool(String id) {
        return TOOLS.get(id).get();
    }

    public static Iterable<DeferredItem<ModifiableItem>> tools() {
        return TOOLS.values();
    }

    private ModItems() {
    }
}
