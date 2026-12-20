package com.sammy.minersdelight.events;

import com.sammy.minersdelight.content.item.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.brewing.*;
import net.neoforged.neoforge.event.entity.player.*;
import vectorwing.farmersdelight.common.tag.*;

@EventBusSubscriber(bus = EventBusSubscriber.Bus.GAME)
public class EventHandler {

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        MDDataMaps.invalidateCopperPotRecipeTags();
    }

    @SubscribeEvent
    public static void registerPotionBrewing(RegisterBrewingRecipesEvent event) {
        MDPotions.registerPotionBrewing(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void discardMooshroomHalfServing(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !(event.getTarget() instanceof MushroomCow mushroomCow)
                || !mushroomCow.isAlive() || mushroomCow.isBaby()) {
            return;
        }

        ItemStack stack = event.getItemStack();
        boolean servingContainer = stack.is(Items.BOWL) || stack.is(Items.BUCKET) || stack.is(ModTags.Items.SERVING_CONTAINERS);
        boolean stewFlower = mushroomCow.getVariant() == MushroomCow.MushroomType.BROWN && stack.is(ItemTags.SMALL_FLOWERS)
                && SuspiciousEffectHolder.tryGet(stack.getItem()) != null;
        if ((servingContainer && !stack.is(MDItems.COPPER_CUP.get())) || stewFlower) {
            CopperCupItem.discardMooshroomHalfServing(mushroomCow);
        }
    }
}