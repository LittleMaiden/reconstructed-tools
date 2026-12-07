package com.reconstructiontools.compat.jei;

import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.tools.Modifiers;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class ModifierCategory implements IRecipeCategory<ToolJeiRecipes.ModifierRecipe> {
    private final IDrawable icon;

    public ModifierCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.SILKY_CLOTH.get());
    }

    @Override
    public RecipeType<ToolJeiRecipes.ModifierRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.MODIFIERS;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.reconstructiontools.modifiers");
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 64;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ToolJeiRecipes.ModifierRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 1, 1)
                .setStandardSlotBackground()
                .addItemStacks(recipe.tools());
        for (int i = 0; i < recipe.inputs().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1 + (i + 1) * 18, 1)
                    .setStandardSlotBackground()
                    .addItemStacks(recipe.inputs().get(i));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ToolJeiRecipes.ModifierRecipe recipe, IFocusGroup focuses) {
    }

    @Override
    public void draw(ToolJeiRecipes.ModifierRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        Modifiers.Modifier modifier = Modifiers.ALL.get(recipe.modifier());
        MutableComponent name = Component.translatable("modifier.reconstructiontools." + recipe.modifier());
        if (recipe.level() > 0) {
            name.append(" " + recipe.level());
        }
        graphics.drawString(font, name.withStyle(ChatFormatting.DARK_AQUA), 1, 23, 0xFF404040, false);
        int y = 34;
        if (modifier != null) {
            if (recipe.perLevel() > 0) {
                graphics.drawString(font, Component.translatable("jei.reconstructiontools.modifier_amount", recipe.perLevel(), modifier.maxLevel()), 1, y, 0xFF404040, false);
                y += 10;
            }
            String slot = switch (modifier.slot()) {
                case UPGRADE -> "upgrade";
                case ABILITY -> "ability";
                case NONE -> "none";
            };
            graphics.drawString(font, Component.translatable("jei.reconstructiontools.slot." + slot), 1, y, 0xFF404040, false);
        }
    }
}
