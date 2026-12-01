package com.cosmocraft.world.dungeon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.economy.GearManager;
import com.cosmocraft.entity.BlackLeader;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.world.WorldData;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Runs of the tier 1 dungeon (DESIGN: "Dungeons"): enter at the altar with the key, clear two arenas,
 * defeat the leader of the Black Knights, open the treasure room with his key and get a grade from S to D.
 */
public final class DungeonManager {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Cosmocraft.id("dungeons"));
    private static final Map<Integer, DungeonRun> RUNS = new HashMap<>();
    private static final Map<UUID, Integer> PLAYER_RUN = new HashMap<>();
    /** Seconds before players are sent home after the end. */
    private static final int EXIT_SECONDS = 45;

    private DungeonManager() {}

    public static DungeonRun runOf(ServerPlayer player) {
        Integer id = PLAYER_RUN.get(player.getUUID());
        return id == null ? null : RUNS.get(id);
    }

    // ---------------- entering ----------------

public static final String DUNGEON_ID = "death_queen_island";

    /** Right-click on the altar: shows the modes, the recommended levels, the group and the key. */
    public static void openAltar(ServerPlayer player, Entity altar) {
        if (runOf(player) != null || RuinsManager.inRun(player) || HousesManager.inRun(player)) {
            return;
        }
        String dungeonId = altar instanceof com.cosmocraft.entity.DungeonAltarEntity a ? a.dungeon() : DUNGEON_ID;
        boolean ruins = RuinsManager.DUNGEON_ID.equals(dungeonId);
        boolean houses = HousesManager.DUNGEON_ID.equals(dungeonId);
        // first line: which dungeon, then the names of the group
        List<ServerPlayer> group = partyAround(player, altar);
        // the Houses also say where the climb continues: "twelve_houses@1"
        StringBuilder party = new StringBuilder(houses ? HousesManager.DUNGEON_ID + "@" + HousesManager.resumeHouse(group) : ruins ? RuinsManager.DUNGEON_ID : DUNGEON_ID).append('\n');
        for (ServerPlayer p : group) {
            party.append(p.getGameProfile().getName()).append('\n');
        }
        int need = com.cosmocraft.core.CosmoConfig.DUNGEON_KEY_FRAGMENTS.get();
        boolean hasKey = player.isCreative() || Economy.count(player.getInventory(), ModRegistries.DEATH_QUEEN_KEY.get()) > 0
                || Economy.count(player.getInventory(), ModRegistries.STAR_FRAGMENT.get()) >= need;
        if (ruins) {
            hasKey = RuinsManager.hasKey(player);
        } else if (houses) {
            hasKey = HousesManager.hasKey(player);
        }
        int unlocked = PlayerProgress.data(player).dungeonModeUnlocked(houses ? HousesManager.DUNGEON_ID : ruins ? RuinsManager.DUNGEON_ID : DUNGEON_ID);
        var rec = houses ? com.cosmocraft.core.CosmoConfig.HOUSES_RECOMMENDED_LEVEL : com.cosmocraft.core.CosmoConfig.RUINS_RECOMMENDED_LEVEL;
        ruins |= houses;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.cosmocraft.network.Payloads.OpenAltar(unlocked, hasKey, party.toString(),
                ruins ? rec[0].get() : DungeonDifficulty.NORMAL.recommendedLevel(), ruins ? rec[1].get() : DungeonDifficulty.HARD.recommendedLevel(),
                ruins ? rec[2].get() : DungeonDifficulty.NIGHTMARE.recommendedLevel()));
    }

    private static List<ServerPlayer> partyAround(ServerPlayer player, Entity altar) {
        List<ServerPlayer> party = new ArrayList<>();
        party.add(player);
        for (ServerPlayer other : player.serverLevel().getEntitiesOfClass(ServerPlayer.class, altar.getBoundingBox().inflate(8))) {
            if (other != player && runOf(other) == null && party.size() < 4 && !other.isSpectator()) {
                party.add(other);
            }
        }
        return party;
    }

    /** "Enter" in the altar screen: the altar must still be near, and the mode open for this player. */
    public static void enterFromAltar(ServerPlayer player, int mode) {
        // modes 10+ = the same mode, but the 12 Houses climbed whole from Aries
        boolean fullClimb = mode >= 10;
        mode = mode % 10;
        var altars = player.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.DungeonAltarEntity.class, player.getBoundingBox().inflate(8), a -> !a.isExit());
        if (altars.isEmpty() || runOf(player) != null || RuinsManager.inRun(player) || HousesManager.inRun(player)) {
            return;
        }
        var altar = altars.get(0);
        boolean ruins = RuinsManager.DUNGEON_ID.equals(altar.dungeon());
        if (mode > PlayerProgress.data(player).dungeonModeUnlocked(altar.dungeon()) && !player.isCreative()) {
            return;
        }
        if (HousesManager.DUNGEON_ID.equals(altar.dungeon())) {
            HousesManager.tryEnter(player, partyAround(player, altar), DungeonDifficulty.of(mode), fullClimb);
        } else if (ruins) {
            RuinsManager.tryEnter(player, partyAround(player, altar), DungeonDifficulty.of(mode));
        } else {
            tryEnter(player, altar, DungeonDifficulty.of(mode));
        }
    }

    /** The key (or 9 Star Fragments) opens the island for everyone around (up to 4). */
    public static void tryEnter(ServerPlayer player, Entity altar, DungeonDifficulty difficulty) {
        if (runOf(player) != null) {
            return;
        }
        ItemStack hand = player.getMainHandItem();
        boolean key = hand.is(ModRegistries.DEATH_QUEEN_KEY.get());
        int need = com.cosmocraft.core.CosmoConfig.DUNGEON_KEY_FRAGMENTS.get();
        boolean fragments = Economy.count(player.getInventory(), ModRegistries.STAR_FRAGMENT.get()) >= need;
        if (!key && !fragments && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.altar_need_key").withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel dungeon = player.server.getLevel(DIMENSION);
        if (dungeon == null) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_unavailable").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!player.isCreative()) {
            if (key) {
                hand.shrink(1);
            } else {
                Economy.remove(player.getInventory(), ModRegistries.STAR_FRAGMENT.get(), need);
            }
        }
        start(partyAround(player, altar), dungeon, difficulty);
    }

    public static DungeonRun start(List<ServerPlayer> party, ServerLevel dungeon) {
        return start(party, dungeon, DungeonDifficulty.NORMAL);
    }

    public static DungeonRun start(List<ServerPlayer> party, ServerLevel dungeon, DungeonDifficulty difficulty) {
        WorldData data = WorldData.get(dungeon.getServer());
        int id = data.nextDungeonInstance();
        BlockPos origin = new BlockPos(id * 2000, 90, 0);
        IslandBuilder.build(dungeon, origin, dungeon.random);
        IslandBuilder.gate(dungeon, origin, IslandBuilder.GATE_1_Z, false);
        DungeonRun run = new DungeonRun(id, origin);
        com.cosmocraft.entity.DungeonAltarEntity exit = ModRegistries.DUNGEON_ALTAR.get().create(dungeon);
        if (exit != null) {
            BlockPos at = origin.offset(IslandBuilder.ENTRANCE).offset(3, 0, 2);
            exit.setExit(true);
            exit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            dungeon.addFreshEntity(exit);
            run.exitAltar = exit.getUUID();
        }
        run.doorLabel = label(dungeon, origin.offset(IslandBuilder.TREASURE_DOOR_X - 2, 4, IslandBuilder.TREASURE.getZ()),
                Component.translatable("message.cosmocraft.treasure_door_label").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        run.startTick = dungeon.getServer().overworld().getGameTime();
        run.difficulty = difficulty;
        RUNS.put(id, run);
        for (ServerPlayer p : party) {
            run.players.add(p.getUUID());
            run.returnTo.put(p.getUUID(), GlobalPos.of(p.level().dimension(), p.blockPosition()));
            PLAYER_RUN.put(p.getUUID(), id);
            sendTo(p, run.checkpoint, dungeon);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_enter").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_hint").withStyle(ChatFormatting.YELLOW));
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_mode", Component.translatable("dungeon.cosmocraft.mode." + difficulty.key()),
                    difficulty.recommendedLevel()).withStyle(ChatFormatting.GOLD));
            if (PlayerProgress.data(p).level() < difficulty.recommendedLevel()) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_underleveled", difficulty.recommendedLevel()).withStyle(ChatFormatting.RED));
            }
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xFF7A3A).duration(70).text("dungeon.cosmocraft.death_queen_island").sendTo(p);
        }
        dungeon.playSound(null, run.checkpoint, ModSounds.STATUE.get(), SoundSource.PLAYERS, 1.5f, 0.7f);
        Cosmocraft.LOGGER.info("Dungeon run {} started at {} with {} player(s)", id, origin, party.size());
        return run;
    }

