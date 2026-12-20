package com.sammy.minersdelight.content.block.copper_pot;

import com.mojang.serialization.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.network.*;
import net.minecraft.network.codec.*;
import net.minecraft.world.item.crafting.*;
import vectorwing.farmersdelight.common.crafting.*;

public class CopperPotCookingRecipe extends CookingPotRecipe {
	public CopperPotCookingRecipe(CookingPotRecipe recipe) {
		super(recipe.getGroup(), recipe.getRecipeBookTab(), recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY),
				recipe.getContainerOverride(), recipe.getExperience(), recipe.getCookTime());
	}

	@Override
	public RecipeType<?> getType() {
		return MDRecipeTypes.COPPER_POT_COOKING.get();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return MDRecipeSerializers.COPPER_POT_COOKING.get();
	}

	public static class Serializer implements RecipeSerializer<CopperPotCookingRecipe> {
		private static final MapCodec<CopperPotCookingRecipe> CODEC = new CookingPotRecipe.Serializer().codec()
				.xmap(CopperPotCookingRecipe::new, recipe -> recipe);
		private static final StreamCodec<RegistryFriendlyByteBuf, CopperPotCookingRecipe> STREAM_CODEC = CookingPotRecipe.Serializer.STREAM_CODEC
				.map(CopperPotCookingRecipe::new, recipe -> recipe);

		@Override
		public MapCodec<CopperPotCookingRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, CopperPotCookingRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}