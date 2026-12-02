package com.cosmocraft.world.dungeon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.entity.DungeonAltarEntity;
import com.cosmocraft.entity.MobLevels;
import com.cosmocraft.entity.RuinsPiece;
import com.cosmocraft.entity.SilverSaintBoss;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.world.WorldData;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Runs of the Silver Ruins (dungeon 2 of the Sanctuary, DESIGN: "Progressão de dificuldade"): the constellation
 * puzzle, the crumbling bridge with darts, the ambush of elites, Misty of the Lizard with the wind barrier, the
 * treasure room and the grade. Same dimension, modes and rules as the Death Queen Island.
 */
public final class RuinsManager {
    public static final String DUNGEON_ID = "silver_ruins";
    private static final int EXIT_SECONDS = 45;

    enum Stage { PUZZLE, BRIDGE, AMBUSH_WAIT, AMBUSH, BOSS_WAIT, BOSS, TREASURE, DONE }

    static final class Run {
        final int id;
        final BlockPos origin;
        final Set<UUID> players = new HashSet<>();
        final Map<UUID, GlobalPos> returnTo = new HashMap<>();
        final Set<UUID> mobs = new HashSet<>();
        final List<UUID> pillars = new ArrayList<>();
        final Set<UUID> crystals = new HashSet<>();
        final Map<BlockPos, Long> crumbling = new HashMap<>();
        final Map<BlockPos, Long> fallen = new HashMap<>();
        Stage stage = Stage.PUZZLE;
        DungeonDifficulty difficulty = DungeonDifficulty.NORMAL;
        int nextPillar = 0;
        UUID boss, exitAltar, doorLabel, hallLabel;
        ServerBossEvent bossBar;
        BlockPos checkpoint;
        long startTick, endTick = -1;
        int deaths;

        Run(int id, BlockPos origin) {
            this.id = id;
            this.origin = origin;
            this.checkpoint = origin.offset(RuinsBuilder.ENTRANCE);
        }

        BlockPos at(BlockPos rel) {
            return origin.offset(rel);
        }
    }

    private static final Map<Integer, Run> RUNS = new HashMap<>();
    private static final Map<UUID, Integer> PLAYER_RUN = new HashMap<>();

    private RuinsManager() {}

    static Run runOf(ServerPlayer player) {
        Integer id = PLAYER_RUN.get(player.getUUID());
        return id == null ? null : RUNS.get(id);
    }

    /** Development: stage, origin and helpers for the scripted test. */
    public static String debugStage(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? "none" : run.stage + " next=" + run.nextPillar + " mobs=" + run.mobs.size() + " crystals=" + run.crystals.size();
    }

    public static BlockPos debugOrigin(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? null : run.origin;
    }

    public static List<UUID> debugPillars(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? List.of() : run.pillars;
    }

    public static UUID debugBoss(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? null : run.boss;
    }

    public static Set<UUID> debugCrystals(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? Set.of() : run.crystals;
    }

    public static boolean inRun(ServerPlayer player) {
        return runOf(player) != null;
    }

    // ---------------- entering ----------------

    public static boolean hasKey(ServerPlayer player) {
        return player.isCreative() || Economy.count(player.getInventory(), ModRegistries.SILVER_RUINS_KEY.get()) > 0;
    }

    public static void tryEnter(ServerPlayer player, List<ServerPlayer> party, DungeonDifficulty difficulty) {
        if (!hasKey(player)) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.ruins_need_key").withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel dungeon = player.server.getLevel(DungeonManager.DIMENSION);
        if (dungeon == null) {
            return;
        }
        if (!player.isCreative()) {
            Economy.remove(player.getInventory(), ModRegistries.SILVER_RUINS_KEY.get(), 1);
        }
        start(party, dungeon, difficulty);
    }

