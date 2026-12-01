package com.cosmocraft.world.act1;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.VillagerNpc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Life for the Colosseum of the Galactic War (user feedback 01/12/2026: the buildings were lifeless): a crowd in
 * the stands, red and gold banners along the top of the wall, tall flags over the four gates and fire braziers at
 * each gate. center = floor level of the arena.
 */
public final class ColosseumDecor {
    public static final String FLAG = "colosseum_v2";
    private static final String[] CROWD = {"boy", "girl", "fishmonger", "baker", "tailor", "innkeeper", "elder", "smith"};

    private ColosseumDecor() {}

    /** Height of the walking surface of the stands at a distance from the center (as built by Act1Builder). */
    private static int standTop(double d) {
        int step = (int) (d - Act1Builder.FLOOR);
        return d <= Act1Builder.FLOOR + 1.5 ? 3 : 2 + step;
    }

    private static boolean gate(int x, int z) {
        return Math.abs(x) <= 3 || Math.abs(z) <= 3;
    }

    public static void build(ServerLevel level, BlockPos c, RandomSource random) {
        List<BlockPos> connect = new ArrayList<>();
        List<BlockPos> banners = new ArrayList<>();
        int outer = Act1Builder.OUTER;
        // banners hanging on the inside of the outer wall, every few blocks
        for (int i = 0; i < 24; i++) {
            double a = (i + 0.5) * Math.PI * 2 / 24;
            int x = (int) Math.round(Math.cos(a) * (outer - 1)), z = (int) Math.round(Math.sin(a) * (outer - 1));
            if (gate(x, z)) {
                continue;
            }
            int top = standTop(Math.sqrt(x * x + z * z));
            Direction facing = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
            BlockPos p = c.offset(x, top + 1, z);
            if (level.getBlockState(p).isAir() && !level.getBlockState(p.relative(facing.getOpposite())).isAir()) {
                level.setBlock(p, (i % 2 == 0 ? Blocks.RED_WALL_BANNER : Blocks.YELLOW_WALL_BANNER).defaultBlockState().setValue(WallBannerBlock.FACING, facing), 2);
                banners.add(p);
            }
        }
        // tall flags over the four gates, braziers on both sides of each gate
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            for (int side = -1; side <= 1; side += 2) {
                int px = d[0] * (outer + 1) + (d[0] == 0 ? side * 3 : 0), pz = d[1] * (outer + 1) + (d[1] == 0 ? side * 3 : 0);
                int ground = Act1Builder.ground(level, c.getX() + px, c.getZ() + pz);
                BlockPos base = new BlockPos(c.getX() + px, ground, c.getZ() + pz);
                level.setBlock(base, Blocks.CUT_SANDSTONE.defaultBlockState(), 2);
                level.setBlock(base.above(), Blocks.CHISELED_SANDSTONE.defaultBlockState(), 2);
                level.setBlock(base.above(2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 2);
            }
            // the flag pole over the arch
            int fx = d[0] * outer, fz = d[1] * outer;
            int top = standTop(outer) + 3;
            for (int y = 0; y < 6; y++) {
                BlockPos p = c.offset(fx, top + y, fz);
                level.setBlock(p, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
                connect.add(p);
            }
            int wx = d[1] != 0 ? 1 : 0, wz = d[0] != 0 ? 1 : 0;
            for (int k = 1; k <= 3; k++) {
                for (int y = 3; y <= 5; y++) {
                    level.setBlock(c.offset(fx + wx * k, top + y, fz + wz * k), (y + k) % 2 == 0 ? Blocks.RED_WOOL.defaultBlockState() : Blocks.YELLOW_WOOL.defaultBlockState(), 2);
                }
            }
        }
        for (BlockPos p : connect) {
            BlockState s = level.getBlockState(p);
            BlockState updated = Block.updateFromNeighbourShapes(s, level, p);
            if (updated != s && s.getBlock() instanceof CrossCollisionBlock) {
                level.setBlock(p, updated, 2);
            }
        }
        paint(level, banners);
        crowd(level, c, random);
    }

    /** The crowd in the stands: people of the region, two rows, away from the gates. */
    private static void crowd(ServerLevel level, BlockPos c, RandomSource random) {
        for (VillagerNpc old : level.getEntitiesOfClass(VillagerNpc.class, new AABB(c).inflate(Act1Builder.OUTER + 4, 20, Act1Builder.OUTER + 4),
                v -> v.role().startsWith("spectator_"))) {
            old.discard();
        }
        int placed = 0;
        for (int row = 0; row < 2; row++) {
            double radius = Act1Builder.FLOOR + 3 + row * 2;
            int seats = 14 + row * 2;
            for (int i = 0; i < seats; i++) {
                double a = (i + row * 0.5) * Math.PI * 2 / seats + random.nextDouble() * 0.1;
                int x = (int) Math.round(Math.cos(a) * radius), z = (int) Math.round(Math.sin(a) * radius);
                if (gate(x, z) || random.nextInt(4) == 0) {
                    continue;
                }
                BlockPos at = c.offset(x, standTop(Math.sqrt(x * x + z * z)), z);
                if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) {
                    continue;
                }
                VillagerNpc npc = ModRegistries.VILLAGER.get().create(level);
                if (npc == null) {
                    continue;
                }
                npc.setup("spectator_" + CROWD[random.nextInt(CROWD.length)], at, at, 0, true);
                float yaw = (float) Math.toDegrees(Math.atan2(x, -z));
                npc.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
                npc.setYHeadRot(yaw);
                npc.setCustomName(Component.translatable("npc.cosmocraft.villager_spectator"));
                npc.setCustomNameVisible(false);
                level.addFreshEntity(npc);
                placed++;
            }
        }
        com.cosmocraft.Cosmocraft.LOGGER.info("Colosseum crowd: {} spectators", placed);
    }

    private static void paint(ServerLevel level, List<BlockPos> banners) {
        var patterns = level.registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        for (BlockPos p : banners) {
            if (!(level.getBlockEntity(p) instanceof BannerBlockEntity banner)) {
                continue;
            }
            boolean red = level.getBlockState(p).is(Blocks.RED_WALL_BANNER);
            DyeColor accent = red ? DyeColor.YELLOW : DyeColor.RED;
            BannerPatternLayers layers = new BannerPatternLayers.Builder()
                    .add(patterns.getHolderOrThrow(BannerPatterns.BORDER), accent)
                    .add(patterns.getHolderOrThrow(BannerPatterns.STRIPE_CENTER), accent)
                    .build();
            ItemStack item = new ItemStack(red ? Items.RED_BANNER : Items.YELLOW_BANNER);
            item.set(DataComponents.BANNER_PATTERNS, layers);
            banner.fromItem(item, red ? DyeColor.RED : DyeColor.YELLOW);
            banner.setChanged();
            level.sendBlockUpdated(p, level.getBlockState(p), level.getBlockState(p), 2);
        }
    }
}
