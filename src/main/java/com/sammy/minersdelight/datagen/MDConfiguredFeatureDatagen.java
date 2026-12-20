package com.sammy.minersdelight.datagen;

import com.sammy.minersdelight.content.worldgen.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.resources.*;
import net.minecraft.data.worldgen.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.stateproviders.*;
import net.minecraft.world.level.levelgen.placement.*;

import java.util.*;

public class MDConfiguredFeatureDatagen {
    record CaveCarrotBand(ResourceKey<ConfiguredFeature<?, ?>> configured, ResourceKey<PlacedFeature> placed,
                          int rarity, VerticalAnchor bottom, VerticalAnchor top) {}

    static final List<CaveCarrotBand> CAVE_CARROT_BANDS = List.of(
            new CaveCarrotBand(MDWorldgen.ConfiguredFeatures.CONFIGURED_WILD_CAVE_CARROT_UPPER,
                    MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT_UPPER, 41, VerticalAnchor.absolute(16), VerticalAnchor.absolute(40)),
            new CaveCarrotBand(MDWorldgen.ConfiguredFeatures.CONFIGURED_WILD_CAVE_CARROT,
                    MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT, 31, VerticalAnchor.absolute(-8), VerticalAnchor.absolute(15)),
            new CaveCarrotBand(MDWorldgen.ConfiguredFeatures.CONFIGURED_WILD_CAVE_CARROT_MID_LOWER,
                    MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT_MID_LOWER, 41, VerticalAnchor.absolute(-32), VerticalAnchor.absolute(-9)),
            new CaveCarrotBand(MDWorldgen.ConfiguredFeatures.CONFIGURED_WILD_CAVE_CARROT_LOWER,
                    MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT_LOWER, 51, VerticalAnchor.aboveBottom(12), VerticalAnchor.absolute(-33)));

    public static void bootstrap(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        for (var band : CAVE_CARROT_BANDS) {
            context.register(band.configured(), new ConfiguredFeature<>(MDWorldgen.WILD_CAVE_CROP.get(),
                    new WildCaveCropFeatureConfiguration(
                            BlockStateProvider.simple(MDBlocks.WILD_CAVE_CARROTS.get()),
                            BlockStateProvider.simple(MDBlocks.GOSSYPIUM.get()),
                            BlockStateProvider.simple(Blocks.DIRT),
                            BlockStateProvider.simple(Blocks.ROOTED_DIRT),
                            BlockStateProvider.simple(Blocks.COARSE_DIRT),
                            BlockStateProvider.simple(Blocks.DEAD_BUSH),
                            7, 1, band.bottom(), band.top())));
        }
    }
}