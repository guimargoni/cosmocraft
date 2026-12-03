package com.cosmocraft.world;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.AthenaStatueEntity;
import com.cosmocraft.entity.DungeonAltarEntity;
import com.cosmocraft.entity.GuideEntity;
import com.cosmocraft.entity.MasterEntity;
import com.cosmocraft.entity.MobLevels;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.Quests;
import com.cosmocraft.world.act1.Act1Builder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The start of the game must not feel like "the middle of nowhere" (user feedback, 30/11/2026): Rodorio becomes
 * a small Greek village around its statue, a lit road leads to the Sanctuary, the Sanctuary gets a marble entrance
 * with columns, and a bandit camp next to the road holds the first enemies of the training quest.
 */
public final class PrologueBuilder {
    public static final String BANDIT_CAMP = "bandit_camp";
    private static final Map<UUID, List<UUID>> BANDITS = new HashMap<>();
    /** Game time when the camp may send bandits again, per player. */
    private static final Map<UUID, Long> NEXT_WAVE = new HashMap<>();
    private static final int BANDITS_NEEDED = 5;

    private PrologueBuilder() {}

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    /** Builds the village, the road, the Sanctuary entrance and the camp once (also in worlds made before). */
    public static void ensure(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (!data.prologueBuilt() || data.anchor(BANDIT_CAMP) != null) {
            return;
        }
        WorldData.Statue rodorio = data.statue(PrologueSetup.RODORIO), sanctuary = data.statue(PrologueSetup.SANCTUARY);
        if (rodorio == null || sanctuary == null) {
            return;
        }
        ServerLevel level = server.overworld();
        RandomSource random = level.random;
        BlockPos r = rodorio.pos().pos(), s = sanctuary.pos().pos();
        r = new BlockPos(r.getX(), Act1Builder.ground(level, r.getX(), r.getZ()), r.getZ());
        s = new BlockPos(s.getX(), Act1Builder.ground(level, s.getX(), s.getZ()), s.getZ());

        // the road first: the village paves its own main street over the first stretch
        sanctuaryEntrance(level, s);
        SanctuaryDecor.build(level, s, random);
        data.setFlag(SanctuaryDecor.FLAG);
        road(level, r, s, random);
        RodorioBuilder.build(level, r, s, random);
        data.setFlag(RodorioBuilder.FLAG);
        road(level, r, s, random, 43, 62); // the stretch over the slope around the village
        data.setFlag("edges_blended");
        // camp: off the road, a bit before half way
        Vec3 dir = Vec3.atCenterOf(s).subtract(Vec3.atCenterOf(r)).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        Vec3 c = Vec3.atCenterOf(r).add(Vec3.atCenterOf(s).subtract(Vec3.atCenterOf(r)).scale(0.45)).add(side.scale(26));
        BlockPos camp = new BlockPos((int) c.x, 0, (int) c.z);
        camp = Act1Builder.findFlat(level, camp, 24, 9);
        banditCamp(level, camp, random);
        data.putAnchor(BANDIT_CAMP, GlobalPos.of(level.dimension(), camp));

        // the NPCs and statues stand on the new ground
        relocate(level, data, r, 44);
        data.setFlag("guide_on_plaza");
        for (GuideEntity guide : level.getEntitiesOfClass(GuideEntity.class, new AABB(r).inflate(30))) {
            guide.teleportTo(r.getX() + 3.5, r.getY(), r.getZ() + 3.5);
            data.putAnchor("guide", GlobalPos.of(level.dimension(), r.offset(3, 0, 3)));
        }
        relocate(level, data, s, 22);
        Cosmocraft.LOGGER.info("Prologue places built: Rodorio {}, Sanctuary {}, bandit camp {}", r, s, camp);
    }

