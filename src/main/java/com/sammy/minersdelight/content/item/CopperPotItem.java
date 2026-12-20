package com.sammy.minersdelight.content.item;

import com.sammy.minersdelight.content.block.copper_pot.*;
import net.minecraft.util.*;
import net.minecraft.world.inventory.tooltip.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import vectorwing.farmersdelight.client.gui.CookingPotTooltip;

import java.util.*;

public class CopperPotItem extends BlockItem {
	private static final int BAR_COLOR = Mth.color(0.4F, 0.4F, 1.0F);

	public CopperPotItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return CopperPotBlockEntity.getMealFromItem(stack).getCount() > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		ItemStack mealStack = CopperPotBlockEntity.getMealFromItem(stack);
		return Math.min(1 + 12 * mealStack.getCount() / CopperPotBlockEntity.getMealCapacity(mealStack), 13);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR_COLOR;
	}

	@Override
	public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
		ItemStack mealStack = CopperPotBlockEntity.getMealFromItem(stack);
		if (mealStack.isEmpty()) {
			return Optional.of(new CookingPotTooltip.CookingPotTooltipComponent(mealStack));
		}
		return Optional.of(new CopperPotTooltip.CopperPotTooltipComponent(mealStack, stack));
	}
}