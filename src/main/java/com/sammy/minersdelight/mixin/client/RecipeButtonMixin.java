package com.sammy.minersdelight.mixin.client;

import com.sammy.minersdelight.content.block.copper_pot.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.recipebook.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import vectorwing.farmersdelight.common.crafting.*;

@Mixin(RecipeButton.class)
public class RecipeButtonMixin {
    @Shadow
    private RecipeBookMenu<?, ?> menu;

    @Unique
    private final CopperPotServingDisplay.CycleState minersdelight$servingCycle = new CopperPotServingDisplay.CycleState();

    @ModifyVariable(method = "renderWidget", at = @At("STORE"), ordinal = 0)
    private ItemStack minersdelight$displayCopperPotServingVariant(ItemStack resultStack) {
        return minersdelight$getDisplayedResult(resultStack);
    }

    @ModifyVariable(method = "getTooltipText", at = @At("STORE"), ordinal = 0)
    private ItemStack minersdelight$displayCopperPotServingVariantTooltip(ItemStack resultStack) {
        return minersdelight$getDisplayedResult(resultStack);
    }

    @ModifyVariable(method = "updateWidgetNarration", at = @At("STORE"), ordinal = 0)
    private ItemStack minersdelight$displayCopperPotServingVariantNarration(ItemStack resultStack) {
        return minersdelight$getDisplayedResult(resultStack);
    }

    @Unique
    private ItemStack minersdelight$getDisplayedResult(ItemStack resultStack) {
        if (!(menu instanceof CopperPotMenu)) {
            return resultStack;
        }
        RecipeButton button = (RecipeButton) (Object) this;
        if (button.getRecipe().value() instanceof CookingPotRecipe recipe) {
            return CopperPotRecipeBookComponent.getDisplayedResult(menu, recipe, resultStack,
                    minersdelight$servingCycle.getDisplayedIndex(button.isHovered() || Screen.hasControlDown()));
        }
        return resultStack;
    }
}