package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
    public static final TagKey<Item> ORES = TagKey.create(Registries.ITEM, ReconstructionTools.id("ores"));
    public static final TagKey<Item> RAW_ORES = TagKey.create(Registries.ITEM, ReconstructionTools.id("raw_ores"));

    private ModTags() {
    }
}
