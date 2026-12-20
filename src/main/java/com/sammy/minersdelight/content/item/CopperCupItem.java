package com.sammy.minersdelight.content.item;

import com.sammy.minersdelight.setup.*;
import net.minecraft.advancements.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.stats.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.goat.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.gameevent.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;

import javax.annotation.*;

public class CopperCupItem extends Item implements DispensibleContainerItem {

   private static final String MOOSHROOM_HALF_SERVING = "minersdelight:mooshroom_half_serving";

   private final Fluid content;

   public CopperCupItem(Fluid pContent, Item.Properties pProperties) {
      super(pProperties);
      this.content = pContent;
   }

   public static void applyPoisonChance(Level level, LivingEntity consumer) {
      if (level.isClientSide || level.random.nextFloat() >= 0.025F) {
         return;
      }

      MobEffectInstance poison = consumer.getEffect(MobEffects.POISON);
      if (poison == null) {
         consumer.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
      } else if (!poison.isInfiniteDuration()) {
         MobEffectInstance extendedPoison = new MobEffectInstance(poison);
         extendedPoison.duration = extendedPoison.mapDuration(duration -> duration + 100);
         consumer.addEffect(extendedPoison);
      }
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (this.content == Fluids.WATER) {
         return ItemUtils.startUsingInstantly(level, player, hand);
      }
      if (this.content != Fluids.EMPTY) {
         return InteractionResultHolder.pass(stack);
      }

      BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
      if (hitResult.getType() != HitResult.Type.BLOCK) {
         return InteractionResultHolder.pass(stack);
      }

      BlockPos pos = hitResult.getBlockPos();
      if (!level.mayInteract(player, pos) || !level.getFluidState(pos).is(FluidTags.WATER)) {
         return InteractionResultHolder.pass(stack);
      }

      level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
      level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
      player.awardStat(Stats.ITEM_USED.get(this));
      return InteractionResultHolder.sidedSuccess(
              ItemUtils.createFilledResult(stack, player, MDItems.WATER_CUP.get().getDefaultInstance()), level.isClientSide()
      );
   }

   @Override
   public UseAnim getUseAnimation(ItemStack stack) {
      return this.content == Fluids.WATER ? UseAnim.DRINK : super.getUseAnimation(stack);
   }

   @Override
   public int getUseDuration(ItemStack stack, LivingEntity entity) {
      return this.content == Fluids.WATER ? 32 : super.getUseDuration(stack, entity);
   }

   @Override
   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity consumer) {
      if (this.content != Fluids.WATER) {
         return super.finishUsingItem(stack, level, consumer);
      }

      ItemStack emptyCup = stack.getCraftingRemainingItem();
      if (consumer instanceof ServerPlayer serverPlayer) {
         CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
      }
      if (consumer instanceof Player player) {
         player.awardStat(Stats.ITEM_USED.get(this));
         if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            if (!stack.isEmpty() && !player.getInventory().add(emptyCup)) {
               player.drop(emptyCup, false);
            }
         }
      }

      applyPoisonChance(level, consumer);
      return stack.isEmpty() ? emptyCup : stack;
   }

   @Override
   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
      if (this.content != Fluids.EMPTY || !interactionTarget.isAlive() || interactionTarget instanceof Animal animal && animal.isBaby()) {
         return InteractionResult.PASS;
      }

      if (player.isShiftKeyDown() && interactionTarget instanceof MushroomCow mushroomCow) {
         if (!player.level().isClientSide) {
            var effects = mushroomCow.stewEffects;
            ItemStack stew = MDItems.MUSHROOM_STEW_CUP.get().getDefaultInstance();
            SoundEvent sound = SoundEvents.MOOSHROOM_MILK;
            if (effects != null) {
               stew = MDItems.SUSPICIOUS_STEW_CUP.get().getDefaultInstance();
               stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effects);
               if (!discardMooshroomHalfServing(mushroomCow)) {
                  mushroomCow.getPersistentData().putBoolean(MOOSHROOM_HALF_SERVING, true);
               }
               sound = SoundEvents.MOOSHROOM_MILK_SUSPICIOUSLY;
            }

            mushroomCow.playSound(sound, 1.0F, 1.0F);
            player.awardStat(Stats.ITEM_USED.get(this));
            player.setItemInHand(usedHand, ItemUtils.createFilledResult(stack.copy(), player, stew, false));
         }
         return InteractionResult.sidedSuccess(player.level().isClientSide);
      }

      if (!interactionTarget.getType().is(MDTags.MILKABLE)) {
         return InteractionResult.PASS;
      }

      SoundEvent milkingSound = interactionTarget instanceof Goat goat
              ? goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_MILK : SoundEvents.GOAT_MILK
              : SoundEvents.COW_MILK;
      player.playSound(milkingSound, 1.0F, 1.0F);
      player.awardStat(Stats.ITEM_USED.get(this));
      player.setItemInHand(usedHand, ItemUtils.createFilledResult(stack.copy(), player, MDItems.MILK_CUP.get().getDefaultInstance()));
      return InteractionResult.sidedSuccess(player.level().isClientSide);
   }

   public static boolean discardMooshroomHalfServing(MushroomCow mushroomCow) {
      var data = mushroomCow.getPersistentData();
      if (!data.getBoolean(MOOSHROOM_HALF_SERVING)) {
         return false;
      }

      data.remove(MOOSHROOM_HALF_SERVING);
      mushroomCow.stewEffects = null;
      return true;
   }

   @Override
   public void checkExtraContent(@Nullable Player player, Level level, ItemStack containerStack, BlockPos pos) {
   }

   @Deprecated
   public static ItemStack getEmptySuccessItem(ItemStack filledStack, Player player) {
      return !player.hasInfiniteMaterials() ? MDItems.COPPER_CUP.get().getDefaultInstance() : filledStack;
   }

   @Override
   @Deprecated
   public boolean emptyContents(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult result) {
      return this.emptyContents(player, level, pos, result, null);
   }

   @Deprecated
   public boolean emptyContents(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult result,
                                @Nullable ItemStack container) {
      return false;
   }

   @Deprecated
   protected void playEmptySound(@Nullable Player player, LevelAccessor level, BlockPos pos) {
      SoundEvent soundevent = this.content.getFluidType().getSound(
              player, level, pos, net.neoforged.neoforge.common.SoundActions.BUCKET_EMPTY
      );
      if (soundevent == null) {
         soundevent = this.content.is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
      }
      level.playSound(player, pos, soundevent, SoundSource.BLOCKS, 1.0F, 1.0F);
      level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
   }

   @Deprecated
   protected boolean canBlockContainFluid(@Nullable Player player, Level level, BlockPos pos, BlockState state) {
      return state.getBlock() instanceof LiquidBlockContainer container
              && container.canPlaceLiquid(player, level, pos, state, this.content);
   }
}