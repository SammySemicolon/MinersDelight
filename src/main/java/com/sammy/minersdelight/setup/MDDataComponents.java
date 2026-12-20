package com.sammy.minersdelight.setup;

import com.sammy.minersdelight.*;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.*;
import net.neoforged.neoforge.registries.*;
import vectorwing.farmersdelight.common.item.component.*;

public class MDDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MinersDelightMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemStackWrapper>> FULL_SERVING_CONTAINER = DATA_COMPONENTS.registerComponentType(
            "full_serving_container", builder -> builder.persistent(ItemStackWrapper.CODEC).networkSynchronized(ItemStackWrapper.STREAM_CODEC).cacheEncoding()
    );
}