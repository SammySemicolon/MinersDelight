package com.sammy.minersdelight.content.item;

import net.minecraft.resources.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.food.*;
import net.minecraft.world.item.*;
import vectorwing.farmersdelight.common.item.ConsumableItem;

import javax.annotation.*;
import java.util.*;

public class ServedFoodItem extends ConsumableItem {
    private static final ResourceLocation BUDDY = ResourceLocation.parse("nomansland:buddy");

    public ServedFoodItem(Properties properties, boolean hasFoodEffectTooltip) {
        super(properties, hasFoodEffectTooltip);
    }

    @Nullable
    @Override
    public FoodProperties getFoodProperties(ItemStack stack, @Nullable LivingEntity entity) {
        FoodProperties food = super.getFoodProperties(stack, entity);
        if (food == null || entity == null || !BUDDY.equals(EntityType.getKey(entity.getType())) || food.usingConvertsTo().isPresent()) {
            return food;
        }

        // Buddy reads the container from the food without calling finishUsingItem.
        return new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(), food.eatSeconds(),
                Optional.of(stack.getCraftingRemainingItem()), food.effects());
    }
}