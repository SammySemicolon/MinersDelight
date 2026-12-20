package com.sammy.minersdelight.datagen;

import com.google.common.collect.*;
import com.sammy.minersdelight.setup.*;
import com.sammy.minersdelight.content.worldgen.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.data.worldgen.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blockpredicates.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.placement.*;

public class MDPlacedFeatureDatagen {
    @SuppressWarnings("deprecation")
    public static void bootstrap(BootstrapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> features = context.lookup(Registries.CONFIGURED_FEATURE);
        for (var band : MDConfiguredFeatureDatagen.CAVE_CARROT_BANDS) {
            context.register(band.placed(), new PlacedFeature(features.getOrThrow(band.configured()), ImmutableList.of(
                    RegionalRarityFilter.onAverageOnceEvery(band.rarity(), MDWorldgen.CAVE_CROP_REGIONS),
                    InSquarePlacement.spread(),
                    HeightRangePlacement.uniform(band.bottom(), band.top()),
                    EnvironmentScanPlacement.scanningFor(
                            Direction.DOWN,
                            BlockPredicate.allOf(
                                    BlockPredicate.matchesBlocks(Blocks.AIR, Blocks.CAVE_AIR),
                                    BlockPredicate.matchesTag(BlockPos.ZERO.below(), MDTags.CAVE_CARROT_GROUND_REPLACEABLES)),
                            32),
                    SurfaceRelativeThresholdFilter.of(Heightmap.Types.WORLD_SURFACE_WG, Integer.MIN_VALUE, -12),
                    BiomeFilter.biome()
            )));
        }
    }
}