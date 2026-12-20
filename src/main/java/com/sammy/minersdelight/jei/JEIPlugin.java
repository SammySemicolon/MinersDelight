package com.sammy.minersdelight.jei;

import com.sammy.minersdelight.*;
import com.sammy.minersdelight.content.block.copper_pot.*;
import com.sammy.minersdelight.setup.*;
import mezz.jei.api.*;
import mezz.jei.api.recipe.*;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.client.event.*;
import vectorwing.farmersdelight.common.crafting.*;
import vectorwing.farmersdelight.common.registry.*;

import javax.annotation.*;
import java.util.*;
import java.util.function.*;

@JeiPlugin
@SuppressWarnings("unused")
public class JEIPlugin implements IModPlugin
{
	private static final ResourceLocation ID = MinersDelightMod.path("jei_plugin");
	private static final Minecraft MC = Minecraft.getInstance();
	private final Map<RecipeHolder<?>, List<CookingPotRecipe>> cookingRecipes = new HashMap<>();
	private final Set<ResourceLocation> hiddenRecipes = new HashSet<>();
	private final Consumer<ClientTickEvent.Post> exclusionUpdateListener = event -> updateRecipeExclusions();
	private Map<ExtraCodecs.TagOrElementLocation, Boolean> recipeExclusions;
	private int recipeTagVersion = -1;
	private IJeiRuntime runtime;

	public static final RecipeType<CookingPotRecipe> COPPER_POT_COOKING = new RecipeType<>(CopperPotCookingRecipeCategory.UID, CookingPotRecipe.class);

	@Override
	public void registerCategories(IRecipeCategoryRegistration registry) {
		registry.addRecipeCategories(new CopperPotCookingRecipeCategory(registry.getJeiHelpers()));
	}

	@Override
	public void registerRecipes(@Nonnull IRecipeRegistration registry) {
		ClientLevel level = MC.level;
		cookingRecipes.clear();
		if (level != null) {
			List<CookingPotRecipe> cooking = new ArrayList<>();
			for (var type : List.of(ModRecipeTypes.COOKING.get(), MDRecipeTypes.COPPER_POT_COOKING.get())) {
				for (var holder : level.getRecipeManager().getAllRecipesFor(type)) {
					if (!holder.value().canCraftInDimensions(2, 2)) continue;
					List<CookingPotRecipe> variants = getRecipeVariants(level, holder.value());
					cookingRecipes.put(holder, variants);
					cooking.addAll(variants);
				}
			}
			registry.addRecipes(COPPER_POT_COOKING, cooking);
		}
	}

	@Override
	public void onRuntimeAvailable(@Nonnull IJeiRuntime runtime) {
		this.runtime = runtime;
		NeoForge.EVENT_BUS.addListener(exclusionUpdateListener);
		updateRecipeExclusions();
	}

	@Override
	public void onRuntimeUnavailable() {
		NeoForge.EVENT_BUS.unregister(exclusionUpdateListener);
		runtime = null;
		recipeExclusions = null;
		hiddenRecipes.clear();
	}

	private void updateRecipeExclusions() {
		if (runtime == null || MC.level == null) {
			return;
		}
		Map<ExtraCodecs.TagOrElementLocation, Boolean> exclusions = MDDataMaps.getCopperPotRecipeExclusions();
		int tagVersion = MDDataMaps.getCopperPotRecipeTagVersion();
		if (recipeExclusions == exclusions && recipeTagVersion == tagVersion) {
			return;
		}
		recipeExclusions = exclusions;
		recipeTagVersion = tagVersion;
		List<CookingPotRecipe> hide = new ArrayList<>();
		List<CookingPotRecipe> show = new ArrayList<>();
		cookingRecipes.forEach((holder, recipes) -> {
			ResourceLocation id = holder.id();
			if (!MDDataMaps.isCopperPotRecipeAllowed(holder, MC.level.registryAccess())) {
				if (hiddenRecipes.add(id)) {
					hide.addAll(recipes);
				}
			} else if (hiddenRecipes.remove(id)) {
				show.addAll(recipes);
			}
		});
		if (!hide.isEmpty()) {
			runtime.getRecipeManager().hideRecipes(COPPER_POT_COOKING, hide);
		}
		if (!show.isEmpty()) {
			runtime.getRecipeManager().unhideRecipes(COPPER_POT_COOKING, show);
		}
	}

	private static List<CookingPotRecipe> getRecipeVariants(ClientLevel level, CookingPotRecipe recipe) {
		ItemStack result = recipe.getResultItem(level.registryAccess());
		if (!result.is(Items.SUSPICIOUS_STEW)
				|| !result.getOrDefault(DataComponents.SUSPICIOUS_STEW_EFFECTS, SuspiciousStewEffects.EMPTY).effects().isEmpty()) {
			return List.of(recipe);
		}

		List<CookingPotRecipe> variants = new ArrayList<>();
		for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.SMALL_FLOWERS)) {
			SuspiciousEffectHolder flower = SuspiciousEffectHolder.tryGet(holder.value());
			if (flower == null) continue;

			ItemStack stack = new ItemStack(holder);
			for (int i = 0; i < recipe.getIngredients().size(); i++) {
				if (!recipe.getIngredients().get(i).test(stack)) continue;

				NonNullList<Ingredient> ingredients = NonNullList.create();
				ingredients.addAll(recipe.getIngredients());
				ingredients.set(i, Ingredient.of(stack));
				ItemStack variant = result.copy();
				variant.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, flower.getSuspiciousEffects());
				variants.add(new CookingPotRecipe(recipe.getGroup(), recipe.getRecipeBookTab(), ingredients, variant,
						recipe.getContainerOverride().copy(), recipe.getExperience(), recipe.getCookTime()));
				break;
			}
		}
		return variants.isEmpty() ? List.of(recipe) : variants;
	}

	@Override
	public void registerItemSubtypes(ISubtypeRegistration registry) {
		registry.registerSubtypeInterpreter(MDItems.SUSPICIOUS_STEW_CUP.get(), SuspiciousStewCupSubtypeInterpreter.INSTANCE);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registry) {
		registry.addRecipeCatalyst(MDItems.COPPER_POT.get().getDefaultInstance(), COPPER_POT_COOKING);
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addRecipeClickArea(CopperPotScreen.class, 78, 28, 28, 15, COPPER_POT_COOKING);
	}

	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
		registration.addRecipeTransferHandler(CopperPotMenu.class, MDMenuTypes.COPPER_POT.get(), COPPER_POT_COOKING, 0, 4, 7, 36);
	}

	@Override
	public ResourceLocation getPluginUid() {
		return ID;
	}
}
