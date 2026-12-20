package com.sammy.minersdelight.content.block.copper_pot;

import com.sammy.minersdelight.content.data.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.inventory.tooltip.*;
import net.minecraft.client.renderer.*;
import net.minecraft.network.chat.*;
import net.minecraft.world.inventory.tooltip.*;
import net.minecraft.world.item.*;
import org.joml.Matrix4f;
import vectorwing.farmersdelight.common.item.component.*;
import vectorwing.farmersdelight.common.utility.*;

import java.math.*;
import java.util.*;

public class CopperPotTooltip implements ClientTooltipComponent {
	private static final int ITEM_SIZE = 16;
	private static final int MARGIN = 4;

	private final int textSpacing = Minecraft.getInstance().font.lineHeight + 1;
	private final ItemStack mealStack;
	private final Component servingsText;
	private final Component containersText;

	public CopperPotTooltip(CopperPotTooltipComponent tooltip) {
		ItemStack storedMeal = tooltip.mealStack();
		var conversion = BowlConversionDataMap.getConversion(storedMeal);
		int servingCost = conversion == null ? 1 : conversion.servingCost();
		int portions = storedMeal.getCount();

		this.mealStack = conversion == null ? storedMeal.copyWithCount(1)
				: storedMeal.transmuteCopy(conversion.bowlVariant().value(), 1);
		this.servingsText = portions == servingCost ? TextUtils.tooltip("cooking_pot.single_serving")
				: TextUtils.tooltip("cooking_pot.many_servings", BigDecimal.valueOf(portions)
						.divide(BigDecimal.valueOf(servingCost), 2, RoundingMode.HALF_UP)
						.stripTrailingZeros().toPlainString());
		this.containersText = conversion == null ? null : getContainersText(tooltip.potStack(), mealStack, portions, servingCost);
	}

	private static Component getContainersText(ItemStack potStack, ItemStack mealStack, int portions, int servingCost) {
		ItemStack storedContainer = CopperPotBlockEntity.getContainerFromItem(potStack);
		ItemStack fullContainer = potStack.getOrDefault(MDDataComponents.FULL_SERVING_CONTAINER, ItemStackWrapper.EMPTY).getStack();
		if (fullContainer.isEmpty()) {
			fullContainer = CopperPotBlockEntity.getServingContainer(mealStack);
		}

		int fullServings = portions / servingCost;
		boolean showFullContainer = fullServings > 0 && !fullContainer.isEmpty();
		List<Component> containers = new ArrayList<>(2);
		if (showFullContainer) {
			containers.add(formatContainer(fullServings, fullContainer));
		}
		if (!storedContainer.isEmpty() && (!showFullContainer || !ItemStack.isSameItem(fullContainer, storedContainer))) {
			containers.add(formatContainer(portions, storedContainer));
		}
		if (containers.isEmpty() || servingCost == 1 && containers.size() == 1) {
			return null;
		}
		return Component.translatable("tooltip.minersdelight.copper_pot.serve_into",
				ComponentUtils.formatList(containers, Component.literal(" · ")));
	}

	private static Component formatContainer(int count, ItemStack container) {
		return Component.translatable("tooltip.minersdelight.copper_pot.container_count", count, container.getHoverName());
	}

	@Override
	public int getHeight() {
		return textSpacing + ITEM_SIZE + (containersText != null ? textSpacing : 0);
	}

	@Override
	public int getWidth(Font font) {
		int width = Math.max(font.width(servingsText), font.width(mealStack.getHoverName()) + ITEM_SIZE + MARGIN);
		return containersText != null ? Math.max(width, font.width(containersText)) : width;
	}

	@Override
	public void renderImage(Font font, int mouseX, int mouseY, GuiGraphics graphics) {
		graphics.renderItem(mealStack, mouseX, mouseY + textSpacing, 0);
	}

	@Override
	public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource bufferSource) {
		Integer color = ChatFormatting.GRAY.getColor();
		int gray = color == null ? -1 : color;
		font.drawInBatch(servingsText, x, y, gray, true, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		font.drawInBatch(mealStack.getHoverName(), x + ITEM_SIZE + MARGIN, y + textSpacing + MARGIN, -1, true, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		if (containersText != null) {
			font.drawInBatch(containersText, x, y + textSpacing + ITEM_SIZE, gray, true, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		}
	}

	public record CopperPotTooltipComponent(ItemStack mealStack, ItemStack potStack) implements TooltipComponent {
	}
}