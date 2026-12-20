package com.sammy.minersdelight.datagen;

import com.sammy.minersdelight.content.data.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.data.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.data.*;
import net.neoforged.neoforge.registries.datamaps.builtin.*;
import org.jetbrains.annotations.NotNull;
import vectorwing.farmersdelight.common.registry.*;

import java.util.concurrent.*;

public class MDDataMapDatagen extends DataMapProvider {

    protected MDDataMapDatagen(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.@NotNull Provider provider) {
        builder(MDDataMaps.CUP_VARIANT)
                .add(Items.BUCKET.builtInRegistryHolder(), new CupConversionDataMap(MDItems.COPPER_CUP, 4), false)
                .add(Items.WATER_BUCKET.builtInRegistryHolder(), new CupConversionDataMap(MDItems.WATER_CUP, 4), false)
                .add(Items.MILK_BUCKET.builtInRegistryHolder(), new CupConversionDataMap(MDItems.MILK_CUP, 4), false)

                // Vanilla soups
                .add(Items.BEETROOT_SOUP.builtInRegistryHolder(), new CupConversionDataMap(MDItems.BEETROOT_SOUP_CUP), false)
                .add(Items.MUSHROOM_STEW.builtInRegistryHolder(), new CupConversionDataMap(MDItems.MUSHROOM_STEW_CUP), false)
                .add(Items.RABBIT_STEW.builtInRegistryHolder(), new CupConversionDataMap(MDItems.RABBIT_STEW_CUP), false)
                .add(Items.SUSPICIOUS_STEW.builtInRegistryHolder(), new CupConversionDataMap(MDItems.SUSPICIOUS_STEW_CUP), false)

                // Modded soups
                .add(ModItems.BAKED_COD_STEW.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.BAKED_COD_STEW_CUP), false)
                .add(ModItems.NOODLE_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.NOODLE_SOUP_CUP), false)
                .add(ModItems.BEEF_STEW.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.BEEF_STEW_CUP), false)
                .add(ModItems.CHICKEN_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.CHICKEN_SOUP_CUP), false)
                .add(ModItems.FISH_STEW.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.FISH_STEW_CUP), false)
                .add(ModItems.PUMPKIN_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.PUMPKIN_SOUP_CUP), false)
                .add(ModItems.VEGETABLE_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.VEGETABLE_SOUP_CUP), false)
                .add(ModItems.ONION_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.ONION_SOUP_CUP), false)

                // MD-specific soups
                .add(MDItems.CAVE_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.CAVE_SOUP_CUP), false)
                .add(MDItems.BAT_SOUP.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.BAT_SOUP_CUP), false)
                .add(MDItems.INSECT_STEW.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.INSECT_STEW_CUP), false)
                .add(ModItems.BONE_BROTH.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.BONE_BROTH_CUP), false)
                .add(ModItems.HOT_COCOA.get().builtInRegistryHolder(), new CupConversionDataMap(MDItems.HOT_COCOA_CUP, 1), false);

        builder(MDDataMaps.BOWL_VARIANT)
                .add(MDItems.BEETROOT_SOUP_CUP, new BowlConversionDataMap(Items.BEETROOT_SOUP.builtInRegistryHolder()), false)
                .add(MDItems.MUSHROOM_STEW_CUP, new BowlConversionDataMap(Items.MUSHROOM_STEW.builtInRegistryHolder()), false)
                .add(MDItems.RABBIT_STEW_CUP, new BowlConversionDataMap(Items.RABBIT_STEW.builtInRegistryHolder()), false)
                .add(MDItems.BAKED_COD_STEW_CUP, new BowlConversionDataMap(ModItems.BAKED_COD_STEW.get().builtInRegistryHolder()), false)
                .add(MDItems.NOODLE_SOUP_CUP, new BowlConversionDataMap(ModItems.NOODLE_SOUP.get().builtInRegistryHolder()), false)
                .add(MDItems.BEEF_STEW_CUP, new BowlConversionDataMap(ModItems.BEEF_STEW.get().builtInRegistryHolder()), false)
                .add(MDItems.CHICKEN_SOUP_CUP, new BowlConversionDataMap(ModItems.CHICKEN_SOUP.get().builtInRegistryHolder()), false)
                .add(MDItems.FISH_STEW_CUP, new BowlConversionDataMap(ModItems.FISH_STEW.get().builtInRegistryHolder()), false)
                .add(MDItems.PUMPKIN_SOUP_CUP, new BowlConversionDataMap(ModItems.PUMPKIN_SOUP.get().builtInRegistryHolder()), false)
                .add(MDItems.VEGETABLE_SOUP_CUP, new BowlConversionDataMap(ModItems.VEGETABLE_SOUP.get().builtInRegistryHolder()), false)
                .add(MDItems.ONION_SOUP_CUP, new BowlConversionDataMap(ModItems.ONION_SOUP.get().builtInRegistryHolder()), false)
                .add(MDItems.CAVE_SOUP_CUP, new BowlConversionDataMap(MDItems.CAVE_SOUP), false)
                .add(MDItems.BAT_SOUP_CUP, new BowlConversionDataMap(MDItems.BAT_SOUP), false)
                .add(MDItems.INSECT_STEW_CUP, new BowlConversionDataMap(MDItems.INSECT_STEW), false)
                .add(MDItems.BONE_BROTH_CUP, new BowlConversionDataMap(ModItems.BONE_BROTH.get().builtInRegistryHolder()), false)
                .add(MDItems.SUSPICIOUS_STEW_CUP, new BowlConversionDataMap(Items.SUSPICIOUS_STEW.builtInRegistryHolder()), false)
                .add(MDItems.HOT_COCOA_CUP, new BowlConversionDataMap(ModItems.HOT_COCOA.get().builtInRegistryHolder(), 1), false);


        builder(NeoForgeDataMaps.COMPOSTABLES)
                .add(MDItems.CAVE_CARROT, new Compostable(0.65f), false)
                .add(MDItems.BAKED_CAVE_CARROT, new Compostable(0.65f), false)
                .add(MDItems.WILD_CAVE_CARROTS, new Compostable(0.65f), false)
                .add(MDItems.GOSSYPIUM, new Compostable(0.3f), false);
    }
}