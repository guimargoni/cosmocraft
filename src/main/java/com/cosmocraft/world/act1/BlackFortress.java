package com.cosmocraft.world.act1;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.armor.UrnItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

/**
 * The fortress of the Black Knights (Act 1, feedback of 01/12/2026: the old camp looked exactly like the bandit
 * camp). A square stockade of black logs on a stone base, four watchtowers with soul fire on top, a gatehouse with
 * a raised portcullis and the purple banners with the black skull, skulls on spikes along the way in, burnt ground,
 * a barracks, a forge, an empty prison cage, and at the back an altar with the stolen Sagittarius urn.
 * The courtyard in the middle stays open: the leader fights there. The gate faces north (-z).
 * center = ground level (the floor is at center.y - 1).
 */
public final class BlackFortress {
    /** Half size of the stockade square, and how far the burnt ground reaches. */
    public static final int WALL = 16, GROUND = 24;
    /** Tag of the stolen urn on the altar. */
    public static final String URN_TAG = "cosmocraft_stolen_urn";

    private final ServerLevel level;
    private final BlockPos c;
    private final RandomSource random;
    private final List<BlockPos> connect = new ArrayList<>();
    private final List<BlockPos> banners = new ArrayList<>();

    private BlackFortress(ServerLevel level, BlockPos c, RandomSource random) {
        this.level = level;
        this.c = c;
        this.random = random;
    }

    public static void build(ServerLevel level, BlockPos center, RandomSource random) {
        new BlackFortress(level, center, random).build();
    }

    /** Puts the stolen urn back over the altar (when another player comes for it), if it is not there. */
    public static void placeUrn(ServerLevel level, BlockPos center) {
        if (urnPresent(level, center)) {
            return;
        }
        new BlackFortress(level, center, level.random).urn(center.offset(0, 3, 13));
    }

