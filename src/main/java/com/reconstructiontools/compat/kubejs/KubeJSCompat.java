package com.reconstructiontools.compat.kubejs;

import dev.latvian.mods.kubejs.script.ScriptType;

public final class KubeJSCompat {
    private KubeJSCompat() {
    }

    public static void postFluids() {
        ReconstructionToolsKubeJSPlugin.FLUIDS.post(ScriptType.STARTUP, new MoltenFluidsEvent());
    }
}
