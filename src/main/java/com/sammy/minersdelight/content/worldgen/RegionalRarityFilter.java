package com.sammy.minersdelight.content.worldgen;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.*;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.synth.*;

public class RegionalRarityFilter extends PlacementFilter {
    public static final MapCodec<RegionalRarityFilter> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("chance").forGetter(filter -> filter.chance),
            ResourceKey.codec(Registries.NOISE).fieldOf("noise").forGetter(filter -> filter.noise),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("variation", 0.5F).forGetter(filter -> filter.variation)
    ).apply(instance, RegionalRarityFilter::new));

    private final int chance;
    private final ResourceKey<NormalNoise.NoiseParameters> noise;
    private final float variation;

    private RegionalRarityFilter(int chance, ResourceKey<NormalNoise.NoiseParameters> noise, float variation) {
        this.chance = chance;
        this.noise = noise;
        this.variation = variation;
    }

    public static RegionalRarityFilter onAverageOnceEvery(int chance, ResourceKey<NormalNoise.NoiseParameters> noise) {
        return new RegionalRarityFilter(chance, noise, 0.5F);
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        NormalNoise regionalNoise = context.getLevel().getLevel().getChunkSource().randomState().getOrCreateNoise(noise);
        double density = Mth.clamp(regionalNoise.getValue(pos.getX(), 0, pos.getZ()) * 2.0D, -1.0D, 1.0D);
        return random.nextFloat() < (1.0F / chance) * (1.0D + density * variation);
    }

    @Override
    public PlacementModifierType<?> type() {
        return MDWorldgen.REGIONAL_RARITY.get();
    }
}