    /** The player took the urn back: it leaves the altar. */
    public static void takeUrn(ServerLevel level, BlockPos center) {
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new AABB(center).inflate(24), e -> e.getTags().contains(URN_TAG))) {
            e.discard();
        }
    }

    private static boolean urnPresent(ServerLevel level, BlockPos center) {
        return !level.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new AABB(center).inflate(24), e -> e.getTags().contains(URN_TAG)).isEmpty();
    }

    private void build() {
        for (int x = -GROUND - 2; x <= GROUND + 2; x += 16) {
            for (int z = -GROUND - 2; z <= GROUND + 2; z += 16) {
                level.getChunk((c.getX() + x) >> 4, (c.getZ() + z) >> 4);
            }
        }
        level.getChunk((c.getX() + GROUND + 2) >> 4, (c.getZ() + GROUND + 2) >> 4);
        Act1Builder.flatten(level, c, GROUND, 14);
        ground();
        approach();
        stockade();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                tower(sx * WALL, sz * WALL);
            }
        }
        gatehouse();
        courtyard();
        altar();
        barracks();
        forge();
        cage();
        supplies();
        finish();
    }

    // ---------------- ground and the way in ----------------

    private void ground() {
        for (int x = -GROUND; x <= GROUND; x++) {
            for (int z = -GROUND; z <= GROUND; z++) {
                if (x * x + z * z > GROUND * GROUND) {
                    continue;
                }
                int r = random.nextInt(20);
                BlockState s = r < 6 ? Blocks.COARSE_DIRT.defaultBlockState() : r < 10 ? Blocks.PODZOL.defaultBlockState()
                        : r < 12 ? Blocks.SOUL_SOIL.defaultBlockState() : r < 14 ? Blocks.BLACKSTONE.defaultBlockState()
                        : r < 15 ? Blocks.GRAVEL.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState();
                set(x, -1, z, s);
                boolean inside = Math.abs(x) < WALL && Math.abs(z) < WALL;
                if (!inside && r < 12 && random.nextInt(18) == 0) {
                    set(x, 0, z, random.nextInt(3) == 0 ? Blocks.WITHER_ROSE.defaultBlockState() : Blocks.DEAD_BUSH.defaultBlockState());
                }
            }
        }
    }

    /** The road to the gate, with skulls on spikes and two soul fire braziers. */
    private void approach() {
        for (int z = -GROUND; z <= -WALL; z++) {
            for (int x = -2; x <= 2; x++) {
                set(x, -1, z, Math.abs(x) == 2 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                        : random.nextInt(4) == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                set(x, 0, z, Blocks.AIR.defaultBlockState());
            }
        }
        for (int z = -GROUND + 1; z <= -WALL - 5; z += 3) {
            for (int sx = -1; sx <= 1; sx += 2) {
                set(sx * 4, 0, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
                set(sx * 4, 1, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
                set(sx * 4, 2, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, sx < 0 ? 4 : 12));
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            brazier(sx * 4, -WALL - 3);
        }
    }

    private void brazier(int x, int z) {
        set(x, 0, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        set(x, 1, z, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
    }

    // ---------------- walls and towers ----------------

    /** The stockade: a stone base, black logs, and every other log a little taller with a spike on top. */
    private void stockade() {
        for (int x = -WALL; x <= WALL; x++) {
            for (int z = -WALL; z <= WALL; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != WALL) {
                    continue;
                }
                if (z == -WALL && Math.abs(x) <= 2) {
                    continue; // the gate
                }
                set(x, -1, z, Blocks.BLACKSTONE.defaultBlockState());
                for (int y = 0; y <= 1; y++) {
                    set(x, y, z, random.nextInt(4) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                }
                boolean tall = (x + z) % 2 == 0;
                for (int y = 2; y <= (tall ? 5 : 4); y++) {
                    set(x, y, z, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                }
                set(x, tall ? 6 : 5, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
        }
        // banners on the outside, and lanterns on the inside
        for (int i = -WALL + 4; i <= WALL - 4; i += 6) {
            if (Math.abs(i) > 3) {
                banner(i, 4, -WALL - 1, Direction.NORTH);
            }
            banner(i, 4, WALL + 1, Direction.SOUTH);
            banner(-WALL - 1, 4, i, Direction.WEST);
            banner(WALL + 1, 4, i, Direction.EAST);
            torch(i, 2, WALL - 1, Direction.NORTH);
            torch(-WALL + 1, 2, i, Direction.EAST);
            torch(WALL - 1, 2, i, Direction.WEST);
        }
    }

    /** A watchtower at a corner: 5x5 of black stone bricks, arrow slits, battlements, soul fire and a flag on top. */
    private void tower(int tx, int tz) {
        int top = 10;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                set(tx + x, -2, tz + z, Blocks.BLACKSTONE.defaultBlockState());
                for (int y = -1; y < top; y++) {
                    boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                    BlockState s = !edge ? Blocks.BLACKSTONE.defaultBlockState()
                            : y == 4 && (x == 0 || z == 0) ? Blocks.IRON_BARS.defaultBlockState()
                            : y == top - 1 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
                            : random.nextInt(5) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                            : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                    set(tx + x, y, tz + z, s);
                }
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                if (edge && (x + z) % 2 == 0) {
                    set(tx + x, top, tz + z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                }
            }
        }
        set(tx, top, tz, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        // the flag of the Black Knights on the outer corner
        int fx = tx + Integer.signum(tx) * 2, fz = tz + Integer.signum(tz) * 2;
        for (int y = top; y <= top + 3; y++) {
            set(fx, y, fz, Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        set(fx - Integer.signum(tx), top + 3, fz, Blocks.PURPLE_WOOL.defaultBlockState());
        set(fx - Integer.signum(tx) * 2, top + 3, fz, Blocks.PURPLE_WOOL.defaultBlockState());
        set(fx - Integer.signum(tx), top + 2, fz, Blocks.BLACK_WOOL.defaultBlockState());
    }

    /** The gate: two towers, an arch with a raised portcullis, the emblem above and banners on each side. */
    private void gatehouse() {
        int z0 = -WALL;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int x = 3; x <= 5; x++) {
                for (int z = z0 - 1; z <= z0 + 1; z++) {
                    set(sx * x, -2, z, Blocks.BLACKSTONE.defaultBlockState());
                    for (int y = -1; y <= 8; y++) {
                        set(sx * x, y, z, y == 8 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
                                : random.nextInt(5) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                    }
                    if ((x + z) % 2 == 0) {
                        set(sx * x, 9, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
                    }
                }
            }
            set(sx * 4, 9, z0, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            banner(sx * 4, 6, z0 - 2, Direction.NORTH);
        }
        // the arch over the gate
        for (int x = -2; x <= 2; x++) {
            for (int z = z0 - 1; z <= z0 + 1; z++) {
                set(x, -1, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                for (int y = 0; y <= 3; y++) {
                    set(x, y, z, Blocks.AIR.defaultBlockState());
                }
                for (int y = 5; y <= 7; y++) {
                    set(x, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                }
                set(x, 8, z, (x + z) % 2 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            // the portcullis, raised: only its teeth show under the arch
            set(x, 4, z0, Blocks.IRON_BARS.defaultBlockState());
            set(x, 4, z0 - 1, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            set(x, 4, z0 + 1, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        set(0, 6, z0 - 1, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        set(0, 6, z0 - 2, Blocks.WITHER_SKELETON_WALL_SKULL.defaultBlockState().setValue(net.minecraft.world.level.block.WallSkullBlock.FACING, Direction.NORTH));
        set(-2, 3, z0 - 2, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(2, 3, z0 - 2, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(-2, 4, z0 - 2, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        set(2, 4, z0 - 2, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
    }

    // ---------------- inside ----------------

    /** The open courtyard where the leader fights: black stone floor, a crying obsidian ring, braziers around. */
    private void courtyard() {
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                int d2 = x * x + z * z;
                if (d2 > 64) {
                    continue;
                }
                BlockState s = d2 > 49 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                        : d2 <= 25 && d2 > 16 ? ((x + z) % 3 == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState())
                        : random.nextInt(4) == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                set(x, -1, z, s);
            }
        }
        // a path from the gate to the courtyard
        for (int z = -WALL + 1; z <= -8; z++) {
            for (int x = -2; x <= 2; x++) {
                set(x, -1, z, Math.abs(x) == 2 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        brazier(-7, -7);
        brazier(7, -7);
        brazier(-7, 7);
        brazier(7, 7);
    }

    /** At the back, facing the gate: steps, crying obsidian pillars, banners, and the stolen Sagittarius urn. */
    private void altar() {
        int z0 = 10;
        for (int x = -4; x <= 4; x++) {
            set(x, 0, z0, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            for (int z = z0 + 1; z <= z0 + 4; z++) {
                set(x, 0, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int y = 1; y <= 4; y++) {
                set(sx * 4, y, z0 + 3, y == 4 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
            set(sx * 4, 5, z0 + 3, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            set(sx * 2, 1, z0 + 1, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        set(0, 1, z0 + 3, Blocks.GILDED_BLACKSTONE.defaultBlockState());
        set(-1, 1, z0 + 3, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        set(1, 1, z0 + 3, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
        set(0, 2, z0 + 3, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int x = -3; x <= 3; x += 2) {
            banner(x, 4, WALL - 1, Direction.NORTH);
        }
        urn(c.offset(0, 3, z0 + 3));
    }

    /** The stolen urn, floating over the altar and always facing whoever looks at it. */
    private void urn(BlockPos at) {
        for (var old : level.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new AABB(at).inflate(4), e -> e.getTags().contains(URN_TAG))) {
            old.discard();
        }
        ItemStack stack = UrnItem.forArmor(CosmoArmors.SAGITTARIUS);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:item_display");
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("billboard", "vertical");
        tag.putString("item_display", "fixed");
        CompoundTag brightness = new CompoundTag();
        brightness.putInt("block", 15);
        brightness.putInt("sky", 15);
        tag.put("brightness", brightness);
        CompoundTag transform = new CompoundTag();
        transform.put("left_rotation", floats(0, 0, 0, 1));
        transform.put("right_rotation", floats(0, 0, 0, 1));
        transform.put("translation", floats(0, 0.3f, 0));
        transform.put("scale", floats(1.4f, 1.4f, 1.4f));
        tag.put("transformation", transform);
        var entity = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            return e;
        });
        if (entity != null) {
            entity.addTag(URN_TAG);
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

    /** The barracks along the west wall: a long dark house with a black roof and a door to the courtyard. */
    private void barracks() {
        int x0 = -WALL + 2, x1 = -10, z0 = -6, z1 = 6;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(x, -1, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                for (int y = 0; y <= 2; y++) {
                    BlockState s;
                    if (edgeX && edgeZ) {
                        s = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
                    } else if (edgeX || edgeZ) {
                        s = y == 1 && (edgeX ? z % 3 == 0 : x % 2 == 0) ? Blocks.BLACK_STAINED_GLASS_PANE.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
                    } else {
                        s = Blocks.AIR.defaultBlockState();
                    }
                    set(x, y, z, s);
                }
            }
        }
        // gabled roof of black wool, the ridge along z
        int mid = (x0 + x1) / 2;
        for (int z = z0 - 1; z <= z1 + 1; z++) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                int y = 3 + Math.min(x - (x0 - 1), (x1 + 1) - x);
                if (y > 6) {
                    continue;
                }
                set(x, y, z, (z == z0 - 1 || z == z1 + 1) && y > 3 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.BLACK_WOOL.defaultBlockState());
                for (int f = 3; f < y; f++) {
                    if (z == z0 || z == z1) {
                        set(x, f, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                    }
                }
            }
        }
        set(mid, 6, z0 - 1, Blocks.PURPLE_WOOL.defaultBlockState());
        set(mid, 6, z1 + 1, Blocks.PURPLE_WOOL.defaultBlockState());
        // door to the courtyard
        set(x1, 0, 0, Blocks.AIR.defaultBlockState());
        set(x1, 1, 0, Blocks.AIR.defaultBlockState());
        set(x1 + 1, 2, 0, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(x1 + 1, 3, 0, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        // bunks and chests inside
        for (int z = z0 + 1; z <= z1 - 1; z += 2) {
            if (z == 0 || z == 1 || z == -1) {
                continue;
            }
            set(x0 + 1, 0, z, Blocks.BLACK_CARPET.defaultBlockState());
            set(x0 + 2, 0, z, Blocks.BLACK_CARPET.defaultBlockState());
            set(x0 + 1, 0, z + 1, Blocks.BARREL.defaultBlockState());
        }
        set(mid, 5, 0, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** The forge on the east side: an open shed with an anvil, a grindstone, a blast furnace and weapon racks. */
    private void forge() {
        int x0 = 10, x1 = WALL - 2, z0 = -5, z1 = 3;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(x, -1, z, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                if ((x == x0 || x == x1) && (z == z0 || z == z1)) {
                    for (int y = 0; y <= 2; y++) {
                        set(x, y, z, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
                    }
                }
                set(x, 3, z, Blocks.DARK_OAK_SLAB.defaultBlockState());
            }
        }
        set(x1, 0, z0 + 2, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.WEST)
                .setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true));
        set(x1, 1, z0 + 2, Blocks.BLACKSTONE.defaultBlockState());
        set(x1, 2, z0 + 2, Blocks.BLACKSTONE.defaultBlockState());
        set(x1, 0, z0 + 3, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        set(x1 - 2, 0, z0 + 3, Blocks.ANVIL.defaultBlockState());
        set(x1 - 2, 0, z0 + 1, Blocks.GRINDSTONE.defaultBlockState());
        set(x1, 0, z0 + 5, Blocks.SMITHING_TABLE.defaultBlockState());
        // a spear rack
        set(x1, 0, z1 - 1, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(x1, 1, z1 - 1, Blocks.LIGHTNING_ROD.defaultBlockState());
        set(x1, 0, z1, Blocks.BARREL.defaultBlockState());
        set(x0, 2, z0 + 4, Blocks.CHAIN.defaultBlockState());
        set(x0 + 2, 2, z0 + 4, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** An empty prison cage with chains in the north-east corner: someone was held here. */
    private void cage() {
        int cx = 10, cz = -11;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(cx + x, -1, cz + z, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                boolean edge = x != 0 || z != 0;
                for (int y = 0; y <= 2; y++) {
                    set(cx + x, y, cz + z, edge ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                set(cx + x, 3, cz + z, Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState());
            }
        }
        set(cx, 2, cz, Blocks.CHAIN.defaultBlockState());
        set(cx, 0, cz, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 3));
    }

    /** Crates, hay and barrels by the gate. */
    private void supplies() {
        int[][] spots = {{-12, -13}, {-11, -13}, {-12, -12}, {-9, -13}, {-13, -10}};
        for (int i = 0; i < spots.length; i++) {
            BlockState s = i % 3 == 0 ? Blocks.BARREL.defaultBlockState() : i % 3 == 1 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
            set(spots[i][0], 0, spots[i][1], s);
        }
        set(-12, 1, -13, Blocks.BARREL.defaultBlockState());
        set(-6, 0, -13, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(-6, 1, -13, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(-6, 2, -13, Blocks.SOUL_LANTERN.defaultBlockState());
        set(6, 0, -13, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(6, 1, -13, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(6, 2, -13, Blocks.SOUL_LANTERN.defaultBlockState());
    }

    // ---------------- helpers ----------------

    private void torch(int x, int y, int z, Direction facing) {
        set(x, y, z, Blocks.SOUL_WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, facing));
    }

    /** Purple banner with a black border and a black skull: the emblem of the Black Knights. */
    private void banner(int x, int y, int z, Direction facing) {
        set(x, y, z, Blocks.PURPLE_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, facing));
        banners.add(c.offset(x, y, z));
    }

    /** Connects fences, bars and walls to their neighbours, and paints the banners. */
    private void finish() {
        for (BlockPos p : connect) {
            BlockState s = level.getBlockState(p);
            BlockState updated = Block.updateFromNeighbourShapes(s, level, p);
            if (updated != s) {
                level.setBlock(p, updated, 2);
            }
        }
        var patterns = level.registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        BannerPatternLayers layers = new BannerPatternLayers.Builder()
                .add(patterns.getHolderOrThrow(BannerPatterns.BORDER), DyeColor.BLACK)
                .add(patterns.getHolderOrThrow(BannerPatterns.SKULL), DyeColor.BLACK)
                .build();
        ItemStack item = new ItemStack(Items.PURPLE_BANNER);
        item.set(DataComponents.BANNER_PATTERNS, layers);
        for (BlockPos p : banners) {
            if (level.getBlockEntity(p) instanceof BannerBlockEntity banner) {
                banner.fromItem(item, DyeColor.PURPLE);
                banner.setChanged();
                level.sendBlockUpdated(p, level.getBlockState(p), level.getBlockState(p), 2);
            }
        }
    }

    private void set(int x, int y, int z, BlockState s) {
        BlockPos p = c.offset(x, y, z);
        level.setBlock(p, s, 2);
        if (s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock) {
            connect.add(p);
        }
    }
}