    /** Older worlds: the walls of dirt at the edge of the Sanctuary and of the bandit camp become gentle slopes, once. */
    public static void ensureBlendedEdges(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue rodorio = data.statue(PrologueSetup.RODORIO), sanctuary = data.statue(PrologueSetup.SANCTUARY);
        GlobalPos camp = data.anchor(BANDIT_CAMP);
        if (data.flag("edges_blended") || rodorio == null || sanctuary == null || camp == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos s = sanctuary.pos().pos();
        s = new BlockPos(s.getX(), Act1Builder.ground(level, s.getX(), s.getZ()), s.getZ());
        Act1Builder.blendEdge(level, s, 18, 8);
        Act1Builder.blendEdge(level, camp.pos(), 9, 8);
        BlockPos r = rodorio.pos().pos();
        double length = Math.sqrt(Math.pow(s.getX() - r.getX(), 2) + Math.pow(s.getZ() - r.getZ(), 2));
        road(level, r, s, level.random, length - 30, length);
        data.setFlag("edges_blended");
        Cosmocraft.LOGGER.info("Edges of the Sanctuary and the bandit camp blended");
    }

    /** Older worlds: the first Rodorio (six small houses) becomes the new village, once. */
    public static void ensureRodorio(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue rodorio = data.statue(PrologueSetup.RODORIO), sanctuary = data.statue(PrologueSetup.SANCTUARY);
        if (data.flag(RodorioBuilder.FLAG) || data.anchor(BANDIT_CAMP) == null || rodorio == null || sanctuary == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos r = rodorio.pos().pos();
        r = new BlockPos(r.getX(), Act1Builder.ground(level, r.getX(), r.getZ()), r.getZ());
        RodorioBuilder.build(level, r, sanctuary.pos().pos(), level.random);
        road(level, r, sanctuary.pos().pos(), level.random, 43, 62);
        relocate(level, data, r, 44);
        data.setFlag(RodorioBuilder.FLAG);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_SPAWN_RADIUS).set(0, server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PrologueSetup.unbury(player);
        }
        Cosmocraft.LOGGER.info("Rodorio rebuilt as the new village at {}", r);
    }

    /** The guide of older villages stood inside the fountain: put him on the plaza, next to the Rodorio statue (once). */
    public static void fixGuide(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue rodorio = data.statue(PrologueSetup.RODORIO);
        if (data.flag("guide_on_plaza") || rodorio == null || data.anchor(BANDIT_CAMP) == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos r = rodorio.pos().pos();
        for (GuideEntity guide : level.getEntitiesOfClass(GuideEntity.class, new AABB(r).inflate(30))) {
            BlockPos at = new BlockPos(r.getX() + 3, Act1Builder.ground(level, r.getX() + 3, r.getZ() + 3), r.getZ() + 3);
            guide.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            data.putAnchor("guide", GlobalPos.of(level.dimension(), at));
        }
        data.setFlag("guide_on_plaza");
    }

    /** Puts the NPCs, statues and altar of an area back on the ground, and updates their saved positions. */
    private static void relocate(ServerLevel level, WorldData data, BlockPos center, int radius) {
        AABB box = new AABB(center).inflate(radius, 40, radius);
        for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> e instanceof GuideEntity || e instanceof MasterEntity
                || e instanceof AthenaStatueEntity || e instanceof DungeonAltarEntity)) {
            int y = Act1Builder.ground(level, e.getBlockX(), e.getBlockZ());
            e.teleportTo(e.getX(), y, e.getZ());
            BlockPos at = new BlockPos(e.getBlockX(), y, e.getBlockZ());
            GlobalPos pos = GlobalPos.of(level.dimension(), at);
            if (e instanceof GuideEntity) {
                data.putAnchor("guide", pos);
            } else if (e instanceof MasterEntity) {
                data.putAnchor("master", pos);
            } else if (e instanceof DungeonAltarEntity) {
                data.putAnchor("dungeon_altar", pos);
            } else if (e instanceof AthenaStatueEntity statue) {
                WorldData.Statue old = data.statue(statue.statueId());
                if (old != null) {
                    data.putStatue(new WorldData.Statue(old.id(), old.name(), pos));
                }
            }
        }
    }

    // ---------------- Sanctuary ----------------

