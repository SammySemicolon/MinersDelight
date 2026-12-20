package com.sammy.minersdelight;

import com.sammy.minersdelight.setup.*;
import net.minecraft.resources.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.*;
import net.neoforged.fml.common.*;

@Mod(MinersDelightMod.MODID)
public class MinersDelightMod {
	public static final String MODID = "minersdelight";

	public MinersDelightMod(IEventBus modEventBus, ModContainer modContainer) {
		MDLootModifiers.LOOT_MODIFIERS.register(modEventBus);
		MDLootConditions.LOOT_CONDITIONS.register(modEventBus);

		MDWorldgen.FEATURE_TYPES.register(modEventBus);
		MDWorldgen.PLACEMENT_MODIFIER_TYPES.register(modEventBus);
		MDBlocks.BLOCKS.register(modEventBus);
		MDBlockEntities.BLOCK_ENTITIES.register(modEventBus);
		MDDataComponents.DATA_COMPONENTS.register(modEventBus);
		MDItems.ITEMS.register(modEventBus);
		MDCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
		MDPotions.POTIONS.register(modEventBus);
		MDRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
		MDRecipeTypes.RECIPE_TYPES.register(modEventBus);

		MDMenuTypes.MENU_TYPES.register(modEventBus);

		modEventBus.addListener(MDCauldronInteractions::addCauldronInteractions);
		modEventBus.addListener(MDBlockEntities::registerCapabilities);
		modEventBus.addListener(EventPriority.LOWEST, MDCreativeTabs::addSuspiciousStewCups);
	}

	public static ResourceLocation path(String path) {
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}
}