    public static void start(List<ServerPlayer> party, ServerLevel level, DungeonDifficulty difficulty) {
        int id = WorldData.get(level.getServer()).nextDungeonInstance();
        BlockPos origin = new BlockPos(id * 2000, 100, 0);
        RuinsBuilder.build(level, origin, level.random);
        Run run = new Run(id, origin);
        run.difficulty = difficulty;
        run.startTick = level.getServer().overworld().getGameTime();
        for (int i = 0; i < RuinsBuilder.PILLARS.length; i++) {
            RuinsPiece pillar = ModRegistries.RUINS_PIECE.get().create(level);
            BlockPos p = run.at(RuinsBuilder.PILLARS[i]);
            pillar.setKind(RuinsPiece.PILLAR);
            pillar.index = i;
            pillar.runId = id;
            pillar.moveTo(p.getX() + 0.5, p.getY() - 1, p.getZ() + 0.5, 0, 0);
            level.addFreshEntity(pillar);
            run.pillars.add(pillar.getUUID());
        }
        DungeonAltarEntity exit = ModRegistries.DUNGEON_ALTAR.get().create(level);
        if (exit != null) {
            BlockPos at = run.at(RuinsBuilder.ENTRANCE).offset(3, -1, 2);
            exit.setExit(true);
            exit.setDungeon(DUNGEON_ID);
            exit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            level.addFreshEntity(exit);
            run.exitAltar = exit.getUUID();
        }
        run.hallLabel = DungeonManager.label(level, run.at(RuinsBuilder.HALL).offset(0, 3, 6),
                Component.translatable("message.cosmocraft.ruins_hall_label").withStyle(ChatFormatting.AQUA));
        run.doorLabel = DungeonManager.label(level, run.origin.offset(0, 4, RuinsBuilder.TREASURE_DOOR_Z + 1),
                Component.translatable("message.cosmocraft.treasure_door_label").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        RUNS.put(id, run);
        for (ServerPlayer p : party) {
            run.players.add(p.getUUID());
            run.returnTo.put(p.getUUID(), GlobalPos.of(p.level().dimension(), p.blockPosition()));
            PLAYER_RUN.put(p.getUUID(), id);
            DungeonManager.sendTo(p, run.checkpoint, level);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.ruins_enter").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.translatable("message.cosmocraft.ruins_hint").withStyle(ChatFormatting.AQUA));
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_mode", Component.translatable("dungeon.cosmocraft.mode." + difficulty.key()),
                    CosmoConfig.RUINS_RECOMMENDED_LEVEL[difficulty.ordinal()].get()).withStyle(ChatFormatting.GOLD));
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xDDE8FF).duration(70).text("dungeon.cosmocraft.silver_ruins").sendTo(p);
        }
        level.playSound(null, run.checkpoint, ModSounds.STATUE.get(), SoundSource.PLAYERS, 1.5f, 0.9f);
        Cosmocraft.LOGGER.info("Silver Ruins run {} at {} with {} player(s), mode {}", id, origin, party.size(), difficulty);
    }

    // ---------------- puzzle ----------------

    public static void onPillar(ServerPlayer player, RuinsPiece piece) {
        Run run = RUNS.get(piece.runId);
        if (run == null || run.stage != Stage.PUZZLE || piece.lit()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (piece.index == run.nextPillar) {
            piece.setLit(true);
            run.nextPillar++;
            level.playSound(null, piece.blockPosition(), ModSounds.STAR_TWINKLE.get(), SoundSource.PLAYERS, 1.2f, 0.8f + run.nextPillar * 0.15f);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(piece.position()).color(0x9FD8FF).duration(20).send(level);
            if (run.nextPillar >= run.pillars.size()) {
                RuinsBuilder.gate(level, run.origin, RuinsBuilder.GATE_HALL_Z, false);
                run.stage = Stage.BRIDGE;
                run.checkpoint = run.at(RuinsBuilder.HALL).offset(0, 0, -6);
                announce(run, "message.cosmocraft.ruins_puzzle_done");
                level.playSound(null, run.at(RuinsBuilder.HALL), ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 1.1f);
                VfxSender.of(VfxType.SHOCKWAVE).pos(Vec3.atBottomCenterOf(run.at(RuinsBuilder.HALL))).color(0x9FD8FF).scale(10).send(level);
            }
        } else {
            // wrong star: every pillar goes dark and darts fly from the walls
            for (UUID id : run.pillars) {
                if (level.getEntity(id) instanceof RuinsPiece p) {
                    p.setLit(false);
                }
            }
            run.nextPillar = 0;
            player.hurt(player.damageSources().magic(), 2);
            player.displayClientMessage(Component.translatable("message.cosmocraft.ruins_puzzle_wrong").withStyle(ChatFormatting.RED), true);
            level.playSound(null, piece.blockPosition(), SoundEvents.DISPENSER_LAUNCH, SoundSource.HOSTILE, 1.2f, 0.8f);
        }
    }

    // ---------------- tick ----------------

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(DungeonManager.DIMENSION);
        if (level == null || RUNS.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        Iterator<Run> it = RUNS.values().iterator();
        while (it.hasNext()) {
            Run run = it.next();
            List<ServerPlayer> players = new ArrayList<>();
            for (UUID uuid : run.players) {
                ServerPlayer p = server.getPlayerList().getPlayer(uuid);
                if (p != null && (p.level().dimension().equals(DungeonManager.DIMENSION) || !p.isAlive())) {
                    players.add(p);
                }
            }
            if (players.isEmpty()) {
                cleanup(level, run);
                it.remove();
                continue;
            }
            run.mobs.removeIf(id -> level.getEntity(id) == null || !level.getEntity(id).isAlive());
            for (ServerPlayer p : players) {
                if (!p.isAlive()) {
                    continue;
                }
                if (p.getY() < run.origin.getY() - 15) {
                    DungeonManager.sendTo(p, run.checkpoint, level);
                    p.hurt(p.damageSources().fellOutOfWorld(), 4);
                } else if (!p.isCreative() && outOfStage(run, p)) {
                    DungeonManager.sendTo(p, run.checkpoint, level);
                    p.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_no_skip").withStyle(ChatFormatting.RED), true);
                }
            }
            bridge(level, run, players, now);
            step(level, run, players);
            if (run.stage == Stage.DONE && now % 20 == 0) {
                long left = run.endTick + EXIT_SECONDS * 20L - server.overworld().getGameTime();
                if (left <= 0) {
                    players.forEach(RuinsManager::leave);
                }
            }
        }
    }

    private static boolean outOfStage(Run run, ServerPlayer p) {
        double z = p.getZ() - run.origin.getZ();
        return switch (run.stage) {
            case PUZZLE -> z < RuinsBuilder.GATE_HALL_Z;
            case AMBUSH_WAIT, AMBUSH -> z < RuinsBuilder.GATE_AMBUSH_Z;
            case BOSS_WAIT, BOSS -> z < RuinsBuilder.TREASURE_DOOR_Z;
            default -> false;
        };
    }

    /** Cracked platforms fall a moment after being stepped on and come back later; darts cross the bridge. */
    private static void bridge(ServerLevel level, Run run, List<ServerPlayer> players, long now) {
        for (ServerPlayer p : players) {
            BlockPos below = p.blockPosition().below();
            if (p.onGround() && level.getBlockState(below).is(Blocks.CRACKED_STONE_BRICKS)) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos b = below.offset(dx, 0, dz);
                        if (level.getBlockState(b).is(Blocks.CRACKED_STONE_BRICKS)) {
                            run.crumbling.putIfAbsent(b, now + 14);
                        }
                    }
                }
            }
        }
        run.crumbling.entrySet().removeIf(e -> {
            if (now < e.getValue()) {
                if ((e.getValue() - now) % 4 == 0) {
                    level.levelEvent(2001, e.getKey(), net.minecraft.world.level.block.Block.getId(Blocks.CRACKED_STONE_BRICKS.defaultBlockState()));
                }
                return false;
            }
            level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), 3);
            run.fallen.put(e.getKey(), now + 140);
            return true;
        });
        run.fallen.entrySet().removeIf(e -> {
            if (now < e.getValue()) {
                return false;
            }
            level.setBlock(e.getKey(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), 3);
            return true;
        });
        if (run.stage == Stage.BRIDGE && now % 30 == 0) {
            for (int dz = RuinsBuilder.BRIDGE_START_Z - 4; dz > RuinsBuilder.BRIDGE_END_Z; dz -= 8) {
                int side = (int) ((now / 30 + dz) % 2 == 0 ? -1 : 1);
                BlockPos from = run.origin.offset(side * 8, 1, dz);
                Arrow dart = new Arrow(EntityType.ARROW, level);
                dart.setPos(from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5);
                dart.setDeltaMovement(-side * 1.6, 0.05, 0);
                dart.setBaseDamage(2.0);
                dart.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
                level.addFreshEntity(dart);
            }
            level.playSound(null, run.at(new BlockPos(0, 1, (RuinsBuilder.BRIDGE_START_Z + RuinsBuilder.BRIDGE_END_Z) / 2)), SoundEvents.DISPENSER_LAUNCH, SoundSource.HOSTILE, 0.8f, 1.2f);
        }
    }

    private static boolean near(List<ServerPlayer> players, BlockPos c, double r) {
        for (ServerPlayer p : players) {
            if (p.isAlive() && p.position().distanceToSqr(Vec3.atBottomCenterOf(c)) < r * r) {
                return true;
            }
        }
        return false;
    }

    private static void step(ServerLevel level, Run run, List<ServerPlayer> players) {
        int level0 = CosmoConfig.RUINS_LEVEL.get() + run.difficulty.levelBonus();
        switch (run.stage) {
            case BRIDGE -> {
                for (ServerPlayer p : players) {
                    if (p.getZ() - run.origin.getZ() < RuinsBuilder.BRIDGE_END_Z - 1) {
                        run.stage = Stage.AMBUSH_WAIT;
                        run.checkpoint = run.origin.offset(0, 1, RuinsBuilder.BRIDGE_END_Z - 4);
                        announce(run, "message.cosmocraft.ruins_bridge_done");
                        break;
                    }
                }
            }
            case AMBUSH_WAIT -> {
                if (near(players, run.at(RuinsBuilder.AMBUSH), 8)) {
                    int n = players.size();
                    spawn(level, run, ModRegistries.SILVER_SOLDIER.get(), run.at(RuinsBuilder.AMBUSH), 2 + n, level0);
                    for (int sx : new int[] {-7, 7}) {
                        spawn(level, run, ModRegistries.APPRENTICE_HUNTER.get(), run.at(RuinsBuilder.AMBUSH).offset(sx, 3, -4), 1, level0);
                    }
                    spawn(level, run, ModRegistries.BLACK_KNIGHT.get(), run.at(RuinsBuilder.AMBUSH), 1, level0);
                    run.checkpoint = run.at(RuinsBuilder.AMBUSH).offset(0, 0, 6);
                    announce(run, "message.cosmocraft.ruins_ambush");
                    run.stage = Stage.AMBUSH;
                }
            }
            case AMBUSH -> {
                if (run.mobs.isEmpty()) {
                    RuinsBuilder.gate(level, run.origin, RuinsBuilder.GATE_AMBUSH_Z, false);
                    announce(run, "message.cosmocraft.dungeon_cleared");
                    run.stage = Stage.BOSS_WAIT;
                }
            }
            case BOSS_WAIT -> {
                if (near(players, run.at(RuinsBuilder.BOSS), 11)) {
                    SilverSaintBoss boss = ModRegistries.SILVER_SAINT_LIZARD.get().create(level);
                    BlockPos at = DungeonManager.safeSpot(level, run.at(RuinsBuilder.BOSS).offset(0, 0, -3), 3);
                    MobLevels.mark(boss, 1);
                    boss.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    boss.scale(players.size(), run.difficulty.bossHealth(), (float) run.difficulty.bossDamage());
                    boss.destinyChance = (float) Math.min(1, run.difficulty.destinyChance() + 0.1);
                    boss.setPersistenceRequired();
                    level.addFreshEntity(boss);
                    run.boss = boss.getUUID();
                    run.bossBar = boss.bossBar();
                    players.forEach(run.bossBar::addPlayer);
                    run.checkpoint = run.at(RuinsBuilder.BOSS).offset(0, 0, 11);
                    for (ServerPlayer p : players) {
                        VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xDDE8FF).duration(70).text("boss.cosmocraft.lizard_title").sendTo(p);
                    }
                    VfxSender.of(VfxType.LIGHT_PILLAR).pos(boss.position()).color(0xFFFFFF).duration(40).send(level);
                    level.playSound(null, at, ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 2f, 0.9f);
                    run.stage = Stage.BOSS;
                }
            }
            case BOSS -> {
                Entity boss = run.boss == null ? null : level.getEntity(run.boss);
                if (boss == null || !boss.isAlive()) {
                    run.mobs.forEach(id -> {
                        Entity e = level.getEntity(id);
                        if (e != null) {
                            e.kill();
                        }
                    });
                    run.crystals.forEach(id -> {
                        Entity e = level.getEntity(id);
                        if (e != null) {
                            e.discard();
                        }
                    });
                    for (ServerPlayer p : players) {
                        ItemStack key = new ItemStack(ModRegistries.TREASURE_KEY.get());
                        if (!p.getInventory().add(key)) {
                            p.drop(key, false);
                        }
                    }
                    announce(run, "message.cosmocraft.ruins_boss_defeated");
                    run.stage = Stage.TREASURE;
                } else if (run.bossBar != null) {
                    for (ServerPlayer p : players) {
                        if (!run.bossBar.getPlayers().contains(p)) {
                            run.bossBar.addPlayer(p);
                        }
                    }
                }
            }
            default -> {}
        }
    }

    private static void spawn(ServerLevel level, Run run, EntityType<? extends Mob> type, BlockPos center, int amount, int mobLevel) {
        for (int i = 0; i < amount; i++) {
            Mob mob = type.create(level);
            if (mob == null) {
                continue;
            }
            BlockPos at = center.getY() > run.origin.getY() + 1 ? center : DungeonManager.safeSpot(level, center, 7);
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            mob.setPersistenceRequired();
            MobLevels.apply(mob, mobLevel);
            level.addFreshEntity(mob);
            run.mobs.add(mob.getUUID());
            VfxSender.of(VfxType.TELEPORT).pos(mob.position().add(0, 1, 0)).color(0xDDE8FF).send(level);
        }
    }

    private static void announce(Run run, String key) {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        for (UUID id : run.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.displayClientMessage(Component.translatable(key, 0).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
            }
        }
    }

    // ---------------- boss callbacks ----------------

    private static Run runOfBoss(Entity boss) {
        for (Run run : RUNS.values()) {
            if (boss.getUUID().equals(run.boss)) {
                return run;
            }
        }
        return null;
    }

    /** The wind barrier rises: four crystals appear around the arena. */
    public static void onBarrier(SilverSaintBoss boss) {
        Run run = runOfBoss(boss);
        if (run == null) {
            boss.breakBarrier(); // outside a run (tests): no crystals, no barrier
            return;
        }
        ServerLevel level = (ServerLevel) boss.level();
        for (BlockPos rel : RuinsBuilder.CRYSTALS) {
            RuinsPiece crystal = ModRegistries.RUINS_PIECE.get().create(level);
            BlockPos p = run.at(rel);
            crystal.setKind(RuinsPiece.CRYSTAL);
            crystal.runId = run.id;
            crystal.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            level.addFreshEntity(crystal);
            run.crystals.add(crystal.getUUID());
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(crystal.position()).color(SilverSaintBoss.COLOR).duration(30).send(level);
        }
        announce(run, "message.cosmocraft.lizard_barrier");
    }

    public static void onCrystalHit(RuinsPiece crystal, boolean broken) {
        ServerLevel level = (ServerLevel) crystal.level();
        level.playSound(null, crystal.blockPosition(), ModSounds.SHATTER.get(), SoundSource.HOSTILE, 1f, broken ? 0.8f : 1.5f);
        if (!broken) {
            return;
        }
        Run run = RUNS.get(crystal.runId);
        if (run == null) {
            return;
        }
        run.crystals.remove(crystal.getUUID());
        VfxSender.of(VfxType.EXPLOSION).pos(crystal.position().add(0, 1.4, 0)).color(SilverSaintBoss.COLOR).scale(1.5f).send(level);
        if (run.crystals.isEmpty() && run.boss != null && level.getEntity(run.boss) instanceof SilverSaintBoss boss) {
            boss.breakBarrier();
            VfxSender.of(VfxType.AURA).entity(boss).color(0).duration(1).send(level);
        }
    }

    public static void summonGuards(SilverSaintBoss boss, int amount) {
        Run run = runOfBoss(boss);
        if (run != null) {
            spawn((ServerLevel) boss.level(), run, ModRegistries.SILVER_SOLDIER.get(), boss.blockPosition(), amount,
                    CosmoConfig.RUINS_LEVEL.get() + run.difficulty.levelBonus());
        }
    }

    // ---------------- treasure, grade, exit ----------------

    public static boolean useTreasureKey(ServerPlayer player) {
        Run run = runOf(player);
        if (run == null || run.stage != Stage.TREASURE) {
            return false;
        }
        BlockPos door = run.origin.offset(0, 1, RuinsBuilder.TREASURE_DOOR_Z);
        if (player.blockPosition().distSqr(door) > 10 * 10) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_treasure_far").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        ServerLevel level = player.serverLevel();
        RuinsBuilder.openTreasure(level, run.origin);
        if (run.doorLabel != null && level.getEntity(run.doorLabel) != null) {
            level.getEntity(run.doorLabel).discard();
        }
        int luck = 2 + run.difficulty.ordinal();
        DungeonManager.placeChest(level, run.at(RuinsBuilder.TREASURE).offset(-2, -1, -2), luck + 1);
        DungeonManager.placeChest(level, run.at(RuinsBuilder.TREASURE).offset(2, -1, -2), luck);
        level.playSound(null, door, ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 1.0f);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(Vec3.atBottomCenterOf(run.at(RuinsBuilder.TREASURE))).color(0xFFD54A).duration(60).send(level);
        finish(level, run);
        return true;
    }

    private static void finish(ServerLevel level, Run run) {
        long seconds = (level.getServer().overworld().getGameTime() - run.startTick) / 20;
        var limits = CosmoConfig.DUNGEON_GRADE_SECONDS;
        // the Ruins are longer than the Island: half more time for each grade
        int g = seconds < limits[0].get() * 1.5 && run.deaths == 0 ? 0 : seconds < limits[1].get() * 1.5 && run.deaths <= 1 ? 1
                : seconds < limits[2].get() * 1.5 && run.deaths <= 3 ? 2 : run.deaths <= 6 ? 3 : 4;
        String grade = new String[] {"S", "A", "B", "C", "D"}[g];
        int dracmas = (int) Math.round(CosmoConfig.DUNGEON_GRADE_DRACMAS[g].get() * run.difficulty.reward() * CosmoConfig.RUINS_REWARD.get());
        run.stage = Stage.DONE;
        run.endTick = level.getServer().overworld().getGameTime();
        MinecraftServer server = level.getServer();
        for (UUID id : run.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) {
                continue;
            }
            Economy.give(p, dracmas);
            PlayerProgress.addXp(p, dracmas * 2L);
            var data = PlayerProgress.data(p);
            int before = data.dungeonModeUnlocked(DUNGEON_ID);
            data.recordDungeonClear(DUNGEON_ID, run.difficulty.ordinal());
            if (data.dungeonModeUnlocked(DUNGEON_ID) > before) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.ruins_mode_unlocked",
                        Component.translatable("dungeon.cosmocraft.mode." + DungeonDifficulty.of(data.dungeonModeUnlocked(DUNGEON_ID)).key())).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
            com.cosmocraft.quest.QuestManager.onDungeonClear(p, DUNGEON_ID);
            PlayerProgress.sync(p);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_grade", grade, String.format("%d:%02d", seconds / 60, seconds % 60), run.deaths, dracmas)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xFFD54A).duration(80).text("dungeon.cosmocraft.grade." + grade.toLowerCase()).sendTo(p);
            offerLizardCloth(p, run.difficulty.reward());
        }
    }

    /**
     * The Silver cloth of the Lizard, left by Misty, may answer the Cosmo of the winner (DESIGN: a Silver cloth comes
     * from the roulette or from beating its owner): the player chooses to wear it or to keep his own, like a reroll.
     */
    private static void offerLizardCloth(ServerPlayer p, double reward) {
        var data = PlayerProgress.data(p);
        var lizard = com.cosmocraft.armor.CosmoArmors.LIZARD;
        if (data.armor() == null || data.armor() == lizard || data.armor().tier() == com.cosmocraft.armor.ArmorTier.GOLD || !data.pendingReroll().isEmpty()
                || p.getRandom().nextDouble() >= Math.min(1, CosmoConfig.RUINS_LIZARD_CHANCE.get() * reward)) {
            return;
        }
        data.setPendingReroll(lizard.id());
        data.collection().add(lizard.id()); // won by beating Misty: kept in the album even if the player keeps his own cloth
        PlayerProgress.sync(p);
        com.cosmocraft.core.ServerScheduler.later(90, () -> {
            if (p.isRemoved()) {
                return;
            }
            p.sendSystemMessage(Component.translatable("message.cosmocraft.lizard_cloth_offer").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new com.cosmocraft.network.Payloads.RouletteResult(lizard.id(), true, data.armorId(), false));
        });
    }

    public static void leave(ServerPlayer player) {
        Run run = runOf(player);
        PLAYER_RUN.remove(player.getUUID());
        GlobalPos back = run != null ? run.returnTo.get(player.getUUID()) : null;
        if (run != null) {
            run.players.remove(player.getUUID());
            if (run.bossBar != null) {
                run.bossBar.removePlayer(player);
            }
        }
        DungeonManager.sendHome(player, back);
    }

    private static void cleanup(ServerLevel level, Run run) {
        if (run.bossBar != null) {
            run.bossBar.removeAllPlayers();
        }
        List<UUID> all = new ArrayList<>(run.mobs);
        all.addAll(run.pillars);
        all.addAll(run.crystals);
        for (UUID id : new UUID[] {run.boss, run.exitAltar, run.doorLabel, run.hallLabel}) {
            if (id != null) {
                all.add(id);
            }
        }
        for (UUID id : all) {
            Entity e = level.getEntity(id);
            if (e != null) {
                e.discard();
            }
        }
    }

    // ---------------- player events ----------------

    public static void onPlayerDeath(ServerPlayer player) {
        Run run = runOf(player);
        if (run != null) {
            run.deaths++;
        }
    }

    public static void onRespawn(ServerPlayer player) {
        Run run = runOf(player);
        ServerLevel level = player.server.getLevel(DungeonManager.DIMENSION);
        if (run != null && level != null) {
            DungeonManager.sendTo(player, run.checkpoint, level);
            if (run.stage != Stage.DONE && run.stage != Stage.TREASURE) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, com.cosmocraft.network.Payloads.DungeonDeath.INSTANCE);
            }
        }
    }

    public static void giveUp(ServerPlayer player) {
        if (runOf(player) != null) {
            leave(player);
            player.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_gave_up").withStyle(ChatFormatting.GRAY), false);
        }
    }

    public static void onLogout(ServerPlayer player) {
        Run run = runOf(player);
        if (run != null) {
            run.players.remove(player.getUUID());
            PLAYER_RUN.remove(player.getUUID());
        }
    }
}
