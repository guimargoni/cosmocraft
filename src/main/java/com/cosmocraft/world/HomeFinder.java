package com.cosmocraft.world;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * Chooses where the campaign begins in a new world, whatever the seed: a spot where Rodorio, the road, the
 * Sanctuary, the Colosseum, the camp and the places of Act 2 all stand on land (no ocean, river, beach, swamp or
 * high mountain). Only biomes are read, so no chunk is generated while searching.
 */
public final class HomeFinder {
    private HomeFinder() {}

    private static boolean land(ServerLevel level, int x, int z) {
        Holder<Biome> b = level.getUncachedNoiseBiome(x >> 2, 64 >> 2, z >> 2);
        return !b.is(BiomeTags.IS_OCEAN) && !b.is(BiomeTags.IS_DEEP_OCEAN) && !b.is(BiomeTags.IS_RIVER) && !b.is(BiomeTags.IS_BEACH)
                && !b.is(BiomeTags.IS_MOUNTAIN) && !b.is(Biomes.SWAMP) && !b.is(Biomes.MANGROVE_SWAMP) && !b.is(Biomes.STONY_SHORE)
                && !b.is(Biomes.FROZEN_PEAKS) && !b.is(Biomes.JAGGED_PEAKS) && !b.is(Biomes.STONY_PEAKS);
    }

    /** A place counts if its center and four points around it are on land. */
    private static boolean site(ServerLevel level, int x, int z, int r) {
        return land(level, x, z) && land(level, x + r, z) && land(level, x - r, z) && land(level, x, z + r) && land(level, x, z - r);
    }

    /** Number of places of the campaign that would stand on land around this spawn (all = good). */
    private static int score(ServerLevel level, int x, int z) {
        int sanctuary = CosmoConfig.SANCTUARY_DISTANCE.get();
        int[][] sites = {
                {0, 0, 28}, {7, -4, 20}, {sanctuary, 0, 30}, {sanctuary / 2, 26, 14},
                {CosmoConfig.ACT1_COLOSSEUM_X.get(), CosmoConfig.ACT1_COLOSSEUM_Z.get(), 50},
                {CosmoConfig.ACT1_CAMP_X.get(), CosmoConfig.ACT1_CAMP_Z.get(), 20},
                {CosmoConfig.ACT2_OUTPOST_X.get(), CosmoConfig.ACT2_OUTPOST_Z.get(), 20},
                {CosmoConfig.ACT2_CLIFF_X.get(), CosmoConfig.ACT2_CLIFF_Z.get(), 20}};
        int ok = 0;
        for (int[] s : sites) {
            if (site(level, x + s[0], z + s[1], s[2])) {
                ok++;
            }
        }
        // the road between Rodorio and the Sanctuary
        boolean road = true;
        for (int t = 20; t < sanctuary; t += 40) {
            road &= land(level, x + t, z);
        }
        return ok * 2 + (road ? 1 : 0);
    }

    /** The best spawn near {@code start} (up to a few thousand blocks away). */
    public static BlockPos find(ServerLevel level, BlockPos start) {
        int best = -1, max = 8 * 2 + 1;
        BlockPos bestPos = start;
        long t0 = System.currentTimeMillis();
        for (int r = 0; r <= 4000; r += 128) {
            int points = r == 0 ? 1 : Math.max(8, (int) (2 * Math.PI * r / 192));
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI * 2 / points;
                int x = start.getX() + (int) Math.round(Math.cos(a) * r), z = start.getZ() + (int) Math.round(Math.sin(a) * r);
                int s = score(level, x, z);
                if (s > best) {
                    best = s;
                    bestPos = new BlockPos(x, start.getY(), z);
                    if (s == max) {
                        Cosmocraft.LOGGER.info("Campaign home found at {} ({} blocks from the spawn, {} ms)", bestPos, r, System.currentTimeMillis() - t0);
                        return bestPos;
                    }
                }
            }
        }
        Cosmocraft.LOGGER.info("Campaign home: best place {} (score {}/{})", bestPos, best, max);
        return bestPos;
    }
}
