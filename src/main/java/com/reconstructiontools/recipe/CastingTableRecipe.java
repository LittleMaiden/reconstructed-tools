package com.reconstructiontools.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.MapCodec;
import com.reconstructiontools.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Casting table recipe with an optional cast item.
 * <pre>
 * {
 *   "type": "reconstructiontools:casting_table",
 *   "cast": "mod_id:item",          // optional, no cast = empty table
 *   "consum": "true",               // optional, consume the cast when done (default false)
 *   "input": [{ "fluid": "reconstructiontools:molten_iron", "amount": 90 }],
 *   "output": "mod_id:item",
 *   "cooling_time": 60              // optional, ticks
 * }
 * </pre>
 * Each entry in {@code input} is an accepted fluid; the table fills with one of them.
 */
public record CastingTableRecipe(ItemStack cast, boolean consume, List<FluidInput> input, ItemStack output, int coolingTime) implements Recipe<SingleRecipeInput> {
    public record FluidInput(Fluid fluid, int amount) {
        public static final Codec<FluidInput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                CastingRecipe.FLUID.fieldOf("fluid").forGetter(FluidInput::fluid),
                CastingRecipe.NUMBER.optionalFieldOf("amount", 144).forGetter(FluidInput::amount)
        ).apply(instance, FluidInput::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, FluidInput> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.FLUID), FluidInput::fluid,
                ByteBufCodecs.VAR_INT, FluidInput::amount,
                FluidInput::new
        );
    }

    private static final Codec<Boolean> FLAG = Codec.either(
            Codec.BOOL,
            Codec.STRING.comapFlatMap(value -> switch (value.trim().toLowerCase(Locale.ROOT)) {
                case "true", "yes" -> DataResult.success(true);
                case "false", "no" -> DataResult.success(false);
                default -> DataResult.error(() -> "Expected true or false: " + value);
            }, String::valueOf)
    ).xmap(either -> either.map(value -> value, value -> value), Either::left);

    public static final MapCodec<CastingTableRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CastingRecipe.RESULT.optionalFieldOf("cast", ItemStack.EMPTY).forGetter(CastingTableRecipe::cast),
            FLAG.optionalFieldOf("consum", false).forGetter(CastingTableRecipe::consume),
            FluidInput.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("input").forGetter(CastingTableRecipe::input),
            CastingRecipe.RESULT.fieldOf("output").forGetter(CastingTableRecipe::output),
            CastingRecipe.NUMBER.optionalFieldOf("cooling_time", 0).forGetter(CastingTableRecipe::coolingTime)
    ).apply(instance, CastingTableRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastingTableRecipe> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, CastingTableRecipe::cast,
            ByteBufCodecs.BOOL, CastingTableRecipe::consume,
            FluidInput.STREAM_CODEC.apply(ByteBufCodecs.list()), CastingTableRecipe::input,
            ItemStack.STREAM_CODEC, CastingTableRecipe::output,
            ByteBufCodecs.VAR_INT, CastingTableRecipe::coolingTime,
            CastingTableRecipe::new
    );

    public boolean hasCast() {
        return !cast.isEmpty();
    }

    public boolean matchesCast(ItemStack stack) {
        return cast.isEmpty() ? stack.isEmpty() : !stack.isEmpty() && stack.is(cast.getItem());
    }

    /** Amount of the given fluid this recipe needs, or 0 if the fluid is not accepted. */
    public int amountFor(FluidStack stack) {
        for (FluidInput entry : input) {
            if (stack.is(entry.fluid())) {
                return Math.max(1, entry.amount());
            }
        }
        return 0;
    }

    @Nullable
    public static CastingTableRecipe find(@Nullable Level level, ItemStack cast, FluidStack stack) {
        if (level == null || stack.isEmpty()) {
            return null;
        }
        for (RecipeHolder<CastingTableRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CASTING_TABLE.get())) {
            CastingTableRecipe recipe = holder.value();
            if (recipe.matchesCast(cast) && recipe.amountFor(stack) > 0) {
                return recipe;
            }
        }
        return null;
    }

    /** True if the item is used as a cast by any casting table recipe. */
    public static boolean isCast(@Nullable Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<CastingTableRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CASTING_TABLE.get())) {
            if (holder.value().hasCast() && holder.value().matchesCast(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return output;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CASTING_TABLE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.CASTING_TABLE.get();
    }

    public static class Serializer implements RecipeSerializer<CastingTableRecipe> {
        @Override
        public MapCodec<CastingTableRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CastingTableRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
