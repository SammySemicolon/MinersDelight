package com.sammy.minersdelight.content.item;

import com.sammy.minersdelight.setup.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;

public class CopperCupFoodItem extends ServedFoodItem {
    public CopperCupFoodItem(Properties properties) {
        super(properties, true);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return stack.is(MDItems.BONE_BROTH_CUP.get()) ? UseAnim.DRINK : super.getUseAnimation(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity consumer) {
        ItemStack result = super.finishUsingItem(stack, level, consumer);
        CopperCupItem.applyPoisonChance(level, consumer);
        return result;
    }
}
