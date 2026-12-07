package com.reconstructiontools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.tools.ModifiableItem;
import com.reconstructiontools.tools.ToolData;
import com.reconstructiontools.tools.ToolDefinition;
import com.reconstructiontools.tools.ToolMaterial;
import com.reconstructiontools.tools.ToolPartItem;
import com.reconstructiontools.tools.ToolStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws parts and tools from one model per layer and material, like Tinkers' Construct's material models.
 * Layer models live in models/item/layer/{tool}/{texture}_{material}.json and models/item/layer/parts/{part}_{material}.json.
 */
public class ToolItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final String LAYER_ROOT = "item/layer/";

    private static ToolItemRenderer instance;
    private final Map<String, ModelResourceLocation> locations = new ConcurrentHashMap<>();

    private ToolItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static ToolItemRenderer get() {
        if (instance == null) {
            instance = new ToolItemRenderer();
        }
        return instance;
    }

    public static ModelResourceLocation location(String path) {
        return ModelResourceLocation.standalone(ReconstructionTools.id(LAYER_ROOT + path));
    }

    private ModelResourceLocation cached(String path) {
        return locations.computeIfAbsent(path, ToolItemRenderer::location);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffers, Sheets.translucentItemSheet(), true, stack.hasFoil());
        if (stack.getItem() instanceof ToolPartItem part) {
            ToolMaterial material = ToolPartItem.material(stack);
            BakedModel model = layer("parts/" + part.part().id(), material);
            itemRenderer.renderModelLists(model, stack, light, overlay, pose, consumer);
            return;
        }
        if (stack.getItem() instanceof ModifiableItem item) {
            ToolDefinition definition = item.definition();
            ToolData data = ToolStats.data(stack);
            boolean broken = ToolStats.isBroken(stack);
            for (ToolDefinition.Layer layer : definition.layers()) {
                ToolMaterial material = data == null ? ToolMaterial.IRON : data.material(layer.part());
                String texture = layer.texture() + (broken && layer.broken() ? "_broken" : "");
                BakedModel model = layer(definition.id() + "/" + texture, material);
                itemRenderer.renderModelLists(model, stack, light, overlay, pose, consumer);
            }
        }
    }

    /** The layer model for a material, falling back to iron when that material has no texture for it. */
    private BakedModel layer(String base, ToolMaterial material) {
        ModelManager manager = Minecraft.getInstance().getModelManager();
        BakedModel missing = manager.getMissingModel();
        if (material != null) {
            BakedModel model = manager.getModel(cached(base + "_" + material.id()));
            if (model != missing) {
                return model;
            }
        }
        return manager.getModel(cached(base + "_iron"));
    }

    /** Every layer model file under models/item/layer, for registering as standalone models. */
    public static Iterable<ModelResourceLocation> allLayerModels(net.minecraft.server.packs.resources.ResourceManager resources) {
        return resources.listResources(("models/" + LAYER_ROOT).replaceAll("/+$", ""),file -> file.getPath().endsWith(".json")).keySet().stream()
                .filter(file -> file.getNamespace().equals(ReconstructionTools.MOD_ID))
                .map(file -> ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(file.getNamespace(),
                        file.getPath().substring("models/".length(), file.getPath().length() - ".json".length()))))
                .toList();
    }
}
