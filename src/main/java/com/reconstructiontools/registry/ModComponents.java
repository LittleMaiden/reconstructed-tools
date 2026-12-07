package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ReconstructionTools.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Holder<Item>>> MOLTEN_ITEM = COMPONENTS.register("molten_item",
            () -> DataComponentType.<Holder<Item>>builder()
                    .persistent(BuiltInRegistries.ITEM.holderByNameCodec())
                    .networkSynchronized(ByteBufCodecs.holderRegistry(Registries.ITEM))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MATERIAL = COMPONENTS.register("material",
            () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.reconstructiontools.tools.ToolData>> TOOL_DATA = COMPONENTS.register("tool",
            () -> DataComponentType.<com.reconstructiontools.tools.ToolData>builder()
                    .persistent(com.reconstructiontools.tools.ToolData.CODEC)
                    .networkSynchronized(com.reconstructiontools.tools.ToolData.STREAM_CODEC)
                    .build());

    private ModComponents() {
    }
}
