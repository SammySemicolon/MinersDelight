package com.sammy.minersdelight.content.worldgen;

import com.sammy.minersdelight.content.block.*;
import com.sammy.minersdelight.setup.*;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.core.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.*;

import static com.sammy.minersdelight.content.block.WildCaveCarrotBlock.modifyState;

public class WildCaveCropFeature extends Feature<WildCaveCropFeatureConfiguration> {
    private static final int MIN_DEPTH_BELOW_SURFACE = 12;
    private static final int MAX_PATCH_RADIUS = 13;
    private static final Direction[] HORIZONTAL_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private enum PatchCharacter {
        LUSH(1.3F, 1, 0.32F, 0.58F),
        BALANCED(1.5F, 0, 0.24F, 0.72F),
        WEATHERED(1.7F, -1, 0.16F, 0.84F);

        final float stretch;
        final int plantVariation;
        final float nearbyRootChance;
        final float coarseChance;

        PatchCharacter(float stretch, int plantVariation, float nearbyRootChance, float coarseChance) {
            this.stretch = stretch;
            this.plantVariation = plantVariation;
            this.nearbyRootChance = nearbyRootChance;
            this.coarseChance = coarseChance;
        }

        private static PatchCharacter random(RandomSource random) {
            float roll = random.nextFloat();
            if (roll < 0.35F) {
                return LUSH;
            }
            if (roll < 0.80F) {
                return BALANCED;
            }
            return WEATHERED;
        }
    }

