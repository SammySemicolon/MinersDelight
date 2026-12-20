package com.sammy.minersdelight.jei;

import com.sammy.minersdelight.*;
import com.sammy.minersdelight.content.block.copper_pot.*;
import com.sammy.minersdelight.content.data.*;
import com.sammy.minersdelight.setup.*;
import mezz.jei.api.constants.*;
import mezz.jei.api.gui.builder.*;
import mezz.jei.api.gui.drawable.*;
import mezz.jei.api.gui.ingredient.*;
import mezz.jei.api.helpers.*;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.*;
import mezz.jei.api.runtime.*;
import net.minecraft.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import vectorwing.farmersdelight.*;
import vectorwing.farmersdelight.common.crafting.*;
import vectorwing.farmersdelight.common.utility.*;

import javax.annotation.*;
import java.util.*;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CopperPotCookingRecipeCategory implements IRecipeCategory<CookingPotRecipe>
{

	public static final ResourceLocation UID = MinersDelightMod.path("copper_pot_cooking");
	private static final String STORED_RESULT_SLOT = "stored_result";
	private static final String CONTAINER_SLOT = "container";
	private static final String SERVING_SLOT = "serving";

	protected final IDrawable heatIndicator;
	protected final IDrawable timeIcon;
	protected final IDrawable expIcon;
	protected final IDrawableAnimated arrow;
	private final Component title;
	private final IDrawable background;
	private final IDrawable icon;
	private final IIngredientManager ingredientManager;
	private final Map<IRecipeSlotView, ResultCycleState> resultCycleStates = new WeakHashMap<>();

	public CopperPotCookingRecipeCategory(IJeiHelpers helpers) {
		IGuiHelper helper = helpers.getGuiHelper();
		this.ingredientManager = helpers.getIngredientManager();
		title = TextUtils.JEI("cooking");
		ResourceLocation backgroundImage = MinersDelightMod.path("textures/gui/copper_pot.png");
		ResourceLocation fdBackgroundImage = ResourceLocation.fromNamespaceAndPath(FarmersDelight.MODID, "textures/gui/cooking_pot.png");
		background = helper.createDrawable(backgroundImage, 29, 16, 116, 56);
		icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(MDItems.COPPER_POT.get()));
		heatIndicator = helper.createDrawable(backgroundImage, 176, 0, 17, 15);
		timeIcon = helper.createDrawable(fdBackgroundImage, 176, 32, 8, 11);
		expIcon = helper.createDrawable(fdBackgroundImage, 176, 43, 9, 9);
		arrow = helper.drawableBuilder(backgroundImage, 176, 15, 24, 17)
				.buildAnimated(CopperPotBlockEntity.getCookTime(200), IDrawableAnimated.StartDirection.LEFT, false);
	}

	@Override
	public RecipeType<CookingPotRecipe> getRecipeType() {
		return JEIPlugin.COPPER_POT_COOKING;
	}

	@Override
	public Component getTitle() {
		return this.title;
	}

	@Override
	public IDrawable getBackground() {
		return this.background;
	}

	@Override
	public IDrawable getIcon() {
		return this.icon;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, CookingPotRecipe recipe, IFocusGroup focusGroup) {
		NonNullList<Ingredient> recipeIngredients = recipe.getIngredients();
		ItemStack recipeResultStack = RecipeUtils.getResultItem(recipe);
		List<ItemStack> storedResultStacks = new ArrayList<>();
		List<ItemStack> containerStacks = new ArrayList<>();
		List<ItemStack> servingStacks = new ArrayList<>();
		Optional<ItemStack> cupVariant = CupConversionDataMap.getCupVariant(recipeResultStack);
		if (cupVariant.isPresent()) {
			ItemStack storedCupStack = cupVariant.get();
			ItemStack cupServing = storedCupStack.copyWithCount(1);
			storedResultStacks.add(storedCupStack);
			servingStacks.add(cupServing);
			containerStacks.add(CopperPotBlockEntity.getServingContainer(cupServing));
			ItemStack fullServings = CopperPotBlockEntity.getRecipeFullServings(recipe, storedCupStack);
			if (!fullServings.isEmpty()) {
				ItemStack fullServing = fullServings.copyWithCount(1);
				storedResultStacks.add(fullServings);
				servingStacks.add(fullServing);
				containerStacks.add(CopperPotBlockEntity.getRecipeFullServingContainer(recipe, fullServing));

				focusGroup.getItemStackFocuses(RecipeIngredientRole.OUTPUT)
					.map(focus -> focus.getTypedValue().getIngredient())
					.filter(focusedStack -> ItemStack.isSameItem(focusedStack, cupServing) || ItemStack.isSameItem(focusedStack, fullServing))
					.findFirst()
					.ifPresent(focusedStack -> {
						int otherVariant = ItemStack.isSameItem(focusedStack, cupServing) ? 1 : 0;
						storedResultStacks.remove(otherVariant);
						servingStacks.remove(otherVariant);
						containerStacks.remove(otherVariant);
					});
			}
		} else {
			storedResultStacks.add(recipeResultStack);
			servingStacks.add(recipeResultStack);
			containerStacks.add(CopperPotBlockEntity.getRecipeOutputContainer(recipe, recipeResultStack));
		}
		int borderSlotSize = 18;
		for (int row = 0; row < 2; ++row) {
			for (int column = 0; column < 2; ++column) {
				int inputIndex = row * 2 + column;
				if (inputIndex < recipeIngredients.size()) {
					builder.addSlot(RecipeIngredientRole.INPUT, 11+column * borderSlotSize, 2+row * borderSlotSize)
							.addItemStacks(Arrays.asList(recipeIngredients.get(inputIndex).getItems()));
				}
			}
		}

		builder.addSlot(RecipeIngredientRole.OUTPUT, 86, 12).setSlotName(STORED_RESULT_SLOT).addItemStacks(storedResultStacks);

		if (containerStacks.stream().anyMatch(stack -> !stack.isEmpty())) {
			List<Optional<ITypedIngredient<?>>> containers = new ArrayList<>(containerStacks.size());
			for (ItemStack stack : containerStacks) {
				ITypedIngredient<?> container = stack.isEmpty() ? null
						: ingredientManager.createTypedIngredient(VanillaTypes.ITEM_STACK, stack).orElse(null);
				containers.add(Optional.ofNullable(container));
			}
			builder.addSlot(RecipeIngredientRole.CATALYST, 54, 40).setSlotName(CONTAINER_SLOT).addOptionalTypedIngredients(containers);
		}

		builder.addSlot(RecipeIngredientRole.OUTPUT, 86, 40).setSlotName(SERVING_SLOT).addItemStacks(servingStacks);
	}

	@Override
	public void draw(CookingPotRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
		updateDisplayedResult(recipeSlotsView, mouseX, mouseY);
		arrow.draw(guiGraphics, 48, 11);
		heatIndicator.draw(guiGraphics, 19, 40);
		timeIcon.draw(guiGraphics, 56, 4);
		if (recipe.getExperience() > 0) {
			expIcon.draw(guiGraphics, 55, 23);
		}
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, CookingPotRecipe recipe, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
		if (ClientRenderUtils.isCursorInsideBounds(53, 4, 22, 28, mouseX, mouseY)) {
			int cookTime = CopperPotBlockEntity.getCookTime(recipe.getCookTime());
			String cookTimeSeconds = cookTime % 20 == 0 ? Integer.toString(cookTime / 20) : Double.toString(cookTime / 20.0);
			tooltip.add(Component.translatable("gui.jei.category.smelting.time.seconds", cookTimeSeconds));
			float experience = recipe.getExperience();
			if (experience > 0) {
				tooltip.add(Component.translatable("gui.jei.category.smelting.experience", experience));
			}
		}
	}

	@Override
	public void onDisplayedIngredientsUpdate(CookingPotRecipe recipe, List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {
		for (IRecipeSlotDrawable slot : recipeSlots) {
			ResultCycleState cycleState = resultCycleStates.get(slot);
			if (cycleState != null) {
				cycleState.appliedIndex = -1;
			}
		}
	}

	private void updateDisplayedResult(IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
		IRecipeSlotDrawable firstSlot = null;
		boolean hovered = false;
		for (IRecipeSlotView view : recipeSlotsView.getSlotViews()) {
			if (view instanceof IRecipeSlotDrawable slot && isResultSlot(slot)) {
				if (firstSlot == null) {
					firstSlot = slot;
				}
				hovered |= slot.isMouseOver(mouseX, mouseY);
			}
		}
		if (firstSlot == null) {
			return;
		}

		ResultCycleState cycleState = resultCycleStates.computeIfAbsent(firstSlot, slot -> new ResultCycleState());
		int displayedIndex = cycleState.getDisplayedIndex(hovered || Screen.hasControlDown());
		if (cycleState.appliedIndex == displayedIndex) {
			return;
		}
		cycleState.appliedIndex = displayedIndex;
		for (IRecipeSlotView view : recipeSlotsView.getSlotViews()) {
			if (!(view instanceof IRecipeSlotDrawable slot) || !isResultSlot(slot)) {
				continue;
			}
			List<ITypedIngredient<?>> ingredients = slot.getAllIngredientsList();
			if (!ingredients.isEmpty()) {
				ITypedIngredient<?> ingredient = ingredients.get(Math.min(displayedIndex, ingredients.size() - 1));
				slot.clearDisplayOverrides();
				slot.createDisplayOverrides().addOptionalTypedIngredients(List.of(Optional.ofNullable(ingredient)));
			}
		}
	}

	private static boolean isResultSlot(IRecipeSlotView slot) {
		String name = slot.getSlotName().orElse("");
		return name.equals(STORED_RESULT_SLOT) || name.equals(CONTAINER_SLOT) || name.equals(SERVING_SLOT);
	}

	private static class ResultCycleState extends CopperPotServingDisplay.CycleState {
		private int appliedIndex = -1;
	}
}