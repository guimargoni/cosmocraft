package com.cosmocraft.world.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;

/**
 * Builds one instance of the Death Queen Island (tier 1 dungeon) in the dungeon dimension: a floating volcanic
 * island with an entrance, two arenas separated by gates, the boss arena in front of the volcano and a sealed
 * treasure room. Only the server places these blocks; players never break or place anything.
 */
public final class IslandBuilder {
    /** Positions of the parts, relative to the origin. */
    public static final BlockPos ENTRANCE = new BlockPos(0, 1, 22);
    public static final BlockPos ARENA_1 = new BlockPos(0, 1, 8);
    public static final BlockPos ARENA_2 = new BlockPos(0, 1, -8);
    public static final BlockPos BOSS = new BlockPos(0, 1, -27);
    public static final BlockPos TREASURE = new BlockPos(16, 1, -8);
    public static final int GATE_1_Z = 15, GATE_2_Z = 0, GATE_3_Z = -17;
    /** West wall of the treasure room, where the sealed door is. */
    public static final int TREASURE_DOOR_X = 12;
    /** Height of the invisible barrier above the walls. */
    private static final int WALL_TOP = 40;

    private IslandBuilder() {}

    private static boolean inside(int x, int z) {
        if (Math.abs(x) <= 3 && z <= 26 && z >= -30) {
            return true; // main path
        }
        if (disc(x, z, ENTRANCE, 6) || disc(x, z, ARENA_1, 10) || disc(x, z, ARENA_2, 10) || disc(x, z, BOSS, 13) || disc(x, z, new BlockPos(0, 0, -42), 12)) {
            return true;
        }
        return x >= 7 && x <= 20 && z >= -13 && z <= -3; // treasure platform
    }

    private static boolean disc(int x, int z, BlockPos c, int r) {
        int dx = x - c.getX(), dz = z - c.getZ();
        return dx * dx + dz * dz <= r * r;
    }

