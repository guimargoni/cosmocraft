package com.cosmocraft.world.act1;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Builds the places of Act 1 (DESIGN: "Campanha", Ato 1): the Colosseum of the Galactic War and the camp of the
 * Black Knights. Only the server places these blocks, once per world; players never break or place anything.
 */
public final class Act1Builder {
    /** Inner radius of the sand floor and outer radius of the stands. */
    public static final int FLOOR = 14, OUTER = 22;

    private Act1Builder() {}

    /** Ground height at a column (generates the chunk if needed). */
    public static int ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    /**
     * Looks around a wished spot for flat dry ground (small height difference, no water) and returns it at ground level.
     */
    public static BlockPos findFlat(ServerLevel level, BlockPos wish, int search, int size) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dx = -search; dx <= search; dx += 8) {
            for (int dz = -search; dz <= search; dz += 8) {
                int cx = wish.getX() + dx, cz = wish.getZ() + dz;
                int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
                boolean water = false;
                for (int sx = -size; sx <= size; sx += size / 2) {
                    for (int sz = -size; sz <= size; sz += size / 2) {
                        int h = ground(level, cx + sx, cz + sz);
                        min = Math.min(min, h);
                        max = Math.max(max, h);
                        BlockPos top = new BlockPos(cx + sx, level.getHeight(Heightmap.Types.WORLD_SURFACE, cx + sx, cz + sz) - 1, cz + sz);
                        water |= !level.getFluidState(top).isEmpty();
                    }
                }
                double score = (max - min) + (water ? 40 : 0) + Math.sqrt(dx * dx + dz * dz) * 0.05;
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(cx, ground(level, cx, cz), cz);
                }
            }
        }
        return best;
    }

    /** Flattens a disc around center to center's height: fills below, clears above. */
    public static void flatten(ServerLevel level, BlockPos center, int radius, int clear) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) {
                    continue;
                }
                for (int y = -8; y < 0; y++) {
                    BlockPos p = center.offset(x, y, z);
                    if (level.getBlockState(p).isAir() || !level.getFluidState(p).isEmpty() || level.getBlockState(p).canBeReplaced()) {
                        level.setBlock(p, y == -1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState(), 2);
                    }
                }
                level.setBlock(center.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int y = 0; y <= clear; y++) {
                    level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    /** The Colosseum: a sand arena surrounded by a wall and stepped stands, with four gates. center = floor level. */
    public static void colosseum(ServerLevel level, BlockPos c, RandomSource random) {
        flatten(level, c, OUTER + 4, 16);
        BlockState[] floor = {Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState(), Blocks.SAND.defaultBlockState()};
        for (int x = -OUTER; x <= OUTER; x++) {
            for (int z = -OUTER; z <= OUTER; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > OUTER + 0.5) {
                    continue;
                }
                boolean gate = Math.abs(x) <= 2 || Math.abs(z) <= 2;
                if (d <= FLOOR) {
                    set(level, c.offset(x, -1, z), d > FLOOR - 1 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : floor[random.nextInt(floor.length)]);
                    continue;
                }
                // wall and stands: higher as they go out
                int step = (int) (d - FLOOR);
                int height = d <= FLOOR + 1.5 ? 3 : 2 + step;
                if (gate) {
                    set(level, c.offset(x, -1, z), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    if (d > OUTER - 1) {
                        // arch over the gate
                        for (int y = 5; y <= height; y++) {
                            set(level, c.offset(x, y, z), Blocks.CUT_SANDSTONE.defaultBlockState());
                        }
                    }
                    continue;
                }
                for (int y = -1; y < height; y++) {
                    set(level, c.offset(x, y, z), y == height - 1 && step > 1 ? Blocks.SMOOTH_STONE_SLAB.defaultBlockState()
                            : (y % 3 == 0 ? Blocks.CUT_SANDSTONE.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState()));
                }
                if (d > OUTER - 0.6) {
                    // outer wall with columns
                    for (int y = height; y < height + 3; y++) {
                        set(level, c.offset(x, y, z), (x + z) % 4 == 0 ? Blocks.QUARTZ_PILLAR.defaultBlockState() : Blocks.SANDSTONE_WALL.defaultBlockState());
                    }
                }
            }
        }
        // torches on the inner wall and banners of the Graad Foundation colors
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16;
            int x = (int) Math.round(Math.cos(a) * (FLOOR + 1)), z = (int) Math.round(Math.sin(a) * (FLOOR + 1));
            if (Math.abs(x) <= 2 || Math.abs(z) <= 2) {
                continue;
            }
            set(level, c.offset(x, 3, z), Blocks.LANTERN.defaultBlockState());
        }
        // the big ring in the middle where fighters face each other
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int d2 = x * x + z * z;
                if (d2 <= 25 && d2 > 16) {
                    set(level, c.offset(x, -1, z), Blocks.RED_SANDSTONE.defaultBlockState());
                }
            }
        }
    }

    /** Opens the four gates of a Colosseum built before the fix (the outer wall covered them). */
    public static void carveGates(ServerLevel level, BlockPos c) {
        for (int dir = 0; dir < 4; dir++) {
            for (int d = FLOOR; d <= OUTER + 3; d++) {
                for (int w = -2; w <= 2; w++) {
                    int x = dir == 0 ? d : dir == 1 ? -d : w, z = dir == 2 ? d : dir == 3 ? -d : w;
                    set(level, c.offset(x, -1, z), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
                    for (int y = 0; y <= 4; y++) {
                        set(level, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    /** The Black Knights' camp: dark tents, a campfire and stakes. center = ground level. */
    public static void camp(ServerLevel level, BlockPos c, RandomSource random) {
        flatten(level, c, 14, 10);
        for (int x = -14; x <= 14; x++) {
            for (int z = -14; z <= 14; z++) {
                if (x * x + z * z <= 196 && random.nextInt(3) == 0) {
                    set(level, c.offset(x, -1, z), random.nextBoolean() ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PODZOL.defaultBlockState());
                }
            }
        }
        set(level, c, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        int[][] tents = {{7, 0}, {-7, 2}, {1, 8}, {-2, -8}};
        for (int[] t : tents) {
            tent(level, c.offset(t[0], 0, t[1]));
        }
        // stakes around the camp
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI * 2 / 20;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 12), 0, (int) Math.round(Math.sin(a) * 12));
            set(level, p, Blocks.DARK_OAK_FENCE.defaultBlockState());
            if (i % 4 == 0) {
                set(level, p.above(), Blocks.DARK_OAK_FENCE.defaultBlockState());
                set(level, p.above(2), Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
    }

    public static void tent(ServerLevel level, BlockPos p) {
        for (int y = 0; y <= 2; y++) {
            int r = 2 - y;
            for (int x = -r; x <= r; x++) {
                for (int z = -2; z <= 2; z++) {
                    boolean edge = Math.abs(x) == r;
                    set(level, p.offset(x, y, z), edge ? Blocks.BLACK_WOOL.defaultBlockState()
                            : y == 0 && z != 2 ? Blocks.AIR.defaultBlockState() : Blocks.GRAY_WOOL.defaultBlockState());
                }
            }
        }
        set(level, p.offset(0, 3, 0), Blocks.PURPLE_WOOL.defaultBlockState());
        set(level, p.offset(0, 0, -2), Blocks.AIR.defaultBlockState());
        set(level, p.offset(0, 1, -2), Blocks.AIR.defaultBlockState());
        set(level, p.offset(0, 0, 0), Blocks.BLACK_CARPET.defaultBlockState());
        set(level, p.offset(1, 0, 1), Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
    }
}
