package com.sammy.minersdelight.datagen;

import com.sammy.minersdelight.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.data.worldgen.*;
import net.minecraft.resources.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.placement.*;
import net.neoforged.neoforge.common.world.*;
import net.neoforged.neoforge.registries.*;
import vectorwing.farmersdelight.common.world.modifier.*;

import java.util.*;
import java.util.function.*;

public class MDBiomeModificationDatagen {
    public static void bootstrap(BootstrapContext<BiomeModifier> context) {
        register(context, "wild_cave_carrot", () ->
                addFeatureModifier(context,
                        getPlacedHolderSet(context,
                                MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT_UPPER,
                                MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT,
                                MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT_MID_LOWER,
                                MDWorldgen.PlacedFeatures.WILD_CAVE_CARROT_LOWER),
                        MDTags.HAS_CAVE_CARROTS, MDTags.WITHOUT_CAVE_CARROTS,
                        GenerationStep.Decoration.UNDERGROUND_DECORATION));
    }

    @SafeVarargs
    public static HolderSet<PlacedFeature> getPlacedHolderSet(BootstrapContext<?> context, ResourceKey<PlacedFeature>... placedFeatures) {
        List<Holder<PlacedFeature>> holders = new ArrayList<>();
        for (ResourceKey<PlacedFeature> feature : placedFeatures) {
            holders.add(context.lookup(Registries.PLACED_FEATURE).getOrThrow(feature));
        }
        return HolderSet.direct(holders);
    }

    private static AddFeaturesByFilterBiomeModifier addFeatureModifier(BootstrapContext<BiomeModifier> context, HolderSet<PlacedFeature> placedSet, TagKey<Biome> allowedBiomes, TagKey<Biome> deniedBiomes, GenerationStep.Decoration decoration) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        return new AddFeaturesByFilterBiomeModifier(
                biomes.getOrThrow(allowedBiomes),
                Optional.of(biomes.getOrThrow(deniedBiomes)),
                Optional.empty(), Optional.empty(), placedSet, decoration);
    }

    private static void register(BootstrapContext<BiomeModifier> context, String name, Supplier<? extends BiomeModifier> modifier) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, MinersDelightMod.path(name)), modifier.get());
    }
}