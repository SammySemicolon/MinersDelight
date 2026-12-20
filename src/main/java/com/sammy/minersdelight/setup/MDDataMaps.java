package com.sammy.minersdelight.setup;

import com.mojang.serialization.*;
import com.sammy.minersdelight.*;
import com.sammy.minersdelight.content.block.copper_pot.CopperPotBlockEntity;
import com.sammy.minersdelight.content.data.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.registries.datamaps.*;
import vectorwing.farmersdelight.common.registry.*;

import java.util.*;

public class MDDataMaps {

    private static volatile int recipeTagVersion;

    private static final Codec<Map<ExtraCodecs.TagOrElementLocation, Boolean>> RECIPE_EXCLUSIONS_CODEC = Codec.unboundedMap(ExtraCodecs.TAG_OR_ELEMENT_ID, Codec.BOOL);
    public static final DataMapType<RecipeType<?>, Map<ExtraCodecs.TagOrElementLocation, Boolean>> COPPER_POT_RECIPE_EXCLUSIONS = AdvancedDataMapType.builder(
            MinersDelightMod.path("copper_pot_recipe_exclusions"),
            Registries.RECIPE_TYPE,
            RECIPE_EXCLUSIONS_CODEC
    ).merger(DataMapValueMerger.mapMerger()).synced(RECIPE_EXCLUSIONS_CODEC, true).build();

    public static final DataMapType<Item, CupConversionDataMap> CUP_VARIANT = DataMapType.builder(
            MinersDelightMod.path("cup_variant"),
            Registries.ITEM,
            CupConversionDataMap.CODEC
    ).synced(CupConversionDataMap.CODEC, true).build();
    public static final DataMapType<Item, BowlConversionDataMap> BOWL_VARIANT = DataMapType.builder(
            MinersDelightMod.path("bowl_variant"),
            Registries.ITEM,
            BowlConversionDataMap.CODEC
    ).synced(BowlConversionDataMap.CODEC, true).build();

    public static Map<ExtraCodecs.TagOrElementLocation, Boolean> getCopperPotRecipeExclusions() {
        var exclusions = BuiltInRegistries.RECIPE_TYPE.wrapAsHolder(ModRecipeTypes.COOKING.get()).getData(COPPER_POT_RECIPE_EXCLUSIONS);
        return exclusions == null ? Map.of() : exclusions;
    }

    public static boolean isCopperPotRecipeAllowed(RecipeHolder<?> recipe, HolderLookup.Provider registries) {
        if (recipe.value().getType() != ModRecipeTypes.COOKING.get()
                && recipe.value().getType() != MDRecipeTypes.COPPER_POT_COOKING.get()) {
            return true;
        }
        var exclusions = getCopperPotRecipeExclusions();
        Boolean excluded = exclusions.get(new ExtraCodecs.TagOrElementLocation(recipe.id(), false));
        if (Boolean.TRUE.equals(excluded)) return false;

        ItemStack result = recipe.value().getResultItem(registries);
        if (result.isEmpty()) return true;
        if (excluded == null) {
            for (var entry : exclusions.entrySet()) {
                var selector = entry.getKey();
                if (selector.tag() && entry.getValue() && result.is(TagKey.create(Registries.ITEM, selector.id()))) {
                    return false;
                }
            }
        }

        var conversion = result.getItem().builtInRegistryHolder().getData(CUP_VARIANT);
        int count = conversion == null ? result.getCount() : result.getCount() * conversion.cupCount();
        if (count <= CopperPotBlockEntity.MEAL_CAPACITY) return true;
        ItemStack stored = conversion == null ? result : conversion.cupVariant().value().getDefaultInstance();
        return count <= CopperPotBlockEntity.getMealCapacity(stored);
    }

    public static int getCopperPotRecipeTagVersion() {
        return recipeTagVersion;
    }

    public static void invalidateCopperPotRecipeTags() {
        recipeTagVersion++;
    }

    public static void registerDataMapTypes(RegisterDataMapTypesEvent event) {
        event.register(CUP_VARIANT);
        event.register(BOWL_VARIANT);
        event.register(COPPER_POT_RECIPE_EXCLUSIONS);
    }
}