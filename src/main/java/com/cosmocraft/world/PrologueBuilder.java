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

        village(level, r, random);
        sanctuaryEntrance(level, s);
        road(level, r, s, random);
        // camp: off the road, a bit before half way
        Vec3 dir = Vec3.atCenterOf(s).subtract(Vec3.atCenterOf(r)).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        Vec3 c = Vec3.atCenterOf(r).add(Vec3.atCenterOf(s).subtract(Vec3.atCenterOf(r)).scale(0.45)).add(side.scale(26));
        BlockPos camp = new BlockPos((int) c.x, 0, (int) c.z);
        camp = Act1Builder.findFlat(level, camp, 24, 9);
        banditCamp(level, camp, random);
        data.putAnchor(BANDIT_CAMP, GlobalPos.of(level.dimension(), camp));

        // the NPCs and statues stand on the new ground
        relocate(level, data, r, 26);
        data.setFlag("guide_on_plaza");
        for (GuideEntity guide : level.getEntitiesOfClass(GuideEntity.class, new AABB(r).inflate(30))) {
            guide.teleportTo(r.getX() + 3.5, r.getY(), r.getZ() + 3.5);
            data.putAnchor("guide", GlobalPos.of(level.dimension(), r.offset(3, 0, 3)));
        }
        relocate(level, data, s, 22);
        Cosmocraft.LOGGER.info("Prologue places built: Rodorio {}, Sanctuary {}, bandit camp {}", r, s, camp);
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

    // ---------------- Rodorio ----------------

    private static void village(ServerLevel level, BlockPos c, RandomSource random) {
        Act1Builder.flatten(level, c, 22, 12);
        // plaza
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                int d2 = x * x + z * z;
                if (d2 <= 64) {
                    set(level, c.offset(x, -1, z), d2 > 49 ? Blocks.STONE_BRICKS.defaultBlockState()
                            : random.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                }
            }
        }
        // fountain next to the statue
        BlockPos f = c.offset(0, 0, -5);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(level, f.offset(x, 0, z), x == 0 && z == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
                set(level, f.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        for (int i = -2; i <= 2; i++) {
            for (BlockPos p : new BlockPos[] {f.offset(i, 0, -2), f.offset(i, 0, 2), f.offset(-2, 0, i), f.offset(2, 0, i)}) {
                set(level, p, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        set(level, f.above(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, f.above(2), Blocks.LANTERN.defaultBlockState());
        // white houses with orange roofs around the plaza
        int[][] houses = {{14, 0}, {-14, 1}, {1, 14}, {-1, -14}, {11, 11}, {-11, -10}};
        for (int[] h : houses) {
            house(level, c.offset(h[0], 0, h[1]), c, random);
        }
        // market stalls
        stall(level, c.offset(6, 0, -6), Blocks.RED_WOOL.defaultBlockState());
        stall(level, c.offset(-6, 0, -6), Blocks.BLUE_WOOL.defaultBlockState());
        // lamp posts
        for (int[] l : new int[][] {{8, 3}, {-8, -3}, {3, -8}, {-3, 8}}) {
            BlockPos p = c.offset(l[0], 0, l[1]);
            set(level, p, Blocks.OAK_FENCE.defaultBlockState());
            set(level, p.above(), Blocks.OAK_FENCE.defaultBlockState());
            set(level, p.above(2), Blocks.LANTERN.defaultBlockState());
        }
    }

    private static void house(ServerLevel level, BlockPos p, BlockPos center, RandomSource random) {
        int w = 3;
        // door on the side facing the plaza
        int dx = Integer.signum(center.getX() - p.getX()), dz = Integer.signum(center.getZ() - p.getZ());
        if (Math.abs(center.getX() - p.getX()) > Math.abs(center.getZ() - p.getZ())) {
            dz = 0;
        } else {
            dx = 0;
        }
        for (int x = -w; x <= w; x++) {
            for (int z = -w; z <= w; z++) {
                set(level, p.offset(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                boolean wall = Math.abs(x) == w || Math.abs(z) == w;
                boolean corner = Math.abs(x) == w && Math.abs(z) == w;
                for (int y = 0; y <= 3; y++) {
                    BlockState s = Blocks.AIR.defaultBlockState();
                    if (wall) {
                        s = corner ? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                                : y == 1 && (x == 0 || z == 0) ? Blocks.GLASS_PANE.defaultBlockState()
                                : Blocks.WHITE_TERRACOTTA.defaultBlockState();
                    }
                    set(level, p.offset(x, y, z), s);
                }
            }
        }
        // door opening
        set(level, p.offset(dx * w, 0, dz * w), Blocks.AIR.defaultBlockState());
        set(level, p.offset(dx * w, 1, dz * w), Blocks.AIR.defaultBlockState());
        // stepped roof
        for (int y = 4; y <= 6; y++) {
            int r = w + 1 - (y - 4) * 2 + 1;
            r = Math.max(0, w + 1 - (y - 4) * 2);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    set(level, p.offset(x, y, z), y == 6 ? Blocks.TERRACOTTA.defaultBlockState() : Blocks.ORANGE_TERRACOTTA.defaultBlockState());
                }
            }
        }
        set(level, p.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState());
        set(level, p.offset(-w + 1, 0, -w + 1), Blocks.BARREL.defaultBlockState());
    }

    private static void stall(ServerLevel level, BlockPos p, BlockState roof) {
        for (int[] c : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            set(level, p.offset(c[0], 0, c[1]), Blocks.OAK_FENCE.defaultBlockState());
            set(level, p.offset(c[0], 1, c[1]), Blocks.OAK_FENCE.defaultBlockState());
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(level, p.offset(x, 2, z), roof);
            }
        }
        set(level, p, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
        set(level, p.offset(1, 0, 0), Blocks.HAY_BLOCK.defaultBlockState());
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
        Vec3 a = Vec3.atCenterOf(from), b = Vec3.atCenterOf(to);
        Vec3 dir = b.subtract(a).multiply(1, 0, 1);
        double length = dir.length();
        dir = dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        int lamp = 0;
        for (double t = 9; t < length - 13; t += 1) {
            double wave = Math.sin(t / 23.0) * 4;
            Vec3 p = a.add(dir.scale(t)).add(side.scale(wave));
            for (int w = -1; w <= 1; w++) {
                int x = (int) Math.floor(p.x + side.x * w), z = (int) Math.floor(p.z + side.z * w);
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                BlockPos top = new BlockPos(x, y, z);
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