    public WildCaveCropFeature() {
        super(WildCaveCropFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<WildCaveCropFeatureConfiguration> context) {
        WorldGenLevel worldgenlevel = context.level();
        BlockPos blockpos = context.origin();
        WildCaveCropFeatureConfiguration config = context.config();
        RandomSource randomsource = context.random();
        WorldGenerationContext heightContext = new WorldGenerationContext(context.chunkGenerator(), worldgenlevel);
        int minimumY = Math.max(config.minInclusive.resolveY(heightContext), worldgenlevel.getMinBuildHeight() + 1);
        int maximumY = Math.min(config.maxInclusive.resolveY(heightContext), worldgenlevel.getMaxBuildHeight() - 2);

        BlockPos origin = findFloor(worldgenlevel, blockpos.getX(), blockpos.getZ(), blockpos.getY(),
                config.spreadHeight, minimumY, maximumY);
        if (origin == null || !hasRockRoof(worldgenlevel, origin)) {
            return false;
        }

        int y = origin.getY();
        int radius = Math.min(config.spreadWidth, MAX_PATCH_RADIUS);
        int minimumSize = y >= 16 ? 11 : y >= -8 ? 14 : 16;
        int sizeVariation = y >= 16 || y < -32 ? 5 : 6;
        float widthScale = config.spreadWidth / 7.0F;
        int targetSize = minimumSize + randomsource.nextInt(sizeVariation);
        targetSize = Mth.clamp(Math.round(targetSize * widthScale * widthScale), 1, (2 * radius + 1) * (2 * radius + 1));
        PatchCharacter character = PatchCharacter.random(randomsource);
        Long2ObjectMap<BlockPos> columns = growPatch(worldgenlevel, origin, randomsource, radius, targetSize,
                character, minimumY, maximumY);
        if (columns.size() < Math.min(6, targetSize)) {
            return false;
        }

        BoundingBox box = BoundingBox.encapsulatingPositions(columns.values()).orElseThrow();
        boolean ledge = box.getYSpan() == 1 && (
                box.getZSpan() <= 3 && shapeLedge(worldgenlevel, columns, origin, randomsource, box, true)
                || box.getXSpan() <= 3 && shapeLedge(worldgenlevel, columns, origin, randomsource, box, false));
        if (columns.isEmpty()) return false;

        Map<BlockPos, BlockState> edgePlants = new HashMap<>();
        Map<BlockPos, BlockState> vegetation = planVegetation(worldgenlevel, columns, origin, config, character,
                randomsource, edgePlants, minimumY, maximumY, ledge);
        Map<BlockPos, BlockState> ground = planGround(columns, vegetation.keySet(), edgePlants.keySet(), config, character, randomsource);
        if (!ledge) trimExposedSoil(worldgenlevel, origin, ground, vegetation, edgePlants);

        for (Map.Entry<BlockPos, BlockState> entry : ground.entrySet()) {
            worldgenlevel.setBlock(entry.getKey(), entry.getValue(), 2);
        }
        placePlants(worldgenlevel, vegetation);
        placePlants(worldgenlevel, edgePlants);
        return true;
    }

    private static void trimExposedSoil(WorldGenLevel worldgenlevel, BlockPos origin, Map<BlockPos, BlockState> ground,
                                        Map<BlockPos, BlockState> vegetation, Map<BlockPos, BlockState> edgePlants) {
        List<BlockPos> exposedSoil = new ArrayList<>();
        ground.entrySet().removeIf(entry -> {
            BlockPos floorPos = entry.getKey();
            if (!worldgenlevel.getBlockState(floorPos).is(BlockTags.BASE_STONE_OVERWORLD)) {
                return false;
            }
            BlockPos plantPos = floorPos.above();
            BlockState plant = vegetation.get(plantPos);
            if (plant == null) plant = edgePlants.get(plantPos);
            if (plant != null && !plant.canSurvive(worldgenlevel, plantPos)) {
                return false;
            }
            for (Direction direction : HORIZONTAL_DIRECTIONS) {
                if (isEmptyCaveBlock(worldgenlevel.getBlockState(floorPos.relative(direction)))) {
                    if (plant != null && entry.getValue().is(MDTags.CAVE_CARROT_PLANTABLE_ON)
                            && (plant.getBlock() instanceof WildCaveCarrotBlock || plant.getBlock() instanceof GossypiumFlowerBlock)) {
                        exposedSoil.add(floorPos);
                        return false;
                    }
                    return true;
                }
            }
            return false;
        });

        int minimumGround = (vegetation.size() + edgePlants.size() + 1) / 2;
        int shelteredGround = ground.size() - exposedSoil.size();
        int keep = Math.max(0, minimumGround - shelteredGround);
        if (keep > 0 && keep < exposedSoil.size()) {
            exposedSoil.sort(Comparator.comparingDouble(pos -> horizontalDistanceSquared(pos, origin)));
        }
        for (int i = keep; i < exposedSoil.size(); i++) {
            ground.remove(exposedSoil.get(i));
        }
    }

    private static Long2ObjectMap<BlockPos> growPatch(WorldGenLevel level, BlockPos origin, RandomSource random,
                                                      int radius, int targetSize, PatchCharacter character,
                                                      int minimumY, int maximumY) {
        Long2ObjectMap<BlockPos> columns = new Long2ObjectLinkedOpenHashMap<>();
        int length = Math.min(radius, Math.round(Mth.sqrt(targetSize) * (character.stretch + random.nextFloat() * 0.3F)));
        int arms = targetSize >= 16 && random.nextInt(4) == 0 ? 3 : 2;
        float angle = random.nextFloat() * Mth.TWO_PI;
        int mainLength = 0;

        // Try another direction if the patch is too small.
        for (int pass = 0; pass < 2; pass++) {
            columns.clear();
            columns.put(columnKey(origin), origin);
            for (int arm = 0; arm < arms; arm++) {
                int steps = length;
                if (arm == 1) steps = Math.max(1, length - 1 - random.nextInt(2));
                float heading = angle + arm * Mth.PI;
                if (arm == 2) {
                    heading = angle + (random.nextBoolean() ? 1 : -1) * Mth.HALF_PI;
                    steps = 2 + random.nextInt(2);
                }
                float turn = (random.nextFloat() - 0.5F) * 0.6F;
                float x = 0.0F;
                float z = 0.0F;
                int y = origin.getY();
                for (int step = 1; step <= steps && columns.size() < targetSize; step++) {
                    x += Mth.cos(heading);
                    z += Mth.sin(heading);
                    heading += turn + (random.nextFloat() - 0.5F) * 0.7F;
                    int floorX = origin.getX() + Math.round(x);
                    int floorZ = origin.getZ() + Math.round(z);
                    long key = columnKey(floorX, floorZ);
                    if (columns.containsKey(key)) continue;
                    BlockPos floor = findFloor(level, floorX, floorZ, y, 1, minimumY, maximumY);
                    if (floor == null) break;
                    y = floor.getY();
                    columns.put(key, floor);
                }
                if (arm == 0) mainLength = columns.size() - 1;
            }
            if (columns.size() > 3 || columns.size() >= targetSize) break;
            angle += Mth.HALF_PI;
        }

        // Leave at least two blocks after the gap.
        List<BlockPos> path = new ArrayList<>(columns.values());
        BlockPos gap = null;
        if (mainLength >= 5 && random.nextBoolean()) {
            gap = path.remove(2 + random.nextInt(mainLength - 3));
            columns.remove(columnKey(gap));
        }

        // Only widen the original path.
        path.sort(Comparator.comparingDouble(pos -> horizontalDistanceSquared(pos, origin)));
        for (BlockPos anchor : path) {
            if (columns.size() >= targetSize || (columns.size() >= 6 && anchor == path.getLast())) break;
            int start = random.nextInt(HORIZONTAL_DIRECTIONS.length);
            for (int j = 0; j < HORIZONTAL_DIRECTIONS.length; j++) {
                Direction direction = HORIZONTAL_DIRECTIONS[(start + j) % HORIZONTAL_DIRECTIONS.length];
                int x = anchor.getX() + direction.getStepX();
                int z = anchor.getZ() + direction.getStepZ();
                if (Math.abs(x - origin.getX()) > radius || Math.abs(z - origin.getZ()) > radius) continue;
                long key = columnKey(x, z);
                if (columns.containsKey(key) || (gap != null && key == columnKey(gap))) continue;
                BlockPos floor = findFloor(level, x, z, anchor.getY(), 1, minimumY, maximumY);
                if (floor == null) continue;
                columns.put(key, floor);
                if (!fillsSquare(columns, x, z)) break;
                columns.remove(key);
            }
        }
        return columns;
    }

    private static boolean shapeLedge(WorldGenLevel level, Long2ObjectMap<BlockPos> columns, BlockPos origin,
                                      RandomSource random, BoundingBox box, boolean alongX) {
        Direction across = alongX ? Direction.SOUTH : Direction.EAST;
        int axis = origin.get(across.getAxis());
        int first = ledgeEdge(level, origin, across.getOpposite(), axis + 1 - (alongX ? box.minZ() : box.minX()), 3);
        if (first == 0) return false;
        int last = ledgeEdge(level, origin, across, (alongX ? box.maxZ() : box.maxX()) - axis + 1, 4 - Math.abs(first));
        if (last == 0 || (first < 0 && last < 0)) return false;

        columns.clear();
        int width = Math.abs(first) + Math.abs(last) - 1;
        int length = alongX ? box.getXSpan() : box.getZSpan();
        if (width < 2 || length < 5) return true;

        Direction along = alongX ? Direction.EAST : Direction.SOUTH;
        int center = axis + 2 - Math.abs(first);
        BlockPos start = alongX ? new BlockPos(box.minX(), origin.getY(), center) : new BlockPos(center, origin.getY(), box.minZ());
        int gap = length >= 7 ? 3 + random.nextInt(length - 6) : length;
        int resume = gap + (length >= 9 && random.nextBoolean() && length - gap >= 5 ? 2 : 1);
        int side = random.nextBoolean() ? 0 : nextSide(0, width, random);
        for (int i = 0; i < length; i++) {
            if (i >= gap && i < resume) continue;
            boolean tip = i == 0 || i == resume;
            BlockPos row = start.relative(along, i);
            BlockPos forward = row.relative(across, side);
            boolean turn = tip || random.nextInt(2) == 0 || columns.containsKey(columnKey(forward.relative(along, -2)));
            if (turn) side = nextSide(side, width, random);
            BlockPos pos = turn ? row.relative(across, side) : forward;
            if (!isValidPatchPosition(level, pos)) {
                columns.clear();
                break;
            }
            columns.put(columnKey(pos), pos);
            if (tip || i == length - 1 || i == gap - 1 || i == 1 || random.nextFloat() >= 0.25F) continue;
            BlockPos extra = turn ? forward : row.relative(across, nextSide(side, width, random));
            if (columns.containsKey(columnKey(extra.relative(along, -1)))
                    && columns.containsKey(columnKey(extra.relative(along, -2)))) continue;
            if (isValidPatchPosition(level, extra)) columns.put(columnKey(extra), extra);
        }
        return true;
    }

    // Positive for drops, negative for walls.
    private static int ledgeEdge(WorldGenLevel level, BlockPos origin, Direction direction, int first, int limit) {
        for (int i = first; i <= limit; i++) {
            BlockPos pos = origin.relative(direction, i);
            if (isEmptyCaveBlock(level.getBlockState(pos.below()))
                    && isEmptyCaveBlock(level.getBlockState(pos.below(2)))) return i;
            if (level.getBlockState(pos.above()).isSolidRender(level, pos.above())) return -i;
        }
        return 0;
    }

    private static int nextSide(int side, int width, RandomSource random) {
        if (side != 0) return 0;
        return width == 3 && random.nextBoolean() ? 1 : -1;
    }

    private static boolean fillsSquare(Long2ObjectMap<BlockPos> columns, int x, int z) {
        // Three consecutive full rows here would form a 3x3 square containing the new block.
        for (int center = x - 1; center <= x + 1; center++) {
            int rows = 0;
            for (int row = z - 2; row <= z + 2; row++) {
                if (columns.containsKey(columnKey(center, row)) && columns.containsKey(columnKey(center - 1, row))
                        && columns.containsKey(columnKey(center + 1, row))) {
                    if (++rows == 3) return true;
                } else {
                    if (row == z) break;
                    rows = 0;
                }
            }
        }
        return false;
    }

    private static BlockPos findFloor(WorldGenLevel level, int x, int z, int centerY, int verticalSpread,
                                      int minimumY, int maximumY) {
        int maxDistance = Math.min(verticalSpread, Math.max(centerY - minimumY, maximumY - centerY));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int distance = 0; distance <= maxDistance; distance++) {
            cursor.set(x, centerY + distance, z);
            if (cursor.getY() >= minimumY && cursor.getY() <= maximumY && isValidPatchPosition(level, cursor)) {
                return cursor.immutable();
            }

            if (distance > 0) {
                cursor.set(x, centerY - distance, z);
                if (cursor.getY() >= minimumY && cursor.getY() <= maximumY && isValidPatchPosition(level, cursor)) {
                    return cursor.immutable();
                }
            }
        }

        return null;
    }

