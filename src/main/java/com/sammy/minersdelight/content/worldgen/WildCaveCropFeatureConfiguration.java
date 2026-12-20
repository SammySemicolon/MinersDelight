package com.sammy.minersdelight.content.worldgen;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.*;
import net.minecraft.util.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.level.levelgen.feature.stateproviders.*;

public class WildCaveCropFeatureConfiguration extends BlockPileConfiguration {
    public static final Codec<WildCaveCropFeatureConfiguration> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
                    BlockStateProvider.CODEC.fieldOf("state_provider").forGetter(config -> config.stateProvider),
                    BlockStateProvider.CODEC.optionalFieldOf("flower_provider", BlockStateProvider.simple(Blocks.AIR)).forGetter(config -> config.flowerProvider),
                    BlockStateProvider.CODEC.optionalFieldOf("ground_provider", BlockStateProvider.simple(Blocks.DIRT)).forGetter(config -> config.groundProvider),
                    BlockStateProvider.CODEC.optionalFieldOf("rooted_dirt_provider", BlockStateProvider.simple(Blocks.ROOTED_DIRT)).forGetter(config -> config.rootedDirtProvider),
                    BlockStateProvider.CODEC.optionalFieldOf("coarse_dirt_provider", BlockStateProvider.simple(Blocks.COARSE_DIRT)).forGetter(config -> config.coarseDirtProvider),
                    BlockStateProvider.CODEC.optionalFieldOf("edge_plant_provider", BlockStateProvider.simple(Blocks.DEAD_BUSH)).forGetter(config -> config.edgePlantProvider),
                    ExtraCodecs.POSITIVE_INT.fieldOf("spread_width").forGetter(config -> config.spreadWidth),
                    ExtraCodecs.POSITIVE_INT.fieldOf("spread_height").forGetter(config -> config.spreadHeight),
                    VerticalAnchor.CODEC.optionalFieldOf("min_inclusive", VerticalAnchor.bottom()).forGetter(config -> config.minInclusive),
                    VerticalAnchor.CODEC.optionalFieldOf("max_inclusive", VerticalAnchor.top()).forGetter(config -> config.maxInclusive)
                )
                .apply(instance, WildCaveCropFeatureConfiguration::new)
    );
    public final BlockStateProvider flowerProvider;
    public final BlockStateProvider groundProvider;
    public final BlockStateProvider rootedDirtProvider;
    public final BlockStateProvider coarseDirtProvider;
    public final BlockStateProvider edgePlantProvider;
    public final int spreadWidth;
    public final int spreadHeight;
    public final VerticalAnchor minInclusive;
    public final VerticalAnchor maxInclusive;

    public WildCaveCropFeatureConfiguration(BlockStateProvider stateProvider, BlockStateProvider flowerProvider,
                                             BlockStateProvider groundProvider,
                                             BlockStateProvider rootedDirtProvider, BlockStateProvider coarseDirtProvider,
                                             BlockStateProvider edgePlantProvider,
                                             int spreadWidth, int spreadHeight,
                                             VerticalAnchor minInclusive, VerticalAnchor maxInclusive) {
        super(stateProvider);
        this.flowerProvider = flowerProvider;
        this.groundProvider = groundProvider;
        this.rootedDirtProvider = rootedDirtProvider;
        this.coarseDirtProvider = coarseDirtProvider;
        this.edgePlantProvider = edgePlantProvider;
        this.spreadWidth = spreadWidth;
        this.spreadHeight = spreadHeight;
        this.minInclusive = minInclusive;
        this.maxInclusive = maxInclusive;
    }
}