package com.reconstructiontools.fluid;

import com.mojang.logging.LogUtils;
import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.compat.kubejs.KubeJSCompat;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class CustomFluids {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static boolean collected;

    public static final class Entry {
        private final String name;
        private final String id;
        private final boolean thick;
        private final int color;
        private FluidType type;
        private BaseFlowingFluid.Source source;
        private BaseFlowingFluid.Flowing flowing;
        private LiquidBlock block;
        private BucketItem bucket;

        private Entry(String name, String id, boolean thick, int color) {
            this.name = name;
            this.id = id;
            this.thick = thick;
            this.color = color;
        }

        public String name() {
            return name;
        }

        public String id() {
            return id;
        }

        public boolean thick() {
            return thick;
        }

        public int color() {
            return color;
        }

        public FluidType type() {
            return type;
        }

        public BaseFlowingFluid.Source source() {
            return source;
        }

        public BaseFlowingFluid.Flowing flowing() {
            return flowing;
        }

        public LiquidBlock block() {
            return block;
        }

        public BucketItem bucket() {
            return bucket;
        }

        public String displayName() {
            return "Molten " + name;
        }
    }

    private CustomFluids() {
    }

    public static void define(String name, String thickness, Object color) {
        if (collected && ENTRIES.values().stream().anyMatch(entry -> entry.type != null)) {
            LOGGER.warn("Molten fluid '{}' was defined after registration and was ignored", name);
            return;
        }
        String display = name == null ? "" : name.trim();
        String path = "molten_" + display.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_").replaceAll("^_+|_+$", "");
        if (display.isEmpty() || path.equals("molten_")) {
            LOGGER.warn("Molten fluid name '{}' is not valid", name);
            return;
        }
        if (ENTRIES.containsKey(path)) {
            LOGGER.info("Molten fluid '{}' is already defined, keeping the first definition", display);
            return;
        }
        String mode = thickness == null ? "thin" : thickness.trim().toLowerCase(Locale.ROOT);
        if (!mode.equals("thick") && !mode.equals("thin")) {
            LOGGER.warn("Molten fluid '{}' has unknown thickness '{}', using thin", display, thickness);
            mode = "thin";
        }
        ENTRIES.put(path, new Entry(display, path, mode.equals("thick"), parseColor(color)));
    }

    public static int parseColor(Object color) {
        if (color instanceof Number number) {
            return number.intValue() & 0xFFFFFF;
        }
        if (color == null) {
            return 0xFFFFFF;
        }
        String text = color.toString().trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("0x")) {
            text = text.substring(2);
        } else if (text.startsWith("#")) {
            text = text.substring(1);
        }
        try {
            return (int) (Long.parseLong(text, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid molten fluid color '{}', using 0xFFFFFF", color);
            return 0xFFFFFF;
        }
    }

    public static Collection<Entry> entries() {
        return Collections.unmodifiableCollection(ENTRIES.values());
    }

    public static boolean isCustom(Fluid fluid) {
        for (Entry entry : ENTRIES.values()) {
            if (entry.source == fluid || entry.flowing == fluid) {
                return true;
            }
        }
        return false;
    }

    private static void collect() {
        if (collected) {
            return;
        }
        collected = true;
        if (ModList.get().isLoaded("kubejs")) {
            try {
                KubeJSCompat.postFluids();
            } catch (Throwable e) {
                LOGGER.error("Failed to load molten fluids from KubeJS", e);
            }
        }
        for (Entry entry : ENTRIES.values()) {
            build(entry);
        }
    }

    private static void build(Entry entry) {
        boolean thick = entry.thick;
        entry.type = new FluidType(FluidType.Properties.create()
                .descriptionId("fluid_type." + ReconstructionTools.MOD_ID + "." + entry.id)
                .density(thick ? 3000 : 1000)
                .viscosity(thick ? 6000 : 1000)
                .temperature(thick ? 1300 : 300)
                .lightLevel(thick ? 15 : 0)
                .motionScale(thick ? 0.0023333333333333335D : 0.014D)
                .canSwim(!thick)
                .canDrown(true)
                .canExtinguish(!thick)
                .sound(SoundActions.BUCKET_FILL, thick ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, thick ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY));
        BaseFlowingFluid.Properties properties = new BaseFlowingFluid.Properties(() -> entry.type, () -> entry.source, () -> entry.flowing)
                .block(() -> entry.block)
                .bucket(() -> entry.bucket)
                .tickRate(thick ? 30 : 5)
                .slopeFindDistance(thick ? 2 : 4)
                .levelDecreasePerBlock(thick ? 2 : 1)
                .explosionResistance(100.0F);
        entry.source = new BaseFlowingFluid.Source(properties);
        entry.flowing = new BaseFlowingFluid.Flowing(properties);
        entry.block = new LiquidBlock(entry.source, BlockBehaviour.Properties.of()
                .mapColor(thick ? MapColor.FIRE : MapColor.WATER)
                .replaceable()
                .noCollission()
                .strength(100.0F)
                .lightLevel(state -> thick ? 15 : 0)
                .pushReaction(PushReaction.DESTROY)
                .noLootTable()
                .liquid()
                .sound(SoundType.EMPTY));
        entry.bucket = new BucketItem(entry.source, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));
    }

    public static void register(RegisterEvent event) {
        collect();
        if (ENTRIES.isEmpty()) {
            return;
        }
        event.register(NeoForgeRegistries.Keys.FLUID_TYPES, helper -> ENTRIES.values().forEach(entry -> helper.register(ReconstructionTools.id(entry.id), entry.type)));
        event.register(Registries.FLUID, helper -> ENTRIES.values().forEach(entry -> {
            helper.register(ReconstructionTools.id(entry.id), entry.source);
            helper.register(ReconstructionTools.id("flowing_" + entry.id), entry.flowing);
        }));
        event.register(Registries.BLOCK, helper -> ENTRIES.values().forEach(entry -> helper.register(ReconstructionTools.id(entry.id), entry.block)));
        event.register(Registries.ITEM, helper -> ENTRIES.values().forEach(entry -> helper.register(ReconstructionTools.id(entry.id + "_bucket"), entry.bucket)));
    }
}
