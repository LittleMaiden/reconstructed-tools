package com.reconstructiontools.compat.jei;

import com.reconstructiontools.Config;
import com.reconstructiontools.recipe.CastingTableRecipe;
import com.reconstructiontools.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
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

public class CastingTableCategory implements IRecipeCategory<CastingTableRecipe> {
    private final IDrawable icon;

    public CastingTableCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.CASTING_TABLE.get());
    }

    private int coolTicks(CastingTableRecipe recipe) {
        return recipe.coolingTime() > 0 ? recipe.coolingTime() : Config.COOL_TICKS.get();
    }

    @Override
    public RecipeType<CastingTableRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.CASTING_TABLE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.reconstructiontools.casting_table");
    }

    @Override
    public int getWidth() {
        return 120;
    }

    @Override
    public int getHeight() {
        return 50;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CastingTableRecipe recipe, IFocusGroup focuses) {
        int capacity = recipe.input().stream().mapToInt(CastingTableRecipe.FluidInput::amount).max().orElse(1);
        IRecipeSlotBuilder fluids = builder.addSlot(RecipeIngredientRole.INPUT, 5, 9)
                .setStandardSlotBackground()
                .setFluidRenderer(Math.max(1, capacity), false, 16, 16);
        for (CastingTableRecipe.FluidInput entry : recipe.input()) {
            fluids.addFluidStack(entry.fluid(), entry.amount());
        }
        if (recipe.hasCast()) {
            builder.addSlot(recipe.consume() ? RecipeIngredientRole.INPUT : RecipeIngredientRole.CATALYST, 29, 9)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.cast());
        } else {
            builder.addSlot(RecipeIngredientRole.CATALYST, 29, 9)
                    .addItemStack(new ItemStack(ModItems.CASTING_TABLE.get()));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 85, 9)
                .setStandardSlotBackground()
                .addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CastingTableRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(coolTicks(recipe), 53, 8);
    }

    @Override
    public void draw(CastingTableRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        float seconds = coolTicks(recipe) / 20.0F;
        graphics.drawString(Minecraft.getInstance().font, Component.translatable("jei.reconstructiontools.cooling", String.format("%.1f", seconds)), 5, 30, 0xFF404040, false);
        if (recipe.hasCast()) {
            graphics.drawString(Minecraft.getInstance().font, Component.translatable(recipe.consume() ? "jei.reconstructiontools.cast_consumed" : "jei.reconstructiontools.cast_kept"), 5, 40, 0xFF404040, false);
        }
    }
}
