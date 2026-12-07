package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.smeltery.SmelteryMenu;
import com.reconstructiontools.tables.CraftingStationMenu;
import com.reconstructiontools.tables.PartBuilderMenu;
import com.reconstructiontools.tables.TinkerStationMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ReconstructionTools.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SmelteryMenu>> SMELTERY = MENUS.register("smeltery", () -> IMenuTypeExtension.create(SmelteryMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<CraftingStationMenu>> CRAFTING_STATION = MENUS.register("crafting_station", () -> IMenuTypeExtension.create(CraftingStationMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<PartBuilderMenu>> PART_BUILDER = MENUS.register("part_builder", () -> IMenuTypeExtension.create(PartBuilderMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<TinkerStationMenu>> TINKER_STATION = MENUS.register("tinker_station", () -> IMenuTypeExtension.create(TinkerStationMenu::new));

    private ModMenus() {
    }
}
