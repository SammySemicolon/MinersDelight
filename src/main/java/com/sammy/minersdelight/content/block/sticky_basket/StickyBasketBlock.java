package com.sammy.minersdelight.content.block.sticky_basket;

import com.google.common.collect.*;
import com.mojang.serialization.*;
import com.sammy.minersdelight.setup.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.common.*;
import vectorwing.farmersdelight.common.utility.ItemUtils;

import javax.annotation.*;

public class StickyBasketBlock extends BaseEntityBlock implements SimpleWaterloggedBlock
{
    public static final MapCodec<StickyBasketBlock> CODEC = simpleCodec(StickyBasketBlock::new);

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty WEBBED = BooleanProperty.create("webbed");

    private static final int WEB_REPAIR_DELAY = 200;

    public static final VoxelShape OUT_SHAPE = Shapes.block();
    public static final VoxelShape RENDER_SHAPE = box(1.0D, 1.0D, 1.0D, 15.0D, 15.0D, 15.0D);
    public static final ImmutableMap<Direction, VoxelShape> COLLISION_SHAPE_FACING =
            Maps.immutableEnumMap(ImmutableMap.<Direction, VoxelShape>builder()
                    .put(Direction.DOWN, makeHollowCubeShape(box(2.0D, 0.0D, 2.0D, 14.0D, 14.0D, 14.0D)))
                    .put(Direction.UP, makeHollowCubeShape(box(2.0D, 2.0D, 2.0D, 14.0D, 16.0D, 14.0D)))
                    .put(Direction.NORTH, makeHollowCubeShape(box(2.0D, 2.0D, 0.0D, 14.0D, 14.0D, 14.0D)))
                    .put(Direction.SOUTH, makeHollowCubeShape(box(2.0D, 2.0D, 2.0D, 14.0D, 14.0D, 16.0D)))
                    .put(Direction.WEST, makeHollowCubeShape(box(0.0D, 2.0D, 2.0D, 14.0D, 14.0D, 14.0D)))
                    .put(Direction.EAST, makeHollowCubeShape(box(2.0D, 2.0D, 2.0D, 16.0D, 14.0D, 14.0D)))
                    .build());

    private static VoxelShape makeHollowCubeShape(VoxelShape cutout) {
        return Shapes.joinUnoptimized(OUT_SHAPE, cutout, BooleanOp.ONLY_FIRST).optimize();
    }

    public StickyBasketBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(FACING, Direction.UP).setValue(WATERLOGGED, false).setValue(WEBBED, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE_FACING.get(state.getValue(FACING));
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return RENDER_SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ENABLED, WATERLOGGED, WEBBED);
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(WEBBED) && ItemUtils.isValidTool(stack, ItemAbilities.SHEARS_HARVEST, Tags.Items.TOOLS_SHEAR)) {
            if (!level.isClientSide) {
                disableWeb(state, level, pos);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.SHEAR, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (state.getValue(WEBBED)) {
            displayTooStickyMessage(level, player);
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(WEBBED)) {
            displayTooStickyMessage(level, player);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            BlockEntity tileEntity = level.getBlockEntity(pos);
            if (tileEntity instanceof StickyBasketBlockEntity) {
                player.openMenu((StickyBasketBlockEntity) tileEntity);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void displayTooStickyMessage(Level level, Player player) {
        if (level.isClientSide) {
            player.displayClientMessage(
                    Component.translatable("block.minersdelight.sticky_basket.too_sticky"),
                    true
            );
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity tileEntity = level.getBlockEntity(pos);
            if (tileEntity instanceof Container) {
                Containers.dropContents(level, pos, (Container) tileEntity);
                level.updateNeighbourForOutputSignal(pos, this);
            }

            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    @Override
    public void entityInside(BlockState pState, Level pLevel, BlockPos pPos, Entity pEntity) {
        if (pEntity instanceof LivingEntity livingEntity) {
            if (livingEntity instanceof Player player && player.isCrouching()) {
                return;
            }
            if (pState.getValue(WEBBED)) {
                Vec3 friction = new Vec3(0.25F, 0.05F, 0.25F);
                if (livingEntity.hasEffect(MobEffects.WEAVING)) {
                    friction = new Vec3(0.5F, 0.25F, 0.5F);
                }

                pEntity.makeStuckInBlock(pState, friction);
            }
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        boolean placed = SimpleWaterloggedBlock.super.placeLiquid(level, pos, state, fluidState);
        if (placed) {
            disableWeb(level.getBlockState(pos), level, pos);
        }
        return placed;
    }

    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        ItemStack result = SimpleWaterloggedBlock.super.pickupBlock(player, level, pos, state);
        if (!result.isEmpty()) {
            scheduleWebRepair(level, pos, level.getBlockState(pos));
        }
        return result;
    }

    private void disableWeb(BlockState state, LevelAccessor level, BlockPos pos) {
        if (state.getValue(WEBBED)) {
            state = state.setValue(WEBBED, false);
            level.setBlock(pos, state, 3);
        }
        scheduleWebRepair(level, pos, state);
    }

    void scheduleWebRepair(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof StickyBasketBlockEntity stickyBasket) {
            if (!state.getValue(WEBBED) && !state.getValue(WATERLOGGED) && !stickyBasket.isInventoryOpen()) {
                stickyBasket.setWebRepairTime(level.getLevelData().getGameTime() + WEB_REPAIR_DELAY);
                level.scheduleTick(pos, this, WEB_REPAIR_DELAY);
            } else {
                stickyBasket.setWebRepairTime(-1);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof StickyBasketBlockEntity stickyBasket) {
            if (!state.getValue(WEBBED) && !state.getValue(WATERLOGGED) && !stickyBasket.isInventoryOpen()) {
                long remainingTime = stickyBasket.getWebRepairTime() - level.getGameTime();
                if (remainingTime > 0) {
                    level.scheduleTick(pos, this, (int) remainingTime);
                    return;
                }
                stickyBasket.setWebRepairTime(-1);
                level.setBlock(pos, state.setValue(WEBBED, true), 3);
                level.playSound(null, pos, SoundEvents.COBWEB_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                stickyBasket.setWebRepairTime(-1);
            }
        }
    }

    // --- HOPPER STUFF ---

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        boolean isPowered = !level.hasNeighborSignal(pos);
        if (isPowered != state.getValue(ENABLED)) {
            level.setBlock(pos, state.setValue(ENABLED, isPowered), 4);
        }
    }

    // --- BARREL STUFF ---

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        boolean waterlogged = fluid.getType() == Fluids.WATER;
        return this.defaultBlockState()
                .setValue(FACING, context.getNearestLookingDirection().getOpposite())
                .setValue(WATERLOGGED, waterlogged)
                .setValue(WEBBED, !waterlogged);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return OUT_SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StickyBasketBlockEntity(pos, state);
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return level.isClientSide ? null : createTickerHelper(blockEntityType, MDBlockEntities.STICKY_BASKET.get(), StickyBasketBlockEntity::pushItemsTick);
    }
}