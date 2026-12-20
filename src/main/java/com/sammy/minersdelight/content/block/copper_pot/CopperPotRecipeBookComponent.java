package com.sammy.minersdelight.content.block.copper_pot;

import com.sammy.minersdelight.content.data.*;
import com.sammy.minersdelight.mixin.client.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.recipebook.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.util.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import vectorwing.farmersdelight.*;
import vectorwing.farmersdelight.client.recipebook.*;
import vectorwing.farmersdelight.common.crafting.*;
import vectorwing.farmersdelight.common.tag.*;
import vectorwing.farmersdelight.common.utility.*;

import javax.annotation.*;
import java.util.*;

public class CopperPotRecipeBookComponent extends RecipeBookComponent
{
	private static final int GHOST_CYCLE_TICKS = 30;
	private static final Map<RecipeBookMenu<?, ?>, RecipeBookCategories> SELECTED_CATEGORIES = new WeakHashMap<>();
	private Map<ExtraCodecs.TagOrElementLocation, Boolean> recipeExclusions = Map.of();
	private int recipeTagVersion = -1;
	private boolean rotatingGhostServing;
	@Nullable
	private GhostRecipe.GhostIngredient optionalGhostContainer;
	private int optionalGhostContainerIndex;

	protected static final WidgetSprites RECIPE_BOOK_BUTTONS = new WidgetSprites(
			ResourceLocation.fromNamespaceAndPath(FarmersDelight.MODID, "recipe_book/cooking_pot_enabled"),
			ResourceLocation.fromNamespaceAndPath(FarmersDelight.MODID, "recipe_book/cooking_pot_disabled"),
			ResourceLocation.fromNamespaceAndPath(FarmersDelight.MODID, "recipe_book/cooking_pot_enabled_highlighted"),
			ResourceLocation.fromNamespaceAndPath(FarmersDelight.MODID, "recipe_book/cooking_pot_disabled_highlighted"));

	@Override
	protected void initFilterButtonTextures() {
		this.filterButton.initTextureValues(RECIPE_BOOK_BUTTONS);
	}

	@Override
	public void tick() {
		super.tick();
		Map<ExtraCodecs.TagOrElementLocation, Boolean> exclusions = MDDataMaps.getCopperPotRecipeExclusions();
		int tagVersion = MDDataMaps.getCopperPotRecipeTagVersion();
		if (recipeExclusions != exclusions || recipeTagVersion != tagVersion) {
			recipeExclusions = exclusions;
			recipeTagVersion = tagVersion;
			if (ghostRecipe.getRecipe() != null && !MDDataMaps.isCopperPotRecipeAllowed(ghostRecipe.getRecipe(), this.minecraft.level.registryAccess())) {
				ghostRecipe.clear();
			}
			recipesUpdated();
		}
	}

	public void hide() {
		this.setVisible(false);
	}

	@Override
	@Nonnull
	protected Component getRecipeFilterName() {
		return TextUtils.container("recipe_book.cookable");
	}

	public void renderGhostRecipe(GuiGraphics graphics, int leftPos, int topPos, boolean offset, float partialTick, boolean paused, int displayedIndex) {
		GhostRecipeAccessor ghostRecipeAccessor = (GhostRecipeAccessor) this.ghostRecipe;
		float time = ghostRecipeAccessor.minersdelight$getTime();
		if (this.rotatingGhostServing && this.ghostRecipe.getRecipe() != null) {
			if (!paused && displayedIndex == CopperPotServingDisplay.getGlobalIndex()) {
				// Avoid losing precision while keeping both variants in sync.
				long millis = Util.getMillis() % (CopperPotServingDisplay.CYCLE_MILLIS * 4096L);
				ghostRecipeAccessor.minersdelight$setTime(millis * (float) GHOST_CYCLE_TICKS / CopperPotServingDisplay.CYCLE_MILLIS);
			} else if (Mth.floor(time / GHOST_CYCLE_TICKS) % 2 != displayedIndex) {
				ghostRecipeAccessor.minersdelight$setTime(time + GHOST_CYCLE_TICKS);
			}
			if (this.optionalGhostContainer != null) {
				List<GhostRecipe.GhostIngredient> ingredients = ghostRecipeAccessor.minersdelight$getIngredients();
				if (displayedIndex != this.optionalGhostContainerIndex) {
					ingredients.remove(this.optionalGhostContainer);
				} else if (!ingredients.contains(this.optionalGhostContainer)) {
					ingredients.add(this.optionalGhostContainer);
				}
			}
			super.renderGhostRecipe(graphics, leftPos, topPos, offset, 0F);
			return;
		}
		super.renderGhostRecipe(graphics, leftPos, topPos, offset, paused ? 0F : partialTick);
	}

	public static void setSelectedCategory(RecipeBookMenu<?, ?> menu, RecipeBookCategories category) {
		SELECTED_CATEGORIES.put(menu, category);
	}

	public static boolean isSearchCategory(RecipeBookMenu<?, ?> menu) {
		return SELECTED_CATEGORIES.get(menu) == RecipeCategories.COOKING_SEARCH;
	}

