package com.cosmocraft.world.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Silver Ruins (dungeon 2 of the Sanctuary region): moonlit ruins of white stone floating in the night. Path along
 * -Z: entrance, Hall of the Constellation (puzzle), crumbling bridge over the void (parkour with darts), ambush
 * arena, the arena of the Silver Saint with four wind crystal pedestals, and a sealed treasure room behind it.
 */
public final class RuinsBuilder {
    public static final BlockPos ENTRANCE = new BlockPos(0, 1, 24);
    public static final BlockPos HALL = new BlockPos(0, 1, 6);
    /** Pillars of the constellation (Lyra), in the order the floor lines link them. */
    public static final BlockPos[] PILLARS = {new BlockPos(-6, 1, 10), new BlockPos(-2, 1, 4), new BlockPos(5, 1, 7), new BlockPos(6, 1, 1), new BlockPos(0, 1, -1)};
    public static final int GATE_HALL_Z = -4;
    public static final int BRIDGE_START_Z = -6, BRIDGE_END_Z = -40;
    public static final BlockPos AMBUSH = new BlockPos(0, 1, -52);
    public static final int GATE_AMBUSH_Z = -64;
    public static final BlockPos BOSS = new BlockPos(0, 1, -80);
    public static final BlockPos[] CRYSTALS = {new BlockPos(9, 1, -80), new BlockPos(-9, 1, -80), new BlockPos(0, 1, -71), new BlockPos(0, 1, -89)};
    public static final BlockPos TREASURE = new BlockPos(0, 1, -100);
    public static final int TREASURE_DOOR_Z = -94;

    private static final BlockState[] FLOOR = {Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.CALCITE.defaultBlockState(),
            Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState()};

