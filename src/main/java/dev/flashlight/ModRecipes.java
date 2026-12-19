package dev.flashlight;

import dev.flashlight.recipe.FlarrowFromFlaresRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, FlashlightMod.MOD_ID);

    public static final Supplier<RecipeSerializer<FlarrowFromFlaresRecipe>> FLARROW_FROM_FLARES =
            SERIALIZERS.register("flarrow_from_flares", () -> new SimpleCraftingRecipeSerializer<>(FlarrowFromFlaresRecipe::new));

    private ModRecipes() {
    }
}
