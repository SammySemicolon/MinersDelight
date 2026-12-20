package com.sammy.minersdelight.setup;

import com.sammy.minersdelight.*;
import com.sammy.minersdelight.content.worldgen.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.synth.*;
import net.neoforged.neoforge.registries.*;

public class MDWorldgen {

    public static final DeferredRegister<Feature<?>> FEATURE_TYPES = DeferredRegister.create(BuiltInRegistries.FEATURE, MinersDelightMod.MODID);

    public static final DeferredHolder<Feature<?>, WildCaveCropFeature> WILD_CAVE_CROP = FEATURE_TYPES.register("wild_crop", WildCaveCropFeature::new);

    public static final DeferredRegister<PlacementModifierType<?>> PLACEMENT_MODIFIER_TYPES = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, MinersDelightMod.MODID);
    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<RegionalRarityFilter>> REGIONAL_RARITY =
            PLACEMENT_MODIFIER_TYPES.register("regional_rarity", () -> () -> RegionalRarityFilter.CODEC);

    public static final ResourceKey<NormalNoise.NoiseParameters> CAVE_CROP_REGIONS = ResourceKey.create(Registries.NOISE, MinersDelightMod.path("cave_crop_regions"));

    public static class ConfiguredFeatures {

        public static final ResourceKey<ConfiguredFeature<?, ?>> CONFIGURED_WILD_CAVE_CARROT = registerKey("wild_cave_carrot");
        public static final ResourceKey<ConfiguredFeature<?, ?>> CONFIGURED_WILD_CAVE_CARROT_UPPER = registerKey("wild_cave_carrot_upper");
        public static final ResourceKey<ConfiguredFeature<?, ?>> CONFIGURED_WILD_CAVE_CARROT_MID_LOWER = registerKey("wild_cave_carrot_mid_lower");
        public static final ResourceKey<ConfiguredFeature<?, ?>> CONFIGURED_WILD_CAVE_CARROT_LOWER = registerKey("wild_cave_carrot_lower");

        public static ResourceKey<ConfiguredFeature<?, ?>> registerKey(String name) {
            return ResourceKey.create(Registries.CONFIGURED_FEATURE, MinersDelightMod.path(name));
        }
    }

    public static class PlacedFeatures {

        public static final ResourceKey<PlacedFeature> WILD_CAVE_CARROT = registerKey("wild_cave_carrot");
        public static final ResourceKey<PlacedFeature> WILD_CAVE_CARROT_UPPER = registerKey("wild_cave_carrot_upper");
        public static final ResourceKey<PlacedFeature> WILD_CAVE_CARROT_MID_LOWER = registerKey("wild_cave_carrot_mid_lower");
        public static final ResourceKey<PlacedFeature> WILD_CAVE_CARROT_LOWER = registerKey("wild_cave_carrot_lower");

        public static ResourceKey<PlacedFeature> registerKey(String name) {
            return ResourceKey.create(Registries.PLACED_FEATURE, MinersDelightMod.path(name));
        }
    }
}