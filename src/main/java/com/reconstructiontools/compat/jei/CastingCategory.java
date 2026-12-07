package com.reconstructiontools.compat.jei;

import com.reconstructiontools.Config;
import com.reconstructiontools.recipe.CastingRecipe;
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

public class CastingCategory implements IRecipeCategory<CastingRecipe> {
    private final boolean basin;
    private final IDrawable icon;

    public CastingCategory(IGuiHelper gui, boolean basin) {
        this.basin = basin;
        this.icon = gui.createDrawableItemLike(basin ? ModItems.CASTING_BASIN.get() : ModItems.CASTING_TABLE.get());
    }

    private int coolTicks(CastingRecipe recipe) {
        return recipe.coolingTime() > 0 ? recipe.coolingTime() : Config.COOL_TICKS.get();
    }

    @Override
    public RecipeType<CastingRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.CASTING_BASIN;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(basin ? "jei.reconstructiontools.casting_basin" : "jei.reconstructiontools.casting_table");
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
    public void setRecipe(IRecipeLayoutBuilder builder, CastingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 9)
                .setStandardSlotBackground()
                .setFluidRenderer(recipe.amount(), false, 16, 16)
                .addFluidStack(recipe.fluid(), recipe.amount());
        builder.addSlot(RecipeIngredientRole.CATALYST, 29, 9)
                .addItemStack(new ItemStack(basin ? ModItems.CASTING_BASIN.get() : ModItems.CASTING_TABLE.get()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 85, 9)
                .setStandardSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CastingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(coolTicks(recipe), 53, 8);
    }

    @Override
    public void draw(CastingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        float seconds = coolTicks(recipe) / 20.0F;
        graphics.drawString(Minecraft.getInstance().font, Component.translatable("jei.reconstructiontools.cooling", String.format("%.1f", seconds)), 5, 30, 0xFF404040, false);
    }
}
