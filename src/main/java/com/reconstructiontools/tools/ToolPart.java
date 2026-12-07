package com.reconstructiontools.tools;

/**
 * Tool parts, matching Tinkers' Construct. Cost is in material units (1 = one ingot / plank).
 * Head-type parts use a material's head stats, handles its handle stats, bindings its binding (trait only).
 */
public enum ToolPart {
    PICK_HEAD("pick_head", 2, StatType.HEAD),
    HAMMER_HEAD("hammer_head", 8, StatType.HEAD),
    SMALL_AXE_HEAD("small_axe_head", 2, StatType.HEAD),
    BROAD_AXE_HEAD("broad_axe_head", 8, StatType.HEAD),
    SMALL_BLADE("small_blade", 2, StatType.HEAD),
    BROAD_BLADE("broad_blade", 8, StatType.HEAD),
    ADZE_HEAD("adze_head", 2, StatType.HEAD),
    LARGE_PLATE("large_plate", 4, StatType.HEAD),
    TOOL_BINDING("tool_binding", 1, StatType.BINDING),
    TOUGH_BINDING("tough_binding", 3, StatType.BINDING),
    TOOL_HANDLE("tool_handle", 1, StatType.HANDLE),
    TOUGH_HANDLE("tough_handle", 3, StatType.HANDLE),
    REPAIR_KIT("repair_kit", 2, StatType.HEAD);

    public enum StatType { HEAD, HANDLE, BINDING }

    private final String id;
    private final int cost;
    private final StatType statType;

    ToolPart(String id, int cost, StatType statType) {
        this.id = id;
        this.cost = cost;
        this.statType = statType;
    }

    public String id() {
        return id;
    }

    public int cost() {
        return cost;
    }

    public StatType statType() {
        return statType;
    }

    /** Parts that go into tools (everything but the repair kit). */
    public boolean isToolPart() {
        return this != REPAIR_KIT;
    }

    public boolean accepts(ToolMaterial material) {
        return switch (statType) {
            case HEAD -> material.head() != null;
            case HANDLE -> material.handle() != null;
            case BINDING -> true;
        };
    }
}
