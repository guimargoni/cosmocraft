package com.cosmocraft.world;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.VillagerNpc;
import com.cosmocraft.world.act1.Act1Builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Life for the entrance of the Sanctuary (user feedback 01/12/2026: the buildings were simple and lifeless): the
 * pediment of the temple with the golden shield of Athena, white and gold banners on its columns, fire braziers at
 * the arch, olive trees and flower beds, and two sentries of the Sanctuary at the arch. Nothing moves the Grand
 * Master, the statue or the altars. center = the Sanctuary statue, ground level; the road comes from -X.
 */
public final class SanctuaryDecor {
    public static final String FLAG = "sanctuary_v2";

    private SanctuaryDecor() {}

    /** Older worlds: once. */
    public static void ensure(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue sanctuary = data.statue(PrologueSetup.SANCTUARY);
        if (data.flag(FLAG) || sanctuary == null || data.anchor(PrologueBuilder.BANDIT_CAMP) == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos s = sanctuary.pos().pos();
        build(level, new BlockPos(s.getX(), Act1Builder.ground(level, s.getX(), s.getZ()), s.getZ()), level.random);
        data.setFlag(FLAG);
        Cosmocraft.LOGGER.info("Sanctuary entrance decorated at {}", s);
    }

    public static void build(ServerLevel level, BlockPos c, RandomSource random) {
        // the pediment of the temple, with the golden shield of Athena
        for (int k = 0; k <= 6; k++) {
            for (int z = -(7 - k); z <= 7 - k; z++) {
                set(level, c.offset(17, 11 + k, z), Math.abs(z) == 7 - k ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState());
            }
        }
        set(level, c.offset(16, 14, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, c.offset(16, 12, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, c.offset(16, 13, -1), Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, c.offset(16, 13, 1), Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, c.offset(16, 13, 0), Blocks.RAW_GOLD_BLOCK.defaultBlockState());
        // banners of the Sanctuary on the front columns
        for (int z : new int[] {-4, -1, 1, 4}) {
            BlockPos p = c.offset(16, 8, z);
            set(level, p, Blocks.WHITE_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, Direction.WEST));
            paint(level, p);
        }
        // fire braziers on both sides of the arch
        for (int s = -1; s <= 1; s += 2) {
            set(level, c.offset(-15, 0, s * 3), Blocks.QUARTZ_PILLAR.defaultBlockState());
            set(level, c.offset(-15, 1, s * 3), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            set(level, c.offset(-15, 2, s * 3), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        }
        // olive trees and flower beds around the marble floor
        for (int[] t : new int[][] {{-8, 15}, {-8, -15}, {6, 15}, {6, -15}}) {
            olive(level, c.offset(t[0], 0, t[1]), random);
        }
        BlockState[] flowers = {Blocks.CORNFLOWER.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.ALLIUM.defaultBlockState(),
                Blocks.LILY_OF_THE_VALLEY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI * 2 / 28;
            int x = (int) Math.round(Math.cos(a) * 14.5), z = (int) Math.round(Math.sin(a) * 14.5);
            if (x < -10 && Math.abs(z) <= 4 || x > 11 && Math.abs(z) <= 9) {
                continue; // the road and the temple
            }
            BlockPos p = c.offset(x, 0, z);
            if (level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK) && level.getBlockState(p).isAir()) {
                set(level, p, i % 4 == 0 ? Blocks.FLOWERING_AZALEA.defaultBlockState() : flowers[i % flowers.length]);
            }
        }
        // the sentries at the arch
        for (VillagerNpc old : level.getEntitiesOfClass(VillagerNpc.class, new AABB(c).inflate(30), v -> v.role().startsWith("sentry"))) {
            old.discard();
        }
        for (int s = -1; s <= 1; s += 2) {
            VillagerNpc npc = ModRegistries.VILLAGER.get().create(level);
            if (npc == null) {
                continue;
            }
            BlockPos at = c.offset(-15, 0, s * 2);
            npc.setup(s < 0 ? "sentry1" : "sentry2", at, at, 0, true);
            npc.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
            npc.setCustomName(Component.translatable("npc.cosmocraft.villager_sentry"));
            npc.setCustomNameVisible(false);
            level.addFreshEntity(npc);
        }
    }

    private static void olive(ServerLevel level, BlockPos base, RandomSource random) {
        int h = 3 + random.nextInt(2);
        for (int y = 0; y < h; y++) {
            set(level, base.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        BlockState leaves = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 0; y <= 1; y++) {
                    BlockPos p = base.offset(x, h + y - 1, z);
                    if (x * x + z * z + y * 2 <= 6 && random.nextInt(6) != 0 && level.getBlockState(p).isAir()) {
                        set(level, p, leaves);
                    }
                }
            }
        }
    }

    /** White banner with a golden border and the golden circle of the shield of Athena. */
    private static void paint(ServerLevel level, BlockPos p) {
        if (!(level.getBlockEntity(p) instanceof BannerBlockEntity banner)) {
            return;
        }
        var patterns = level.registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        BannerPatternLayers layers = new BannerPatternLayers.Builder()
                .add(patterns.getHolderOrThrow(BannerPatterns.BORDER), DyeColor.YELLOW)
                .add(patterns.getHolderOrThrow(BannerPatterns.CIRCLE_MIDDLE), DyeColor.YELLOW)
                .build();
        ItemStack item = new ItemStack(Items.WHITE_BANNER);
        item.set(DataComponents.BANNER_PATTERNS, layers);
        banner.fromItem(item, DyeColor.WHITE);
        banner.setChanged();
        level.sendBlockUpdated(p, level.getBlockState(p), level.getBlockState(p), 2);
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }
}
