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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public record CastingRecipe(boolean basin, Fluid fluid, int amount, ItemStack result, int coolingTime) implements Recipe<SingleRecipeInput> {
    private static final Codec<Boolean> CAST = Codec.STRING.comapFlatMap(value -> switch (value.trim().toLowerCase(Locale.ROOT)) {
        case "basin" -> DataResult.success(true);
        case "table" -> DataResult.success(false);
        default -> DataResult.error(() -> "Cast must be table or basin: " + value);
    }, basin -> basin ? "basin" : "table");

    static final Codec<Integer> NUMBER = Codec.either(
            Codec.INT,
            Codec.STRING.comapFlatMap(CastingRecipe::parseNumber, String::valueOf)
    ).xmap(either -> either.map(value -> value, value -> value), Either::left);

    static final Codec<Fluid> FLUID = BuiltInRegistries.FLUID.byNameCodec().validate(fluid ->
            fluid == Fluids.EMPTY ? DataResult.error(() -> "Fluid cannot be empty") : DataResult.success(fluid));

    static final Codec<ItemStack> RESULT = Codec.either(
            Codec.STRING.comapFlatMap(CastingRecipe::parseItem, stack -> ""),
            ItemStack.CODEC
    ).xmap(either -> either.map(stack -> stack, stack -> stack), Either::right);

    public static final MapCodec<CastingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CAST.optionalFieldOf("cast", false).forGetter(CastingRecipe::basin),
            FLUID.fieldOf("fluid").forGetter(CastingRecipe::fluid),
            NUMBER.optionalFieldOf("amount", 1000).forGetter(CastingRecipe::amount),
            RESULT.fieldOf("result").forGetter(CastingRecipe::result),
            NUMBER.optionalFieldOf("cooling_time", 0).forGetter(CastingRecipe::coolingTime)
    ).apply(instance, CastingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CastingRecipe::basin,
            ByteBufCodecs.registry(Registries.FLUID), CastingRecipe::fluid,
            ByteBufCodecs.VAR_INT, CastingRecipe::amount,
            ItemStack.STREAM_CODEC, CastingRecipe::result,
            ByteBufCodecs.VAR_INT, CastingRecipe::coolingTime,
            CastingRecipe::new
    );

    private static DataResult<ItemStack> parseItem(String value) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            return DataResult.error(() -> "Invalid item: " + value);
        }
        return BuiltInRegistries.ITEM.getOptional(id)
                .map(item -> DataResult.success(new ItemStack(item)))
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

    @Nullable
    public static CastingRecipe find(@Nullable Level level, FluidStack stack, boolean basin) {
        if (level == null || stack.isEmpty()) {
            return null;
        }
        for (RecipeHolder<CastingRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CASTING.get())) {
            CastingRecipe recipe = holder.value();
            if (recipe.basin == basin && stack.is(recipe.fluid)) {
                return recipe;
            }
        }
        return null;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CASTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.CASTING.get();
    }

    public static class Serializer implements RecipeSerializer<CastingRecipe> {
        @Override
        public MapCodec<CastingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
