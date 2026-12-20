package com.sammy.minersdelight.content.data;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;

import javax.annotation.*;
import java.util.*;

public record CupConversionDataMap(Holder<Item> cupVariant, int cupCount) {
    public static final Codec<CupConversionDataMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.ITEM_NON_AIR_CODEC.fieldOf("cup_variant").forGetter(CupConversionDataMap::cupVariant),
            Codec.intRange(1, Integer.MAX_VALUE / Item.ABSOLUTE_MAX_STACK_SIZE).optionalFieldOf("cup_count", 2).forGetter(CupConversionDataMap::cupCount)
    ).apply(instance, CupConversionDataMap::new));

    private static volatile CupSources cupSources = new CupSources(Map.of(), Map.of());

    public CupConversionDataMap(Holder<Item> cupVariant) {
        this(cupVariant, 2);
    }

    public static Optional<ItemStack> getCupVariant(ItemStack stack) {
        var data = stack.getItem().builtInRegistryHolder().getData(MDDataMaps.CUP_VARIANT);
        if (data != null) {
            return Optional.of(stack.transmuteCopy(data.cupVariant().value(), stack.getCount() * data.cupCount()));
        }
        return Optional.empty();
    }

    public static int getCupCountForVariant(ItemStack stack) {
        CupSource source = findCupSource(stack);
        return source == null ? 1 : source.cupCount();
    }

    @Nullable
    static BowlConversionDataMap getInferredBowlVariant(ItemStack stack) {
        CupSource source = findCupSource(stack);
        return source == null ? null : source.bowlConversion();
    }

    @Nullable
    private static CupSource findCupSource(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        var registry = BuiltInRegistries.ITEM;
        Map<ResourceKey<Item>, CupConversionDataMap> forward = registry.getDataMap(MDDataMaps.CUP_VARIANT);
        CupSources current = cupSources;
        if (current.forward() != forward) {
            Map<Item, CupSource> byVariant = new HashMap<>();
            forward.forEach((originalKey, conversion) -> {
                Item variant = conversion.cupVariant().value();
                int count = conversion.cupCount();
                BowlConversionDataMap bowlConversion = null;
                if (count <= BowlConversionDataMap.MAX_SERVING_COST && variant.components().has(DataComponents.FOOD)) {
                    var original = registry.getHolder(originalKey).orElse(null);
                    if (original != null && original.value() != variant && original.value().components().has(DataComponents.FOOD)) {
                        bowlConversion = new BowlConversionDataMap(original, count);
                    }
                }
                byVariant.merge(variant, new CupSource(count, bowlConversion),
                        (first, second) -> new CupSource(Math.min(first.cupCount(), second.cupCount()), null));
            });
            current = new CupSources(forward, byVariant);
            cupSources = current;
        }
        return current.byVariant().get(stack.getItem());
    }

    private record CupSource(int cupCount, @Nullable BowlConversionDataMap bowlConversion) {
    }

    private record CupSources(Map<ResourceKey<Item>, CupConversionDataMap> forward, Map<Item, CupSource> byVariant) {
    }
}