    private static void sanctuaryEntrance(ServerLevel level, BlockPos c) {
        Act1Builder.flatten(level, c, 18, 14);
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                int d2 = x * x + z * z;
                if (d2 <= 169) {
                    set(level, c.offset(x, -1, z), d2 > 144 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()
                            : (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.POLISHED_DIORITE.defaultBlockState());
                }
            }
        }
        // ring of marble columns
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2 / 12;
            int x = (int) Math.round(Math.cos(a) * 11), z = (int) Math.round(Math.sin(a) * 11);
            if (x < -9 && Math.abs(z) <= 3) {
                continue; // the road comes from -X
            }
            for (int y = 0; y < 6; y++) {
                set(level, c.offset(x, y, z), Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
            set(level, c.offset(x, 6, z), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            if (i % 3 == 0) {
                set(level, c.offset(x, 7, z), Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
        // the entrance arch towards the road
        for (int z = -3; z <= 3; z++) {
            set(level, c.offset(-13, 7, z), Blocks.QUARTZ_BRICKS.defaultBlockState());
            set(level, c.offset(-13, 8, z), z == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_SLAB.defaultBlockState());
        }
        for (int y = 0; y < 7; y++) {
            set(level, c.offset(-13, y, -4), Blocks.QUARTZ_PILLAR.defaultBlockState());
            set(level, c.offset(-13, y, 4), Blocks.QUARTZ_PILLAR.defaultBlockState());
        }
        // temple front behind (where the 12 Houses will begin): steps and a colonnade
        for (int z = -7; z <= 7; z++) {
            for (int step = 0; step < 3; step++) {
                set(level, c.offset(14 + step, step, z), Blocks.QUARTZ_STAIRS.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.WEST));
                for (int y = 0; y < step; y++) {
                    set(level, c.offset(14 + step, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
                }
            }
            for (int y = 0; y <= 3; y++) {
                set(level, c.offset(17, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
            }
            if (Math.abs(z) % 3 == 1) {
                for (int y = 3; y < 10; y++) {
                    set(level, c.offset(17, y, z), Blocks.QUARTZ_PILLAR.defaultBlockState());
                }
            }
            set(level, c.offset(17, 10, z), Blocks.QUARTZ_BRICKS.defaultBlockState());
            set(level, c.offset(17, 11, z), Math.abs(z) <= 6 - 0 ? Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
    }

    // ---------------- road ----------------

    private static void road(ServerLevel level, BlockPos from, BlockPos to, RandomSource random) {
        road(level, from, to, random, 9, Double.MAX_VALUE);
    }

    /** The road between two places, only between tMin and tMax blocks from the start (to repave a stretch). */
    private static void road(ServerLevel level, BlockPos from, BlockPos to, RandomSource random, double tMin, double tMax) {
        Vec3 a = Vec3.atCenterOf(from), b = Vec3.atCenterOf(to);
        Vec3 dir = b.subtract(a).multiply(1, 0, 1);
        double length = dir.length();
        dir = dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        int lamp = 0;
        for (double t = tMin; t < Math.min(tMax, length - 13); t += 1) {
            double wave = Math.sin(t / 23.0) * 4;
            Vec3 p = a.add(dir.scale(t)).add(side.scale(wave));
            for (int w = -1; w <= 1; w++) {
                int x = (int) Math.floor(p.x + side.x * w), z = (int) Math.floor(p.z + side.z * w);
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                BlockPos top = new BlockPos(x, y, z);
                BlockState under = level.getBlockState(top);
                if (!Terrain.isNatural(under) && !under.is(Blocks.DIRT_PATH) && !under.is(Blocks.SPRUCE_PLANKS)) {
                    continue; // never pave over something built (the marble arch of the Sanctuary)
                }
                // clear trees over the road
                for (int up = 1; up <= 8; up++) {
                    BlockState above = level.getBlockState(top.above(up));
                    if (!above.isAir() && !above.getFluidState().isEmpty() == false) {
                        set(level, top.above(up), Blocks.AIR.defaultBlockState());
                    }
                }
                BlockState ground = level.getBlockState(top);
                if (!ground.getFluidState().isEmpty()) {
                    set(level, top, Blocks.SPRUCE_PLANKS.defaultBlockState()); // a small bridge
                } else if (ground.is(net.minecraft.tags.BlockTags.LOGS) || ground.is(net.minecraft.tags.BlockTags.LEAVES)) {
                    int gy = Act1Builder.ground(level, x, z) - 1;
                    set(level, new BlockPos(x, gy, z), Blocks.DIRT_PATH.defaultBlockState());
                } else {
                    set(level, top, w == 0 ? Blocks.DIRT_PATH.defaultBlockState()
                            : random.nextInt(3) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState());
                }
            }
            if (++lamp % 22 == 0) {
                int s = (lamp / 22) % 2 == 0 ? 3 : -3;
                int x = (int) Math.floor(p.x + side.x * s), z = (int) Math.floor(p.z + side.z * s);
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos post = new BlockPos(x, y, z);
                set(level, post, Blocks.SPRUCE_FENCE.defaultBlockState());
                set(level, post.above(), Blocks.SPRUCE_FENCE.defaultBlockState());
                set(level, post.above(2), Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    /**
     * The last stretch of the road, laid again on the land after the hub reshaped it (only the part closer than
     * {@code within} blocks to the Sanctuary, which is the part the hub may have moved).
     */
    static void relayRoadEnd(ServerLevel level, BlockPos sanctuary, double within) {
        WorldData.Statue rodorio = WorldData.get(level.getServer()).statue(PrologueSetup.RODORIO);
        if (rodorio == null) {
            return;
        }
        BlockPos r = rodorio.pos().pos();
        double length = Math.sqrt(Math.pow(sanctuary.getX() - r.getX(), 2) + Math.pow(sanctuary.getZ() - r.getZ(), 2));
        gradeRoad(level, r, sanctuary, Math.max(9, length - within));
        road(level, r, sanctuary, level.random, Math.max(9, length - within), length);
    }

    /**
     * Grades the road between {@code tMin} and the Sanctuary (audit Q13): the surface changes by at most one block per
     * block, so the way in never has steps of 2 or more. The natural land is cut or filled under the road only; built
     * blocks (the marble entrance) are never touched and keep their height.
     */
    private static void gradeRoad(ServerLevel level, BlockPos from, BlockPos to, double tMin) {
        Vec3 a = Vec3.atCenterOf(from), b = Vec3.atCenterOf(to);
        Vec3 dir = b.subtract(a).multiply(1, 0, 1);
        double length = dir.length();
        dir = dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        int n = (int) Math.max(0, Math.ceil(Math.min(length - 13, length) - tMin));
        if (n < 2) {
            return;
        }
        int[] grade = new int[n];
        Vec3[] centers = new Vec3[n];
        for (int i = 0; i < n; i++) {
            double t = tMin + i;
            centers[i] = a.add(dir.scale(t)).add(side.scale(Math.sin(t / 23.0) * 4));
            grade[i] = roadSurface(level, (int) Math.floor(centers[i].x), (int) Math.floor(centers[i].z));
        }
        // from the outside in, then from the Sanctuary out: every neighbour differs by one block at most
        for (int i = 1; i < n; i++) {
            grade[i] = Math.max(grade[i - 1] - 1, Math.min(grade[i - 1] + 1, grade[i]));
        }
        for (int i = n - 2; i >= 0; i--) {
            grade[i] = Math.max(grade[i + 1] - 1, Math.min(grade[i + 1] + 1, grade[i]));
        }
        for (int i = 0; i < n; i++) {
            for (int w = -2; w <= 2; w++) {
                int x = (int) Math.floor(centers[i].x + side.x * w), z = (int) Math.floor(centers[i].z + side.z * w);
                level.getChunk(x >> 4, z >> 4);
                int y0 = roadSurface(level, x, z);
                BlockState top = level.getBlockState(new BlockPos(x, y0, z));
                if (!Terrain.isNatural(top) && !roadFurniture(top)) {
                    continue; // built: never cut
                }
                // cut: natural blocks and old road furniture above the grade (trees included)
                for (int y = grade[i] + 1; y <= Math.max(y0, grade[i]) + 8; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (!s.isAir() && (Terrain.isNatural(s) || roadFurniture(s))) {
                        set(level, p, Blocks.AIR.defaultBlockState());
                    }
                }
                // fill: dirt up to the grade (also over water: the road is a causeway there)
                for (int y = grade[i]; y > Math.min(y0, grade[i]) - 1 && y > level.getMinBuildHeight(); y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || roadFurniture(s)
                            || y == grade[i] && Terrain.isNatural(s) && !Terrain.isNaturalGround(s)) {
                        set(level, p, y == grade[i] ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState());
                    }
                }
            }
        }
    }

    /** Top solid block of a column for the road: ignores leaves, plants and old lamp posts. */
    private static int roadSurface(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        while (y > level.getMinBuildHeight()) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (!roadFurniture(s) && !s.is(net.minecraft.tags.BlockTags.LOGS) && !(s.canBeReplaced() && s.getFluidState().isEmpty())) {
                return y;
            }
            y--;
        }
        return y;
    }

    private static boolean roadFurniture(BlockState s) {
        return s.is(Blocks.SPRUCE_FENCE) || s.is(Blocks.LANTERN) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.SPRUCE_PLANKS)
                || s.is(Blocks.COARSE_DIRT);
    }

    // ---------------- bandit camp and the training quest ----------------

    private static void banditCamp(ServerLevel level, BlockPos c, RandomSource random) {
        Act1Builder.flatten(level, c, 9, 8);
        set(level, c, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        Act1Builder.tent(level, c.offset(5, 0, 0));
        Act1Builder.tent(level, c.offset(-5, 0, 2));
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 9), 0, (int) Math.round(Math.sin(a) * 9));
            if (i % 5 != 0) {
                set(level, p, Blocks.OAK_FENCE.defaultBlockState());
            }
        }
        set(level, c.offset(2, 0, -3), Blocks.TARGET.defaultBlockState());
        set(level, c.offset(-2, 0, -3), Blocks.HAY_BLOCK.defaultBlockState());
    }

    /** Every second: while the training quest asks for kills, keep five weak bandits at the camp for the player. */
    public static void tick(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.quests.isActive(Quests.HUNT.id()) || data.quests.stage(Quests.HUNT.id()) != 1) {
            return;
        }
        GlobalPos camp = WorldData.get(player.server).anchor(BANDIT_CAMP);
        if (camp == null || !player.level().dimension().equals(camp.dimension())
                || player.position().distanceTo(Vec3.atCenterOf(camp.pos())) > 48) {
            return;
        }
        ServerLevel level = player.serverLevel();
        List<UUID> alive = BANDITS.computeIfAbsent(player.getUUID(), k -> new java.util.ArrayList<>());
        Vec3 center = Vec3.atCenterOf(camp.pos());
        alive.removeIf(id -> {
            var e = level.getEntity(id);
            if (e == null || !e.isAlive()) {
                return true;
            }
            // a bandit that chased the player away and got lost (or stuck) is sent home: a fresh one replaces it
            if (e.distanceTo(player) > 40 && e.position().distanceTo(center) > 30) {
                e.discard();
                return true;
            }
            return false;
        });
        // the bandits still needed for the quest: the camp always keeps enough of them to finish it
        int remaining = Math.max(1, BANDITS_NEEDED - data.quests.progress(Quests.HUNT.id()));
        if (alive.size() >= remaining) {
            NEXT_WAVE.put(player.getUUID(), level.getGameTime() + 100);
            return;
        }
        if (level.getGameTime() < NEXT_WAVE.getOrDefault(player.getUUID(), 0L)) {
            return; // a short rest before the camp sends more
        }
        int missing = remaining - alive.size();
        for (int i = 0; i < missing; i++) {
            Mob bandit = ModRegistries.RENEGADE_SOLDIER.get().create(level);
            if (bandit == null) {
                continue;
            }
            BlockPos at = com.cosmocraft.world.dungeon.DungeonManager.safeSpot(level, camp.pos(), 6);
            bandit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            bandit.setPersistenceRequired();
            MobLevels.mark(bandit, 1);
            bandit.finalizeSpawn(level, level.getCurrentDifficultyAt(bandit.blockPosition()), MobSpawnType.EVENT, null);
            MobLevels.apply(bandit, 1);
            level.addFreshEntity(bandit);
            alive.add(bandit.getUUID());
        }
    }
}
