package com.sammy.minersdelight.setup;

import com.sammy.minersdelight.*;
import com.sammy.minersdelight.content.block.copper_pot.*;
import com.sammy.minersdelight.content.item.*;
import net.minecraft.core.registries.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.registries.*;

public class MDRecipeSerializers {
	public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MinersDelightMod.MODID);
	public static final DeferredHolder<RecipeSerializer<?>, CopperPotCookingRecipe.Serializer> COPPER_POT_COOKING =
			RECIPE_SERIALIZERS.register("copper_pot_cooking", CopperPotCookingRecipe.Serializer::new);

	public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<CopperPotFoodServingRecipe>> COPPER_POT_FOOD_SERVING =
			RECIPE_SERIALIZERS.register("copper_pot_food_serving", () -> new SimpleCraftingRecipeSerializer<>(CopperPotFoodServingRecipe::new));
}