package com.reconstructiontools.tools;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traits from tools and materials, ported from Tinkers' Construct. A tool's own traits come from its definition;
 * each part adds its material's traits, and the same trait from several sources stacks levels.
 */
public final class Traits {
    // material traits
    public static final String CULTIVATED = "cultivated";       // wood: +50% repair per level
    public static final String STONEBOUND = "stonebound";       // stone: faster mining, weaker hits as it wears
    public static final String JAGGED = "jagged";               // flint: stronger hits, slower mining as it wears
    public static final String PIERCE = "pierce";               // bone: +0.5 attack damage per level
    public static final String DWARVEN = "dwarven";             // copper: faster mining below sea level
    public static final String ENDERFERENCE = "enderference";   // chorus: hit mobs can't teleport for 5s
    public static final String SEARING = "searing";             // seared stone: +6 mining speed per level on ores
    public static final String MAGNETIC = "magnetic";           // iron: mining pulls items to you
    public static final String TANNED = "tanned";               // leather: never lose more than 1 durability at a time
    public static final String STRINGY = "stringy";             // string: string repairs the tool
    public static final String SOLAR_POWERED = "solar_powered"; // vine: chance to not lose durability in sunlight
    // tool traits
    public static final String SMITE = "smite";                 // +2 damage per level to undead
    public static final String KNOCKBACK = "knockback";         // +1 knockback per level
    public static final String PADDED = "padded";               // halves knockback per level
    public static final String SEVERING = "severing";           // chance to drop mob heads
    public static final String STRIPPING = "stripping";         // right click strips logs, scrapes and waxes off copper
    public static final String TILLING = "tilling";             // right click tills dirt
    public static final String PATHING = "pathing";             // right click makes paths, puts out campfires
    public static final String SHEARS = "shears";               // works as shears
    public static final String SILKY_SHEARS = "silky_shears";   // works as shears when the tool has Silky
    public static final String HARVEST = "harvest";             // right click harvests and replants crops

    private Traits() {
    }

    public static Map<String, Integer> of(ToolDefinition definition, ToolData data) {
        Map<String, Integer> traits = new LinkedHashMap<>(definition.traits());
        for (int i = 0; i < definition.parts().size(); i++) {
            for (String trait : data.material(i).traits()) {
                traits.merge(trait, 1, Integer::sum);
            }
        }
        return traits;
    }

    public static int level(ToolDefinition definition, ToolData data, String trait) {
        return of(definition, data).getOrDefault(trait, 0);
    }
}
