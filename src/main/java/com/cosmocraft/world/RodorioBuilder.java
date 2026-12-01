package com.cosmocraft.world;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.world.act1.Act1Builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * Rodorio, the village at the foot of the Sanctuary (user feedback of 01/12/2026: "the buildings are too simple
 * and lifeless"). A Greek village: a plaza around the Athena statue with a fountain, benches, flower beds, a bell
 * and a well; a paved main street towards the Sanctuary lined with market stalls; white houses of different sizes
 * with blue doors, tiled or flat roofs, chimneys with smoke and furnished rooms (a tavern, a smithy, a bakery, a
 * tailor, homes); a small temple of Athena; a vegetable garden, a sheep pen, olive trees, flowers and animals.
 * The street leaves the plaza to the east, where the road to the Sanctuary goes. center = the statue, ground level.
 */
public final class RodorioBuilder {
    public static final String FLAG = "rodorio_v2";

    private enum Kind { HOME, INN, SMITH, BAKER, TAILOR }

    private final ServerLevel level;
    private final BlockPos c;
    private final RandomSource random;
    /** Unit vectors of the road to the Sanctuary, to bend the main street with it. */
    private final Vec3 dir, side;
    private final List<BlockPos> connect = new ArrayList<>();
    private final List<BlockPos> doors = new ArrayList<>();

    private RodorioBuilder(ServerLevel level, BlockPos c, BlockPos sanctuary, RandomSource random) {
        this.level = level;
        this.c = c;
        this.random = random;
        Vec3 d = Vec3.atCenterOf(sanctuary).subtract(Vec3.atCenterOf(c)).multiply(1, 0, 1);
        this.dir = d.lengthSqr() < 1 ? new Vec3(1, 0, 0) : d.normalize();
        this.side = new Vec3(-dir.z, 0, dir.x);
    }

    public static void build(ServerLevel level, BlockPos center, BlockPos sanctuary, RandomSource random) {
        new RodorioBuilder(level, center, sanctuary, random).build();
    }

    private void build() {
        for (int x = -48; x <= 64; x += 16) {
            for (int z = -48; z <= 48; z += 16) {
                level.getChunk((c.getX() + x) >> 4, (c.getZ() + z) >> 4);
            }
        }
        Act1Builder.flatten(level, c, 26, 20);
        Act1Builder.flatten(level, c.offset(22, 0, 2), 20, 20);
        Act1Builder.flatten(level, c.offset(-18, 0, 0), 22, 20);
        plaza();
        street();
        // the houses: x, z, width, depth, floors, flat roof, kind
        house(-18, 0, 11, 9, 2, false, Kind.INN);
        house(-14, -14, 7, 7, 1, false, Kind.HOME);
        house(-13, 14, 7, 7, 1, true, Kind.HOME);
        house(0, 17, 7, 9, 2, false, Kind.HOME);
        house(12, -13, 7, 7, 1, true, Kind.SMITH);
        house(22, -13, 9, 7, 1, false, Kind.BAKER);
        house(31, -12, 7, 7, 2, true, Kind.HOME);
        house(13, 16, 7, 7, 1, false, Kind.TAILOR);
        house(23, 17, 9, 7, 2, false, Kind.HOME);
        house(32, 16, 7, 7, 1, true, Kind.HOME);
        temple(0, -18);
        stall(17, -6, Blocks.RED_WOOL.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState(), Items.BREAD, Items.APPLE);
        stall(27, -6, Blocks.BLUE_WOOL.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState(), Items.COD, Items.SALMON);
        stall(19, streetZ(19) + 6, Blocks.YELLOW_WOOL.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState(), Items.MELON_SLICE, Items.CARROT);
        stall(29, streetZ(29) + 6, Blocks.GREEN_WOOL.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState(), Items.POTION, Items.HONEY_BOTTLE);
        well(6, 6);
        garden(-26, -12);
        pen(-26, 13);
        for (int[] t : new int[][] {{-6, 23}, {8, 23}, {-20, 20}, {-22, -20}, {38, -4}, {-6, -24}}) {
            olive(t[0], t[1]);
        }
        paths();
        flowers();
        finish();
        animals();
    }

    // ---------------- plaza and street ----------------

    /** Where the main street runs at a given x: it follows the bend of the road to the Sanctuary. */
    private int streetZ(int x) {
        return (int) Math.round(Math.sin(x / 23.0) * 4);
    }

    private void plaza() {
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                int d2 = x * x + z * z;
                if (d2 > 81) {
                    continue;
                }
                BlockState s = d2 > 72 ? Blocks.STONE_BRICKS.defaultBlockState()
                        : (Math.abs(x) + Math.abs(z)) % 4 == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                        : random.nextInt(5) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
                set(x, -1, z, s);
            }
        }
        // the statue stands on a round base of chiseled stone
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(x, -1, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            }
        }
        fountain(0, -5);
        // benches facing the middle, with flower beds between them
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2 / 12 + Math.PI / 12;
            int x = (int) Math.round(Math.cos(a) * 8), z = (int) Math.round(Math.sin(a) * 8);
            if (x > 6 && Math.abs(z) < 5) {
                continue; // the street leaves the plaza to the east
            }
            if (Math.abs(x) < 4 && z < -5) {
                continue; // in front of the temple
            }
            if (i % 2 == 0) {
                Direction back = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH);
                set(x, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, back));
            } else {
                set(x, -1, z, Blocks.GRASS_BLOCK.defaultBlockState());
                set(x, 0, z, random.nextBoolean() ? Blocks.FLOWERING_AZALEA.defaultBlockState() : Blocks.ROSE_BUSH.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                if (level.getBlockState(c.offset(x, 0, z)).is(Blocks.ROSE_BUSH)) {
                    set(x, 1, z, Blocks.ROSE_BUSH.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                }
            }
        }
        // lamp posts and the village bell
        for (int[] l : new int[][] {{6, -6}, {-6, -6}, {-6, 6}, {6, 7}}) {
            lamp(l[0], l[1]);
        }
        // a bell under a little roof on two posts
        for (int z = -2; z <= 0; z += 2) {
            set(-4, 0, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            set(-4, 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            set(-4, 2, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        set(-4, 3, -1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(-4, 2, -1, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.EAST));
        for (int z = -2; z <= 0; z++) {
            set(-5, 3, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            set(-3, 3, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            set(-4, 4, z, Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        set(-4, 3, -2, Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(-4, 3, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
    }

    private void fountain(int fx, int fz) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
                set(fx + x, -1, fz + z, Blocks.STONE_BRICKS.defaultBlockState());
                set(fx + x, -2, fz + z, Blocks.STONE_BRICKS.defaultBlockState());
                set(fx + x, 0, fz + z, rim ? Blocks.QUARTZ_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
            }
        }
        for (int y = 0; y <= 2; y++) {
            set(fx, y, fz, y == 2 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
        }
        set(fx, 3, fz, Blocks.LANTERN.defaultBlockState());
        set(fx - 1, 1, fz + 1, Blocks.LILY_PAD.defaultBlockState());
        set(fx + 1, 1, fz - 1, Blocks.LILY_PAD.defaultBlockState());
    }

    private void lamp(int x, int z) {
        set(x, 0, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        set(x, 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(x, 2, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(x, 3, z, Blocks.LANTERN.defaultBlockState());
    }

    /** The main street: paved, five blocks wide, from the plaza to the edge of the village, with lamps. */
    private void street() {
        for (int x = 8; x <= 42; x++) {
            int mid = streetZ(x);
            for (int z = mid - 2; z <= mid + 2; z++) {
                boolean edge = Math.abs(z - mid) == 2;
                set(x, -1, z, edge ? Blocks.STONE_BRICKS.defaultBlockState()
                        : random.nextInt(6) == 0 ? Blocks.ANDESITE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
                set(x, 0, z, Blocks.AIR.defaultBlockState());
            }
            if (x % 7 == 0 && x > 8) {
                lamp(x, (x / 7) % 2 == 0 ? mid - 3 : mid + 3);
            }
        }
    }

    // ---------------- houses ----------------

    /** Local frame of a house: a across its front, b towards its front, y up. */
    private record Frame(BlockPos o, Direction front) {
        BlockPos at(int a, int y, int b) {
            Direction right = front.getClockWise();
            return o.offset(right.getStepX() * a + front.getStepX() * b, y, right.getStepZ() * a + front.getStepZ() * b);
        }

        Direction back() {
            return front.getOpposite();
        }

        Direction right() {
            return front.getClockWise();
        }

        Direction left() {
            return front.getCounterClockWise();
        }
    }

    private void house(int hx, int hz, int width, int depth, int floors, boolean flat, Kind kind) {
        // the front faces the street (houses along it) or the plaza
        Direction front;
        if (hx > 8) {
            front = hz < streetZ(hx) ? Direction.SOUTH : Direction.NORTH;
        } else if (Math.abs(hx) >= Math.abs(hz)) {
            front = hx > 0 ? Direction.WEST : Direction.EAST;
        } else {
            front = hz > 0 ? Direction.NORTH : Direction.SOUTH;
        }
        int hw = width / 2, hd = depth / 2; // width runs along the front, depth towards it
        Frame f = new Frame(c.offset(hx, 0, hz), front);
        int top = floors * 4;
        BlockState wall = Blocks.WHITE_CONCRETE.defaultBlockState();
        for (int a = -hw; a <= hw; a++) {
            for (int b = -hd; b <= hd; b++) {
                put(f, a, -1, b, Blocks.STONE_BRICKS.defaultBlockState());
                boolean edgeA = Math.abs(a) == hw, edgeB = Math.abs(b) == hd;
                for (int y = 0; y < top; y++) {
                    BlockState s;
                    int fy = y % 4;
                    if (edgeA && edgeB) {
                        s = Blocks.QUARTZ_PILLAR.defaultBlockState();
                    } else if (edgeA || edgeB) {
                        boolean window = (fy == 1 || fy == 2) && (edgeB ? Math.abs(a) % 3 == 1 && Math.abs(a) < hw - 0 : Math.abs(b) % 3 == 1);
                        s = y == 0 ? Blocks.POLISHED_DIORITE.defaultBlockState()
                                : window ? Blocks.GLASS_PANE.defaultBlockState()
                                : fy == 3 && (edgeB ? Math.abs(a) % 3 == 1 : Math.abs(b) % 3 == 1) ? Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState()
                                : wall;
                    } else {
                        s = fy == 0 && y > 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    }
                    put(f, a, y, b, s);
                }
                put(f, a, -1, b, edgeA || edgeB ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // the door, blue, with a lintel, an awning, a lantern and flowers on each side
        put(f, 0, -1, hd, Blocks.STONE_BRICKS.defaultBlockState());
        BlockState door = Blocks.WARPED_DOOR.defaultBlockState().setValue(DoorBlock.FACING, f.front()).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        put(f, 0, 0, hd, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(f, 0, 1, hd, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        put(f, 0, 2, hd, Blocks.BLUE_TERRACOTTA.defaultBlockState());
        doors.add(f.at(0, 0, hd + 1));
        for (int a = -1; a <= 1; a++) {
            put(f, a, 3, hd + 1, Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        put(f, 1, 2, hd + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(f, 0, -1, hd + 1, Blocks.STONE_BRICKS.defaultBlockState());
        for (int s = -1; s <= 1; s += 2) {
            for (int a = 2; a <= Math.min(3, hw - 1); a++) {
                put(f, s * a, -1, hd + 1, Blocks.GRASS_BLOCK.defaultBlockState());
                put(f, s * a, 0, hd + 1, flower());
            }
        }
        // second floor: a ladder up, and a balcony over the door
        if (floors > 1) {
            put(f, hw - 1, 4, -hd + 1, Blocks.AIR.defaultBlockState());
            for (int y = 0; y <= 4; y++) {
                put(f, hw - 1, y, -hd + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, f.right().getOpposite()));
            }
            for (int a = -2; a <= 2; a++) {
                put(f, a, 4, hd + 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
                put(f, a, 5, hd + 1, Blocks.SPRUCE_FENCE.defaultBlockState());
            }
            put(f, 0, 5, hd + 1, Blocks.POTTED_RED_TULIP.defaultBlockState());
            put(f, 0, 4, hd + 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
            put(f, 0, 5, hd, Blocks.AIR.defaultBlockState());
            put(f, 0, 6, hd, Blocks.AIR.defaultBlockState());
            BlockState up = Blocks.WARPED_DOOR.defaultBlockState().setValue(DoorBlock.FACING, f.front()).setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT);
            put(f, 0, 5, hd, up.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            put(f, 0, 6, hd, up.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            put(f, 0, 5, hd + 1, Blocks.AIR.defaultBlockState());
            put(f, -2, 5, hd + 1, Blocks.POTTED_BLUE_ORCHID.defaultBlockState());
            put(f, -2, 4, hd + 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        if (flat) {
            flatRoof(f, hw, hd, top);
        } else {
            gableRoof(f, hw, hd, top);
        }
        interior(f, hw, hd, kind, floors);
    }

    private void put(Frame f, int a, int y, int b, BlockState s) {
        BlockPos p = f.at(a, y, b);
        level.setBlock(p, s, 2);
        track(p, s);
    }

    /** A roof of red tiles (brick stairs) with the ridge along the front, and a chimney with smoke. */
    private void gableRoof(Frame f, int hw, int hd, int top) {
        for (int k = 0; k <= hd + 1; k++) {
            int y = top + k, edge = hd + 1 - k;
            for (int a = -hw - 1; a <= hw + 1; a++) {
                if (edge > 0) {
                    put(f, a, y, edge, Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.back()));
                    put(f, a, y, -edge, Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.front()));
                    if (Math.abs(a) == hw) {
                        for (int b = -edge + 1; b <= edge - 1; b++) {
                            put(f, a, y, b, Blocks.WHITE_CONCRETE.defaultBlockState());
                        }
                    }
                } else {
                    put(f, a, y, 0, Blocks.BRICK_SLAB.defaultBlockState());
                }
            }
        }
        int ch = -hw + 1;
        for (int y = 0; y <= hd + 3; y++) {
            put(f, ch, top + y - 1, -hd + 1, y == hd + 3 ? Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true) : Blocks.BRICKS.defaultBlockState());
        }
    }

    /** A flat roof terrace with a low parapet, plants and a line of washing. */
    private void flatRoof(Frame f, int hw, int hd, int top) {
        for (int a = -hw; a <= hw; a++) {
            for (int b = -hd; b <= hd; b++) {
                put(f, a, top, b, Blocks.SMOOTH_STONE.defaultBlockState());
                boolean edge = Math.abs(a) == hw || Math.abs(b) == hd;
                if (edge) {
                    put(f, a, top + 1, b, (a + b) % 2 == 0 ? Blocks.DIORITE_WALL.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
                }
            }
        }
        put(f, -hw + 1, top + 1, -hd + 1, Blocks.POTTED_FLOWERING_AZALEA.defaultBlockState());
        put(f, hw - 1, top + 1, hd - 1, Blocks.POTTED_OAK_SAPLING.defaultBlockState());
        // washing line between two posts
        put(f, -hw + 1, top + 1, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(f, -hw + 1, top + 2, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(f, hw - 1, top + 1, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(f, hw - 1, top + 2, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        for (int a = -hw + 2; a <= hw - 2; a++) {
            put(f, a, top + 2, 0, Blocks.TRIPWIRE.defaultBlockState());
        }
        // chimney
        for (int y = 0; y <= 2; y++) {
            put(f, hw - 1, top + y, -hd + 1, y == 2 ? Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true) : Blocks.BRICKS.defaultBlockState());
        }
    }

    private void interior(Frame f, int hw, int hd, Kind kind, int floors) {
        put(f, 0, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // a rug in the middle
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                put(f, a, 0, b, (a + b) % 2 == 0 ? Blocks.LIGHT_BLUE_CARPET.defaultBlockState() : Blocks.WHITE_CARPET.defaultBlockState());
            }
        }
        int ia = hw - 1, ib = hd - 1;
        switch (kind) {
            case HOME -> {
                bed(f, -ia, 0, -ib, Blocks.BLUE_BED.defaultBlockState());
                table(f, ia - 1, 0, 0);
                put(f, -ia, 0, ib - 1 > -ib ? ib - 1 : ib, Blocks.BARREL.defaultBlockState());
                put(f, ia, 0, -ib, Blocks.BOOKSHELF.defaultBlockState());
                put(f, ia, 1, -ib, Blocks.POTTED_FERN.defaultBlockState());
            }
            case INN -> {
                // the counter with barrels of wine behind it, and two tables
                for (int a = -ia; a <= -ia + 3; a++) {
                    put(f, a, 0, -ib + 2, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, f.right().getAxis()));
                    put(f, a, 0, -ib, Blocks.BARREL.defaultBlockState());
                    put(f, a, 1, -ib, Blocks.BARREL.defaultBlockState());
                }
                put(f, -ia + 1, 1, -ib + 2, Blocks.POTTED_RED_TULIP.defaultBlockState());
                put(f, ia, 0, -ib, Blocks.CAULDRON.defaultBlockState());
                put(f, ia, 0, -ib + 1, Blocks.SMOKER.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true)
                        .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, f.left()));
                table(f, ia - 1, 0, 1);
                table(f, -2, 0, 2);
                if (floors > 1) {
                    bed(f, -ia, 4, -ib, Blocks.RED_BED.defaultBlockState());
                    bed(f, -ia + 2, 4, -ib, Blocks.RED_BED.defaultBlockState());
                    put(f, 0, 7, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
            case SMITH -> {
                put(f, ia, 0, -ib, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true)
                        .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, f.front()));
                put(f, ia - 1, 0, -ib, Blocks.LAVA_CAULDRON.defaultBlockState());
                put(f, -ia, 0, -ib, Blocks.ANVIL.defaultBlockState());
                put(f, -ia, 0, 0, Blocks.GRINDSTONE.defaultBlockState());
                put(f, -ia, 0, ib - 1, Blocks.SMITHING_TABLE.defaultBlockState());
                put(f, ia, 0, ib - 1, Blocks.BARREL.defaultBlockState());
                put(f, ia, 1, ib - 1, Blocks.CHAIN.defaultBlockState());
            }
            case BAKER -> {
                put(f, ia, 0, -ib, Blocks.SMOKER.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true)
                        .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, f.front()));
                put(f, ia - 1, 0, -ib, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true)
                        .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, f.front()));
                put(f, -ia, 0, -ib, Blocks.HAY_BLOCK.defaultBlockState());
                put(f, -ia + 1, 0, -ib, Blocks.BARREL.defaultBlockState());
                put(f, -ia + 1, 1, -ib, Blocks.CAKE.defaultBlockState());
                put(f, -ia, 0, ib - 1, Blocks.COMPOSTER.defaultBlockState());
                table(f, 2, 0, 1);
            }
            case TAILOR -> {
                put(f, -ia, 0, -ib, Blocks.LOOM.defaultBlockState().setValue(net.minecraft.world.level.block.LoomBlock.FACING, f.front()));
                put(f, -ia + 1, 0, -ib, Blocks.LOOM.defaultBlockState().setValue(net.minecraft.world.level.block.LoomBlock.FACING, f.front()));
                put(f, ia, 0, -ib, Blocks.WHITE_WOOL.defaultBlockState());
                put(f, ia, 1, -ib, Blocks.LIGHT_BLUE_WOOL.defaultBlockState());
                put(f, ia - 1, 0, -ib, Blocks.RED_WOOL.defaultBlockState());
                put(f, ia, 0, ib - 1, Blocks.BARREL.defaultBlockState());
                bed(f, -ia, 0, ib - 2, Blocks.LIGHT_BLUE_BED.defaultBlockState());
            }
        }
    }

    /** A bed along the back wall: the head at (a, b), the foot towards the front. */
    private void bed(Frame f, int a, int y, int b, BlockState bed) {
        Direction toHead = f.back();
        put(f, a, y, b + 1, bed.setValue(BedBlock.FACING, toHead).setValue(BedBlock.PART, BedPart.FOOT));
        put(f, a, y, b, bed.setValue(BedBlock.FACING, toHead).setValue(BedBlock.PART, BedPart.HEAD));
    }

    /** A small table (fence and pressure plate) with a chair on each side. */
    private void table(Frame f, int a, int y, int b) {
        put(f, a, y, b, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(f, a, y + 1, b, Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
        put(f, a, y, b - 1, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.back()));
        put(f, a, y, b + 1, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.front()));
    }

    // ---------------- other places ----------------

    /** A small temple of Athena: marble steps, columns, a roof with a pediment, an altar with candles. */
    private void temple(int tx, int tz) {
        Frame f = new Frame(c.offset(tx, 0, tz), Direction.SOUTH);
        for (int a = -4; a <= 4; a++) {
            for (int b = -5; b <= 5; b++) {
                put(f, a, -1, b, Blocks.SMOOTH_QUARTZ.defaultBlockState());
                put(f, a, 0, b, b == 5 ? Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.back()) : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                for (int y = 1; y <= 7; y++) {
                    put(f, a, y, b, Blocks.AIR.defaultBlockState());
                }
            }
            put(f, a, -1, 6, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.back()));
        }
        for (int a = -4; a <= 4; a += 8) {
            for (int b = -4; b <= 4; b += 2) {
                for (int y = 1; y <= 4; y++) {
                    put(f, a, y, b, Blocks.QUARTZ_PILLAR.defaultBlockState());
                }
            }
        }
        for (int a = -2; a <= 2; a += 4) {
            for (int y = 1; y <= 4; y++) {
                put(f, a, y, 4, Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }
        // back wall
        for (int a = -3; a <= 3; a++) {
            for (int y = 1; y <= 4; y++) {
                put(f, a, y, -4, Blocks.QUARTZ_BRICKS.defaultBlockState());
            }
        }
        // entablature and a pitched roof with the pediment on the front
        for (int a = -5; a <= 5; a++) {
            for (int b = -5; b <= 5; b++) {
                put(f, a, 5, b, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        for (int k = 0; k <= 5; k++) {
            int edge = 5 - k;
            for (int b = -5; b <= 5; b++) {
                if (edge > 0) {
                    put(f, edge, 6 + k, b, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.left()));
                    put(f, -edge, 6 + k, b, Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.right()));
                    if (Math.abs(b) == 5) {
                        for (int a = -edge + 1; a <= edge - 1; a++) {
                            put(f, a, 6 + k, b, k == 1 && a == 0 && b == 5 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState());
                        }
                    }
                } else {
                    put(f, 0, 6 + k, b, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
                }
            }
        }
        // the altar: a gilded owl of Athena (a small gold column), candles and flowers
        put(f, 0, 1, -3, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        put(f, 0, 2, -3, Blocks.GOLD_BLOCK.defaultBlockState());
        put(f, 0, 3, -3, Blocks.LIGHTNING_ROD.defaultBlockState());
        for (int a = -2; a <= 2; a += 4) {
            put(f, a, 1, -3, Blocks.QUARTZ_BRICKS.defaultBlockState());
            put(f, a, 2, -3, Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
            put(f, a, 1, -1, Blocks.POTTED_LILY_OF_THE_VALLEY.defaultBlockState());
        }
        put(f, -1, 1, -3, Blocks.QUARTZ_SLAB.defaultBlockState());
        put(f, 1, 1, -3, Blocks.QUARTZ_SLAB.defaultBlockState());
        put(f, 0, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        doors.add(f.at(0, 0, 7));
    }

    /** A market stall: posts, a striped awning, a counter with goods on show. */
    private void stall(int sx, int sz, BlockState color, BlockState white, net.minecraft.world.item.Item good1, net.minecraft.world.item.Item good2) {
        for (int[] p : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            set(sx + p[0], 0, sz + p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
            set(sx + p[0], 1, sz + p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                set(sx + x, 2, sz + z, (x + 2) % 2 == 0 ? color : white);
            }
        }
        // the counter faces the street
        int toStreet = sz < streetZ(sx) ? 1 : -1;
        int cz = sz + toStreet;
        set(sx - 1, 0, cz, Blocks.AIR.defaultBlockState());
        set(sx, 0, cz, Blocks.BARREL.defaultBlockState());
        set(sx + 1, 0, cz, Blocks.AIR.defaultBlockState());
        set(sx, 0, sz, Blocks.AIR.defaultBlockState());
        set(sx - 1, 0, sz - toStreet, Blocks.HAY_BLOCK.defaultBlockState());
        set(sx + 1, 0, sz - toStreet, Blocks.BARREL.defaultBlockState());
        set(sx - 1, 0, cz, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        set(sx + 1, 0, cz, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        show(c.offset(sx - 1, 1, cz), new ItemStack(good1));
        show(c.offset(sx, 1, cz), new ItemStack(good2));
        show(c.offset(sx + 1, 1, cz), new ItemStack(good1));
        set(sx, 1, sz - toStreet, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(sx, 2, sz - toStreet, color);
    }

    /** Goods lying on a counter (an item display, flat on its side). */
    private void show(BlockPos at, ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:item_display");
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("item_display", "fixed");
        CompoundTag transform = new CompoundTag();
        float s = (float) Math.sqrt(0.5);
        transform.put("left_rotation", floats(-s, 0, 0, s)); // lying flat
        transform.put("right_rotation", floats(0, 0, 0, 1));
        transform.put("translation", floats(0, -0.44f, 0));
        transform.put("scale", floats(0.6f, 0.6f, 0.6f));
        tag.put("transformation", transform);
        var entity = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
            return e;
        });
        if (entity != null) {
            entity.addTag("cosmocraft_rodorio");
            level.addFreshEntity(entity);
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) {
            list.add(FloatTag.valueOf(v));
        }
        return list;
    }

    private void well(int wx, int wz) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                boolean mid = x == 0 && z == 0;
                set(wx + x, -2, wz + z, Blocks.COBBLESTONE.defaultBlockState());
                set(wx + x, -1, wz + z, mid ? Blocks.WATER.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                set(wx + x, 0, wz + z, mid ? Blocks.AIR.defaultBlockState() : Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
                set(wx + x, 3, wz + z, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        for (int[] p : new int[][] {{-1, -1}, {1, 1}}) {
            set(wx + p[0], 1, wz + p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
            set(wx + p[0], 2, wz + p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        set(wx, 2, wz, Blocks.CHAIN.defaultBlockState());
        set(wx, 1, wz, Blocks.AIR.defaultBlockState());
        set(wx + 1, 1, wz - 1, Blocks.AIR.defaultBlockState());
        set(wx - 1, 1, wz + 1, Blocks.AIR.defaultBlockState());
    }

    /** A vegetable garden with a water channel, a fence, a scarecrow and a composter. */
    private void garden(int gx, int gz) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 3;
                if (edge) {
                    set(gx + x, -1, gz + z, Blocks.GRASS_BLOCK.defaultBlockState());
                    set(gx + x, 0, gz + z, x == 0 && z == 3 ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, Direction.SOUTH) : Blocks.SPRUCE_FENCE.defaultBlockState());
                    continue;
                }
                if (z == 0) {
                    set(gx + x, -1, gz + z, Blocks.WATER.defaultBlockState());
                    set(gx + x, 0, gz + z, Blocks.AIR.defaultBlockState());
                    continue;
                }
                set(gx + x, -1, gz + z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                Block crop = z < 0 ? Blocks.WHEAT : (x % 2 == 0 ? Blocks.CARROTS : Blocks.BEETROOTS);
                int max = crop == Blocks.BEETROOTS ? 3 : 7;
                BlockState s = crop.defaultBlockState();
                if (crop == Blocks.BEETROOTS) {
                    s = s.setValue(net.minecraft.world.level.block.BeetrootBlock.AGE, 2 + random.nextInt(2));
                } else {
                    s = s.setValue(CropBlock.AGE, 4 + random.nextInt(max - 3));
                }
                set(gx + x, 0, gz + z, s);
            }
        }
        // the scarecrow and the composter outside the fence
        set(gx + 5, 0, gz - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        set(gx + 5, 1, gz - 1, Blocks.HAY_BLOCK.defaultBlockState());
        set(gx + 5, 2, gz - 1, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(net.minecraft.world.level.block.CarvedPumpkinBlock.FACING, Direction.EAST));
        set(gx + 5, 0, gz + 1, Blocks.COMPOSTER.defaultBlockState());
    }

    private void pen(int px, int pz) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) == 3 || Math.abs(z) == 3) {
                    set(px + x, 0, pz + z, x == 3 && z == 0 ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, Direction.EAST) : Blocks.SPRUCE_FENCE.defaultBlockState());
                }
            }
        }
        set(px - 2, 0, pz - 2, Blocks.HAY_BLOCK.defaultBlockState());
        set(px - 2, 0, pz + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
    }

    /** An olive tree: a short bent trunk and a wide grey-green crown. */
    private void olive(int ox, int oz) {
        int h = 3 + random.nextInt(2);
        int bx = random.nextInt(3) - 1, bz = random.nextInt(3) - 1;
        for (int y = 0; y < h; y++) {
            int x = y >= 2 ? bx : 0, z = y >= 2 ? bz : 0;
            set(ox + x, y, oz + z, Blocks.OAK_LOG.defaultBlockState());
        }
        BlockState leaves = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 0; y <= 1; y++) {
                    if (x * x + z * z + y * 2 <= 6 && random.nextInt(6) != 0) {
                        BlockPos p = c.offset(ox + bx + x, h + y - 1, oz + bz + z);
                        if (level.getBlockState(p).isAir()) {
                            set(ox + bx + x, h + y - 1, oz + bz + z, leaves);
                        }
                    }
                }
            }
        }
    }

    // ---------------- paths, flowers and animals ----------------

    /** Dirt paths from each door to the plaza or the street. */
    private void paths() {
        for (BlockPos door : doors) {
            BlockPos p = door;
            for (int step = 0; step < 40; step++) {
                int x = p.getX() - c.getX(), z = p.getZ() - c.getZ();
                if (x * x + z * z <= 72 || (x >= 8 && x <= 42 && Math.abs(z - streetZ(x)) <= 2)) {
                    break;
                }
                BlockPos ground = p.below();
                if (level.getBlockState(ground).is(Blocks.GRASS_BLOCK)) {
                    level.setBlock(ground, random.nextInt(4) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState(), 2);
                    if (!level.getBlockState(p).isAir() && level.getBlockState(p).canBeReplaced()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                // towards the street if the house is on it, otherwise towards the plaza
                int tx = x >= 8 ? x : 0, tz = x >= 8 ? streetZ(x) : 0;
                int dx = Integer.signum(tx - x), dz = Integer.signum(tz - z);
                p = Math.abs(tz - z) >= Math.abs(tx - x) ? p.offset(0, 0, dz) : p.offset(dx, 0, 0);
            }
        }
    }

    private BlockState flower() {
        Block[] f = {Blocks.POPPY, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.BLUE_ORCHID, Blocks.LILY_OF_THE_VALLEY};
        return f[random.nextInt(f.length)].defaultBlockState();
    }

    /** Grass and flowers on the open ground. */
    private void flowers() {
        for (int x = -40; x <= 44; x++) {
            for (int z = -26; z <= 26; z++) {
                BlockPos ground = c.offset(x, -1, z);
                if (!level.getBlockState(ground).is(Blocks.GRASS_BLOCK) || !level.getBlockState(ground.above()).isAir()) {
                    continue;
                }
                int r = random.nextInt(30);
                if (r < 3) {
                    level.setBlock(ground.above(), flower(), 2);
                } else if (r < 8) {
                    level.setBlock(ground.above(), Blocks.SHORT_GRASS.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Cats on the plaza, chickens by the garden, sheep in the pen. */
    private void animals() {
        spawn(EntityType.CAT, -3, 4);
        spawn(EntityType.CAT, 5, -2);
        spawn(EntityType.CAT, 20, -1);
        for (int i = 0; i < 4; i++) {
            spawn(EntityType.CHICKEN, -20 + random.nextInt(3), -6 + random.nextInt(3));
        }
        for (int i = 0; i < 3; i++) {
            spawn(EntityType.SHEEP, -26 + random.nextInt(3) - 1, 13 + random.nextInt(3) - 1);
        }
    }

    private void spawn(EntityType<? extends Mob> type, int x, int z) {
        Mob mob = type.create(level);
        if (mob == null) {
            return;
        }
        mob.moveTo(c.getX() + x + 0.5, c.getY(), c.getZ() + z + 0.5, random.nextFloat() * 360, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE, null);
        mob.setPersistenceRequired();
        mob.addTag("cosmocraft_rodorio");
        level.addFreshEntity(mob);
    }

    // ---------------- helpers ----------------

    private void set(int x, int y, int z, BlockState s) {
        BlockPos p = c.offset(x, y, z);
        level.setBlock(p, s, 2);
        track(p, s);
    }

    private void track(BlockPos p, BlockState s) {
        if (s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.is(Blocks.TRIPWIRE)) {
            connect.add(p);
        }
    }

    /** Connects fences, panes and walls to their neighbours. */
    private void finish() {
        for (BlockPos p : connect) {
            BlockState s = level.getBlockState(p);
            BlockState updated = Block.updateFromNeighbourShapes(s, level, p);
            if (updated != s) {
                level.setBlock(p, updated, 2);
            }
        }
    }
}