	private static boolean shouldRotateServingVariants(RecipeBookMenu<?, ?> menu, ItemStack fullServings, ItemStack cupStack) {
		RecipeBookCategories selectedCategory = SELECTED_CATEGORIES.get(menu);
		return !fullServings.isEmpty() && (isSearchCategory(menu)
				|| selectedCategory == RecipeCategories.COOKING_DRINKS
				&& fullServings.is(ModTags.Items.DRINKS)
				&& cupStack.is(ModTags.Items.DRINKS));
	}

	public static ItemStack getDisplayedResult(RecipeBookMenu<?, ?> menu, CookingPotRecipe recipe, ItemStack resultStack, int displayedIndex) {
		ItemStack cupStack = CupConversionDataMap.getCupVariant(resultStack).orElse(ItemStack.EMPTY);
		if (cupStack.isEmpty()) {
			return resultStack;
		}
		ItemStack fullServings = CopperPotBlockEntity.getRecipeFullServings(recipe, cupStack);
		return useCupVariant(menu, fullServings, cupStack, displayedIndex) ? cupStack : fullServings;
	}

	private static boolean useCupVariant(RecipeBookMenu<?, ?> menu, ItemStack fullServings, ItemStack cupStack, int displayedIndex) {
		if (shouldRotateServingVariants(menu, fullServings, cupStack)) {
			return displayedIndex == 0;
		}
		return fullServings.isEmpty() || SELECTED_CATEGORIES.get(menu) == RecipeCategories.COOKING_DRINKS;
	}

	@Override
	public void setupGhostRecipe(RecipeHolder<?> recipe, List<Slot> slots) {
		if (!MDDataMaps.isCopperPotRecipeAllowed(recipe, this.minecraft.level.registryAccess())) {
			this.ghostRecipe.clear();
			return;
		}
		ItemStack resultStack = recipe.value().getResultItem(this.minecraft.level.registryAccess());
		ItemStack cupStack = ItemStack.EMPTY;
		ItemStack containerStack = ItemStack.EMPTY;
		this.rotatingGhostServing = false;
		this.optionalGhostContainer = null;
		if (recipe.value() instanceof CookingPotRecipe cookingRecipe) {
			cupStack = CupConversionDataMap.getCupVariant(resultStack).orElse(ItemStack.EMPTY);
			if (cupStack.isEmpty()) {
				containerStack = CopperPotBlockEntity.getRecipeOutputContainer(cookingRecipe, resultStack);
			} else {
				ItemStack fullServings = CopperPotBlockEntity.getRecipeFullServings(cookingRecipe, cupStack);
				this.rotatingGhostServing = shouldRotateServingVariants(this.menu, fullServings, cupStack);
				if (useCupVariant(this.menu, fullServings, cupStack, 1)) {
					resultStack = cupStack;
					containerStack = CopperPotBlockEntity.getServingContainer(cupStack.copyWithCount(1));
				} else {
					resultStack = fullServings;
					containerStack = CopperPotBlockEntity.getRecipeFullServingContainer(cookingRecipe, fullServings.copyWithCount(1));
				}
			}
		}
		this.ghostRecipe.setRecipe(recipe);
		if (slots.get(CopperPotBlockEntity.MEAL_DISPLAY_SLOT).getItem().isEmpty()) {
			Ingredient resultIngredient = this.rotatingGhostServing ? Ingredient.of(cupStack, resultStack) : Ingredient.of(resultStack);
			this.ghostRecipe.addIngredient(resultIngredient, (slots.get(CopperPotBlockEntity.MEAL_DISPLAY_SLOT)).x, (slots.get(CopperPotBlockEntity.MEAL_DISPLAY_SLOT)).y);
		}

		Slot containerSlot = slots.get(CopperPotBlockEntity.CONTAINER_SLOT);
		if (this.rotatingGhostServing) {
			ItemStack cupContainer = CopperPotBlockEntity.getServingContainer(cupStack.copyWithCount(1));
			if (!cupContainer.isEmpty() && !containerStack.isEmpty()) {
				this.ghostRecipe.addIngredient(Ingredient.of(cupContainer, containerStack), containerSlot.x, containerSlot.y);
			} else if (!cupContainer.isEmpty() || !containerStack.isEmpty()) {
				this.optionalGhostContainerIndex = cupContainer.isEmpty() ? 1 : 0;
				Ingredient ingredient = Ingredient.of(cupContainer.isEmpty() ? containerStack : cupContainer);
				this.optionalGhostContainer = this.ghostRecipe.new GhostIngredient(ingredient, containerSlot.x, containerSlot.y);
			}
		} else if (!containerStack.isEmpty()) {
			this.ghostRecipe.addIngredient(Ingredient.of(containerStack), containerSlot.x, containerSlot.y);
		}

		this.placeRecipe(this.menu.getGridWidth(), this.menu.getGridHeight(), this.menu.getResultSlotIndex(), recipe, recipe.value().getIngredients().iterator(), 0);
	}
}