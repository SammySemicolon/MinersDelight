package com.sammy.minersdelight.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.sammy.minersdelight.content.block.copper_pot.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.recipebook.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import vectorwing.farmersdelight.client.recipebook.*;

import javax.annotation.*;
import java.util.*;

@Mixin(RecipeBookComponent.class)
public class RecipeBookComponentMixin {
    @Shadow
    private ClientRecipeBook book;

    @Shadow
    @Final
    private StackedContents stackedContents;

    @Shadow
    protected RecipeBookMenu<?, ?> menu;

    @Shadow
    @Final
    private List<RecipeBookTabButton> tabButtons;

    @Shadow
    @Nullable
    private RecipeBookTabButton selectedTab;

    @Unique
    private boolean minersdelight$hasCup(RecipeCollection collection, RecipeHolder<?> recipe) {
        var result = recipe.value().getResultItem(collection.registryAccess());
        return result.getItem().builtInRegistryHolder().getData(MDDataMaps.CUP_VARIANT) != null;
    }

    @Unique
    private List<RecipeCollection> minersdelight$withCupRecipes(List<RecipeCollection> drinks) {
        List<RecipeCollection> combined = new ArrayList<>(drinks);
        for (var category : List.of(RecipeCategories.COOKING_MEALS, RecipeCategories.COOKING_MISC)) {
            for (RecipeCollection collection : book.getCollection(category)) {
                if (collection.getRecipes().stream().anyMatch(recipe -> minersdelight$hasCup(collection, recipe))) {
                    combined.add(collection);
                }
            }
        }
        return combined;
    }

    @ModifyVariable(method = "updateCollections", at = @At("STORE"), ordinal = 0)
    private List<RecipeCollection> minersdelight$addCupRecipesToDrinks(List<RecipeCollection> collections) {
        if (!(menu instanceof CopperPotMenu) || selectedTab == null) return collections;
        CopperPotRecipeBookComponent.setSelectedCategory(menu, selectedTab.getCategory());
        return selectedTab.getCategory() == RecipeCategories.COOKING_DRINKS
                ? minersdelight$withCupRecipes(collections) : collections;
    }

    @Unique
    private boolean minersdelight$canShow(RecipeCollection collection, RecipeHolder<?> recipe, boolean drinks) {
        if (!(menu instanceof CopperPotMenu)) {
            return recipe.value().getType() != MDRecipeTypes.COPPER_POT_COOKING.get();
        }
        if (drinks && !book.getCollection(RecipeCategories.COOKING_DRINKS).contains(collection)
                && !minersdelight$hasCup(collection, recipe)) {
            return false;
        }
        return MDDataMaps.isCopperPotRecipeAllowed(recipe, collection.registryAccess());
    }

    @WrapOperation(method = "updateTabs", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookTabButton;updateVisibility(Lnet/minecraft/client/ClientRecipeBook;)Z"))
    private boolean minersdelight$updateCookingTab(RecipeBookTabButton tab, ClientRecipeBook book, Operation<Boolean> original) {
        if (!(menu instanceof CopperPotMenu) && !(menu instanceof vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu)) {
            return original.call(tab, book);
        }
        boolean drinks = menu instanceof CopperPotMenu && tab.getCategory() == RecipeCategories.COOKING_DRINKS;
        List<RecipeCollection> collections = book.getCollection(tab.getCategory());
        if (drinks) collections = minersdelight$withCupRecipes(collections);
        tab.visible = collections.stream().anyMatch(collection -> collection.getRecipes().stream().anyMatch(recipe ->
                book.contains(recipe) && recipe.value().canCraftInDimensions(menu.getGridWidth(), menu.getGridHeight())
                        && minersdelight$canShow(collection, recipe, drinks)));
        if (!tab.visible && tab == selectedTab && tab != tabButtons.getFirst()) {
            tab.setStateTriggered(false);
            selectedTab = tabButtons.getFirst();
            selectedTab.setStateTriggered(true);
        }
        return tab.visible;
    }

    @ModifyArg(method = "updateCollections", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookPage;updateCollections(Ljava/util/List;Z)V"), index = 0)
    private List<RecipeCollection> minersdelight$filterCookingRecipes(List<RecipeCollection> collections) {
        boolean copperPot = menu instanceof CopperPotMenu;
        if (!copperPot && !(menu instanceof vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu)) {
            return collections;
        }
        boolean drinks = copperPot && selectedTab != null && selectedTab.getCategory() == RecipeCategories.COOKING_DRINKS;
        List<RecipeCollection> filteredCollections = new ArrayList<>(collections.size());
        for (RecipeCollection collection : collections) {
            List<RecipeHolder<?>> recipes = collection.getRecipes().stream()
                    .filter(recipe -> minersdelight$canShow(collection, recipe, drinks))
                    .toList();
            if (recipes.size() == collection.getRecipes().size()) {
                filteredCollections.add(collection);
            } else if (!recipes.isEmpty()) {
                RecipeCollection filtered = new RecipeCollection(collection.registryAccess(), recipes);
                filtered.updateKnownRecipes(book);
                filtered.canCraft(stackedContents, menu.getGridWidth(), menu.getGridHeight(), book);
                if (filtered.hasKnownRecipes() && filtered.hasFitting()
                        && (!book.isFiltering(menu) || filtered.hasCraftable())) {
                    filteredCollections.add(filtered);
                }
            }
        }
        return filteredCollections;
    }

}