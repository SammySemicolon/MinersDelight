package com.sammy.minersdelight.events;

import com.sammy.minersdelight.setup.*;
import net.minecraft.core.component.*;
import net.minecraft.world.food.*;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.data.loading.*;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.registries.datamaps.*;
import vectorwing.farmersdelight.common.*;

import java.util.*;

@EventBusSubscriber(bus = EventBusSubscriber.Bus.MOD)
public class SetupEvents {

    @SubscribeEvent
    public static void commonSetup(FMLCommonSetupEvent event){
        MDBlocks.addPottedBlocks(event);
    }

    @SubscribeEvent
    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        MDDataMaps.registerDataMapTypes(event);
    }

    @SubscribeEvent
    public static void modifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        if (DatagenModLoader.isRunningDataGen()) {
            return;
        }
        event.modify(MDItems.BEETROOT_SOUP_CUP.get(), builder -> builder.set(DataComponents.FOOD,
                vanillaSoupCupProperties(Items.BEETROOT_SOUP, Foods.BEETROOT_SOUP)));
        event.modify(MDItems.MUSHROOM_STEW_CUP.get(), builder -> builder.set(DataComponents.FOOD,
                vanillaSoupCupProperties(Items.MUSHROOM_STEW, Foods.MUSHROOM_STEW)));
        event.modify(MDItems.RABBIT_STEW_CUP.get(), builder -> builder.set(DataComponents.FOOD,
                vanillaSoupCupProperties(Items.RABBIT_STEW, Foods.RABBIT_STEW)));
    }

    private static FoodProperties vanillaSoupCupProperties(Item soup, FoodProperties foodProperties) {
        if (soup == Items.RABBIT_STEW && Configuration.ENABLE_RABBIT_STEW_BUFF.get()) {
            foodProperties = FoodValues.RABBIT_STEW_BUFF;
        } else if (Configuration.ENABLE_VANILLA_SOUP_EXTRA_EFFECTS.get()) {
            List<FoodProperties.PossibleEffect> effects = new ArrayList<>(foodProperties.effects());
            effects.addAll(FoodValues.VANILLA_SOUP_EFFECTS.get(soup).effects());
            foodProperties = new FoodProperties(foodProperties.nutrition(), foodProperties.saturation(),
                    foodProperties.canAlwaysEat(), foodProperties.eatSeconds(), foodProperties.usingConvertsTo(), effects);
        }
        return MDFoodValues.createCupFoodProperties(foodProperties);
    }
}