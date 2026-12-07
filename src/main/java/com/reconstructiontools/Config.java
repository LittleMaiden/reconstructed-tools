package com.reconstructiontools;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder().push("smeltery");

    public static final ModConfigSpec.IntValue MAX_HEIGHT = BUILDER.defineInRange("maxHeight", 64, 1, 320);
    public static final ModConfigSpec.BooleanValue MELT_ANY_ITEM = BUILDER.define("meltAnyItem", true);
    public static final ModConfigSpec.IntValue FUEL_PER_ITEM = BUILDER.defineInRange("fuelPerItem", 10, 0, 1000);
    public static final ModConfigSpec.IntValue BASE_HEAT = BUILDER.defineInRange("baseHeat", 1000, 1, 100000);
    public static final ModConfigSpec.IntValue TICKS_PER_10MB = BUILDER.defineInRange("ticksPer10mb", 100, 1, 12000);
    public static final ModConfigSpec.IntValue LAVA_HEAT = BUILDER.defineInRange("lavaHeat", 1000, 1, 100000);
    public static final ModConfigSpec.IntValue MIN_FUEL_HEAT = BUILDER.defineInRange("minFuelHeat", 1000, 1, 100000);
    public static final ModConfigSpec.IntValue RAW_ORE_MULTIPLIER = BUILDER.defineInRange("rawOreMultiplier", 2, 1, 64);
    public static final ModConfigSpec.IntValue ORE_MULTIPLIER = BUILDER.defineInRange("oreMultiplier", 3, 1, 64);
    public static final ModConfigSpec.IntValue FAUCET_RATE = BUILDER.defineInRange("faucetRate", 50, 1, 1000);
    public static final ModConfigSpec.IntValue COOL_TICKS = BUILDER.defineInRange("coolTicks", 40, 1, 1200);
    public static final ModConfigSpec.IntValue DAMAGE_INTERVAL = BUILDER.defineInRange("damageInterval", 40, 1, 1200);
    public static final ModConfigSpec.DoubleValue DAMAGE_AMOUNT = BUILDER.defineInRange("damageAmount", 1.0, 0.0, 100.0);
    public static final ModConfigSpec.IntValue BLOOD_PER_HIT = BUILDER.defineInRange("bloodPerHit", 10, 0, 1000);

    public static final ModConfigSpec SPEC = BUILDER.pop().build();

    private Config() {
    }
}
