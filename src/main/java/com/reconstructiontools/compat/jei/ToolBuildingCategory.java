package com.reconstructiontools.compat.jei;

import com.reconstructiontools.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;

public class ToolBuildingCategory implements IRecipeCategory<ToolJeiRecipes.ToolRecipe> {
    private final IDrawable icon;

    public ToolBuildingCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.TINKER_STATION.get());
    }

    @Override
    public RecipeType<ToolJeiRecipes.ToolRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.TOOL_BUILDING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.reconstructiontools.tool_building");
    }

    @Override
    public int getWidth() {
        return 130;
    }

    @Override
    public int getHeight() {
        return 40;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ToolJeiRecipes.ToolRecipe recipe, IFocusGroup focuses) {
        int count = recipe.parts().size();
        for (int i = 0; i < count; i++) {
            int x = 1 + (i % 2) * 18;
            int y = 1 + (i / 2) * 18;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.parts().get(i));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 80, 10)
                .setOutputSlotBackground()
                .addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ToolJeiRecipes.ToolRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow(46, 10);
    }
}
