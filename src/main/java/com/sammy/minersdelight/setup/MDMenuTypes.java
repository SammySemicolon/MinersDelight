package com.sammy.minersdelight.setup;

import com.sammy.minersdelight.MinersDelightMod;
import com.sammy.minersdelight.content.block.copper_pot.CopperPotMenu;
import com.sammy.minersdelight.content.block.copper_pot.CopperPotScreen;
import com.sammy.minersdelight.content.block.copper_pot.CopperPotTooltip;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import vectorwing.farmersdelight.client.recipebook.RecipeCategories;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

public class MDMenuTypes {


    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, MinersDelightMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<CopperPotMenu>> COPPER_POT = MENU_TYPES
            .register("copper_pot", () -> IMenuTypeExtension.create(CopperPotMenu::new));

    @EventBusSubscriber(modid = MinersDelightMod.MODID, value = Dist.CLIENT)
    public static class ClientOnly {

        @SubscribeEvent
        public static void onRegisterRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
            event.registerRecipeCategoryFinder(MDRecipeTypes.COPPER_POT_COOKING.get(), recipe -> {
                if (recipe.value() instanceof CookingPotRecipe cookingRecipe && cookingRecipe.getRecipeBookTab() != null) {
                    return switch (cookingRecipe.getRecipeBookTab()) {
                        case MEALS -> RecipeCategories.COOKING_MEALS;
                        case DRINKS -> RecipeCategories.COOKING_DRINKS;
                        case MISC -> RecipeCategories.COOKING_MISC;
                    };
                }
                return RecipeCategories.COOKING_MISC;
            });
        }

        @SubscribeEvent
        public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
            event.register(COPPER_POT.get(), CopperPotScreen::new);
        }

        @SubscribeEvent
        public static void onRegisterClientTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
            event.register(CopperPotTooltip.CopperPotTooltipComponent.class, CopperPotTooltip::new);
        }
    }
}