/** A floating text (vanilla text display) that always faces the player. */
    public static UUID label(ServerLevel level, BlockPos pos, Component text) {
        var display = EntityType.TEXT_DISPLAY.create(level);
        if (display == null) {
            return null;
        }
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        tag.putInt("background", 0x99000000);
        tag.putInt("line_width", 160);
        display.load(tag);
        display.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(display);
        return display.getUUID();
    }

    public static void sendTo(ServerPlayer player, BlockPos pos, ServerLevel level) {
        com.cosmocraft.world.TravelLoading.show(player, level, pos, "travel.cosmocraft.dungeon", false);
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
        player.fallDistance = 0;
        VfxSender.of(VfxType.TELEPORT).pos(Vec3.atCenterOf(pos)).color(0xFFE8A0).send(level);
    }

    // ---------------- tick ----------------

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(DIMENSION);
        if (level == null || RUNS.isEmpty()) {
            return;
        }
        Iterator<DungeonRun> it = RUNS.values().iterator();
        while (it.hasNext()) {
            DungeonRun run = it.next();
            List<ServerPlayer> players = players(server, run);
            if (players.isEmpty()) {
                cleanup(level, run);
                it.remove();
                continue;
            }
            run.mobs.removeIf(uuid -> {
                Entity e = level.getEntity(uuid);
                return e == null || !e.isAlive();
            });
            for (ServerPlayer p : players) {
                if (!p.isAlive()) {
                    continue;
                }
                if (p.getY() < run.origin.getY() - 18) {
                    // fell from the island
                    sendTo(p, run.checkpoint, level);
                    p.hurt(p.damageSources().fellOutOfWorld(), 4);
                } else if (!p.isCreative() && !p.isSpectator() && outOfStage(run, p)) {
                    // a dash or a teleport went past a closed gate: back to the current part
                    sendTo(p, run.checkpoint, level);
                    p.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_no_skip").withStyle(ChatFormatting.RED), true);
                }
            }
            if (level.getGameTime() % 5 == 0) {
                rescueMobs(level, run);
            }
            if (run.stage == DungeonRun.Stage.TREASURE && level.getGameTime() % 40 == 0) {
                // golden light in front of the sealed door until it is opened
                BlockPos door = run.origin.offset(IslandBuilder.TREASURE_DOOR_X - 2, 1, IslandBuilder.TREASURE.getZ());
                VfxSender.of(VfxType.LIGHT_PILLAR).pos(Vec3.atBottomCenterOf(door)).color(0xFFD54A).duration(36).send(level);
                VfxSender.of(VfxType.SHOCKWAVE).pos(Vec3.atBottomCenterOf(door)).color(0xFFD54A).scale(3).send(level);
            }
            step(level, run, players);
            if (run.stage == DungeonRun.Stage.DONE && level.getGameTime() % 20 == 0) {
                long left = run.endTick + EXIT_SECONDS * 20L - server.overworld().getGameTime();
                if (left <= 0) {
                    players.forEach(DungeonManager::leave);
                } else if (left / 20 % 15 == 0) {
                    players.forEach(p -> p.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_exit_in", left / 20).withStyle(ChatFormatting.GRAY), true));
                }
            }
        }
    }

