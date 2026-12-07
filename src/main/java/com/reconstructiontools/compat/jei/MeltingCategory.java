package com.reconstructiontools.compat.jei;

import com.reconstructiontools.Config;
import com.reconstructiontools.recipe.MeltingRecipe;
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
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class MeltingCategory implements IRecipeCategory<MeltingRecipe> {
    private final IDrawable icon;

    public MeltingCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.SMELTERY_CONTROLLER.get());
    }

    static int meltTicks(int fuel) {
        long work = (long) fuel * Config.TICKS_PER_10MB.get() * Config.BASE_HEAT.get() / 10L;
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, work / Math.max(1, Config.LAVA_HEAT.get())));
    }

    @Override
    public RecipeType<MeltingRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.MELTING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.reconstructiontools.melting");
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 46;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeltingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 9)
                .setStandardSlotBackground()
                .addIngredients(recipe.input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 61, 9)
                .setStandardSlotBackground()
                .setFluidRenderer(recipe.amount(), false, 16, 16)
                .addFluidStack(recipe.output(), recipe.amount());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeltingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(meltTicks(recipe.fuel()), 29, 8);
    }

    @Override
    public void draw(MeltingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        int seconds = Math.max(1, Math.round(meltTicks(recipe.fuel()) / 20.0F));
        graphics.drawString(font, Component.translatable("jei.reconstructiontools.heat", recipe.heat()), 84, 2, 0xFF404040, false);
        graphics.drawString(font, Component.translatable("jei.reconstructiontools.fuel", recipe.fuel()), 84, 13, 0xFF404040, false);
        graphics.drawString(font, Component.translatable("jei.reconstructiontools.time", seconds), 84, 24, 0xFF404040, false);
        if (recipe.multiply()) {
            graphics.drawString(font, Component.translatable("jei.reconstructiontools.multiplier", Config.ORE_MULTIPLIER.get(), Config.RAW_ORE_MULTIPLIER.get()), 2, 36, 0xFF8A5A00, false);
        }
    }
}
