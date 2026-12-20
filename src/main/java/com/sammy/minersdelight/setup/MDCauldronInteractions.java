package com.sammy.minersdelight.setup;

import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.sounds.*;
import net.minecraft.stats.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.*;
import net.neoforged.fml.event.lifecycle.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.player.*;

import static net.minecraft.core.cauldron.CauldronInteraction.*;

public class MDCauldronInteractions {

    public static void addCauldronInteractions(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            NeoForge.EVENT_BUS.addListener(MDCauldronInteractions::useMilkCauldron);
            WATER.map().put(MDItems.COPPER_CUP.get(), (state, level, pos, player, hand, stack) ->
                    fillCup(state, level, pos, player, hand, stack, MDItems.WATER_CUP.get().getDefaultInstance(), SoundEvents.BOTTLE_FILL));

            EMPTY.map().put(MDItems.WATER_CUP.get(), (state, level, pos, player, hand, stack) ->
                    emptyCup(state, level, pos, player, hand, stack, Blocks.WATER_CAULDRON, SoundEvents.BOTTLE_EMPTY));
            WATER.map().put(MDItems.WATER_CUP.get(), (state, level, pos, player, hand, stack) ->
                    emptyCup(state, level, pos, player, hand, stack, Blocks.WATER_CAULDRON, SoundEvents.BOTTLE_EMPTY));
        });
    }

    private static void useMilkCauldron(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.BLOCK || event.getPlayer() == null) return;

        ItemStack stack = event.getItemStack();
        boolean pouring = stack.is(MDItems.MILK_CUP.get());
        if (!pouring && !stack.is(MDItems.COPPER_CUP.get())) return;

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        boolean empty = state.is(Blocks.CAULDRON);
        if (empty && !pouring) return;

        for (Holder<Block> cauldron : BuiltInRegistries.BLOCK.getTagOrEmpty(MDTags.MILK_CAULDRONS)) {
            if (!empty && !state.is(cauldron)) continue;
            if (!(cauldron.value().getStateDefinition().getProperty("level") instanceof IntegerProperty fill)
                    || !fill.getPossibleValues().contains(1)) continue;

            int amount = empty ? 0 : state.getValue(fill);
            int next = pouring ? amount + 1 : amount - 1;
            if (next != 0 && !fill.getPossibleValues().contains(next)) {
                event.cancelWithResult(ItemInteractionResult.CONSUME);
                return;
            }

            if (!level.isClientSide) {
                Player player = event.getPlayer();
                Item item = stack.getItem();
                Item result = pouring ? MDItems.COPPER_CUP.get() : MDItems.MILK_CUP.get();
                BlockState filled = empty ? cauldron.value().defaultBlockState() : state;
                level.setBlockAndUpdate(pos, next == 0 ? Blocks.CAULDRON.defaultBlockState() : filled.setValue(fill, next));
                player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, result.getDefaultInstance()));
                player.awardStat(pouring ? Stats.FILL_CAULDRON : Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(item));
                level.playSound(null, pos, pouring ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, pouring ? GameEvent.FLUID_PLACE : GameEvent.FLUID_PICKUP, pos);
            }
            event.cancelWithResult(ItemInteractionResult.sidedSuccess(level.isClientSide));
            return;
        }
    }

    static ItemInteractionResult fillCup(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack emptyStack, ItemStack filledStack, SoundEvent fillSound) {
        if (!level.isClientSide) {
            Item item = emptyStack.getItem();
            player.setItemInHand(hand, ItemUtils.createFilledResult(emptyStack, player, filledStack));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(item));
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
            level.playSound(null, pos, fillSound, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    static ItemInteractionResult emptyCup(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack filledStack, Block filledCauldron, SoundEvent emptySound) {
        if (state.hasProperty(LayeredCauldronBlock.LEVEL) && state.getValue(LayeredCauldronBlock.LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!level.isClientSide) {
            Item item = filledStack.getItem();
            player.setItemInHand(hand, ItemUtils.createFilledResult(filledStack, player, MDItems.COPPER_CUP.get().getDefaultInstance()));
            player.awardStat(Stats.FILL_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(item));
            BlockState filledState = state.hasProperty(LayeredCauldronBlock.LEVEL)
                    ? state.cycle(LayeredCauldronBlock.LEVEL)
                    : filledCauldron.defaultBlockState();
            level.setBlockAndUpdate(pos, filledState);
            level.playSound(null, pos, emptySound, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}