package com.reconstructiontools.tools;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data stored on a built tool.
 *
 * @param materials material ids in the tool definition's part order
 * @param modifiers applied modifier levels
 * @param progress  partial progress toward the next level of an incremental modifier
 */
public record ToolData(List<String> materials, Map<String, Integer> modifiers, Map<String, Integer> progress) {
    public static final Codec<ToolData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("materials").forGetter(ToolData::materials),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("modifiers", Map.of()).forGetter(ToolData::modifiers),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("progress", Map.of()).forGetter(ToolData::progress)
    ).apply(instance, ToolData::new));

    public static final StreamCodec<ByteBuf, ToolData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ToolData::materials,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), ToolData::modifiers,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), ToolData::progress,
            ToolData::new
    );

    public ToolData {
        materials = List.copyOf(materials);
        modifiers = Map.copyOf(modifiers);
        progress = Map.copyOf(progress);
    }

    public static ToolData of(List<ToolMaterial> materials) {
        return new ToolData(materials.stream().map(ToolMaterial::id).toList(), Map.of(), Map.of());
    }

    public ToolMaterial material(int index) {
        return ToolMaterial.getOrDefault(index < materials.size() ? materials.get(index) : null);
    }

    public ToolMaterial head() {
        return material(0);
    }

    public int level(String modifier) {
        return modifiers.getOrDefault(modifier, 0);
    }

    public int progress(String modifier) {
        return progress.getOrDefault(modifier, 0);
    }

    public ToolData withLevel(String modifier, int level) {
        Map<String, Integer> map = new HashMap<>(modifiers);
        if (level <= 0) {
            map.remove(modifier);
        } else {
            map.put(modifier, level);
        }
        return new ToolData(materials, map, progress);
    }

    public ToolData withProgress(String modifier, int amount) {
        Map<String, Integer> map = new HashMap<>(progress);
        if (amount <= 0) {
            map.remove(modifier);
        } else {
            map.put(modifier, amount);
        }
        return new ToolData(materials, modifiers, map);
    }
}
