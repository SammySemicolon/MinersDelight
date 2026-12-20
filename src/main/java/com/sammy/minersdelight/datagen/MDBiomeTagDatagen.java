package com.sammy.minersdelight.datagen;

import com.sammy.minersdelight.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.data.*;
import net.minecraft.data.tags.*;
import net.minecraft.world.level.biome.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.data.*;

import javax.annotation.*;
import java.util.concurrent.*;

public class MDBiomeTagDatagen extends BiomeTagsProvider {

    public MDBiomeTagDatagen(PackOutput pOutput, CompletableFuture<HolderLookup.Provider> pProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(pOutput, pProvider, MinersDelightMod.MODID, existingFileHelper);
    }

    @SuppressWarnings("unchecked")
    @Override
    protected void addTags(HolderLookup.Provider pProvider) {
        tag(MDTags.HAS_CAVE_CARROTS).addTag(Tags.Biomes.IS_OVERWORLD);
        tag(MDTags.WITHOUT_CAVE_CARROTS).add(Biomes.DEEP_DARK);
    }
}
