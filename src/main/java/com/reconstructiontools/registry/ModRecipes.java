package com.reconstructiontools.registry;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.recipe.AlloyRecipe;
import com.reconstructiontools.recipe.CastingRecipe;
import com.reconstructiontools.recipe.CastingTableRecipe;
import com.reconstructiontools.recipe.MeltingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ReconstructionTools.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ReconstructionTools.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeltingRecipe>> MELTING = TYPES.register("melting", () -> RecipeType.simple(ReconstructionTools.id("melting")));
    public static final DeferredHolder<RecipeSerializer<?>, MeltingRecipe.Serializer> MELTING_SERIALIZER = SERIALIZERS.register("melting", MeltingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CastingRecipe>> CASTING = TYPES.register("casting", () -> RecipeType.simple(ReconstructionTools.id("casting")));
    public static final DeferredHolder<RecipeSerializer<?>, CastingRecipe.Serializer> CASTING_SERIALIZER = SERIALIZERS.register("casting", CastingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CastingTableRecipe>> CASTING_TABLE = TYPES.register("casting_table", () -> RecipeType.simple(ReconstructionTools.id("casting_table")));
    public static final DeferredHolder<RecipeSerializer<?>, CastingTableRecipe.Serializer> CASTING_TABLE_SERIALIZER = SERIALIZERS.register("casting_table", CastingTableRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AlloyRecipe>> ALLOY = TYPES.register("alloy", () -> RecipeType.simple(ReconstructionTools.id("alloy")));
    public static final DeferredHolder<RecipeSerializer<?>, AlloyRecipe.Serializer> ALLOY_SERIALIZER = SERIALIZERS.register("alloy", AlloyRecipe.Serializer::new);

    private ModRecipes() {
    }
}
