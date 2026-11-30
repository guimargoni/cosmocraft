package com.cosmocraft.world.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The 12 Houses (raid of the Sanctuary region), first three: a marble stairway climbs the mountain to the Houses
 * of Aries, Taurus and Gemini (an illusion labyrinth before its arena). Far ahead, a tower carries the Fire Clock:
 * twelve braziers that go out one by one while the players climb.
 */
public final class HousesBuilder {
    public static final BlockPos ENTRANCE = new BlockPos(0, 1, 10);
    /** Center of each House (floor level) and the z of the gate leaving it. */
    public static final BlockPos[] HOUSES = {new BlockPos(0, 11, -30), new BlockPos(0, 21, -74), new BlockPos(0, 31, -134)};
    public static final int[] HOUSE_EXIT_Z = {-41, -85, -146};
    public static final BlockPos LABYRINTH = new BlockPos(0, 31, -110);
    public static final BlockPos END = new BlockPos(0, 31, -152);
    /** Center of the clock face (12 braziers in a circle, facing the stairway). */
    public static final BlockPos CLOCK = new BlockPos(0, 70, -175);
    public static final int CLOCK_RADIUS = 9;

    private static final BlockState MARBLE = Blocks.SMOOTH_QUARTZ.defaultBlockState();

    private HousesBuilder() {}

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, BlockState s) {
        level.setBlock(o.offset(x, y, z), s, 2);
    }

    public static void build(ServerLevel level, BlockPos o, RandomSource random) {
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -13; cz <= 2; cz++) {
                level.getChunk((o.getX() >> 4) + cx, (o.getZ() >> 4) + cz);
            }
        }
        platform(level, o, ENTRANCE, 6, 0, random);
        stairs(level, o, 5, -18, 0, 10);
        house(level, o, 0, random);
        stairs(level, o, -42, -62, 10, 20);
        house(level, o, 1, random);
        stairs(level, o, -86, -101, 20, 30);
        labyrinth(level, o, random);
        house(level, o, 2, random);
        platform(level, o, END, 6, 30, random);
        clock(level, o);
        for (int i = 0; i < 3; i++) {
            gate(level, o, i, true);
        }
    }

    private static void platform(ServerLevel level, BlockPos o, BlockPos c, int r, int y0, RandomSource random) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r) {
                    continue;
                }
                for (int y = y0 - 4; y < y0; y++) {
                    set(level, o, c.getX() + x, y, c.getZ() + z, Blocks.STONE_BRICKS.defaultBlockState());
                }
                set(level, o, c.getX() + x, y0 - 1 + 1 - 1, c.getZ() + z, random.nextInt(5) == 0 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : MARBLE);
            }
        }
    }

    /** A wide marble stairway from z0 (height y0) down the -Z axis to z1 (height y1), with lamps. */
    private static void stairs(ServerLevel level, BlockPos o, int z0, int z1, int y0, int y1) {
        int length = z0 - z1;
        for (int i = 0; i <= length; i++) {
            int z = z0 - i;
            int y = y0 + (y1 - y0) * i / length;
            for (int x = -3; x <= 3; x++) {
                for (int d = y - 6; d < y; d++) {
                    set(level, o, x, d, z, Blocks.STONE_BRICKS.defaultBlockState());
                }
                boolean step = (y0 + (y1 - y0) * (i + 1) / length) > y;
                set(level, o, x, y, z, Math.abs(x) == 3 ? Blocks.QUARTZ_BRICKS.defaultBlockState()
                        : step ? Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH) : Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
                for (int a = 1; a <= 5; a++) {
                    set(level, o, x, y + a, z, Blocks.AIR.defaultBlockState());
                }
            }
            if (i % 6 == 0) {
                for (int sx : new int[] {-4, 4}) {
                    set(level, o, sx, y, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
                    set(level, o, sx, y + 1, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
                    set(level, o, sx, y + 2, z, Blocks.SOUL_LANTERN.defaultBlockState());
                }
            }
        }
    }

    /** A Greek temple: marble floor, rows of columns, a pediment over the front, the arena inside. */
    private static void house(ServerLevel level, BlockPos o, int index, RandomSource random) {
        BlockPos c = HOUSES[index];
        int halfW = 11, front = c.getZ() + 11, back = HOUSE_EXIT_Z[index];
        for (int x = -halfW; x <= halfW; x++) {
            for (int z = back; z <= front; z++) {
                for (int y = c.getY() - 6; y < c.getY() - 1; y++) {
                    set(level, o, x, y, z, Blocks.STONE_BRICKS.defaultBlockState());
                }
                set(level, o, x, c.getY() - 1, z, (x + z) % 2 == 0 ? MARBLE : Blocks.POLISHED_DIORITE.defaultBlockState());
                for (int y = c.getY(); y <= c.getY() + 9; y++) {
                    set(level, o, x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        // columns along the sides and the front
        for (int z = back + 1; z <= front; z += 3) {
            for (int sx : new int[] {-halfW, halfW}) {
                for (int y = 0; y < 8; y++) {
                    set(level, o, sx, c.getY() + y, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
                }
            }
        }
        for (int x = -halfW; x <= halfW; x += 3) {
            if (Math.abs(x) <= 2) {
                continue;
            }
            for (int y = 0; y < 8; y++) {
                set(level, o, x, c.getY() + y, front, Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }
        // roof beams and pediment with the gold emblem of the House
        for (int x = -halfW; x <= halfW; x++) {
            for (int z = back; z <= front; z++) {
                if (z == back || z == front || (z - back) % 4 == 0) {
                    set(level, o, x, c.getY() + 8, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                }
            }
            int h = halfW - Math.abs(x);
            for (int y = 0; y <= h / 3; y++) {
                set(level, o, x, c.getY() + 9 + y, front, Blocks.QUARTZ_BRICKS.defaultBlockState());
            }
        }
        set(level, o, 0, c.getY() + 10, front, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, o, 0, c.getY() + 10, front + 1, Blocks.GOLD_BLOCK.defaultBlockState());
        // braziers inside
        for (int[] b : new int[][] {{-7, -5}, {7, -5}, {-7, 5}, {7, 5}}) {
            set(level, o, b[0], c.getY(), c.getZ() + b[1], Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            set(level, o, b[0], c.getY() + 1, c.getZ() + b[1], Blocks.SOUL_CAMPFIRE.defaultBlockState());
        }
    }

    /** Illusion labyrinth of Gemini: mirror walls of quartz and glass, a different maze every run. */
    private static void labyrinth(ServerLevel level, BlockPos o, RandomSource random) {
        int cells = 5, size = 3, w = cells * size + 1;
        int x0 = -w / 2, z0 = LABYRINTH.getZ() + w / 2, y0 = LABYRINTH.getY();
        boolean[][] open = new boolean[w][w];
        boolean[][] seen = new boolean[cells][cells];
        java.util.ArrayDeque<int[]> stack = new java.util.ArrayDeque<>();
        int sx = cells / 2;
        stack.push(new int[] {sx, 0});
        seen[sx][0] = true;
        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            java.util.List<int[]> next = new java.util.ArrayList<>();
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = cur[0] + d[0], nz = cur[1] + d[1];
                if (nx >= 0 && nz >= 0 && nx < cells && nz < cells && !seen[nx][nz]) {
                    next.add(new int[] {nx, nz, d[0], d[1]});
                }
            }
            if (next.isEmpty()) {
                stack.pop();
                continue;
            }
            int[] n = next.get(random.nextInt(next.size()));
            seen[n[0]][n[1]] = true;
            // open the wall between cur and n
            for (int a = 0; a <= size; a++) {
                for (int b = 1; b < size; b++) {
                    int px = cur[0] * size + (n[2] != 0 ? (n[2] > 0 ? size : 0) : b);
                    int pz = cur[1] * size + (n[3] != 0 ? (n[3] > 0 ? size : 0) : b);
                    open[Math.min(w - 1, px)][Math.min(w - 1, pz)] = true;
                }
            }
            stack.push(new int[] {n[0], n[1]});
        }
        for (int cx = 0; cx < cells; cx++) {
            for (int cz = 0; cz < cells; cz++) {
                for (int a = 1; a < size; a++) {
                    for (int b = 1; b < size; b++) {
                        open[cx * size + a][cz * size + b] = true;
                    }
                }
            }
        }
        // entrance (south) and exit (north) in the middle column
        int mid = sx * size + 1;
        open[mid][0] = open[mid + 1][0] = true;
        open[mid][w - 1] = open[mid + 1][w - 1] = true;
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < w; j++) {
                int x = x0 + i, z = z0 - j;
                for (int d = y0 - 5; d < y0; d++) {
                    set(level, o, x, d, z, Blocks.STONE_BRICKS.defaultBlockState());
                }
                set(level, o, x, y0 - 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                for (int y = 0; y <= 4; y++) {
                    BlockState s = open[i][j] ? Blocks.AIR.defaultBlockState()
                            : y == 1 || y == 2 ? ((i + j) % 2 == 0 ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : Blocks.GLASS.defaultBlockState())
                            : y == 4 ? Blocks.BARRIER.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState();
                    set(level, o, x, y0 + y, z, s);
                }
            }
        }
        // a short path between the labyrinth and the House of Gemini
        for (int z = z0 - w; z >= HOUSES[2].getZ() + 11; z--) {
            for (int x = -3; x <= 3; x++) {
                set(level, o, x, y0 - 1, z, MARBLE);
                for (int y = 0; y <= 4; y++) {
                    set(level, o, x, y0 + y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** The tower of the Fire Clock with its twelve braziers, lit at the start. */
    private static void clock(ServerLevel level, BlockPos o) {
        int cz = CLOCK.getZ();
        for (int x = -12; x <= 12; x++) {
            for (int y = 30; y <= CLOCK.getY() + 12; y++) {
                for (int z = cz - 3; z <= cz; z++) {
                    boolean edge = Math.abs(x) == 12 || y == CLOCK.getY() + 12 || z == cz - 3;
                    set(level, o, x, y, z, edge || z == cz - 1 ? Blocks.QUARTZ_BRICKS.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            BlockPos p = brazier(i);
            set(level, o, p.getX(), p.getY() - 1, p.getZ(), Blocks.GOLD_BLOCK.defaultBlockState());
            set(level, o, p.getX(), p.getY(), p.getZ(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        }
        set(level, o, 0, CLOCK.getY(), CLOCK.getZ() + 1, Blocks.GOLD_BLOCK.defaultBlockState());
    }

    /** Position of brazier i (0 = Aries, at the top, then clockwise as seen from the stairway). */
    public static BlockPos brazier(int i) {
        double a = Math.PI / 2 - i * Math.PI * 2 / 12;
        return new BlockPos((int) Math.round(-Math.cos(a) * CLOCK_RADIUS), CLOCK.getY() + (int) Math.round(Math.sin(a) * CLOCK_RADIUS), CLOCK.getZ() + 1);
    }

    public static void setFlame(ServerLevel level, BlockPos o, int i, boolean lit) {
        BlockPos p = o.offset(brazier(i));
        level.setBlock(p, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit), 3);
    }

    /** Gate at the back of House i: closed until its Gold Saint falls. */
    public static void gate(ServerLevel level, BlockPos o, int i, boolean closed) {
        int z = HOUSE_EXIT_Z[i], y0 = HOUSES[i].getY();
        for (int x = -10; x <= 10; x++) {
            for (int y = 0; y <= 24; y++) {
                BlockState s = !closed ? Blocks.AIR.defaultBlockState()
                        : Math.abs(x) <= 2 && y <= 4 ? Blocks.IRON_BARS.defaultBlockState() : Blocks.BARRIER.defaultBlockState();
                if (!closed && y < 8 && Math.abs(x) > 2) {
                    continue; // keep the back wall of the temple when opening
                }
                level.setBlock(o.offset(x, y0 + y, z), s, 3);
            }
        }
        if (closed) {
            for (int x = -10; x <= 10; x++) {
                for (int y = 0; y < 8; y++) {
                    if (Math.abs(x) > 2) {
                        level.setBlock(o.offset(x, y0 + y, z), Blocks.QUARTZ_BRICKS.defaultBlockState(), 3);
                    }
                }
            }
        }
    }
}
