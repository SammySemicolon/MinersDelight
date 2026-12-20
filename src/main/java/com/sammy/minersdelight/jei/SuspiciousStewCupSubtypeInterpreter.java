package com.sammy.minersdelight.jei;

import mezz.jei.api.ingredients.subtypes.*;
import net.minecraft.core.component.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import org.jetbrains.annotations.*;

import java.util.*;

public class SuspiciousStewCupSubtypeInterpreter implements ISubtypeInterpreter<ItemStack> {
    public static final SuspiciousStewCupSubtypeInterpreter INSTANCE = new SuspiciousStewCupSubtypeInterpreter();

    private SuspiciousStewCupSubtypeInterpreter() {
    }

    @Override
    public @Nullable Object getSubtypeData(ItemStack ingredient, UidContext context) {
        return ingredient.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
    }

    @Override
    public String getLegacyStringSubtypeInfo(ItemStack itemStack, UidContext context) {
        SuspiciousStewEffects suspiciousStewEffects = itemStack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (suspiciousStewEffects == null) {
            return "";
        }
        List<String> effects = new ArrayList<>();
        for (SuspiciousStewEffects.Entry entry : suspiciousStewEffects.effects()) {
            effects.add(entry.effect().getRegisteredName() + "." + entry.duration());
        }

        StringJoiner joiner = new StringJoiner(",", "[", "]");
        effects.sort(null);
        effects.forEach(joiner::add);
        return joiner.toString();
    }
}