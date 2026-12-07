package com.reconstructiontools.client;

import com.google.gson.JsonObject;
import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.fluid.CustomFluids;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class GeneratedFluidPack implements PackResources {
    public static final String ID = ReconstructionTools.MOD_ID + "_fluids";

    private final PackLocationInfo info;
    private final Map<ResourceLocation, byte[]> files = new LinkedHashMap<>();
    private final byte[] meta;

    public GeneratedFluidPack(PackLocationInfo info) {
        this.info = info;
        JsonObject pack = new JsonObject();
        pack.addProperty("description", "Reconstruction Tools fluids");
        pack.addProperty("pack_format", SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES));
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        this.meta = bytes(root);

        JsonObject lang = new JsonObject();
        for (CustomFluids.Entry entry : CustomFluids.entries()) {
            String id = entry.id();
            lang.addProperty("fluid_type." + ReconstructionTools.MOD_ID + "." + id, entry.displayName());
            lang.addProperty("block." + ReconstructionTools.MOD_ID + "." + id, entry.displayName());
            lang.addProperty("item." + ReconstructionTools.MOD_ID + "." + id + "_bucket", entry.displayName() + " Bucket");

            JsonObject variant = new JsonObject();
            variant.addProperty("model", ReconstructionTools.MOD_ID + ":block/" + (entry.thick() ? "fluid_thick" : "fluid_thin"));
            JsonObject variants = new JsonObject();
            variants.add("", variant);
            JsonObject blockstate = new JsonObject();
            blockstate.add("variants", variants);
            files.put(ReconstructionTools.id("blockstates/" + id + ".json"), bytes(blockstate));

            JsonObject bucket = new JsonObject();
            bucket.addProperty("parent", "neoforge:item/bucket_drip");
            bucket.addProperty("loader", "neoforge:fluid_container");
            bucket.addProperty("fluid", ReconstructionTools.MOD_ID + ":" + id);
            bucket.addProperty("apply_tint", true);
            files.put(ReconstructionTools.id("models/item/" + id + "_bucket.json"), bytes(bucket));
        }
        files.put(ReconstructionTools.id("lang/en_us.json"), bytes(lang));
    }

    public static Pack create() {
        PackLocationInfo info = new PackLocationInfo(ID, Component.literal("Reconstruction Tools Fluids"), PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo location) {
                return new GeneratedFluidPack(location);
            }

            @Override
            public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
                return new GeneratedFluidPack(location);
            }
        };
        return Pack.readMetaAndCreate(info, supplier, PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
    }

    private static byte[] bytes(JsonObject json) {
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length == 1 && elements[0].equals("pack.mcmeta")) {
            return () -> new ByteArrayInputStream(meta);
        }
        return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES) {
            return null;
        }
        byte[] data = files.get(location);
        return data == null ? null : () -> new ByteArrayInputStream(data);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != PackType.CLIENT_RESOURCES) {
            return;
        }
        String prefix = path.endsWith("/") ? path : path + "/";
        files.forEach((location, data) -> {
            if (location.getNamespace().equals(namespace) && location.getPath().startsWith(prefix)) {
                output.accept(location, () -> new ByteArrayInputStream(data));
            }
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? Set.of(ReconstructionTools.MOD_ID) : Set.of();
    }

    @Nullable
    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) throws IOException {
        return AbstractPackResources.getMetadataFromStream(deserializer, new ByteArrayInputStream(meta));
    }

    @Override
    public PackLocationInfo location() {
        return info;
    }

    @Override
    public void close() {
    }
}
