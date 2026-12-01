package com.cosmocraft.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.NpcBase;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Encounters in the open world: every so often a small group of Cosmocraft monsters appears some way off the
 * player, by day and by night, so there is always something to fight and level up on (DESIGN: "Mobs"). Vanilla
 * natural spawning cannot do it: monsters only spawn in the dark there. Never near an Athena statue (the hub and
 * the places of the story stay calm), never in dungeons. The numbers are in the server config.
 */
public final class Encounters {
    /** Server tick of the next check, per player. */
    private static final Map<UUID, Integer> NEXT = new HashMap<>();

    private Encounters() {}

    /** Called every second for each player. */
    public static void tick(ServerPlayer player) {
        int now = player.server.getTickCount();
        Integer next = NEXT.get(player.getUUID());
        if (next == null) {
            NEXT.put(player.getUUID(), now + CosmoConfig.ENCOUNTER_INTERVAL.get() * 20);
            return;
        }
        if (now < next) {
            return;
        }
        NEXT.put(player.getUUID(), now + CosmoConfig.ENCOUNTER_INTERVAL.get() * 20);
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(Level.OVERWORLD) || level.getDifficulty() == Difficulty.PEACEFUL || player.isSpectator()
                || player.isCreative() || !player.isAlive() || MobSpawns.inSafeZone(level, player.blockPosition())) {
            return;
        }
        RandomSource random = level.random;
        boolean day = level.isDay();
        if (random.nextDouble() >= (day ? CosmoConfig.ENCOUNTER_DAY_CHANCE.get() : CosmoConfig.ENCOUNTER_NIGHT_CHANCE.get())) {
            return;
        }
        if (nearby(level, player) >= CosmoConfig.ENCOUNTER_MAX_NEARBY.get()) {
            return;
        }
        BlockPos at = findSpot(level, player, random);
        if (at == null) {
            return;
        }
        int size = 1 + random.nextInt(day ? 2 : 3);
        EntityType<? extends Mob> type = pick(random, day, com.cosmocraft.entity.MobLevels.levelAt(level, net.minecraft.world.phys.Vec3.atCenterOf(at)));
        int spawned = 0;
        for (int i = 0; i < size; i++) {
            BlockPos p = i == 0 ? at : near(level, at, random);
            if (p == null) {
                continue;
            }
            Mob mob = type.create(level);
            if (mob == null) {
                continue;
            }
            mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, random.nextFloat() * 360, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
            level.addFreshEntity(mob); // MobLevels gives it the level of the region
            spawned++;
        }
        if (spawned > 0) {
            Cosmocraft.LOGGER.debug("Encounter: {} x{} at {} for {}", BuiltInRegistries.ENTITY_TYPE.getKey(type), spawned, at, player.getName().getString());
        }
    }

    /** Which monsters: bandits and hunters; at night, in the stronger regions (level 6+), the Black Knights roam too. */
    private static EntityType<? extends Mob> pick(RandomSource random, boolean day, int regionLevel) {
        int roll = random.nextInt(day || regionLevel < 6 ? 10 : 13);
        if (roll < 6) {
            return ModRegistries.RENEGADE_SOLDIER.get();
        }
        if (roll < 10) {
            return ModRegistries.APPRENTICE_HUNTER.get();
        }
        return ModRegistries.BLACK_KNIGHT.get();
    }

    /** Cosmocraft monsters already around the player. */
    private static int nearby(ServerLevel level, ServerPlayer player) {
        return level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48, 24, 48),
                e -> e instanceof Enemy && !(e instanceof NpcBase) && e.isAlive()
                        && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(Cosmocraft.MODID)).size();
    }

    /** A dry, open spot on the ground some way off the player, in a loaded chunk, outside the safe zones. */
    private static BlockPos findSpot(ServerLevel level, ServerPlayer player, RandomSource random) {
        int min = CosmoConfig.ENCOUNTER_MIN_DISTANCE.get(), max = Math.max(min, CosmoConfig.ENCOUNTER_MAX_DISTANCE.get());
        for (int attempt = 0; attempt < 12; attempt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = min + random.nextDouble() * (max - min);
            int x = (int) Math.floor(player.getX() + Math.cos(a) * d), z = (int) Math.floor(player.getZ() + Math.sin(a) * d);
            BlockPos p = surface(level, x, z);
            if (p != null && Math.abs(p.getY() - player.getBlockY()) < 16 && !MobSpawns.inSafeZone(level, p)) {
                return p;
            }
        }
        return null;
    }

    private static BlockPos near(ServerLevel level, BlockPos center, RandomSource random) {
        for (int attempt = 0; attempt < 6; attempt++) {
            BlockPos p = surface(level, center.getX() + random.nextInt(7) - 3, center.getZ() + random.nextInt(7) - 3);
            if (p != null && Math.abs(p.getY() - center.getY()) < 4) {
                return p;
            }
        }
        return null;
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return null;
        }
        BlockPos feet = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        var below = level.getBlockState(feet.below());
        if (!below.isFaceSturdy(level, feet.below(), Direction.UP) || !below.getFluidState().isEmpty() || !level.getFluidState(feet).isEmpty()) {
            return null;
        }
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
            return null;
        }
        return level.noCollision(new AABB(feet).inflate(0.2, 0, 0.2).expandTowards(0, 1, 0)) ? feet : null;
    }

    public static void clear() {
        NEXT.clear();
    }
}
