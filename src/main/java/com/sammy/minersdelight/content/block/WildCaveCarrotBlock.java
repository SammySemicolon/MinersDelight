package com.sammy.minersdelight.content.block;

import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import vectorwing.farmersdelight.common.block.*;
import vectorwing.farmersdelight.common.registry.*;

import javax.annotation.*;

public class WildCaveCarrotBlock extends WildCropBlock {

    public static final BooleanProperty STONE = BooleanProperty.create("stone");

    public WildCaveCarrotBlock(Properties properties) {
        super(MobEffects.DIG_SPEED, 6, properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(STONE, false));
    }

    @Override
    public void randomTick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        final int random = pRandom.nextInt(20);
        if (random <= 3 && pLevel.getBlockState(pPos.below()).is(ModBlocks.RICH_SOIL.get())) {
            BlockState state = random == 1 ? MDBlocks.GOSSYPIUM.get().defaultBlockState() : pState;
            int i = 5;

            for (BlockPos blockpos : BlockPos.betweenClosed(pPos.offset(-4, -1, -4), pPos.offset(4, 1, 4))) {
                if (pLevel.getBlockState(blockpos).is(this)) {
                    --i;
                    if (i <= 0) {
                        return;
                    }
                }
            }

            BlockPos blockpos1 = pPos.offset(pRandom.nextInt(3) - 1, pRandom.nextInt(2) - pRandom.nextInt(2), pRandom.nextInt(3) - 1);

            for (int k = 0; k < 4; ++k) {
                if (pLevel.isEmptyBlock(blockpos1) && state.canSurvive(pLevel, blockpos1)) {
                    pPos = blockpos1;
                }

                blockpos1 = pPos.offset(pRandom.nextInt(3) - 1, pRandom.nextInt(2) - pRandom.nextInt(2), pRandom.nextInt(3) - 1);
            }

            if (pLevel.isEmptyBlock(blockpos1) && state.canSurvive(pLevel, blockpos1)) {
                pLevel.setBlock(blockpos1, modifyState(pLevel, state, blockpos1), 2);
            }
        }
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int wildCropLimit = 10;
        for (BlockPos nearbyPos : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) {
            if (level.getBlockState(nearbyPos).is(this)) {
                --wildCropLimit;
                if (wildCropLimit <= 0) {
                    return;
                }
            }
        }

        BlockPos randomPos = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        for (int k = 0; k < 4; ++k) {
            if (level.isEmptyBlock(randomPos) && state.canSurvive(level, randomPos)) {
                pos = randomPos;
            }
            randomPos = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        }

        if (level.isEmptyBlock(randomPos) && state.canSurvive(level, randomPos)) {
            level.setBlock(randomPos, modifyState(level, state, randomPos), 2);
        }
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(MDTags.CAVE_CARROT_PLANTABLE_ON);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STONE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        BlockState stateForPlacement = super.getStateForPlacement(pContext);
        return stateForPlacement != null ? modifyState(pContext.getLevel(), stateForPlacement, pContext.getClickedPos()) : null;
    }

    @Override
    public BlockState updateShape(BlockState pState, Direction pFacing, BlockState pFacingState, LevelAccessor pLevel, BlockPos pCurrentPos, BlockPos pFacingPos) {
        final BlockState state = super.updateShape(pState, pFacing, pFacingState, pLevel, pCurrentPos, pFacingPos);
        if (state.is(Blocks.AIR)) {
            return state;
        }
        if (pFacing == Direction.DOWN) {
            return state.setValue(STONE, usesStoneTexture(pFacingState));
        }
        return state;
    }

    public static BlockState modifyState(LevelAccessor level, BlockState state, BlockPos pos) {
        if (state.hasProperty(STONE)) {
            return state.setValue(STONE, usesStoneTexture(level.getBlockState(pos.below())));
        }
        return state;
    }

    private static boolean usesStoneTexture(BlockState groundState) {
        return groundState.is(BlockTags.BASE_STONE_OVERWORLD)
                || groundState.is(Blocks.GRAVEL)
                || groundState.is(Blocks.CLAY)
                || groundState.is(Blocks.DRIPSTONE_BLOCK)
                || groundState.is(Blocks.CALCITE);
    }
}