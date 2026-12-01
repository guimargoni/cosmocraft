package com.cosmocraft.world.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The 12 Houses (raid of the Sanctuary region): a marble stairway climbs the mountain from House to House, in the
 * order of the anime, up to the Hall of the Grand Master (index 12). The sections are built a little at a time
 * (the next ones when a House falls), so entering never freezes the server. The Fire Clock is drawn in the sky by
 * the client.
 */
public final class HousesBuilder {
    /** Number of Houses of the zodiac; index 12 is the Hall of the Grand Master. */
    public static final int ZODIAC = 12;
    public static final BlockPos ENTRANCE = new BlockPos(0, 1, 10);
    /** Center of each House (floor level) and the z of the gate leaving it. */
    public static final BlockPos[] HOUSES = new BlockPos[ZODIAC + 1];
    public static final int[] HOUSE_EXIT_Z = new int[ZODIAC + 1];
    public static final BlockPos LABYRINTH = new BlockPos(0, 31, -110);
    /** Cancer: the hill of Yomotsu beside the temple, lower, with a path of floating rocks back up. */
    public static final BlockPos YOMOTSU;

    static {
        HOUSES[0] = new BlockPos(0, 11, -30);
        HOUSE_EXIT_Z[0] = -41;
        HOUSES[1] = new BlockPos(0, 21, -74);
        HOUSE_EXIT_Z[1] = -85;
        HOUSES[2] = new BlockPos(0, 31, -134);
        HOUSE_EXIT_Z[2] = -146;
        for (int i = 3; i <= ZODIAC; i++) {
            int z = HOUSE_EXIT_Z[i - 1] - 32;
            HOUSES[i] = new BlockPos(0, HOUSES[i - 1].getY() + 10, z);
            HOUSE_EXIT_Z[i] = z - 11;
        }
        YOMOTSU = HOUSES[3].offset(40, -10, 0);
    }

    private static final BlockState MARBLE = Blocks.SMOOTH_QUARTZ.defaultBlockState();

