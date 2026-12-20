package com.sammy.minersdelight.setup;

import com.sammy.minersdelight.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.registries.*;

import java.util.*;

public class MDCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MinersDelightMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CONTENT = CREATIVE_MODE_TABS.register("minersdelight",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MinersDelightMod.MODID))
                    .withTabsBefore(ResourceLocation.parse("farmersdelight:farmersdelight"))
                    .icon(() -> MDItems.COPPER_POT.get().getDefaultInstance()).build()
    );

    public static void addSuspiciousStewCups(BuildCreativeModeTabContentsEvent event) {
        if (event.getTab() != CONTENT.get()) {
            return;
        }

        event.remove(MDItems.SUSPICIOUS_STEW_CUP.get().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        Set<ItemStack> variants = ItemStackLinkedSet.createTypeAndComponentsSet();
        for (SuspiciousEffectHolder effectHolder : SuspiciousEffectHolder.getAllEffectHolders()) {
            ItemStack cup = MDItems.SUSPICIOUS_STEW_CUP.get().getDefaultInstance();
            cup.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effectHolder.getSuspiciousEffects());
            variants.add(cup);
        }
        event.acceptAll(variants);
    }
}
