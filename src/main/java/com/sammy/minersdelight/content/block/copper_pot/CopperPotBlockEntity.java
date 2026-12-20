package com.sammy.minersdelight.content.block.copper_pot;

import com.google.common.collect.*;
import com.sammy.minersdelight.content.data.*;
import com.sammy.minersdelight.setup.*;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.*;
import net.minecraft.network.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.food.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.items.*;
import net.neoforged.neoforge.items.wrapper.*;
import vectorwing.farmersdelight.common.block.*;
import vectorwing.farmersdelight.common.block.entity.*;
import vectorwing.farmersdelight.common.crafting.*;
import vectorwing.farmersdelight.common.item.component.*;
import vectorwing.farmersdelight.common.registry.*;
import vectorwing.farmersdelight.common.utility.ItemUtils;

import javax.annotation.*;
import java.util.*;

import static vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity.INGREDIENT_REMAINDER_OVERRIDES;

public class CopperPotBlockEntity extends SyncedBlockEntity implements MenuProvider, HeatableBlockEntity, Nameable, RecipeCraftingHolder {
	public static final int MEAL_DISPLAY_SLOT = 4;
	public static final int CONTAINER_SLOT = 5;
	public static final int OUTPUT_SLOT = 6;
	public static final int INVENTORY_SIZE = OUTPUT_SLOT + 1;
	public static final int MEAL_CAPACITY = 32;
	private static final int MAX_STORED_MEAL_COUNT = 64;

	public static int getCookTime(int recipeCookTime) {
		return Math.max(1, recipeCookTime - recipeCookTime / 5);
	}

	public static int getMealCapacity(ItemStack mealStack) {
		var bowlConversion = mealStack.getItem().builtInRegistryHolder().getData(MDDataMaps.BOWL_VARIANT);
		if (bowlConversion != null) {
			return Math.min(MAX_STORED_MEAL_COUNT, MEAL_CAPACITY * bowlConversion.servingCost());
		}

		return Math.min(MAX_STORED_MEAL_COUNT, MEAL_CAPACITY * CupConversionDataMap.getCupCountForVariant(mealStack));
	}

	public static ItemStack getServingContainer(ItemStack servingStack) {
		ItemStack craftingRemainder = servingStack.getCraftingRemainingItem();
		if (!craftingRemainder.isEmpty()) {
			return craftingRemainder;
		}
		FoodProperties foodProperties = servingStack.get(DataComponents.FOOD);
		return foodProperties != null ? foodProperties.usingConvertsTo().orElse(ItemStack.EMPTY).copy() : ItemStack.EMPTY;
	}

	public static ItemStack getRecipeOutputContainer(CookingPotRecipe recipe, ItemStack result) {
		return resolveMealContainer(result, recipe.getOutputContainer());
	}

	public static ItemStack getRecipeFullServingContainer(CookingPotRecipe recipe, ItemStack fullServing) {
		ItemStack container = recipe.getOutputContainer();
		return container.isEmpty() ? getServingContainer(fullServing) : container;
	}

	public static ItemStack getRecipeFullServings(CookingPotRecipe recipe, ItemStack cupStack) {
		ItemStack fullServings = BowlConversionDataMap.getFullServings(cupStack);
		if (fullServings.isEmpty()) {
			return ItemStack.EMPTY;
		}
		// The stored variant takes priority when both can be served without a container.
		if (getRecipeFullServingContainer(recipe, fullServings.copyWithCount(1)).isEmpty()
				&& getServingContainer(cupStack.copyWithCount(1)).isEmpty()) {
			return ItemStack.EMPTY;
		}
		return fullServings;
	}

	private final ItemStackHandler inventory;
	public final IItemHandler inputHandler;
	public final IItemHandler outputHandler;

	private int cookTime;
	private int cookTimeTotal;
	private ItemStack mealContainerStack;
	private ItemStack fullServingContainer = ItemStack.EMPTY;
	private Component customName;

	protected final ContainerData cookingPotData;
	private final Object2IntOpenHashMap<ResourceLocation> usedRecipeTracker;

	private ResourceLocation lastCookingRecipe;

