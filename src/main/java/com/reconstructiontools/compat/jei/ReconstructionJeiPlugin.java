package com.reconstructiontools.compat.jei;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.recipe.AlloyRecipe;
import com.reconstructiontools.recipe.CastingRecipe;
import com.reconstructiontools.recipe.CastingTableRecipe;
import com.reconstructiontools.recipe.MeltingRecipe;
import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.registry.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;

@JeiPlugin
public class ReconstructionJeiPlugin implements IModPlugin {
    public static final RecipeType<MeltingRecipe> MELTING = RecipeType.create(ReconstructionTools.MOD_ID, "melting", MeltingRecipe.class);
    public static final RecipeType<CastingTableRecipe> CASTING_TABLE = RecipeType.create(ReconstructionTools.MOD_ID, "casting_table", CastingTableRecipe.class);
    public static final RecipeType<CastingRecipe> CASTING_BASIN = RecipeType.create(ReconstructionTools.MOD_ID, "casting_basin", CastingRecipe.class);
    public static final RecipeType<AlloyRecipe> ALLOY = RecipeType.create(ReconstructionTools.MOD_ID, "alloy", AlloyRecipe.class);
    public static final RecipeType<ToolJeiRecipes.PartRecipe> PART_BUILDER = RecipeType.create(ReconstructionTools.MOD_ID, "part_builder", ToolJeiRecipes.PartRecipe.class);
    public static final RecipeType<ToolJeiRecipes.ToolRecipe> TOOL_BUILDING = RecipeType.create(ReconstructionTools.MOD_ID, "tool_building", ToolJeiRecipes.ToolRecipe.class);
    public static final RecipeType<ToolJeiRecipes.ModifierRecipe> MODIFIERS = RecipeType.create(ReconstructionTools.MOD_ID, "modifiers", ToolJeiRecipes.ModifierRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return ReconstructionTools.id("jei");
    }

    @Override
    public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration registration) {
        mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<net.minecraft.world.item.ItemStack> material = new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(net.minecraft.world.item.ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return stack.get(com.reconstructiontools.registry.ModComponents.MATERIAL.get());
            }

            @Override
            public String getLegacyStringSubtypeInfo(net.minecraft.world.item.ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                String value = stack.get(com.reconstructiontools.registry.ModComponents.MATERIAL.get());
                return value == null ? "" : value;
            }
        };
        for (com.reconstructiontools.tools.ToolPart part : com.reconstructiontools.tools.ToolPart.values()) {
            registration.registerSubtypeInterpreter(ModItems.part(part), material);
        }
        mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<net.minecraft.world.item.ItemStack> tool = new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(net.minecraft.world.item.ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                com.reconstructiontools.tools.ToolData data = stack.get(com.reconstructiontools.registry.ModComponents.TOOL_DATA.get());
                return data == null || context == mezz.jei.api.ingredients.subtypes.UidContext.Recipe ? null : data.materials();
            }

            @Override
            public String getLegacyStringSubtypeInfo(net.minecraft.world.item.ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                Object data = getSubtypeData(stack, context);
                return data == null ? "" : data.toString();
            }
        };
        for (var item : ModItems.tools()) {
            registration.registerSubtypeInterpreter(item.get(), tool);
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new MeltingCategory(gui),
                new CastingTableCategory(gui),
                new CastingCategory(gui, true),
                new AlloyCategory(gui),
                new PartBuilderCategory(gui),
                new ToolBuildingCategory(gui),
                new ModifierCategory(gui)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();
        registration.addRecipes(MELTING, values(manager.getAllRecipesFor(ModRecipes.MELTING.get())));
        List<CastingRecipe> casting = values(manager.getAllRecipesFor(ModRecipes.CASTING.get()));
        List<CastingTableRecipe> table = new java.util.ArrayList<>(values(manager.getAllRecipesFor(ModRecipes.CASTING_TABLE.get())));
        casting.stream().filter(recipe -> !recipe.basin()).forEach(recipe -> table.add(new CastingTableRecipe(net.minecraft.world.item.ItemStack.EMPTY, false, List.of(new CastingTableRecipe.FluidInput(recipe.fluid(), recipe.amount())), recipe.result(), recipe.coolingTime())));
        registration.addRecipes(CASTING_TABLE, table);
        registration.addRecipes(CASTING_BASIN, casting.stream().filter(CastingRecipe::basin).toList());
        registration.addRecipes(ALLOY, values(manager.getAllRecipesFor(ModRecipes.ALLOY.get())));
        var registries = Minecraft.getInstance().level.registryAccess();
        registration.addRecipes(PART_BUILDER, ToolJeiRecipes.parts());
        registration.addRecipes(TOOL_BUILDING, ToolJeiRecipes.tools(registries));
        registration.addRecipes(MODIFIERS, ToolJeiRecipes.modifiers(registries));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.SMELTERY_CONTROLLER.get(), MELTING, ALLOY);
        registration.addRecipeCatalyst(ModItems.CASTING_TABLE.get(), CASTING_TABLE);
        registration.addRecipeCatalyst(ModItems.CASTING_BASIN.get(), CASTING_BASIN);
        registration.addRecipeCatalyst(ModItems.PART_BUILDER.get(), PART_BUILDER);
        registration.addRecipeCatalyst(ModItems.TINKER_STATION.get(), TOOL_BUILDING, MODIFIERS);
    }

    private static <T extends Recipe<?>> List<T> values(List<RecipeHolder<T>> holders) {
        return holders.stream().map(RecipeHolder::value).toList();
    }
}