    private static void set(ServerLevel level, BlockPos origin, int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, y, z), state, 2);
    }

    public static void build(ServerLevel level, BlockPos origin, RandomSource random) {
        // make sure the chunks exist
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -4; cz <= 2; cz++) {
                level.getChunk((origin.getX() >> 4) + cx, (origin.getZ() >> 4) + cz);
            }
        }
        BlockState[] surface = {Blocks.BLACKSTONE.defaultBlockState(), Blocks.BASALT.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE.defaultBlockState(), Blocks.COBBLED_DEEPSLATE.defaultBlockState()};
        // ---- island body ----
        for (int x = -24; x <= 24; x++) {
            for (int z = -56; z <= 30; z++) {
                if (!inside(x, z)) {
                    continue;
                }
                int depth = 4 + random.nextInt(3) + (random.nextInt(14) == 0 ? 4 + random.nextInt(6) : 0);
                for (int y = -depth; y < 0; y++) {
                    set(level, origin, x, y, z, random.nextBoolean() ? Blocks.BASALT.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
                }
                BlockState top = random.nextInt(18) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : surface[random.nextInt(surface.length)];
                set(level, origin, x, 0, z, top);
            }
        }
        // ---- path and arenas ----
        for (int z = -30; z <= 26; z++) {
            for (int x = -2; x <= 2; x++) {
                set(level, origin, x, 0, z, Blocks.SMOOTH_BASALT.defaultBlockState());
            }
        }
        arena(level, origin, ARENA_1, 8);
        arena(level, origin, ARENA_2, 8);
        arena(level, origin, BOSS, 11);
        arena(level, origin, ENTRANCE, 4);
        // ---- lava pools away from the path ----
        for (int i = 0; i < 18; i++) {
            int x = -20 + random.nextInt(41), z = -50 + random.nextInt(76);
            if (Math.abs(x) <= 4 || !inside(x, z) || disc(x, z, ARENA_1, 9) || disc(x, z, ARENA_2, 9) || disc(x, z, BOSS, 12) || x >= 6) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (inside(x + dx, z + dz) && Math.abs(x + dx) > 3) {
                        set(level, origin, x + dx, 0, z + dz, Blocks.LAVA.defaultBlockState());
                        set(level, origin, x + dx, -1, z + dz, Blocks.MAGMA_BLOCK.defaultBlockState());
                    }
                }
            }
        }
        // ---- volcano ----
        BlockPos v = new BlockPos(0, 0, -44);
        for (int h = 0; h <= 20; h++) {
            int r = (int) Math.round(11 * (1 - h / 23.0));
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z > r * r) {
                        continue;
                    }
                    boolean crater = h >= 17 && x * x + z * z <= 4;
                    BlockState state = crater ? Blocks.LAVA.defaultBlockState()
                            : random.nextInt(10) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                            : random.nextBoolean() ? Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y) : Blocks.BLACKSTONE.defaultBlockState();
                    set(level, origin, v.getX() + x, h + 1, v.getZ() + z, state);
                }
            }
        }
        // the volcano foot reaches the boss arena: carve it again so the floor is clean
        arena(level, origin, BOSS, 11);
        // lava falls down the slope towards the boss arena
        for (int h = 18; h >= 2; h--) {
            int r = (int) Math.round(11 * (1 - (h - 1) / 23.0));
            if (!disc(-2, v.getZ() + r, BOSS, 12)) {
                set(level, origin, -2, h, v.getZ() + r, Blocks.MAGMA_BLOCK.defaultBlockState());
                set(level, origin, 2, h, v.getZ() + r, Blocks.MAGMA_BLOCK.defaultBlockState());
            }
        }
        // ---- lanterns along the path ----
        for (int z = 24; z >= -26; z -= 6) {
            for (int side = -1; side <= 1; side += 2) {
                for (int y = 1; y <= 2; y++) {
                    set(level, origin, side * 4, y, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
                }
                set(level, origin, side * 4, 3, z, Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
        // ---- treasure room (sealed) ----
        int tx = TREASURE.getX(), tz = TREASURE.getZ();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                for (int y = 0; y <= 5; y++) {
                    boolean wall = Math.abs(x) == 4 || Math.abs(z) == 4 || y == 0 || y == 5;
                    set(level, origin, tx + x, y, tz + z, wall
                            ? (y == 0 ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState())
                            : Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int z = -1; z <= 1; z++) {
            for (int y = 1; y <= 3; y++) {
                set(level, origin, TREASURE_DOOR_X, y, tz + z, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
        }
        set(level, origin, tx, 4, tz, Blocks.SHROOMLIGHT.defaultBlockState());
        // a real doorway: gold columns, an arch on top, a gold path and lanterns, so nobody walks past it
        for (int y = 1; y <= 5; y++) {
            set(level, origin, TREASURE_DOOR_X - 1, y, tz - 2, Blocks.GOLD_BLOCK.defaultBlockState());
            set(level, origin, TREASURE_DOOR_X - 1, y, tz + 2, Blocks.GOLD_BLOCK.defaultBlockState());
        }
        for (int z = -2; z <= 2; z++) {
            set(level, origin, TREASURE_DOOR_X - 1, 5, tz + z, Blocks.GOLD_BLOCK.defaultBlockState());
            set(level, origin, TREASURE_DOOR_X - 1, 6, tz + z, Math.abs(z) == 2 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState());
        }
        set(level, origin, TREASURE_DOOR_X - 1, 7, tz, Blocks.SHROOMLIGHT.defaultBlockState());
        set(level, origin, TREASURE_DOOR_X - 1, 1, tz - 3, Blocks.SOUL_LANTERN.defaultBlockState());
        set(level, origin, TREASURE_DOOR_X - 1, 1, tz + 3, Blocks.SOUL_LANTERN.defaultBlockState());
        set(level, origin, TREASURE_DOOR_X - 1, 6, tz - 2, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        for (int x = 5; x <= TREASURE_DOOR_X - 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(level, origin, x, 0, tz + z, z == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState());
            }
        }
        // ---- walls across the island at the gates (the gate is the only way through) ----
        for (int gz : new int[] {GATE_1_Z, GATE_2_Z, GATE_3_Z}) {
            for (int x = -30; x <= 30; x++) {
                boolean island = inside(x, gz);
                for (int y = -12; y <= WALL_TOP; y++) {
                    BlockState state;
                    if (island && y >= 1 && y <= 6 && (Math.abs(x) > 2 || y >= 5)) {
                        // stone wall, with a lintel over the gate
                        state = y == 6 && Math.abs(x) == 3 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                    } else if (y > 6 || (!island && y >= -12)) {
                        // invisible barrier: no jumping over the wall nor around it over the void
                        state = Blocks.BARRIER.defaultBlockState();
                    } else {
                        continue;
                    }
                    set(level, origin, x, y, gz, state);
                }
            }
        }
        // ---- gates ----
        gate(level, origin, GATE_1_Z, true);
        gate(level, origin, GATE_2_Z, true);
        gate(level, origin, GATE_3_Z, true);
    }

    private static void arena(ServerLevel level, BlockPos origin, BlockPos c, int r) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int d2 = x * x + z * z;
                if (d2 > r * r) {
                    continue;
                }
                boolean ring = d2 > (r - 1) * (r - 1);
                set(level, origin, c.getX() + x, 0, c.getZ() + z, ring ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                for (int y = 1; y <= 6; y++) {
                    set(level, origin, c.getX() + x, y, c.getZ() + z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        if (r >= 8) {
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI * 2 / 6 + Math.PI / 6;
                int px = c.getX() + (int) Math.round(Math.cos(a) * (r + 1)), pz = c.getZ() + (int) Math.round(Math.sin(a) * (r + 1));
                if (Math.abs(px) <= 3) {
                    continue; // keep the path free
                }
                for (int y = 1; y <= 5; y++) {
                    set(level, origin, px, y, pz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                }
                set(level, origin, px, 6, pz, Blocks.SHROOMLIGHT.defaultBlockState());
            }
        }
    }

    /** Iron bars across the path at z; closed = place, open = remove. */
    public static void gate(ServerLevel level, BlockPos origin, int z, boolean closed) {
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 4; y++) {
                level.setBlock(origin.offset(x, y, z), closed ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** Opens the sealed treasure room. */
    public static void openTreasure(ServerLevel level, BlockPos origin) {
        for (int z = -1; z <= 1; z++) {
            for (int y = 1; y <= 3; y++) {
                level.setBlock(origin.offset(TREASURE_DOOR_X, y, TREASURE.getZ() + z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
