package com.sammy.minersdelight.content.data;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.world.item.*;

import javax.annotation.*;
import java.util.*;

public record BowlConversionDataMap(Holder<Item> bowlVariant, int servingCost) {
    static final int MAX_SERVING_COST = 64;
    public static final Codec<BowlConversionDataMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.ITEM_NON_AIR_CODEC.fieldOf("bowl_variant").forGetter(BowlConversionDataMap::bowlVariant),
            Codec.intRange(1, MAX_SERVING_COST).optionalFieldOf("serving_cost", 2).forGetter(BowlConversionDataMap::servingCost)
    ).apply(instance, BowlConversionDataMap::new));

    public BowlConversionDataMap(Holder<Item> bowlVariant) {
        this(bowlVariant, 2);
    }

    @Nullable
    public static BowlConversionDataMap getConversion(ItemStack stack) {
        var declared = stack.getItem().builtInRegistryHolder().getData(MDDataMaps.BOWL_VARIANT);
        return declared != null ? declared : CupConversionDataMap.getInferredBowlVariant(stack);
    }

    public static Optional<ItemStack> getBowlVariant(ItemStack stack) {
        var data = getConversion(stack);
        if (data != null) {
            return Optional.of(stack.transmuteCopy(data.bowlVariant().value(), stack.getCount()));
        }
        return Optional.empty();
    }

    public static int getServingCost(ItemStack stack) {
        var data = getConversion(stack);
        return data != null ? data.servingCost() : 1;
    }

    public static ItemStack getFullServings(ItemStack stack) {
        var data = getConversion(stack);
        if (data == null || stack.getCount() < data.servingCost()) {
            return ItemStack.EMPTY;
        }
        return stack.transmuteCopy(data.bowlVariant().value(), stack.getCount() / data.servingCost());
    }
}