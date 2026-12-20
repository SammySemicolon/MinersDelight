package com.sammy.minersdelight.content.item;

import net.minecraft.core.component.*;
import net.minecraft.network.chat.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.*;

import java.util.*;

public class SuspiciousStewCupItem extends CopperCupFoodItem {
    public SuspiciousStewCupItem(Properties properties) {
        super(properties);
    }

    @Override
    public void affectConsumer(ItemStack stack, Level level, LivingEntity consumer) {
        SuspiciousStewEffects effects = stack.getOrDefault(DataComponents.SUSPICIOUS_STEW_EFFECTS, SuspiciousStewEffects.EMPTY);
        for (SuspiciousStewEffects.Entry effect : effects.effects()) {
            consumer.addEffect(effect.createEffectInstance());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (flag.isCreative()) {
            List<MobEffectInstance> effects = new ArrayList<>();
            for (SuspiciousStewEffects.Entry effect : stack.getOrDefault(DataComponents.SUSPICIOUS_STEW_EFFECTS, SuspiciousStewEffects.EMPTY).effects()) {
                effects.add(effect.createEffectInstance());
            }
            PotionContents.addPotionTooltip(effects, tooltip::add, 1.0F, context.tickRate());
        }
    }
}