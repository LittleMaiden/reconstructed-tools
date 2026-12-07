package com.reconstructiontools.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.reconstructiontools.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Locale;

public record MeltingRecipe(Ingredient input, int heat, int fuel, Fluid output, int amount, boolean multiply) implements Recipe<SingleRecipeInput> {
    private static final Codec<Ingredient> INGREDIENT = Codec.either(
            Codec.STRING.comapFlatMap(MeltingRecipe::parseIngredient, ingredient -> ""),
            Ingredient.CODEC_NONEMPTY
    ).xmap(either -> either.map(ingredient -> ingredient, ingredient -> ingredient), Either::right);

    private static final Codec<Integer> NUMBER = Codec.either(
            Codec.INT,
            Codec.STRING.comapFlatMap(MeltingRecipe::parseNumber, String::valueOf)
    ).xmap(either -> either.map(value -> value, value -> value), Either::left);

    private static final Codec<Fluid> FLUID = BuiltInRegistries.FLUID.byNameCodec().validate(fluid ->
            fluid == Fluids.EMPTY ? DataResult.error(() -> "Output fluid cannot be empty") : DataResult.success(fluid));

    public static final MapCodec<MeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            INGREDIENT.fieldOf("input").forGetter(MeltingRecipe::input),
            NUMBER.optionalFieldOf("heat_required", 0).forGetter(MeltingRecipe::heat),
            NUMBER.optionalFieldOf("heat_fluid_required", 10).forGetter(MeltingRecipe::fuel),
            FLUID.fieldOf("output").forGetter(MeltingRecipe::output),
            NUMBER.optionalFieldOf("amount", 1000).forGetter(MeltingRecipe::amount),
            Codec.BOOL.optionalFieldOf("ore_multiplier", true).forGetter(MeltingRecipe::multiply)
    ).apply(instance, MeltingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeltingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, MeltingRecipe::input,
            ByteBufCodecs.VAR_INT, MeltingRecipe::heat,
            ByteBufCodecs.VAR_INT, MeltingRecipe::fuel,
            ByteBufCodecs.registry(Registries.FLUID), MeltingRecipe::output,
            ByteBufCodecs.VAR_INT, MeltingRecipe::amount,
            ByteBufCodecs.BOOL, MeltingRecipe::multiply,
            MeltingRecipe::new
    );

    private static DataResult<Ingredient> parseIngredient(String value) {
        boolean tag = value.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? value.substring(1) : value);
        if (id == null) {
            return DataResult.error(() -> "Invalid input: " + value);
        }
        if (tag) {
            return DataResult.success(Ingredient.of(TagKey.create(Registries.ITEM, id)));
        }
        return BuiltInRegistries.ITEM.getOptional(id)
                .map(item -> DataResult.success(Ingredient.of(item)))
                .orElseGet(() -> DataResult.error(() -> "Unknown item: " + value));
    }

    private static DataResult<Integer> parseNumber(String value) {
        String text = value.trim().toLowerCase(Locale.ROOT);
        if (text.endsWith("mb")) {
            text = text.substring(0, text.length() - 2).trim();
        }
        try {
            int number = Integer.parseInt(text);
            return number < 0 ? DataResult.error(() -> "Value cannot be negative: " + value) : DataResult.success(number);
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Invalid number: " + value);
        }
    }

    public FluidStack result() {
        return new FluidStack(output, amount);
    }

    @Override
    public boolean matches(SingleRecipeInput recipeInput, Level level) {
        return input.test(recipeInput.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput recipeInput, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.MELTING.get();
    }

    public static class Serializer implements RecipeSerializer<MeltingRecipe> {
        @Override
        public MapCodec<MeltingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MeltingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
