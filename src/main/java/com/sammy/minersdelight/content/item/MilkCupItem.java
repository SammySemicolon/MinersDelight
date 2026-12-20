package com.sammy.minersdelight.content.item;

import net.minecraft.*;
import net.minecraft.network.chat.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import vectorwing.farmersdelight.common.*;
import vectorwing.farmersdelight.common.item.*;

import java.util.*;

public class MilkCupItem extends MilkBottleItem {

   public MilkCupItem(Item.Properties pProperties) {
      super(pProperties);
   }

   @Override
   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity consumer) {
      ItemStack result = super.finishUsingItem(stack, level, consumer);
      CopperCupItem.applyPoisonChance(level, consumer);
      return result;
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag isAdvanced) {
      if (Configuration.ENABLE_FOOD_EFFECT_TOOLTIP.get()) {
         var text = Component.translatable("tooltip.farmersdelight.milk_bottle");
         tooltip.add(text.withStyle(ChatFormatting.BLUE));
      }
   }
}