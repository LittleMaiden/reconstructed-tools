package com.reconstructiontools.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;

public class ReconstructionToolsKubeJSPlugin implements KubeJSPlugin {
    public static final EventGroup GROUP = EventGroup.of("ReconstructionEvents");
    public static final EventHandler FLUIDS = GROUP.startup("fluids", () -> MoltenFluidsEvent.class);

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(GROUP);
    }
}
