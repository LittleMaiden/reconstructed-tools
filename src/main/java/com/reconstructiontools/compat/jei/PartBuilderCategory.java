package com.reconstructiontools.compat.jei;

import com.reconstructiontools.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class PartBuilderCategory implements IRecipeCategory<ToolJeiRecipes.PartRecipe> {
    private final IDrawable icon;

    public PartBuilderCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.PART_BUILDER.get());
    }

    @Override
    public RecipeType<ToolJeiRecipes.PartRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.PART_BUILDER;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.reconstructiontools.part_builder");
    }

    @Override
    public int getWidth() {
        return 120;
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
    public void setRecipe(IRecipeLayoutBuilder builder, ToolJeiRecipes.PartRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 5)
                .setStandardSlotBackground()
                .addItemStack(new ItemStack(ModItems.PATTERN.get()));
        builder.addSlot(RecipeIngredientRole.INPUT, 29, 5)
                .setStandardSlotBackground()
                .addItemStacks(recipe.inputs());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 5)
                .setStandardSlotBackground()
                .addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ToolJeiRecipes.PartRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow(57, 4);
    }

    @Override
    public void draw(ToolJeiRecipes.PartRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.drawString(Minecraft.getInstance().font, Component.translatable("jei.reconstructiontools.part_cost", recipe.part().cost()), 5, 28, 0xFF404040, false);
    }
}
