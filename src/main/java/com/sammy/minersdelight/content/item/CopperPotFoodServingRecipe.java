package com.sammy.minersdelight.content.item;

import com.sammy.minersdelight.content.block.copper_pot.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;

public class CopperPotFoodServingRecipe extends CustomRecipe {
	public CopperPotFoodServingRecipe(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		ItemStack cookingPotStack = ItemStack.EMPTY;
		ItemStack secondStack = ItemStack.EMPTY;

		for (int index = 0; index < input.size(); ++index) {
			ItemStack selectedStack = input.getItem(index);
			if (!selectedStack.isEmpty()) {
				if (cookingPotStack.isEmpty()) {
					ItemStack mealStack = CopperPotBlockEntity.getMealFromItem(selectedStack);
					if (!mealStack.isEmpty()) {
						cookingPotStack = selectedStack;
						continue;
					}
				}
				if (secondStack.isEmpty()) {
					secondStack = selectedStack;
				} else {
					return false;
				}
			}
		}

		return !cookingPotStack.isEmpty() && !secondStack.isEmpty() && !CopperPotBlockEntity.getServingFromItem(cookingPotStack, secondStack).isEmpty();
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider access) {
		ItemStack cookingPotStack = ItemStack.EMPTY;
		ItemStack containerStack = ItemStack.EMPTY;
		for (int index = 0; index < input.size(); ++index) {
			ItemStack selectedStack = input.getItem(index);
			if (!selectedStack.isEmpty()) {
				if (selectedStack.is(MDItems.COPPER_POT.get())) {
					cookingPotStack = selectedStack;
				} else {
					containerStack = selectedStack;
				}
			}
		}
		return CopperPotBlockEntity.getServingFromItem(cookingPotStack, containerStack);
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		NonNullList<ItemStack> remainders = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		ItemStack containerStack = ItemStack.EMPTY;
		for (int index = 0; index < input.size(); ++index) {
			ItemStack selectedStack = input.getItem(index);
			if (!selectedStack.isEmpty() && !selectedStack.is(MDItems.COPPER_POT.get())) {
				containerStack = selectedStack;
				break;
			}
		}

		for (int index = 0; index < remainders.size(); ++index) {
			ItemStack selectedStack = input.getItem(index);
			if (selectedStack.hasCraftingRemainingItem()) {
				remainders.set(index, selectedStack.getCraftingRemainingItem());
			} else if (selectedStack.is(MDItems.COPPER_POT.get())) {
				ItemStack newCookingPotStack = selectedStack.copy();
				newCookingPotStack.setCount(1);
				CopperPotBlockEntity.takeServingFromItem(newCookingPotStack, containerStack);
				remainders.set(index, newCookingPotStack);
			}
		}

		return remainders;
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width >= 2 && height >= 2;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return MDRecipeSerializers.COPPER_POT_FOOD_SERVING.get();
	}
}