	public CopperPotBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.inventory = createHandler();
		this.inputHandler = new CopperPotItemHandler(inventory, Direction.UP);
		this.outputHandler = new CopperPotItemHandler(inventory, Direction.DOWN);
		this.mealContainerStack = ItemStack.EMPTY;
		this.cookingPotData = createIntArray();
		this.usedRecipeTracker = new Object2IntOpenHashMap<>();
	}

	public CopperPotBlockEntity(BlockPos pos, BlockState state) {
		this(MDBlockEntities.COPPER_POT.get(), pos, state);
	}

	public static ItemStack getMealFromItem(ItemStack cookingPotStack) {
		if (!cookingPotStack.is(MDBlocks.COPPER_POT.get().asItem())) {
			return ItemStack.EMPTY;
		}

		return cookingPotStack.getOrDefault(ModDataComponents.MEAL, ItemStackWrapper.EMPTY).getStack();
	}

	public static ItemStack getMealFromItem(ItemStack cookingPotStack, HolderLookup.Provider registries) {
		return getMealFromItem(cookingPotStack);
	}

	public static void takeServingFromItem(ItemStack cookingPotStack) {
		takeServingFromItem(cookingPotStack, getContainerFromItem(cookingPotStack));
	}

	public static void takeServingFromItem(ItemStack cookingPotStack, ItemStack containerStack) {
		if (!cookingPotStack.is(MDBlocks.COPPER_POT.get().asItem())) {
			return;
		}

		ItemStack mealStack = cookingPotStack.getOrDefault(ModDataComponents.MEAL, ItemStackWrapper.EMPTY).getStack().copy();
		Serving serving = findServingFromItem(cookingPotStack, containerStack);
		if (!serving.stack().isEmpty()) {
			mealStack.shrink(serving.cost());
			cookingPotStack.set(ModDataComponents.MEAL, new ItemStackWrapper(mealStack));
		}
	}

	public static void takeServingFromItem(ItemStack cookingPotStack, HolderLookup.Provider registries) {
		takeServingFromItem(cookingPotStack);
	}

	public static ItemStack getContainerFromItem(ItemStack cookingPotStack) {
		if (!cookingPotStack.is(MDBlocks.COPPER_POT.get().asItem())) {
			return ItemStack.EMPTY;
		}

		ItemStack storedContainer = cookingPotStack.getOrDefault(ModDataComponents.CONTAINER, ItemStackWrapper.EMPTY).getStack();
		return resolveMealContainer(getMealFromItem(cookingPotStack), storedContainer);
	}

	public static ItemStack getContainerFromItem(ItemStack cookingPotStack, HolderLookup.Provider registries) {
		return getContainerFromItem(cookingPotStack);
	}

	public static ItemStack getServingFromItem(ItemStack cookingPotStack, ItemStack containerStack) {
		return findServingFromItem(cookingPotStack, containerStack).stack();
	}

	private static Serving findServingFromItem(ItemStack cookingPotStack, ItemStack containerStack) {
		if (containerStack.isEmpty()) {
			return Serving.EMPTY;
		}
		ItemStack mealStack = getMealFromItem(cookingPotStack);
		ItemStack fullContainer = cookingPotStack.getOrDefault(MDDataComponents.FULL_SERVING_CONTAINER, ItemStackWrapper.EMPTY).getStack();
		Serving serving = findServing(mealStack, getContainerFromItem(cookingPotStack), fullContainer, containerStack);
		return serving.isAvailable(mealStack) ? serving : Serving.EMPTY;
	}

	@Override
	public void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
		super.loadAdditional(compound, registries);
		inventory.deserializeNBT(registries, compound.getCompound("Inventory"));
		cookTime = compound.getInt("CookTime");
		cookTimeTotal = compound.getInt("CookTimeTotal");
		mealContainerStack = ItemStack.parseOptional(registries, compound.getCompound("Container"));
		fullServingContainer = ItemStack.parseOptional(registries, compound.getCompound("FullServingContainer"));
		if (compound.contains("CustomName", 8)) {
			customName = Component.Serializer.fromJson(compound.getString("CustomName"), registries);
		}
		CompoundTag compoundRecipes = compound.getCompound("RecipesUsed");
		for (String key : compoundRecipes.getAllKeys()) {
			usedRecipeTracker.put(ResourceLocation.parse(key), compoundRecipes.getInt(key));
		}
	}

	@Override
	public void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
		writeItems(compound, registries);
		compound.putInt("CookTime", cookTime);
		compound.putInt("CookTimeTotal", cookTimeTotal);
		if (customName != null) {
			compound.putString("CustomName", Component.Serializer.toJson(customName, registries));
		}
		CompoundTag compoundRecipes = new CompoundTag();
		usedRecipeTracker.forEach((recipeId, craftedAmount) -> compoundRecipes.putInt(recipeId.toString(), craftedAmount));
		compound.put("RecipesUsed", compoundRecipes);
	}

	private CompoundTag writeItems(CompoundTag compound, HolderLookup.Provider registries) {
		super.saveAdditional(compound, registries);
		compound.put("Container", mealContainerStack.saveOptional(registries));
		if (!fullServingContainer.isEmpty() && !getMeal().isEmpty()) {
			compound.put("FullServingContainer", fullServingContainer.saveOptional(registries));
		}
		compound.put("Inventory", inventory.serializeNBT(registries));
		return compound;
	}

	public ItemStack getAsItem() {
		ItemStack stack = new ItemStack(MDItems.COPPER_POT.get());
		stack.applyComponents(collectComponents());
		return stack;
	}

	public static void cookingTick(Level level, BlockPos pos, BlockState state, CopperPotBlockEntity cookingPot) {
		boolean didInventoryChange = false;
		RecipeWrapper input = null;
		RecipeHolder<CookingPotRecipe> recipe = null;
		if (cookingPot.isHeated(level, pos) && cookingPot.hasInput()) {
			input = cookingPot.createFakeRecipeWrapper();
			recipe = cookingPot.getMatchingRecipe(input).orElse(null);
		}
		if (recipe != null && cookingPot.canCook(recipe.value())) {
			didInventoryChange = cookingPot.processCooking(recipe, input);
		} else if (cookingPot.cookTime > 0) {
			cookingPot.cookTime = Mth.clamp(cookingPot.cookTime - 2, 0, cookingPot.cookTimeTotal);
		}

		didInventoryChange |= cookingPot.moveMealToOutput();

		if (didInventoryChange) {
			cookingPot.inventoryChanged();
		}
	}


	public static void animationTick(Level level, BlockPos pos, BlockState state, CopperPotBlockEntity cookingPot) {
		if (cookingPot.isHeated(level, pos)) {
			RandomSource random = level.random;
			if (random.nextFloat() < 0.2F) {
				double x = (double) pos.getX() + 0.5D + (random.nextDouble() * 0.6D - 0.3D);
				double y = (double) pos.getY() + 0.7D;
				double z = (double) pos.getZ() + 0.5D + (random.nextDouble() * 0.6D - 0.3D);
				level.addParticle(ParticleTypes.BUBBLE_POP, x, y, z, 0.0D, 0.0D, 0.0D);
			}
			if (random.nextFloat() < 0.05F) {
				double x = (double) pos.getX() + 0.5D + (random.nextDouble() * 0.4D - 0.2D);
				double y = (double) pos.getY() + 0.5D;
				double z = (double) pos.getZ() + 0.5D + (random.nextDouble() * 0.4D - 0.2D);
				double motionY = random.nextBoolean() ? 0.015D : 0.005D;
				level.addParticle(ModParticleTypes.STEAM.get(), x, y, z, 0.0D, motionY, 0.0D);
			}
		}
	}

	// Leave ingredient slots 4 and 5 empty in Farmer's Delight's six-slot recipe input.
	public RecipeWrapper createFakeRecipeWrapper() {
		ItemStackHandler handler = new ItemStackHandler(INVENTORY_SIZE + 2);
		for (int i = 0; i < INVENTORY_SIZE; i++) {
			handler.setStackInSlot(i < MEAL_DISPLAY_SLOT ? i : i + 2, inventory.getStackInSlot(i));
		}
		return new RecipeWrapper(handler);
	}

	private Optional<RecipeHolder<CookingPotRecipe>> getMatchingRecipe(RecipeWrapper input) {
		if (level == null) return Optional.empty();
		var recipe = findRecipe(MDRecipeTypes.COPPER_POT_COOKING.get(), input)
				.or(() -> findRecipe(ModRecipeTypes.COOKING.get(), input));
		recipe.ifPresent(found -> lastCookingRecipe = found.id());
		return recipe;
	}

	private Optional<RecipeHolder<CookingPotRecipe>> findRecipe(RecipeType<CookingPotRecipe> type, RecipeWrapper input) {
		RecipeManager manager = level.getRecipeManager();
		var match = manager.getRecipeFor(type, input, level, lastCookingRecipe);
		if (match.isEmpty() || MDDataMaps.isCopperPotRecipeAllowed(match.get(), level.registryAccess())) {
			return match;
		}
		return manager.getAllRecipesFor(type).stream()
				.filter(candidate -> candidate != match.get() && candidate.value().matches(input, level))
				.filter(candidate -> MDDataMaps.isCopperPotRecipeAllowed(candidate, level.registryAccess()))
				.findFirst();
	}

	public ItemStack getContainer() {
		return resolveMealContainer(getMeal(), mealContainerStack);
	}

	private static ItemStack resolveMealContainer(ItemStack meal, ItemStack storedContainer) {
		if (meal.isEmpty()) {
			return ItemStack.EMPTY;
		}
		if (!storedContainer.isEmpty()) {
			return storedContainer;
		}
		return BowlConversionDataMap.getConversion(meal) != null
				? getServingContainer(meal) : meal.getCraftingRemainingItem();
	}

	private boolean hasInput() {
		for (int i = 0; i < MEAL_DISPLAY_SLOT; ++i) {
			if (!inventory.getStackInSlot(i).isEmpty()) return true;
		}
		return false;
	}

	protected boolean canCook(CookingPotRecipe recipe) {
		return level != null && hasInput() && prepareMeal(recipe, createFakeRecipeWrapper()) != null;
	}

	private record Meal(ItemStack result, ItemStack container, ItemStack fullContainer) {
	}

	@Nullable
	private Meal prepareMeal(CookingPotRecipe recipe, RecipeWrapper input) {
		ItemStack result = applyRecipeComponents(recipe.assemble(input, level.registryAccess()));
		if (result.isEmpty()) return null;

		Optional<ItemStack> cup = CupConversionDataMap.getCupVariant(result);
		ItemStack serving = cup.orElse(result);
		ItemStack stored = getMeal();
		if (serving.getCount() > getMealCapacity(serving) - stored.getCount()) return null;
		if (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, serving)) return null;

		ItemStack container = getRecipeMealContainer(recipe, cup);
		ItemStack fullContainer = getFullServingOverride(recipe, cup);
		if (!stored.isEmpty() && (!ItemStack.isSameItemSameComponents(getContainer(), resolveMealContainer(serving, container))
				|| !ItemStack.isSameItemSameComponents(fullServingContainer, fullContainer))) {
			return null;
		}
		return new Meal(serving, container, fullContainer);
	}

	private boolean processCooking(RecipeHolder<CookingPotRecipe> recipe, RecipeWrapper input) {
		++cookTime;
		cookTimeTotal = getCookTime(recipe.value().getCookTime());
		if (cookTime < cookTimeTotal) return false;

		cookTime = 0;
		Meal meal = prepareMeal(recipe.value(), input);
		if (meal == null) return false;

		mealContainerStack = meal.container().copy();
		fullServingContainer = meal.fullContainer().copy();
		ItemStack stored = getMeal();
		if (stored.isEmpty()) {
			inventory.setStackInSlot(MEAL_DISPLAY_SLOT, meal.result().copy());
		} else {
			stored.grow(meal.result().getCount());
		}
		setRecipeUsed(recipe);

		for (int i = 0; i < MEAL_DISPLAY_SLOT; ++i) {
			ItemStack slotStack = inventory.getStackInSlot(i);
			if (slotStack.hasCraftingRemainingItem()) {
				ejectIngredientRemainder(slotStack.getCraftingRemainingItem());
			} else if (INGREDIENT_REMAINDER_OVERRIDES.containsKey(slotStack.getItem())) {
				ejectIngredientRemainder(INGREDIENT_REMAINDER_OVERRIDES.get(slotStack.getItem()).getDefaultInstance());
			}
			if (!slotStack.isEmpty())
				slotStack.shrink(1);
		}
		return true;
	}

	private static ItemStack getRecipeMealContainer(CookingPotRecipe recipe, Optional<ItemStack> cupVariant) {
		return cupVariant.isPresent() ? getServingContainer(cupVariant.get()) : recipe.getOutputContainer();
	}

	private static ItemStack getFullServingOverride(CookingPotRecipe recipe, Optional<ItemStack> cupVariant) {
		ItemStack override = recipe.getOutputContainer();
		if (override.isEmpty() || cupVariant.isEmpty()) {
			return ItemStack.EMPTY;
		}
		return BowlConversionDataMap.getBowlVariant(cupVariant.get())
				.filter(serving -> !ItemStack.isSameItemSameComponents(getServingContainer(serving), override))
				.map(serving -> override).orElse(ItemStack.EMPTY);
	}

	private ItemStack applyRecipeComponents(ItemStack resultStack) {
		if (resultStack.is(Items.SUSPICIOUS_STEW)
				&& resultStack.getOrDefault(DataComponents.SUSPICIOUS_STEW_EFFECTS, SuspiciousStewEffects.EMPTY).effects().isEmpty()) {
			for (int i = 0; i < MEAL_DISPLAY_SLOT; ++i) {
				SuspiciousEffectHolder effectHolder = SuspiciousEffectHolder.tryGet(inventory.getStackInSlot(i).getItem());
				if (effectHolder != null) {
					resultStack.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effectHolder.getSuspiciousEffects());
					break;
				}
			}
		}
		return resultStack;
	}

	protected void ejectIngredientRemainder(ItemStack remainderStack) {
		Direction direction = getBlockState().getValue(CookingPotBlock.FACING).getCounterClockWise();
		double x = worldPosition.getX() + 0.5 + (direction.getStepX() * 0.25);
		double y = worldPosition.getY() + 0.7;
		double z = worldPosition.getZ() + 0.5 + (direction.getStepZ() * 0.25);
		ItemUtils.spawnItemEntity(level, remainderStack, x, y, z,
				direction.getStepX() * 0.08F, 0.25F, direction.getStepZ() * 0.08F);
	}

	@Override
	public void setRecipeUsed(@Nullable RecipeHolder<?> recipe) {
		if (recipe != null) {
			ResourceLocation recipeID = recipe.id();
			usedRecipeTracker.addTo(recipeID, 1);
		}
	}

	@Nullable
	@Override
	public RecipeHolder<?> getRecipeUsed() {
		return null;
	}

	@Override
	public void awardUsedRecipes(Player player, List<ItemStack> items) {
		List<RecipeHolder<?>> usedRecipes = getUsedRecipesAndPopExperience(player.level(), player.position());
		player.awardRecipes(usedRecipes);
		usedRecipeTracker.clear();
	}

	public List<RecipeHolder<?>> getUsedRecipesAndPopExperience(Level level, Vec3 pos) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return List.of();
		}
		List<RecipeHolder<?>> list = Lists.newArrayList();

		for (Object2IntMap.Entry<ResourceLocation> entry : usedRecipeTracker.object2IntEntrySet()) {
			level.getRecipeManager().byKey(entry.getKey()).ifPresent((recipe) -> {
				if (recipe.value() instanceof CookingPotRecipe cookingRecipe) {
					list.add(recipe);
					splitAndSpawnExperience(serverLevel, pos, entry.getIntValue(), cookingRecipe.getExperience());
				}
			});
		}

		return list;
	}

	private static void splitAndSpawnExperience(ServerLevel level, Vec3 pos, int craftedAmount, float experience) {
		int expTotal = Mth.floor((float) craftedAmount * experience);
		float expFraction = Mth.frac((float) craftedAmount * experience);
		if (expFraction != 0.0F && Math.random() < (double) expFraction) {
			++expTotal;
		}

		ExperienceOrb.award(level, pos, expTotal);
	}

	public boolean isHeated() {
		if (level == null) return false;
		return this.isHeated(level, worldPosition);
	}

	public ItemStackHandler getInventory() {
		return inventory;
	}

	public ItemStack getMeal() {
		return inventory.getStackInSlot(MEAL_DISPLAY_SLOT);
	}

	public NonNullList<ItemStack> getDroppableInventory() {
		NonNullList<ItemStack> drops = NonNullList.create();
		for (int i = 0; i < INVENTORY_SIZE; ++i) {
			if (i != MEAL_DISPLAY_SLOT) {
				drops.add(inventory.getStackInSlot(i));
			}
		}
		return drops;
	}

	private boolean moveMealToOutput() {
		ItemStack mealStack = getMeal();
		if (mealStack.isEmpty()) {
			return false;
		}

		ItemStack containerStack = inventory.getStackInSlot(CONTAINER_SLOT);
		Serving serving = containerStack.isEmpty() ? Serving.EMPTY : findServing(containerStack);
		if (serving.stack().isEmpty()) {
			containerStack = ItemStack.EMPTY;
			serving = findServing(containerStack);
		}
		if (!serving.isAvailable(mealStack)) {
			return false;
		}

		ItemStack servingStack = serving.stack();
		ItemStack outputStack = inventory.getStackInSlot(OUTPUT_SLOT);
		if (!outputStack.isEmpty() && !ItemStack.isSameItemSameComponents(outputStack, servingStack)) {
			return false;
		}
		int servingCount = Math.min(mealStack.getCount() / serving.cost(), servingStack.getMaxStackSize() - outputStack.getCount());
		if (!containerStack.isEmpty()) {
			servingCount = Math.min(servingCount, containerStack.getCount());
		}
		if (servingCount <= 0) {
			return false;
		}

		mealStack.shrink(servingCount * serving.cost());
		if (!containerStack.isEmpty()) {
			containerStack.shrink(servingCount);
		}
		if (outputStack.isEmpty()) {
			inventory.setStackInSlot(OUTPUT_SLOT, servingStack.copyWithCount(servingCount));
		} else {
			outputStack.grow(servingCount);
		}
		return true;
	}

	public ItemStack useHeldItemOnMeal(ItemStack container) {
		if (container.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack mealStack = getMeal();
		Serving serving = findServing(container);
		if (serving.isAvailable(mealStack)) {
			container.shrink(1);
			mealStack.shrink(serving.cost());
			inventoryChanged();
			return serving.stack();
		}
		return ItemStack.EMPTY;
	}

	public boolean isContainerValid(ItemStack containerItem) {
		return !containerItem.isEmpty() && !findServing(containerItem).stack().isEmpty();
	}

	ItemStack getServing(ItemStack containerStack) {
		if (containerStack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		Serving serving = findServing(containerStack);
		return serving.isAvailable(getMeal()) ? serving.stack() : ItemStack.EMPTY;
	}

	private Serving findServing(ItemStack containerStack) {
		return findServing(getMeal(), getContainer(), fullServingContainer, containerStack);
	}

	ItemStack getFullServingContainer(ItemStack bowlStack) {
		return fullServingContainer.isEmpty() ? getServingContainer(bowlStack) : fullServingContainer;
	}

	private static Serving findServing(ItemStack mealStack, ItemStack mealContainerStack, ItemStack fullServingContainer, ItemStack containerStack) {
		if (mealStack.isEmpty()) {
			return Serving.EMPTY;
		}
		boolean matchesMealContainer = ItemStack.isSameItem(mealContainerStack, containerStack);
		if (containerStack.isEmpty() && matchesMealContainer) {
			return new Serving(mealStack.copyWithCount(1), 1);
		}

		var bowlConversion = BowlConversionDataMap.getConversion(mealStack);
		if (bowlConversion != null && (!matchesMealContainer || mealStack.getCount() >= bowlConversion.servingCost())) {
			ItemStack bowlStack = mealStack.transmuteCopy(bowlConversion.bowlVariant().value(), 1);
			ItemStack bowlContainer = fullServingContainer.isEmpty() ? getServingContainer(bowlStack) : fullServingContainer;
			if (ItemStack.isSameItem(bowlContainer, containerStack)) {
				return new Serving(bowlStack, bowlConversion.servingCost());
			}
		}
		return matchesMealContainer ? new Serving(mealStack.copyWithCount(1), 1) : Serving.EMPTY;
	}

	private record Serving(ItemStack stack, int cost) {
		private static final Serving EMPTY = new Serving(ItemStack.EMPTY, 0);

		private boolean isAvailable(ItemStack mealStack) {
			return !stack.isEmpty() && mealStack.getCount() >= cost;
		}
	}

	@Override
	public Component getName() {
		return customName != null ? customName : Component.translatable("minersdelight.container.cooking_pot");
	}

	@Override
	public Component getDisplayName() {
		return getName();
	}

	@Override
	@Nullable
	public Component getCustomName() {
		return customName;
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory player, Player entity) {
		return new CopperPotMenu(id, player, this, cookingPotData);
	}

	@Override
	public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
		buffer.writeBlockPos(worldPosition);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return writeItems(new CompoundTag(), registries);
	}

	@Override
	protected void applyImplicitComponents(BlockEntity.DataComponentInput componentInput) {
		super.applyImplicitComponents(componentInput);
		this.customName = componentInput.get(DataComponents.CUSTOM_NAME);
		getInventory().setStackInSlot(MEAL_DISPLAY_SLOT, componentInput.getOrDefault(ModDataComponents.MEAL, ItemStackWrapper.EMPTY).getStack().copy());
		this.mealContainerStack = componentInput.getOrDefault(ModDataComponents.CONTAINER, ItemStackWrapper.EMPTY).getStack().copy();
		this.fullServingContainer = componentInput.getOrDefault(MDDataComponents.FULL_SERVING_CONTAINER, ItemStackWrapper.EMPTY).getStack().copy();
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(DataComponents.CUSTOM_NAME, this.customName);
		if (!getMeal().isEmpty()) {
			components.set(ModDataComponents.MEAL, new ItemStackWrapper(getMeal().copy()));
			if (!fullServingContainer.isEmpty()) {
				components.set(MDDataComponents.FULL_SERVING_CONTAINER, new ItemStackWrapper(fullServingContainer.copy()));
			}
		}
		if (!getContainer().isEmpty()) {
			components.set(ModDataComponents.CONTAINER, new ItemStackWrapper(getContainer().copy()));
		}
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		tag.remove("CustomName");
		tag.remove("meal");
		tag.remove("container");
		tag.remove("FullServingContainer");
	}

	private ItemStackHandler createHandler() {
		return new ItemStackHandler(INVENTORY_SIZE)
		{
			@Override
			public int getSlotLimit(int slot) {
				return slot == MEAL_DISPLAY_SLOT ? MAX_STORED_MEAL_COUNT : super.getSlotLimit(slot);
			}

			@Override
			protected int getStackLimit(int slot, ItemStack stack) {
				return slot == MEAL_DISPLAY_SLOT ? getMealCapacity(stack) : super.getStackLimit(slot, stack);
			}

			@Override
			protected void onContentsChanged(int slot) {
				inventoryChanged();
			}
		};
	}

	private ContainerData createIntArray() {
		return new ContainerData()
		{
			@Override
			public int get(int index) {
				return switch (index) {
					case 0 -> CopperPotBlockEntity.this.cookTime;
					case 1 -> CopperPotBlockEntity.this.cookTimeTotal;
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
				switch (index) {
					case 0 -> CopperPotBlockEntity.this.cookTime = value;
					case 1 -> CopperPotBlockEntity.this.cookTimeTotal = value;
				}
			}

			@Override
			public int getCount() {
				return 2;
			}
		};
	}
}