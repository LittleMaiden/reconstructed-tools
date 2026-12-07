package com.reconstructiontools.compat.jei;

import com.reconstructiontools.recipe.AlloyRecipe;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

public class AlloyCategory implements IRecipeCategory<AlloyRecipe> {
    private static final int COLUMNS = 6;
    private final IDrawable icon;

    public AlloyCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.SMELTERY_TANK.get());
    }

    @Override
    public RecipeType<AlloyRecipe> getRecipeType() {
        return ReconstructionJeiPlugin.ALLOY;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.reconstructiontools.alloy");
    }

    @Override
    public int getWidth() {
        return 168;
    }

    @Override
    public int getHeight() {
        return 58;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    private static List<Fluid> fluids(String id) {
        List<Fluid> result = new ArrayList<>();
        if (id.startsWith("#")) {
            ResourceLocation location = ResourceLocation.tryParse(id.substring(1));
            if (location != null) {
                BuiltInRegistries.FLUID.getTag(TagKey.create(Registries.FLUID, location))
                        .ifPresent(tag -> tag.forEach(holder -> result.add(holder.value())));
            }
        } else {
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location != null) {
                BuiltInRegistries.FLUID.getOptional(location).ifPresent(result::add);
            }
        }
        return result;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AlloyRecipe recipe, IFocusGroup focuses) {
        List<AlloyRecipe.Input> inputs = recipe.inputs();
        for (int i = 0; i < inputs.size() && i < COLUMNS * 3; i++) {
            AlloyRecipe.Input input = inputs.get(i);
            IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, 1 + (i % COLUMNS) * 18, 1 + (i / COLUMNS) * 18)
                    .setStandardSlotBackground()
                    .setFluidRenderer(input.amount(), false, 16, 16);
            for (Fluid fluid : fluids(input.fluid())) {
                slot.addFluidStack(fluid, input.amount());
            }
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 148, 19)
                .setStandardSlotBackground()
                .setFluidRenderer(recipe.amount(), false, 16, 16)
                .addFluidStack(recipe.output(), recipe.amount());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, AlloyRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow(116, 18);
    }

    @Override
    public void draw(AlloyRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        if (recipe.heat() > 0) {
            graphics.drawString(Minecraft.getInstance().font, Component.translatable("jei.reconstructiontools.heat", recipe.heat()), 112, 46, 0xFF404040, false);
        }
    }
}
