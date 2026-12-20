package com.sammy.minersdelight.mixin.client;

import net.minecraft.client.gui.screens.recipebook.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;

import java.util.*;

@Mixin(GhostRecipe.class)
public interface GhostRecipeAccessor {
    @Accessor("ingredients")
    List<GhostRecipe.GhostIngredient> minersdelight$getIngredients();

    @Accessor("time")
    float minersdelight$getTime();

    @Accessor("time")
    void minersdelight$setTime(float time);
}