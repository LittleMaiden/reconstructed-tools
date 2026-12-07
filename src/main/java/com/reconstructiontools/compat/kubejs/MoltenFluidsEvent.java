package com.reconstructiontools.compat.kubejs;

import com.reconstructiontools.fluid.CustomFluids;
import dev.latvian.mods.kubejs.event.KubeStartupEvent;

public class MoltenFluidsEvent implements KubeStartupEvent {
    public void create(String name, String thickness, Object color) {
        CustomFluids.define(name, thickness, color);
    }

    public void create(String name, String thickness) {
        CustomFluids.define(name, thickness, 0xFFFFFF);
    }

    public void create(String name) {
        CustomFluids.define(name, "thin", 0xFFFFFF);
    }
}