    private RuinsBuilder() {}

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, BlockState s) {
        level.setBlock(o.offset(x, y, z), s, 2);
    }

    private static void disc(ServerLevel level, BlockPos o, BlockPos c, int r, RandomSource random, int depth) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int d2 = x * x + z * z;
                if (d2 > r * r) {
                    continue;
                }
                for (int y = -depth - (r * r - d2 < r ? 0 : random.nextInt(3)); y < 0; y++) {
                    set(level, o, c.getX() + x, y, c.getZ() + z, random.nextInt(4) == 0 ? Blocks.STONE.defaultBlockState() : Blocks.ANDESITE.defaultBlockState());
                }
                set(level, o, c.getX() + x, -1, c.getZ() + z, d2 > (r - 1) * (r - 1) ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : FLOOR[random.nextInt(FLOOR.length)]);
                for (int y = 0; y <= 8; y++) {
                    set(level, o, c.getX() + x, y, c.getZ() + z, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** Broken columns around a room: some whole, some fallen. */
    private static void columns(ServerLevel level, BlockPos o, BlockPos c, int r, int count, RandomSource random) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + 0.3;
            int x = c.getX() + (int) Math.round(Math.cos(a) * r), z = c.getZ() + (int) Math.round(Math.sin(a) * r);
            if (Math.abs(x) <= 3) {
                continue; // keep the path free
            }
            int h = 2 + random.nextInt(5);
            for (int y = 0; y < h; y++) {
                set(level, o, x, y, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
            if (h >= 6) {
                set(level, o, x, h, z, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            }
        }
    }

    public static void build(ServerLevel level, BlockPos o, RandomSource random) {
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -8; cz <= 3; cz++) {
                level.getChunk((o.getX() >> 4) + cx, (o.getZ() >> 4) + cz);
            }
        }
        disc(level, o, ENTRANCE, 6, random, 5);
        disc(level, o, HALL, 11, random, 6);
        columns(level, o, HALL, 11, 12, random);
        // floor lines linking the pillars in order (the hint of the puzzle), the first pillar on gold
        for (int i = 0; i + 1 < PILLARS.length; i++) {
            BlockPos a = PILLARS[i], b = PILLARS[i + 1];
            int steps = Math.max(Math.abs(b.getX() - a.getX()), Math.abs(b.getZ() - a.getZ()));
            for (int s = 0; s <= steps; s++) {
                int x = a.getX() + Math.round((b.getX() - a.getX()) * s / (float) steps), z = a.getZ() + Math.round((b.getZ() - a.getZ()) * s / (float) steps);
                set(level, o, x, -1, z, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        set(level, o, PILLARS[0].getX(), -1, PILLARS[0].getZ(), Blocks.GOLD_BLOCK.defaultBlockState());
        // path from the entrance to the hall
        path(level, o, 18, 17);
        // bridge of crumbling platforms over the void (cracked bricks fall when stepped on)
        int z = BRIDGE_START_Z;
        int side = 0;
        while (z > BRIDGE_END_Z) {
            int x = (side % 3 - 1) * 3;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    set(level, o, x + dx, -1, z + dz, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                    set(level, o, x + dx, -2, z + dz, Blocks.AIR.defaultBlockState());
                }
            }
            z -= 4 + (side % 2);
            side++;
        }
        // dart shooters on both sides of the bridge (only decoration: the darts are spawned by the manager)
        for (int dz = BRIDGE_START_Z - 4; dz > BRIDGE_END_Z; dz -= 8) {
            for (int sx : new int[] {-9, 9}) {
                for (int y = -1; y <= 3; y++) {
                    set(level, o, sx, y, dz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                }
                set(level, o, sx, 1, dz, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING,
                        sx < 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST));
            }
        }
        disc(level, o, AMBUSH, 11, random, 6);
        columns(level, o, AMBUSH, 11, 10, random);
        // cover for the archers: two raised platforms
        for (int sx : new int[] {-7, 7}) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = 0; y < 3; y++) {
                        set(level, o, sx + dx, y, AMBUSH.getZ() - 4 + dz, Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }
            }
            set(level, o, sx, 3, AMBUSH.getZ() - 3, Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        path(level, o, AMBUSH.getZ() - 10, BOSS.getZ() + 12);
        disc(level, o, BOSS, 14, random, 7);
        columns(level, o, BOSS, 14, 16, random);
        for (BlockPos c : CRYSTALS) {
            set(level, o, c.getX(), 0, c.getZ(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        }
        // sealed treasure room behind the arena, with a golden portal
        disc(level, o, TREASURE, 5, random, 5);
        for (int x = -5; x <= 5; x++) {
            for (int zz = -5; zz <= 5; zz++) {
                for (int y = 0; y <= 5; y++) {
                    boolean wall = Math.abs(x) == 5 || Math.abs(zz) == 5 || y == 5;
                    if (wall) {
                        set(level, o, x, y, TREASURE.getZ() + zz, Blocks.QUARTZ_BRICKS.defaultBlockState());
                    }
                }
            }
        }
        path(level, o, BOSS.getZ() - 13, TREASURE_DOOR_Z + 1);
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 5; y++) {
                set(level, o, x, y, TREASURE_DOOR_Z, Math.abs(x) == 2 || y >= 4 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
        }
        // closed gates
        gate(level, o, GATE_HALL_Z, true);
        gate(level, o, GATE_AMBUSH_Z, true);
    }

    private static void path(ServerLevel level, BlockPos o, int fromZ, int toZ) {
        for (int z = Math.min(fromZ, toZ); z <= Math.max(fromZ, toZ); z++) {
            for (int x = -2; x <= 2; x++) {
                set(level, o, x, -2, z, Blocks.STONE_BRICKS.defaultBlockState());
                set(level, o, x, -1, z, Math.abs(x) == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                for (int y = 0; y <= 5; y++) {
                    set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** Iron bars and an invisible barrier across the path at z; closed = place, open = remove. */
    public static void gate(ServerLevel level, BlockPos o, int z, boolean closed) {
        for (int x = -7; x <= 7; x++) {
            for (int y = 0; y <= 24; y++) {
                BlockState s = !closed ? Blocks.AIR.defaultBlockState() : y <= 3 ? Blocks.IRON_BARS.defaultBlockState() : Blocks.BARRIER.defaultBlockState();
                level.setBlock(o.offset(x, y, z), s, 3);
            }
        }
    }

    public static void openTreasure(ServerLevel level, BlockPos o) {
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 3; y++) {
                level.setBlock(o.offset(x, y, TREASURE_DOOR_Z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
