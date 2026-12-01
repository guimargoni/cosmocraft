package com.cosmocraft.world;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * Natural spawning of the Cosmocraft monsters (DESIGN: "Mobs"): few enemies, also during the day, never
 * close to the Sanctuary statues (the hub is a safe area). The biome lists are in
 * data/cosmocraft/neoforge/biome_modifier; the chances are in the server config.
 */
public final class MobSpawns {
    private MobSpawns() {}

    public static void register(RegisterSpawnPlacementsEvent event) {
        event.register(ModRegistries.RENEGADE_SOLDIER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, spawnType, pos, random) -> check(type, level, spawnType, pos, random, true, true),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModRegistries.APPRENTICE_HUNTER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, spawnType, pos, random) -> check(type, level, spawnType, pos, random, true, false),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModRegistries.BLACK_KNIGHT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, spawnType, pos, random) -> check(type, level, spawnType, pos, random, false, true),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean check(EntityType<? extends Mob> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random,
                                 boolean day, boolean night) {
        if (!Mob.checkMobSpawnRules(type, level, spawnType, pos, random) || level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION) {
            return true; // spawn eggs, commands, spawners
        }
        ServerLevel server = level.getLevel();
        boolean isDay = server.isDay();
        if (isDay && !day || !isDay && !night) {
            return false;
        }
        if (type == ModRegistries.BLACK_KNIGHT.get()
                && com.cosmocraft.entity.MobLevels.levelAt(server, net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 6) {
            return false; // too strong for the first region
        }
        double chance = isDay ? CosmoConfig.MOB_DAY_CHANCE.get() : CosmoConfig.MOB_NIGHT_CHANCE.get();
        if (random.nextDouble() >= chance) {
            return false;
        }
        return !inSafeZone(server, pos);
    }

    /** Near any Athena statue of the prologue hub. */
    public static boolean inSafeZone(ServerLevel level, BlockPos pos) {
        int radius = CosmoConfig.SAFE_ZONE_RADIUS.get();
        if (radius <= 0) {
            return false;
        }
        long r2 = (long) radius * radius;
        for (WorldData.Statue statue : WorldData.get(level.getServer()).statues().values()) {
            if (statue.pos().dimension().equals(level.dimension()) && statue.pos().pos().distSqr(pos) < r2) {
                return true;
            }
        }
        return false;
    }
}
