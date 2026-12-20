package com.sammy.minersdelight.content.block;

import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.util.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.util.*;

public class CaveCarrotBlock extends CropBlock {

    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;

    public CaveCarrotBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return MDItems.CAVE_CARROT.get();
    }

    @Override
    public IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return 3;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(AGE);
    }

    @Override
    protected int getBonemealAgeIncrease(Level pLevel) {
        return Mth.nextInt(pLevel.random, 1, 2);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos soilPos = pos.below();
        BlockState soilState = level.getBlockState(soilPos);
        TriState decision = soilState.canSustainPlant(level, soilPos, Direction.UP, state);
        return decision.isDefault() ? this.mayPlaceOn(soilState, level, soilPos) : decision.isTrue();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 1)) {
            return;
        }
        int age = this.getAge(state);
        if (age < this.getMaxAge()) {
            float growthSpeed = getGrowthSpeed(state, level, pos);
            if (CommonHooks.canCropGrow(level, pos, state,
                    random.nextInt((int) (25.0F / growthSpeed) + 1) == 0)) {
                BlockState grownState = this.getStateForAge(age + 1);
                level.setBlock(pos, grownState, 2);
                CommonHooks.fireCropGrowPost(level, pos, state);
            }
        }
    }
}