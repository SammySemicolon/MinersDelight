package com.sammy.minersdelight.setup;

import com.sammy.minersdelight.*;
import net.minecraft.core.registries.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.registries.*;
import vectorwing.farmersdelight.common.crafting.*;

public class MDRecipeTypes {
	public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MinersDelightMod.MODID);

	public static final DeferredHolder<RecipeType<?>, RecipeType<CookingPotRecipe>> COPPER_POT_COOKING =
			RECIPE_TYPES.register("copper_pot_cooking", () -> new RecipeType<>() {
				@Override
				public String toString() {
					return MinersDelightMod.path("copper_pot_cooking").toString();
				}
			});
}