/** Whether the player is beyond the closed gates of the current stage. */
    private static boolean outOfStage(DungeonRun run, ServerPlayer p) {
        double z = p.getZ() - run.origin.getZ();
        double min, max;
        switch (run.stage) {
            case AWAIT_1 -> { min = IslandBuilder.GATE_2_Z + 0.5; max = 1000; }
            case WAVE_1 -> { min = IslandBuilder.GATE_2_Z + 0.5; max = IslandBuilder.GATE_1_Z; }
            case AWAIT_2 -> { min = IslandBuilder.GATE_3_Z + 0.5; max = 1000; }
            case WAVE_2 -> { min = IslandBuilder.GATE_3_Z + 0.5; max = IslandBuilder.GATE_2_Z; }
            case BOSS -> { min = -1000; max = IslandBuilder.GATE_3_Z; }
            default -> { return false; }
        }
        return z < min || z > max;
    }

    private static List<ServerPlayer> players(MinecraftServer server, DungeonRun run) {
        List<ServerPlayer> list = new ArrayList<>();
        for (UUID uuid : run.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(uuid);
            if (p != null && (p.level().dimension().equals(DIMENSION) || !p.isAlive())) {
                list.add(p);
            }
        }
        return list;
    }

    private static boolean near(List<ServerPlayer> players, BlockPos center, double radius) {
        for (ServerPlayer p : players) {
            if (p.isAlive() && p.position().distanceToSqr(Vec3.atBottomCenterOf(center)) < radius * radius) {
                return true;
            }
        }
        return false;
    }

    private static void step(ServerLevel level, DungeonRun run, List<ServerPlayer> players) {
        int count = players.size();
        switch (run.stage) {
            case AWAIT_1 -> {
                if (near(players, run.at(IslandBuilder.ARENA_1), 6)) {
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_1_Z, true);
                    spawnWave(level, run, run.at(IslandBuilder.ARENA_1), ModRegistries.RENEGADE_SOLDIER.get(), 3 + count);
                    spawnWave(level, run, run.at(IslandBuilder.ARENA_1), ModRegistries.APPRENTICE_HUNTER.get(), 1 + count);
                    run.checkpoint = run.at(IslandBuilder.ARENA_1).offset(0, 0, 4);
                    announce(players, "message.cosmocraft.dungeon_wave", 1);
                    run.stage = DungeonRun.Stage.WAVE_1;
                }
            }
            case WAVE_1 -> {
                if (run.mobs.isEmpty()) {
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_1_Z, false);
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_2_Z, false);
                    run.checkpoint = run.at(IslandBuilder.ARENA_1);
                    cleared(level, players, run.at(IslandBuilder.ARENA_1));
                    run.stage = DungeonRun.Stage.AWAIT_2;
                }
            }
            case AWAIT_2 -> {
                if (near(players, run.at(IslandBuilder.ARENA_2), 6)) {
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_2_Z, true);
                    spawnWave(level, run, run.at(IslandBuilder.ARENA_2), ModRegistries.BLACK_KNIGHT.get(), 1 + (count + 1) / 2);
                    spawnWave(level, run, run.at(IslandBuilder.ARENA_2), ModRegistries.RENEGADE_SOLDIER.get(), 2 + count);
                    run.checkpoint = run.at(IslandBuilder.ARENA_2).offset(0, 0, 4);
                    announce(players, "message.cosmocraft.dungeon_wave", 2);
                    run.stage = DungeonRun.Stage.WAVE_2;
                }
            }
            case WAVE_2 -> {
                if (run.mobs.isEmpty()) {
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_2_Z, false);
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_3_Z, false);
                    run.checkpoint = run.at(IslandBuilder.ARENA_2);
                    cleared(level, players, run.at(IslandBuilder.ARENA_2));
                    run.stage = DungeonRun.Stage.AWAIT_BOSS;
                }
            }
            case AWAIT_BOSS -> {
                if (near(players, run.at(IslandBuilder.BOSS), 9)) {
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_3_Z, true);
                    spawnBoss(level, run, players);
                    run.checkpoint = run.at(IslandBuilder.BOSS).offset(0, 0, 8);
                    run.stage = DungeonRun.Stage.BOSS;
                }
            }
            case BOSS -> {
                Entity boss = run.boss == null ? null : level.getEntity(run.boss);
                if (boss == null || !boss.isAlive()) {
                    if (run.bossBar != null) {
                        run.bossBar.removeAllPlayers();
                    }
                    run.mobs.forEach(uuid -> {
                        Entity e = level.getEntity(uuid);
                        if (e != null) {
                            e.kill();
                        }
                    });
                    IslandBuilder.gate(level, run.origin, IslandBuilder.GATE_3_Z, false);
                    run.checkpoint = run.at(IslandBuilder.BOSS);
                    announce(players, "message.cosmocraft.dungeon_boss_defeated", 0);
                    // the key goes straight to every player: it can never be lost in the lava or the void
                    for (ServerPlayer p : players) {
                        ItemStack key = new ItemStack(ModRegistries.TREASURE_KEY.get());
                        if (!p.getInventory().add(key)) {
                            p.drop(key, false);
                        }
                    }
                    players.forEach(p -> p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_treasure_hint").withStyle(ChatFormatting.YELLOW)));
                    run.stage = DungeonRun.Stage.TREASURE;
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

/** Mobs (and the boss) knocked out of their arena or off the island come back to a safe spot inside it. */
    private static void rescueMobs(ServerLevel level, DungeonRun run) {
        for (var entry : run.mobHome.entrySet()) {
            Entity e = level.getEntity(entry.getKey());
            if (e == null || !e.isAlive()) {
                continue;
            }
            BlockPos home = entry.getValue();
            int radius = run.mobRadius.getOrDefault(entry.getKey(), 8);
            double dx = e.getX() - (home.getX() + 0.5), dz = e.getZ() - (home.getZ() + 0.5);
            boolean out = dx * dx + dz * dz > (radius + 1.5) * (radius + 1.5) || e.getY() < home.getY() - 3 || e.getY() > home.getY() + 20;
            if (out || e.isInLava()) {
                BlockPos to = safeSpot(level, home, Math.max(2, radius - 3));
                e.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                e.setDeltaMovement(Vec3.ZERO);
                e.fallDistance = 0;
                e.clearFire();
                VfxSender.of(VfxType.TELEPORT).pos(e.position().add(0, 1, 0)).color(0x7A3CFF).send(level);
            }
        }
    }

    /** A free spot on the floor near center: solid ground (not lava), air for feet and head, nothing burning around. */
    public static BlockPos safeSpot(ServerLevel level, BlockPos center, int radius) {
        for (int attempt = 0; attempt < 40; attempt++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double r = attempt < 30 ? 1 + level.random.nextDouble() * radius : 0;
            BlockPos at = center.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
            if (isSafe(level, at)) {
                return at;
            }
        }
        return center;
    }

    private static boolean isSafe(ServerLevel level, BlockPos feet) {
        var below = level.getBlockState(feet.below());
        if (!below.isFaceSturdy(level, feet.below(), Direction.UP) || below.is(Blocks.MAGMA_BLOCK) || !below.getFluidState().isEmpty()) {
            return false;
        }
        for (int y = 0; y <= 2; y++) {
            var state = level.getBlockState(feet.above(y));
            if (!state.getCollisionShape(level, feet.above(y)).isEmpty() || !state.getFluidState().isEmpty()) {
                return false;
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!level.getFluidState(feet.relative(d)).isEmpty() || !level.getFluidState(feet.below().relative(d)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static void spawnWave(ServerLevel level, DungeonRun run, BlockPos center, EntityType<? extends Mob> type, int amount) {
        for (int i = 0; i < amount; i++) {
            BlockPos at = safeSpot(level, center, 6);
            Mob mob = type.create(level);
            if (mob == null) {
                continue;
            }
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            mob.setPersistenceRequired();
            com.cosmocraft.entity.MobLevels.apply(mob, com.cosmocraft.core.CosmoConfig.DUNGEON_TIER1_LEVEL.get() + run.difficulty.levelBonus());
            level.addFreshEntity(mob);
            run.mobs.add(mob.getUUID());
            run.mobHome.put(mob.getUUID(), center);
            run.mobRadius.put(mob.getUUID(), 8);
            VfxSender.of(VfxType.TELEPORT).pos(mob.position().add(0, 1, 0)).color(0x7A3CFF).send(level);
        }
        level.playSound(null, center, SoundEvents.WITHER_SKELETON_AMBIENT, SoundSource.HOSTILE, 1.5f, 0.7f);
    }

    private static void spawnBoss(ServerLevel level, DungeonRun run, List<ServerPlayer> players) {
        BlackLeader boss = ModRegistries.BLACK_LEADER.get().create(level);
        if (boss == null) {
            return;
        }
        BlockPos at = safeSpot(level, run.at(IslandBuilder.BOSS).offset(0, 0, -4), 3);
        boss.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        boss.scaleForPlayers(players.size());
        boss.scaleHealth(run.difficulty.bossHealth());
        boss.setDamageScale((float) run.difficulty.bossDamage());
        boss.destinyChance = (float) run.difficulty.destinyChance();
        boss.setPersistenceRequired();
        level.addFreshEntity(boss);
        run.boss = boss.getUUID();
        run.mobHome.put(boss.getUUID(), run.at(IslandBuilder.BOSS));
        run.mobRadius.put(boss.getUUID(), 11);
        run.bossBar = boss.bossBar();
        players.forEach(run.bossBar::addPlayer);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(boss.position()).color(0x7A3CFF).duration(40).send(level);
        VfxSender.of(VfxType.EXPLOSION).pos(boss.position().add(0, 1, 0)).color(0x7A3CFF).scale(4).send(level);
        level.playSound(null, at, ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 2.0f, 0.7f);
        for (ServerPlayer p : players) {
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xC23CFF).duration(70).text("entity.cosmocraft.black_leader").sendTo(p);
        }
    }

    private static void announce(List<ServerPlayer> players, String key, int arg) {
        for (ServerPlayer p : players) {
            p.displayClientMessage(Component.translatable(key, arg).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        }
    }

    private static void cleared(ServerLevel level, List<ServerPlayer> players, BlockPos at) {
        announce(players, "message.cosmocraft.dungeon_cleared", 0);
        level.playSound(null, at, ModSounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1.2f, 1.2f);
        VfxSender.of(VfxType.SHOCKWAVE).pos(Vec3.atBottomCenterOf(at)).color(0xFFE8A0).scale(8).send(level);
    }

    // ---------------- treasure, grade, exit ----------------

    /** Right-click with the treasure key near the sealed room. */
    public static boolean useTreasureKey(ServerPlayer player) {
        DungeonRun run = runOf(player);
        if (run == null || run.stage != DungeonRun.Stage.TREASURE) {
            return false;
        }
        BlockPos door = run.origin.offset(IslandBuilder.TREASURE_DOOR_X, 1, IslandBuilder.TREASURE.getZ());
        if (player.blockPosition().distSqr(door) > 10 * 10) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_treasure_far").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        ServerLevel level = player.serverLevel();
        IslandBuilder.openTreasure(level, run.origin);
        if (run.doorLabel != null && level.getEntity(run.doorLabel) != null) {
            level.getEntity(run.doorLabel).discard();
        }
        placeChest(level, run.at(IslandBuilder.TREASURE).offset(2, 0, -2), 2 + run.difficulty.ordinal());
        placeChest(level, run.at(IslandBuilder.TREASURE).offset(2, 0, 2), 1 + run.difficulty.ordinal());
        level.playSound(null, door, ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 1.0f);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(Vec3.atBottomCenterOf(run.at(IslandBuilder.TREASURE))).color(0xFFD54A).duration(60).send(level);
        finish(level, run);
        return true;
    }

    public static void placeChest(ServerLevel level, BlockPos pos, int luck) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 3);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            var r = level.random;
            int slot = 0;
            chest.setItem(slot++, new ItemStack(ModRegistries.STAR_FRAGMENT.get(), 3 + r.nextInt(4)));
            chest.setItem(slot++, new ItemStack(ModRegistries.SHADOW_FRAGMENT.get(), 1 + r.nextInt(3)));
            chest.setItem(slot++, new ItemStack(ModRegistries.HEALING_HERB.get(), 2 + r.nextInt(3)));
            chest.setItem(slot++, new ItemStack(ModRegistries.COSMO_ESSENCE.get()));
            chest.setItem(slot++, GearManager.random(r, luck));
            if (r.nextFloat() < 0.5f) {
                chest.setItem(slot++, new ItemStack(Items.DIAMOND, 1 + r.nextInt(2)));
            }
            if (luck >= 2 && r.nextFloat() < 0.2f) {
                chest.setItem(slot++, new ItemStack(ModRegistries.DESTINY_STONE.get()));
            }
            for (int i = 0; i < 27; i++) {
                // spread the loot like a real chest
                int j = r.nextInt(27);
                ItemStack a = chest.getItem(i), b = chest.getItem(j);
                chest.setItem(i, b);
                chest.setItem(j, a);
            }
        }
    }

    /** Grade from S to D (time and deaths, DESIGN: "Pontuação"), rewards, then the exit countdown. */
    private static void finish(ServerLevel level, DungeonRun run) {
        long ticks = level.getServer().overworld().getGameTime() - run.startTick;
        long seconds = ticks / 20;
        var limits = com.cosmocraft.core.CosmoConfig.DUNGEON_GRADE_SECONDS;
        int g = seconds < limits[0].get() && run.deaths == 0 ? 0 : seconds < limits[1].get() && run.deaths <= 1 ? 1
                : seconds < limits[2].get() && run.deaths <= 3 ? 2 : run.deaths <= 6 ? 3 : 4;
        String grade = new String[] {"S", "A", "B", "C", "D"}[g];
        int dracmas = (int) Math.round(com.cosmocraft.core.CosmoConfig.DUNGEON_GRADE_DRACMAS[g].get() * run.difficulty.reward());
        run.stage = DungeonRun.Stage.DONE;
        run.endTick = level.getServer().overworld().getGameTime();
        for (ServerPlayer p : players(level.getServer(), run)) {
            Economy.give(p, dracmas);
            PlayerProgress.addXp(p, dracmas);
            var pdata = PlayerProgress.data(p);
            int before = pdata.dungeonModeUnlocked(DUNGEON_ID);
            pdata.recordDungeonClear(DUNGEON_ID, run.difficulty.ordinal());
            com.cosmocraft.quest.QuestManager.onDungeonClear(p, DUNGEON_ID);
            if (pdata.dungeonModeUnlocked(DUNGEON_ID) > before) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_mode_unlocked",
                        Component.translatable("dungeon.cosmocraft.mode." + DungeonDifficulty.of(pdata.dungeonModeUnlocked(DUNGEON_ID)).key())).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
            PlayerProgress.sync(p);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_grade", grade, String.format("%d:%02d", seconds / 60, seconds % 60), run.deaths, dracmas)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xFFD54A).duration(80).text("dungeon.cosmocraft.grade." + grade.toLowerCase()).sendTo(p);
        }
    }

    public static void leave(ServerPlayer player) {
        DungeonRun run = runOf(player);
        PLAYER_RUN.remove(player.getUUID());
        GlobalPos back = run != null ? run.returnTo.get(player.getUUID()) : null;
        if (run != null) {
            run.players.remove(player.getUUID());
            if (run.bossBar != null) {
                run.bossBar.removePlayer(player);
            }
        }
        sendHome(player, back);
    }

    public static void sendHome(ServerPlayer player, GlobalPos back) {
        MinecraftServer server = player.server;
        ServerLevel target = back != null ? server.getLevel(back.dimension()) : server.overworld();
        BlockPos pos = back != null ? back.pos() : server.overworld().getSharedSpawnPos();
        if (back == null) {
            WorldData.Statue sanctuary = WorldData.get(server).statue("sanctuary");
            if (sanctuary != null) {
                target = server.getLevel(sanctuary.pos().dimension());
                pos = sanctuary.pos().pos().offset(2, 0, 0);
            }
        }
        if (target == null) {
            target = server.overworld();
        }
        com.cosmocraft.world.TravelLoading.show(player, target, pos, "travel.cosmocraft.home", false);
        player.teleportTo(target, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
    }

    private static void cleanup(ServerLevel level, DungeonRun run) {
        if (run.bossBar != null) {
            run.bossBar.removeAllPlayers();
        }
        for (UUID uuid : run.mobs) {
            Entity e = level.getEntity(uuid);
            if (e != null) {
                e.discard();
            }
        }
        if (run.doorLabel != null && level.getEntity(run.doorLabel) != null) {
            level.getEntity(run.doorLabel).discard();
        }
        if (run.exitAltar != null && level.getEntity(run.exitAltar) != null) {
            level.getEntity(run.exitAltar).discard();
        }
        if (run.boss != null && level.getEntity(run.boss) != null) {
            level.getEntity(run.boss).discard();
        }
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(run.origin).inflate(80)).forEach(Entity::discard);
    }

    /** Mobs summoned by the boss belong to the run (removed with it). */
    public static void trackSummon(Entity boss, Mob mob) {
        for (DungeonRun run : RUNS.values()) {
            if (boss.getUUID().equals(run.boss)) {
                run.mobs.add(mob.getUUID());
                run.mobHome.put(mob.getUUID(), run.at(IslandBuilder.BOSS));
                run.mobRadius.put(mob.getUUID(), 11);
                mob.setPersistenceRequired();
                com.cosmocraft.entity.MobLevels.apply(mob, com.cosmocraft.core.CosmoConfig.DUNGEON_TIER1_LEVEL.get() + run.difficulty.levelBonus());
            }
        }
    }

    // ---------------- player events ----------------

    public static void onPlayerDeath(ServerPlayer player) {
        DungeonRun run = runOf(player);
        if (run == null) {
            return;
        }
        run.deaths++;
        int needed = com.cosmocraft.core.CosmoConfig.BLESSING_DEATHS.get();
        if (run.stage == DungeonRun.Stage.BOSS && needed > 0 && !run.blessed.contains(player.getUUID())
                && run.bossDeaths.merge(player.getUUID(), 1, Integer::sum) >= needed) {
            run.blessed.add(player.getUUID());
            // given after the respawn, so the player sees it
            com.cosmocraft.core.ServerScheduler.later(30, () -> {
                if (player.isAlive() && runOf(player) == run) {
                    player.sendSystemMessage(Component.translatable("message.cosmocraft.blessing",
                            Math.round(com.cosmocraft.core.CosmoConfig.BLESSING_BONUS.get() * 100)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    VfxSender.of(VfxType.LIGHT_PILLAR).pos(player.position()).color(0xFFE8A0).duration(40).send(player.serverLevel());
                    VfxSender.of(VfxType.AURA).entity(player).color(0xFFE8A0).duration(60).send(player.serverLevel());
                    player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.0f, 1.2f);
                }
            });
        }
    }

    /** Blessing of Athena: blessed players hit the dungeon monsters harder and take less damage from them. */
    public static float blessingMultiplier(LivingEntity target, Entity attacker) {
        double bonus = com.cosmocraft.core.CosmoConfig.BLESSING_BONUS.get();
        if (attacker instanceof ServerPlayer p && target.level().dimension().equals(DIMENSION)) {
            DungeonRun run = runOf(p);
            if (run != null && run.blessed.contains(p.getUUID())) {
                return (float) (1 + bonus);
            }
        }
        if (target instanceof ServerPlayer p && attacker != null && !(attacker instanceof net.minecraft.world.entity.player.Player)) {
            DungeonRun run = runOf(p);
            if (run != null && run.blessed.contains(p.getUUID())) {
                return (float) (1 - bonus);
            }
        }
        return 1f;
    }

    /** After respawning, players of a run go back to the last checkpoint. */
    public static void onRespawn(ServerPlayer player) {
        DungeonRun run = runOf(player);
        ServerLevel level = player.server.getLevel(DIMENSION);
        if (run != null && level != null) {
            sendTo(player, run.checkpoint, level);
            if (run.stage != DungeonRun.Stage.DONE && run.stage != DungeonRun.Stage.TREASURE) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, com.cosmocraft.network.Payloads.DungeonDeath.INSTANCE);
            }
        }
    }

/** The player gives up after dying: back home, the key used to enter is lost. */
    public static void giveUp(ServerPlayer player) {
        if (runOf(player) == null) {
            return;
        }
        leave(player);
        player.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_gave_up").withStyle(ChatFormatting.GRAY), false);
    }

    public static void onLogout(ServerPlayer player) {
        DungeonRun run = runOf(player);
        if (run != null) {
            run.players.remove(player.getUUID());
            PLAYER_RUN.remove(player.getUUID());
            if (run.bossBar != null) {
                run.bossBar.removePlayer(player);
            }
        }
    }

    /** Players who log in inside the dungeon dimension without a run (server restarted) are sent home. */
    public static void onLogin(ServerPlayer player) {
        if (player.level().dimension().equals(DIMENSION) && runOf(player) == null) {
            sendHome(player, null);
        }
    }

    public static boolean isInDungeon(LivingEntity entity) {
        return entity.level().dimension().equals(DIMENSION);
    }
}