    private HousesBuilder() {}

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, BlockState s) {
        level.setBlock(o.offset(x, y, z), s, 2);
    }

    /** Platform where the climb ends after the last House available. */
    public static BlockPos end(int last) {
        return new BlockPos(0, HOUSES[last].getY(), HOUSE_EXIT_Z[last] - 7);
    }

    private static void loadChunks(ServerLevel level, BlockPos o, int zFrom, int zTo, int xFrom, int xTo) {
        for (int cx = (o.getX() + xFrom) >> 4; cx <= (o.getX() + xTo) >> 4; cx++) {
            for (int cz = (o.getZ() + zTo) >> 4; cz <= (o.getZ() + zFrom) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    /** Builds House i with the stairs leading to it (House 0 also builds the entrance). */
    public static void section(ServerLevel level, BlockPos o, int i, RandomSource random) {
        int front = i == 0 ? 12 : HOUSE_EXIT_Z[i - 1];
        loadChunks(level, o, front + 8, HOUSE_EXIT_Z[i] - 10, -20, i == 3 ? 60 : 20);
        switch (i) {
            case 0 -> {
                platform(level, o, ENTRANCE, 6, 0, random);
                stairs(level, o, 5, -18, 0, 10);
            }
            case 1 -> stairs(level, o, -42, -62, 10, 20);
            case 2 -> {
                stairs(level, o, -86, -101, 20, 30);
                labyrinth(level, o, random);
            }
            default -> {
                int y0 = HOUSES[i - 1].getY();
                stairs(level, o, HOUSE_EXIT_Z[i - 1] - 1, HOUSE_EXIT_Z[i - 1] - 20, y0, y0 + 10);
                if (i == ZODIAC) {
                    // the path of roses of Aphrodite up to the Hall of the Grand Master
                    for (int k = 1; k < 20; k += 2) {
                        int z = HOUSE_EXIT_Z[i - 1] - k, y = y0 + 10 * k / 20;
                        for (int sx : new int[] {-3, 3}) {
                            set(level, o, sx, y, z, Blocks.MOSS_BLOCK.defaultBlockState());
                            if (k % 4 == 1) {
                                set(level, o, sx, y + 1, z, Blocks.ROSE_BUSH.defaultBlockState());
                                set(level, o, sx, y + 2, z, Blocks.ROSE_BUSH.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF,
                                        net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
                            } else {
                                set(level, o, sx, y + 1, z, Blocks.POPPY.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }
        house(level, o, i, random);
        decorate(level, o, i, random);
        gate(level, o, i, true);
    }

    /** The platform after the last House available, where the chests of the end appear. */
    public static void endPlatform(ServerLevel level, BlockPos o, int last, RandomSource random) {
        BlockPos end = end(last);
        loadChunks(level, o, end.getZ() + 8, end.getZ() - 8, -10, 10);
        platform(level, o, end, 6, end.getY(), random);
    }

    private static void platform(ServerLevel level, BlockPos o, BlockPos c, int r, int y0, RandomSource random) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r) {
                    continue;
                }
                for (int y = y0 - 4; y < y0 - 1; y++) {
                    set(level, o, c.getX() + x, y, c.getZ() + z, Blocks.STONE_BRICKS.defaultBlockState());
                }
                set(level, o, c.getX() + x, y0 - 1, c.getZ() + z, random.nextInt(5) == 0 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : MARBLE);
                for (int y = y0; y < y0 + 5; y++) {
                    set(level, o, c.getX() + x, y, c.getZ() + z, Blocks.AIR.defaultBlockState());
                }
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
        BlockState floorA = index == 3 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : MARBLE;
        BlockState floorB = index == 3 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                : index == 4 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.POLISHED_DIORITE.defaultBlockState();
        for (int x = -halfW; x <= halfW; x++) {
            for (int z = back; z <= front; z++) {
                for (int y = c.getY() - 6; y < c.getY() - 1; y++) {
                    set(level, o, x, y, z, Blocks.STONE_BRICKS.defaultBlockState());
                }
                set(level, o, x, c.getY() - 1, z, (x + z) % 2 == 0 ? floorA : floorB);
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
        BlockState fire = index == 3 || index == 2 ? Blocks.SOUL_CAMPFIRE.defaultBlockState() : Blocks.CAMPFIRE.defaultBlockState();
        for (int[] b : new int[][] {{-7, -5}, {7, -5}, {-7, 5}, {7, 5}}) {
            set(level, o, b[0], c.getY(), c.getZ() + b[1], Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            set(level, o, b[0], c.getY() + 1, c.getZ() + b[1], fire);
        }
    }

    /** What makes each House recognizable. */
    private static void decorate(ServerLevel level, BlockPos o, int index, RandomSource random) {
        BlockPos c = HOUSES[index];
        switch (index) {
            case 3 -> {
                // Cancer: the faces of the dead on the floor and on the columns, and the hill of Yomotsu beside
                for (int n = 0; n < 16; n++) {
                    int x = random.nextInt(19) - 9, z = c.getZ() + random.nextInt(19) - 9;
                    if (Math.abs(x) < 3 && Math.abs(z - c.getZ()) < 4) {
                        continue;
                    }
                    set(level, o, x, c.getY(), z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, random.nextInt(16)));
                }
                for (int z = HOUSE_EXIT_Z[3] + 1; z <= c.getZ() + 11; z += 3) {
                    set(level, o, -10, c.getY() + 3, z, Blocks.SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.EAST));
                    set(level, o, 10, c.getY() + 3, z, Blocks.SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.WEST));
                    set(level, o, -10, c.getY() + 5, z, Blocks.SOUL_LANTERN.defaultBlockState());
                    set(level, o, 10, c.getY() + 5, z, Blocks.SOUL_LANTERN.defaultBlockState());
                }
                yomotsu(level, o, random);
            }
            case 4 -> {
                // Leo: a golden lion emblem on the floor
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        if (x * x + z * z <= 9) {
                            set(level, o, x, c.getY() - 1, c.getZ() + z, (x * x + z * z) >= 6 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.YELLOW_GLAZED_TERRACOTTA.defaultBlockState());
                        }
                    }
                }
            }
            case 5 -> {
                // Virgo: a lotus of petals where Shaka meditates, and the twin sala trees at the back
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        if (x * x + z * z <= 10) {
                            set(level, o, x, c.getY(), c.getZ() - 5 + z, Blocks.PINK_PETALS.defaultBlockState());
                        }
                    }
                }
                for (int sx : new int[] {-8, 8}) {
                    int tz = HOUSE_EXIT_Z[5] + 3;
                    for (int y = 0; y < 5; y++) {
                        set(level, o, sx, c.getY() + y, tz, Blocks.BIRCH_LOG.defaultBlockState());
                    }
                    for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 2; z++) {
                            for (int y = 4; y <= 6; y++) {
                                if (Math.abs(x) + Math.abs(z) + Math.abs(y - 5) <= 3) {
                                    set(level, o, sx + x, c.getY() + y, tz + z, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState()
                                            .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                                }
                            }
                        }
                    }
                }
            }
            case 6 -> {
                // Libra: the Ice Coffin in the middle, on a floor of snow
                for (int x = -4; x <= 4; x++) {
                    for (int z = -5; z <= 5; z++) {
                        if (x * x + z * z <= 20) {
                            set(level, o, x, c.getY() - 1, c.getZ() + z, Blocks.SNOW_BLOCK.defaultBlockState());
                        }
                    }
                }
                for (int x = -1; x <= 1; x++) {
                    for (int y = 0; y <= 1; y++) {
                        for (int z = -2; z <= 2; z++) {
                            boolean core = x == 0 && y == 1 && Math.abs(z) <= 1;
                            set(level, o, x, c.getY() + y, c.getZ() + z, core ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState()
                                    : (x + y + z) % 2 == 0 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                        }
                    }
                }
            }
            case 8 -> {
                // Sagittarius: a corridor of traps; holes in the floor and launchers of golden arrows in the walls
                int y0 = c.getY();
                for (int z = c.getZ() - 9; z <= c.getZ() + 9; z++) {
                    for (int y = 0; y < 8; y++) {
                        set(level, o, -3, y0 + y, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                        set(level, o, 3, y0 + y, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                    }
                    for (int x = -2; x <= 2; x++) {
                        set(level, o, x, y0 + 6, z, Blocks.BARRIER.defaultBlockState());
                    }
                }
                for (int hole : SAGITTARIUS_HOLES) {
                    for (int z = hole; z > hole - 2; z--) {
                        for (int x = -2; x <= 2; x++) {
                            for (int y = y0 - 6; y < y0; y++) {
                                set(level, o, x, y, c.getZ() + z, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
                for (int row : SAGITTARIUS_ROWS) {
                    set(level, o, -3, y0 + 1, c.getZ() + row, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, Direction.EAST));
                    set(level, o, 3, y0 + 1, c.getZ() + row, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, Direction.WEST));
                    set(level, o, -3, y0 + 3, c.getZ() + row, Blocks.GOLD_BLOCK.defaultBlockState());
                    set(level, o, 3, y0 + 3, c.getZ() + row, Blocks.GOLD_BLOCK.defaultBlockState());
                }
                // the wall of the message of Aiolos at the end
                for (int x = -2; x <= 2; x++) {
                    set(level, o, x, y0 + 4, c.getZ() - 10, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                }
                set(level, o, 0, y0 + 5, c.getZ() - 10, Blocks.GOLD_BLOCK.defaultBlockState());
            }
            case 12 -> {
                // the Hall of the Grand Master: a red carpet to the throne, and the statue of Athena with her shield
                for (int z = -11; z <= 9; z++) {
                    for (int x = -1; x <= 1; x++) {
                        set(level, o, x, c.getY() - 1, c.getZ() + z, Blocks.RED_WOOL.defaultBlockState());
                    }
                }
                int tz = c.getZ() - 8;
                for (int x = -2; x <= 2; x++) {
                    set(level, o, x, c.getY(), tz, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
                    set(level, o, x, c.getY(), tz - 1, Blocks.GOLD_BLOCK.defaultBlockState());
                }
                for (int y = 1; y <= 3; y++) {
                    set(level, o, -2, c.getY() + y, tz - 1, Blocks.GOLD_BLOCK.defaultBlockState());
                    set(level, o, 2, c.getY() + y, tz - 1, Blocks.GOLD_BLOCK.defaultBlockState());
                }
                set(level, o, 0, c.getY() + 1, tz - 1, Blocks.RED_WOOL.defaultBlockState());
                // Athena behind the throne: robe, head, the staff of Nike and the round shield
                int az = c.getZ() - 10;
                for (int y = 0; y < 7; y++) {
                    for (int x = -1; x <= 1; x++) {
                        set(level, o, x, c.getY() + y, az, y == 6 && x != 0 ? Blocks.AIR.defaultBlockState()
                                : y == 6 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
                    }
                }
                for (int y = 0; y < 8; y++) {
                    set(level, o, -3, c.getY() + y, az, Blocks.GOLD_BLOCK.defaultBlockState());
                }
                for (int x = 3; x <= 5; x++) {
                    for (int y = 1; y <= 3; y++) {
                        set(level, o, x, c.getY() + y, az + 1, (x == 4 && y == 2) ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState());
                    }
                }
            }
            case 9 -> {
                // Capricorn: deep cuts of Excalibur across the floor
                for (int k = -1; k <= 1; k++) {
                    for (int t = -9; t <= 9; t++) {
                        int x = t, z = c.getZ() + k * 4 + t / 3;
                        set(level, o, x, c.getY() - 1, z, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                    }
                }
            }
            case 10 -> {
                // Aquarius: a frozen floor and pillars of ice
                for (int x = -9; x <= 9; x++) {
                    for (int z = -9; z <= 9; z++) {
                        if ((x * 7 + z * 13) % 5 != 0) {
                            set(level, o, x, c.getY() - 1, c.getZ() + z, (x + z) % 3 == 0 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                        }
                    }
                }
                for (int[] p : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
                    for (int y = 0; y < 5; y++) {
                        set(level, o, p[0], c.getY() + y, c.getZ() + p[1], Blocks.PACKED_ICE.defaultBlockState());
                    }
                }
            }
            case 11 -> {
                // Pisces: the garden of poisonous roses
                for (int n = 0; n < 34; n++) {
                    int x = random.nextInt(19) - 9, z = random.nextInt(19) - 9;
                    if (Math.abs(x) < 3 && Math.abs(z) < 3) {
                        continue;
                    }
                    set(level, o, x, c.getY() - 1, c.getZ() + z, Blocks.MOSS_BLOCK.defaultBlockState());
                    set(level, o, x, c.getY(), c.getZ() + z, random.nextInt(3) == 0 ? Blocks.WITHER_ROSE.defaultBlockState() : Blocks.POPPY.defaultBlockState());
                }
            }
            default -> {
            }
        }
    }

    /** Sagittarius: z (relative to the center) of the holes in the floor (2 long each) and of the rows of arrows. */
    public static final int[] SAGITTARIUS_HOLES = {4, -3};
    public static final int[] SAGITTARIUS_ROWS = {7, 0, -6};

    /** Libra: the Ice Coffin melts. */
    public static void meltCoffin(ServerLevel level, BlockPos o) {
        BlockPos c = HOUSES[6];
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 1; y++) {
                for (int z = -2; z <= 2; z++) {
                    level.setBlock(o.offset(x, c.getY() + y, c.getZ() + z), y == 0 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /**
     * The hill of Yomotsu: a grey plateau far below the side of the House of Cancer, where the souls walk to the
     * pit; a trail of floating rocks climbs back to the temple.
     */
    private static void yomotsu(ServerLevel level, BlockPos o, RandomSource random) {
        BlockPos y = YOMOTSU;
        for (int x = -6; x <= 6; x++) {
            for (int z = -8; z <= 8; z++) {
                if (x * x / 36.0 + z * z / 64.0 > 1) {
                    continue;
                }
                for (int d = y.getY() - 4; d < y.getY() - 1; d++) {
                    set(level, o, y.getX() + x, d, y.getZ() + z, Blocks.BLACKSTONE.defaultBlockState());
                }
                set(level, o, y.getX() + x, y.getY() - 1, y.getZ() + z, random.nextInt(4) == 0 ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.BASALT.defaultBlockState());
            }
        }
        // soul lanterns on posts around the plateau, and the faces of the dead walking to the pit
        for (int[] post : new int[][] {{-5, -4}, {-5, 4}, {0, -7}, {0, 7}, {4, -5}, {4, 5}}) {
            set(level, o, y.getX() + post[0], y.getY(), y.getZ() + post[1], Blocks.BLACKSTONE_WALL.defaultBlockState());
            set(level, o, y.getX() + post[0], y.getY() + 1, y.getZ() + post[1], Blocks.SOUL_LANTERN.defaultBlockState());
        }
        for (int n = 0; n < 6; n++) {
            set(level, o, y.getX() - 2 + n, y.getY(), y.getZ() + (n % 2 == 0 ? -2 : 2),
                    Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 12));
        }
        // the pit at the far end, with soul fire around
        for (int z = -2; z <= 2; z++) {
            set(level, o, y.getX() + 6, y.getY() - 1, y.getZ() + z, Blocks.AIR.defaultBlockState());
            set(level, o, y.getX() + 5, y.getY(), y.getZ() + z, Blocks.SOUL_FIRE.defaultBlockState());
            set(level, o, y.getX() + 5, y.getY() - 1, y.getZ() + z, Blocks.SOUL_SOIL.defaultBlockState());
        }
        // floating rocks back to the temple: one block higher each jump
        int steps = 10;
        for (int i = 0; i < steps; i++) {
            int x = y.getX() - 8 - i * 2;
            int h = y.getY() + i;
            int z = y.getZ() + (i % 4 == 1 ? 1 : i % 4 == 3 ? -1 : 0);
            for (int dx = 0; dx <= 0; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    set(level, o, x - dx, h, z + dz, dz == 0 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
                }
            }
        }
        // the last rock meets the floor of the temple
        for (int x = 11; x < y.getX() - 8 - (steps - 1) * 2; x++) {
            for (int z = y.getZ() - 1; z <= y.getZ() + 2; z++) {
                set(level, o, x, HOUSES[3].getY() - 1, z, Blocks.BLACKSTONE.defaultBlockState());
            }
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