    private static boolean isValidPatchPosition(WorldGenLevel level, BlockPos pos) {
        if (pos.getY() <= level.getMinBuildHeight() || pos.getY() + 1 >= level.getMaxBuildHeight()) {
            return false;
        }

        return isEmptyCaveBlock(level.getBlockState(pos))
                && isEmptyCaveBlock(level.getBlockState(pos.above()))
                && hasStableGround(level, pos)
                && isUnderground(level, pos)
                && !level.getBiome(pos).is(MDTags.WITHOUT_CAVE_CARROTS);
    }

    private static boolean hasStableGround(WorldGenLevel level, BlockPos pos) {
        BlockPos floorPos = pos.below();
        BlockState floor = level.getBlockState(floorPos);
        return floor.is(MDTags.CAVE_CARROT_GROUND_REPLACEABLES) && floor.isSolidRender(level, floorPos);
    }

    private static boolean isUnderground(WorldGenLevel level, BlockPos pos) {
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ());
        return !level.canSeeSky(pos) && surfaceY - pos.getY() >= MIN_DEPTH_BELOW_SURFACE;
    }

    private static boolean hasRockRoof(WorldGenLevel level, BlockPos pos) {
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ());
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int y = pos.getY() + 1; y < surfaceY; y++) {
            BlockState state = level.getBlockState(cursor.setY(y));
            if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isEmptyCaveBlock(BlockState state) {
        return state.is(Blocks.AIR) || state.is(Blocks.CAVE_AIR);
    }

    private static int countColumnNeighbours(Long2ObjectMap<BlockPos> columns, BlockPos pos) {
        int neighbours = 0;
        for (Direction direction : HORIZONTAL_DIRECTIONS) {
            if (columns.containsKey(columnKey(pos.getX() + direction.getStepX(), pos.getZ() + direction.getStepZ()))) {
                neighbours++;
            }
        }
        return neighbours;
    }

    private static Map<BlockPos, BlockState> planVegetation(WorldGenLevel level, Long2ObjectMap<BlockPos> columns,
                                                             BlockPos origin, WildCaveCropFeatureConfiguration config,
                                                             PatchCharacter character, RandomSource random,
                                                             Map<BlockPos, BlockState> edgePlants, int minimumY, int maximumY, boolean ledge) {
        record Site(BlockPos pos, double score, int neighbours) {}
        NormalNoise noise = level.getLevel().getChunkSource().randomState().getOrCreateNoise(Noises.PATCH);
        double reach = Math.max(1.0D, maximumHorizontalDistanceSquared(columns.values(), origin));
        List<BlockPos> edges = new ArrayList<>();
        List<Site> sites = new ArrayList<>(columns.size());
        for (BlockPos pos : columns.values()) {
            double patch = noise.getValue(pos.getX() * 8.0D, origin.getY(), pos.getZ() * 8.0D);
            double distance = horizontalDistanceSquared(pos, origin) / reach;
            int neighbours = countColumnNeighbours(columns, pos);
            if (neighbours <= 2) edges.add(pos);
            double score = neighbours * 0.22D - distance * 0.65D
                    + patch * 0.7D + random.nextFloat() * 0.5D;
            sites.add(new Site(pos, score, neighbours));
        }
        sites.sort(Comparator.comparingDouble(Site::score).reversed());

        Map<BlockPos, BlockState> plants = new LinkedHashMap<>();
        int size = sites.size();
        int target = Mth.clamp(Math.round(size * 0.4F) + character.plantVariation, 1, 8);
        if (ledge) target = Math.min(target, Math.max(2, Math.round(size * 0.34F)));
        int flowerCount = 0;
        List<BlockPos> group = new ArrayList<>(4);
        for (Site seed : sites) {
            if (plants.size() >= target || (seed.score() < -0.1D && !plants.isEmpty())) break;
            if (nearestDistanceSquared(seed.pos(), plants.keySet()) <= 2.0D) continue;
            group.clear();
            group.add(seed.pos());
            int limit = Math.min(target - plants.size(), 2 + random.nextInt(3));
            double flowerThreshold = seed.score() * (0.45D + random.nextDouble() * 0.4D);
            for (Site site : sites) {
                if (group.size() >= limit || site.score() < -0.25D) break;
                BlockPos pos = site.pos();
                if (pos.equals(seed.pos()) || horizontalDistanceSquared(pos, seed.pos()) > 2.0D) continue;
                if (nearestDistanceSquared(pos, plants.keySet()) <= 2.0D) continue;
                if (group.size() == 3 && maximumHorizontalDistanceSquared(group, pos) <= 2.0D) continue;
                group.add(pos);
                if (site.score() < flowerThreshold) break;
            }
            for (int i = 0; i < group.size(); i++) {
                BlockPos pos = group.get(i);
                boolean flower = i > 0 && i == group.size() - 1;
                BlockState state = (flower ? config.flowerProvider : config.stateProvider).getState(random, pos);
                if (!state.isAir()) {
                    plants.put(pos, state);
                    if (flower) flowerCount++;
                }
            }
        }

        int bushes = size >= 20 ? 3 : size >= 14 ? 2 : 1;
        for (int i = size - 1; i >= 0 && edgePlants.size() < bushes; i--) {
            BlockPos pos = sites.get(i).pos();
            if (sites.get(i).neighbours() > 2 || nearestDistanceSquared(pos, plants.keySet()) <= 1.0D
                    || nearestDistanceSquared(pos, edgePlants.keySet()) <= 2.0D) continue;
            BlockState state = config.edgePlantProvider.getState(random, pos);
            if (!state.isAir()) edgePlants.put(pos, state);
        }
        int outside = Mth.clamp(Math.round(flowerCount * (1.0F + random.nextFloat())), 1, 3);
        if (ledge) outside = Math.min(outside, size >= 11 ? 2 : 1);
        planOutsideVegetation(level, columns, edges, plants, outside, config, random, minimumY, maximumY);
        return plants;
    }

    private static void planOutsideVegetation(WorldGenLevel level, Long2ObjectMap<BlockPos> columns, List<BlockPos> edges,
                                              Map<BlockPos, BlockState> plants, int remaining,
                                              WildCaveCropFeatureConfiguration config, RandomSource random,
                                              int minimumY, int maximumY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int attempts = remaining * 8;
        while (remaining > 0 && attempts-- > 0 && !edges.isEmpty()) {
            BlockPos edge = edges.get(random.nextInt(edges.size()));
            Direction direction = HORIZONTAL_DIRECTIONS[random.nextInt(HORIZONTAL_DIRECTIONS.length)];
            int offset = random.nextInt(3) - 1;
            int x = edge.getX() + 2 * direction.getStepX() + offset * direction.getStepZ();
            int z = edge.getZ() + 2 * direction.getStepZ() - offset * direction.getStepX();
            // Keep flowers at least one block away from the patch.
            pos.set(x, edge.getY(), z);
            if (nearestDistanceSquared(pos, columns.values()) < 4.0D
                    || nearestDistanceSquared(pos, plants.keySet()) < 4.0D) continue;
            pos.setWithOffset(edge, direction);
            if (!isEmptyCaveBlock(level.getBlockState(pos))
                    || !level.getBlockState(pos.below()).is(BlockTags.BASE_STONE_OVERWORLD)) continue;
            BlockPos floor = findFloor(level, x, z, edge.getY(), 1, minimumY, maximumY);
            if (floor == null || !level.getBlockState(floor.below()).is(BlockTags.BASE_STONE_OVERWORLD)
                    || !hasRockRoof(level, floor)) continue;
            BlockState state = config.flowerProvider.getState(random, floor);
            if (!state.isAir() && state.canSurvive(level, floor)) {
                plants.put(floor, state);
                remaining--;
            }
        }
    }

    private static Map<BlockPos, BlockState> planGround(Long2ObjectMap<BlockPos> columns, Set<BlockPos> vegetation,
                                                       Set<BlockPos> edgePlants, WildCaveCropFeatureConfiguration config,
                                                       PatchCharacter character, RandomSource random) {
        Map<BlockPos, BlockState> ground = new LinkedHashMap<>();
        for (BlockPos surfacePos : columns.values()) {
            BlockPos floorPos = surfacePos.below();
            boolean planted = vegetation.contains(surfacePos);
            double vegetationDistanceSquared = nearestDistanceSquared(surfacePos, vegetation);
            boolean nearVegetation = vegetationDistanceSquared <= 2.0D;
            int neighbours = countColumnNeighbours(columns, surfacePos);
            boolean edge = neighbours < 4;
            boolean coarseEdge = edgePlants.contains(surfacePos)
                    || edge && vegetationDistanceSquared > 4.0D && random.nextFloat() < 0.8F;
            float depthRatio = Mth.clamp(-floorPos.getY() / 52.0F, 0.0F, 1.0F);
            BlockState groundState = config.groundProvider.getState(random, floorPos);
            float groundRoll = random.nextFloat();
            float nearbyRootChance = character.nearbyRootChance * Mth.lerp(depthRatio, 1.0F, 0.72F);
            float coarseChance = character.coarseChance + depthRatio * 0.08F;
            if (planted || (nearVegetation && groundRoll < nearbyRootChance)
                    || (!nearVegetation && !coarseEdge && groundRoll < 0.10F)) {
                groundState = config.rootedDirtProvider.getState(random, floorPos);
            } else if ((coarseEdge && groundRoll < coarseChance)
                    || (nearVegetation && groundRoll < nearbyRootChance + 0.14F)
                    || (edge && groundRoll < 0.28F)) {
                groundState = config.coarseDirtProvider.getState(random, floorPos);
            }

            ground.put(floorPos, groundState);
        }
        return ground;
    }

    private static void placePlants(WorldGenLevel level, Map<BlockPos, BlockState> plants) {
        for (Map.Entry<BlockPos, BlockState> entry : plants.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            if (level.isEmptyBlock(pos) && state.canSurvive(level, pos)) {
                level.setBlock(pos, modifyState(level, state, pos), 2);
            }
        }
    }

    private static double nearestDistanceSquared(BlockPos pos, Collection<BlockPos> positions) {
        double nearest = Double.MAX_VALUE;
        for (BlockPos other : positions) {
            nearest = Math.min(nearest, horizontalDistanceSquared(pos, other));
        }
        return nearest;
    }

    private static double maximumHorizontalDistanceSquared(Collection<BlockPos> positions, BlockPos center) {
        double maximum = 0.0D;
        for (BlockPos pos : positions) {
            maximum = Math.max(maximum, horizontalDistanceSquared(pos, center));
        }
        return maximum;
    }

    private static double horizontalDistanceSquared(BlockPos first, BlockPos second) {
        double x = first.getX() - second.getX();
        double z = first.getZ() - second.getZ();
        return x * x + z * z;
    }

    private static long columnKey(BlockPos pos) {
        return columnKey(pos.getX(), pos.getZ());
    }

    private static long columnKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }
}