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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.Locale;

public record AlloyRecipe(List<Input> inputs, Fluid output, int amount, int heat) implements Recipe<SingleRecipeInput> {
    private static final Codec<Integer> NUMBER = Codec.either(
            Codec.INT,
            Codec.STRING.comapFlatMap(AlloyRecipe::parseNumber, String::valueOf)
    ).xmap(either -> either.map(value -> value, value -> value), Either::left);

    private static final Codec<Fluid> FLUID = BuiltInRegistries.FLUID.byNameCodec().validate(fluid ->
            fluid == Fluids.EMPTY ? DataResult.error(() -> "Fluid cannot be empty") : DataResult.success(fluid));

    public record Input(String fluid, int amount) {
        private static final Codec<String> FLUID_ID = Codec.STRING.validate(value -> {
            String id = value.startsWith("#") ? value.substring(1) : value;
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location == null) {
                return DataResult.error(() -> "Invalid fluid: " + value);
            }
            if (!value.startsWith("#") && !BuiltInRegistries.FLUID.containsKey(location)) {
                return DataResult.error(() -> "Unknown fluid: " + value);
            }
            return DataResult.success(value);
        });

        public static final Codec<Input> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                FLUID_ID.fieldOf("fluid").forGetter(Input::fluid),
                NUMBER.optionalFieldOf("amount", 1000).forGetter(Input::amount)
        ).apply(instance, Input::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, Input> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Input::fluid,
                ByteBufCodecs.VAR_INT, Input::amount,
                Input::new
        );

        public boolean test(FluidStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            if (fluid.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(fluid.substring(1));
                return id != null && stack.is(TagKey.create(Registries.FLUID, id));
            }
            ResourceLocation id = ResourceLocation.tryParse(fluid);
            return id != null && id.equals(BuiltInRegistries.FLUID.getKey(stack.getFluid()));
        }
    }

    public static final MapCodec<AlloyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Input.CODEC.listOf(1, 16).fieldOf("inputs").forGetter(AlloyRecipe::inputs),
            FLUID.fieldOf("output").forGetter(AlloyRecipe::output),
            NUMBER.optionalFieldOf("amount", 1000).forGetter(AlloyRecipe::amount),
            NUMBER.optionalFieldOf("heat_required", 0).forGetter(AlloyRecipe::heat)
    ).apply(instance, AlloyRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM_CODEC = StreamCodec.composite(
            Input.STREAM_CODEC.apply(ByteBufCodecs.list()), AlloyRecipe::inputs,
            ByteBufCodecs.registry(Registries.FLUID), AlloyRecipe::output,
            ByteBufCodecs.VAR_INT, AlloyRecipe::amount,
            ByteBufCodecs.VAR_INT, AlloyRecipe::heat,
            AlloyRecipe::new
    );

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
    public boolean matches(SingleRecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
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
        return ModRecipes.ALLOY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ALLOY.get();
    }

    public static class Serializer implements RecipeSerializer<AlloyRecipe> {
        @Override
        public MapCodec<AlloyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
