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
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.cosmo.SeventhSense;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.entity.DungeonAltarEntity;
import com.cosmocraft.entity.GoldSaintBoss;
import com.cosmocraft.entity.GoldSaints;
import com.cosmocraft.entity.MobLevels;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.world.WorldData;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Runs of the 12 Houses (first three: Aries, Taurus, Gemini) with the Fire Clock: one flame per House goes out
 * every few minutes; a House cleared while its flame burns gives a bonus chest. Defeating Mu unlocks the Seventh
 * Sense; every Gold Saint may give its Gold cloth.
 */
public final class HousesManager {
    public static final String DUNGEON_ID = "twelve_houses";
    private static final int EXIT_SECONDS = 60;
    /** Key of each House (lang "house.cosmocraft.<key>"), in the order of the anime; 12 = Hall of the Grand Master. */
    private static final String[] HOUSE_KEYS = {"aries", "taurus", "gemini", "cancer", "leo", "virgo", "libra", "scorpio", "sagittarius",
            "capricorn", "aquarius", "pisces", "grand_master"};
    /** Houses playable in this version (the climb ends after the last one). */
    public static final int AVAILABLE = 13;

    static final class Run {
        final int id;
        final BlockPos origin;
        final Set<UUID> players = new HashSet<>();
        final Map<UUID, GlobalPos> returnTo = new HashMap<>();
        final Set<UUID> mobs = new HashSet<>();
        final List<UUID> bosses = new ArrayList<>();
        /** Bosses that really died (a boss in a chunk not loaded yet is not dead). */
        final Set<UUID> deadBosses = new HashSet<>();
        DungeonDifficulty difficulty = DungeonDifficulty.NORMAL;
        /** House being climbed, AVAILABLE = all done. */
        int house = 0;
        /** House where this run began (0 = full climb from Aries). */
        int startHouse = 0;
        /** Last House built (they are built a little at a time). */
        int built = -1;
        /** Game time the run really started (the clock is moved back when continuing the climb). */
        long realStart;
        /** Libra: how much of the Ice Coffin melted (0..1) and its bar. */
        float libraProgress;
        net.minecraft.server.level.ServerBossEvent libraBar;
        /** Leo: the crystals of the Demon Emperor Fist. */
        final List<UUID> marks = new ArrayList<>();
        boolean fighting = false;
        int flamesOut = 0;
        long startTick, endTick = -1;
        int deaths;
        BlockPos checkpoint;
        UUID exitAltar;
        /** One golden exit altar inside each House: leave the climb at any moment to grow stronger. */
        final List<UUID> houseExits = new ArrayList<>();
        /** Gemini: the dead twin and when it rises again. */
        GoldSaints.Saga deadTwin;
        long reviveAt = -1;
        int twinSide;

        Run(int id, BlockPos origin) {
            this.id = id;
            this.origin = origin;
            checkpoint = origin.offset(HousesBuilder.ENTRANCE);
        }

        BlockPos at(BlockPos rel) {
            return origin.offset(rel);
        }
    }

    private static final Map<Integer, Run> RUNS = new HashMap<>();
    private static final Map<UUID, Integer> PLAYER_RUN = new HashMap<>();

    private HousesManager() {}

    static Run runOf(ServerPlayer player) {
        Integer id = PLAYER_RUN.get(player.getUUID());
        return id == null ? null : RUNS.get(id);
    }

    public static boolean inRun(ServerPlayer player) {
        return runOf(player) != null;
    }

    public static String debug(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? "none" : "house=" + run.house + " fighting=" + run.fighting + " bosses=" + run.bosses.size() + " flamesOut=" + run.flamesOut;
    }

    /** Development: moves the Fire Clock forward. */
    public static void debugAge(ServerPlayer player, long ticks) {
        Run run = runOf(player);
        if (run != null) {
            run.startTick -= ticks;
            sendClock(player, run);
        }
    }

    public static BlockPos debugOrigin(ServerPlayer player) {
        Run run = runOf(player);
        return run == null ? null : run.origin;
    }

    public static boolean hasKey(ServerPlayer player) {
        return player.isCreative() || Economy.count(player.getInventory(), ModRegistries.HOUSES_KEY.get()) > 0;
    }

    // ---------------- entering ----------------

    public static void tryEnter(ServerPlayer player, List<ServerPlayer> party, DungeonDifficulty difficulty) {
        tryEnter(player, party, difficulty, false);
    }

    /** The House where a group continues the climb: the first one not yet cleared by everyone (Aries after all are cleared). */
    public static int resumeHouse(List<ServerPlayer> party) {
        int house = AVAILABLE;
        for (ServerPlayer p : party) {
            house = Math.min(house, PlayerProgress.data(p).housesProgress());
        }
        return house >= AVAILABLE ? 0 : Math.max(0, house);
    }

    public static void tryEnter(ServerPlayer player, List<ServerPlayer> party, DungeonDifficulty difficulty, boolean fullClimb) {
        if (!hasKey(player)) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.houses_need_key").withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel level = player.server.getLevel(DungeonManager.DIMENSION);
        if (level == null) {
            return;
        }
        if (!player.isCreative()) {
            Economy.remove(player.getInventory(), ModRegistries.HOUSES_KEY.get(), 1);
        }
        // Nightmare is always the whole climb
        start(party, level, difficulty, fullClimb || difficulty == DungeonDifficulty.NIGHTMARE ? 0 : resumeHouse(party));
    }

    public static void start(List<ServerPlayer> party, ServerLevel level, DungeonDifficulty difficulty) {
        start(party, level, difficulty, 0);
    }

    public static void start(List<ServerPlayer> party, ServerLevel level, DungeonDifficulty difficulty, int startHouse) {
        int id = WorldData.get(level.getServer()).nextDungeonInstance();
        BlockPos origin = new BlockPos(id * 2000, 60, 0);
        Run run = new Run(id, origin);
        run.difficulty = difficulty;
        run.startTick = level.getGameTime();
        run.realStart = run.startTick;
        startHouse = Math.max(0, Math.min(startHouse, AVAILABLE - 1));
        if (startHouse > 0) {
            // continue the climb: the Houses already won stay open, the clock is lit from the flame of this House
            run.house = run.startHouse = startHouse;
            run.flamesOut = startHouse;
            run.startTick -= startHouse * CosmoConfig.HOUSES_FLAME_SECONDS.get() * 20L;
            run.checkpoint = origin.offset(0, HousesBuilder.HOUSES[startHouse - 1].getY(), HousesBuilder.HOUSE_EXIT_Z[startHouse - 1] - 2);
        }
        run.built = startHouse - 1;
        ensureBuilt(level, run, startHouse + 1);
        DungeonAltarEntity exit = startHouse == 0 ? ModRegistries.DUNGEON_ALTAR.get().create(level) : null;
        if (exit != null) {
            BlockPos at = run.at(HousesBuilder.ENTRANCE).offset(3, -1, 2);
            exit.setExit(true);
            exit.setDungeon(DUNGEON_ID);
            exit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
            level.addFreshEntity(exit);
            run.exitAltar = exit.getUUID();
        }
        RUNS.put(id, run);
        for (ServerPlayer p : party) {
            run.players.add(p.getUUID());
            run.returnTo.put(p.getUUID(), GlobalPos.of(p.level().dimension(), p.blockPosition()));
            PLAYER_RUN.put(p.getUUID(), id);
            DungeonManager.sendTo(p, run.checkpoint, level);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_enter").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_hint", CosmoConfig.HOUSES_FLAME_SECONDS.get() / 60).withStyle(ChatFormatting.YELLOW));
            if (startHouse > 0) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_resume", Component.translatable("house.cosmocraft." + HOUSE_KEYS[startHouse])).withStyle(ChatFormatting.AQUA));
            } else {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_full_climb").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(GoldSaintBoss.GOLD).duration(80).text("dungeon.cosmocraft.twelve_houses").sendTo(p);
            sendClock(p, run);
        }
        level.playSound(null, run.checkpoint, ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 0.8f);
        Cosmocraft.LOGGER.info("12 Houses run {} at {} with {} player(s), mode {}, from House {}", id, origin, party.size(), difficulty, startHouse);
    }

    /** Builds the Houses up to upTo (and the end platform after the last one), with the exit altar of each. */
    private static void ensureBuilt(ServerLevel level, Run run, int upTo) {
        upTo = Math.min(upTo, AVAILABLE - 1);
        while (run.built < upTo) {
            int i = ++run.built;
            HousesBuilder.section(level, run.origin, i, level.random);
            DungeonAltarEntity houseExit = ModRegistries.DUNGEON_ALTAR.get().create(level);
            if (houseExit != null) {
                BlockPos at = run.at(HousesBuilder.HOUSES[i]).offset(-8, 0, 8);
                houseExit.setExit(true);
                houseExit.setDungeon(DUNGEON_ID);
                houseExit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                level.addFreshEntity(houseExit);
                run.houseExits.add(houseExit.getUUID());
            }
            if (i == 6) {
                // the Libra cloth on its stand at the back of the empty House
                var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level);
                if (stand != null) {
                    BlockPos at = run.at(HousesBuilder.HOUSES[6]).offset(0, 0, -8);
                    stand.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    for (var slot : new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
                        var item = switch (slot) {
                            case HEAD -> ModRegistries.CLOTH_HELMET.get();
                            case CHEST -> ModRegistries.CLOTH_CHESTPLATE.get();
                            case LEGS -> ModRegistries.CLOTH_LEGGINGS.get();
                            default -> ModRegistries.CLOTH_BOOTS.get();
                        };
                        var stack = new net.minecraft.world.item.ItemStack(item);
                        stack.set(ModRegistries.ARMOR_ID.get(), "libra");
                        stand.setItemSlot(slot, stack);
                    }
                    var tag = new net.minecraft.nbt.CompoundTag();
                    stand.addAdditionalSaveData(tag);
                    tag.putInt("DisabledSlots", 4144959);
                    tag.putBoolean("Invisible", true);
                    stand.readAdditionalSaveData(tag);
                    stand.setInvulnerable(true);
                    level.addFreshEntity(stand);
                    run.houseExits.add(stand.getUUID());
                }
            }
            if (i == AVAILABLE - 1) {
                HousesBuilder.endPlatform(level, run.origin, i, level.random);
            }
        }
    }

    private static void sendClock(ServerPlayer p, Run run) {
        PacketDistributor.sendToPlayer(p, new Payloads.FireClock(run == null ? Long.MIN_VALUE : run.startTick, CosmoConfig.HOUSES_FLAME_SECONDS.get(), run == null ? 0 : run.house));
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
            // the Fire Clock
            int out = (int) Math.min(12, (now - run.startTick) / (CosmoConfig.HOUSES_FLAME_SECONDS.get() * 20L));
            while (run.flamesOut < out) {
                if (run.flamesOut < AVAILABLE && run.house <= run.flamesOut) {
                    for (ServerPlayer p : players) {
                        p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_flame_out", Component.translatable("house.cosmocraft." + HOUSE_KEYS[run.flamesOut]))
                                .withStyle(ChatFormatting.RED));
                    }
                }
                for (ServerPlayer p : players) {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, SoundSource.AMBIENT, 1f, 0.6f);
                }
                run.flamesOut++;
            }
            for (ServerPlayer p : players) {
                if (!p.isAlive()) {
                    continue;
                }
                boolean onYomotsu = run.house == 3 && p.getX() - run.origin.getX() > 20;
                if (onYomotsu && p.getY() < run.origin.getY() + HousesBuilder.YOMOTSU.getY() - 6) {
                    // fell from the hill of Yomotsu: back to its top, a little hurt
                    DungeonManager.sendTo(p, run.at(HousesBuilder.YOMOTSU), level);
                    p.hurt(p.damageSources().fellOutOfWorld(), 2);
                } else if (!onYomotsu && p.getY() < run.checkpoint.getY() - 20) {
                    DungeonManager.sendTo(p, run.checkpoint, level);
                    p.hurt(p.damageSources().fellOutOfWorld(), 4);
                } else if (!p.isCreative() && run.house < AVAILABLE && p.getZ() - run.origin.getZ() < HousesBuilder.HOUSE_EXIT_Z[run.house]) {
                    DungeonManager.sendTo(p, run.checkpoint, level);
                    p.displayClientMessage(Component.translatable("message.cosmocraft.dungeon_no_skip").withStyle(ChatFormatting.RED), true);
                }
            }
            step(level, run, players, now);
            if (run.house >= AVAILABLE && run.endTick >= 0 && now % 20 == 0 && now - run.endTick > EXIT_SECONDS * 20L) {
                players.forEach(HousesManager::leave);
            }
        }
    }

    private static void step(ServerLevel level, Run run, List<ServerPlayer> players, long now) {
        if (run.house >= AVAILABLE) {
            return;
        }
        BlockPos center = run.at(HousesBuilder.HOUSES[run.house]);
        if (!run.fighting) {
            for (ServerPlayer p : players) {
                if (p.isAlive() && p.position().distanceToSqr(Vec3.atBottomCenterOf(center)) < 10 * 10) {
                    enterHouse(level, run, players);
                    break;
                }
            }
            return;
        }
        if (run.house == 6) {
            libraStep(level, run, players, now);
            return;
        }
        if (run.house == 8) {
            sagittariusStep(level, run, players, now);
            return;
        }
        // Gemini: the dead twin rises again if the other is still standing
        if (run.deadTwin != null && run.reviveAt >= 0 && now >= run.reviveAt) {
            run.reviveAt = -1;
            GoldSaints.Saga twin = spawnSaga(level, run, players.size(), run.twinSide);
            for (ServerPlayer p : players) {
                p.displayClientMessage(Component.translatable("message.cosmocraft.saga_revived").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true);
            }
            run.deadTwin = null;
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(twin.position()).color(0x9A3CFF).duration(30).send(level);
        }
        run.bosses.removeIf(id -> run.deadBosses.contains(id) || (level.getEntity(id) != null && !level.getEntity(id).isAlive()));
        for (UUID id : run.bosses) {
            if (level.getEntity(id) instanceof GoldSaints.GrandMaster master) {
                if (master.wantsShield) {
                    master.wantsShield = false;
                    spawnCrystals(level, run, new BlockPos[] {new BlockPos(4, 0, -8)}, 0xFFF6D0);
                    VfxSender.of(VfxType.LIGHT_PILLAR).pos(Vec3.atBottomCenterOf(run.at(HousesBuilder.HOUSES[12]).offset(4, 0, -9))).color(0xFFF6D0).duration(200).send(level);
                } else if (master.phase == 2 && !run.marks.isEmpty()) {
                    run.marks.removeIf(m -> level.getEntity(m) == null || !level.getEntity(m).isAlive());
                    if (run.marks.isEmpty()) {
                        VfxSender.of(VfxType.BEAM).pos(Vec3.atCenterOf(run.at(HousesBuilder.HOUSES[12]).offset(4, 2, -9))).dir(master.getEyePosition()
                                .subtract(Vec3.atCenterOf(run.at(HousesBuilder.HOUSES[12]).offset(4, 2, -9)))).color(0xFFF6D0).scale(1.2f).duration(30).text("horn").send(level);
                        master.purify();
                    }
                }
            }
            if (level.getEntity(id) instanceof GoldSaints.Aphrodite aphrodite) {
                if (aphrodite.wantsCrystals) {
                    aphrodite.wantsCrystals = false;
                    spawnCrystals(level, run, new BlockPos[] {new BlockPos(-8, 0, -8), new BlockPos(8, 0, -8), new BlockPos(-8, 0, 6), new BlockPos(8, 0, 6)},
                            GoldSaints.Aphrodite.ROSE);
                } else if (aphrodite.gardenUp && !run.marks.isEmpty()) {
                    run.marks.removeIf(m -> level.getEntity(m) == null || !level.getEntity(m).isAlive());
                    if (run.marks.isEmpty()) {
                        aphrodite.breakGarden();
                    }
                }
            }
            if (level.getEntity(id) instanceof GoldSaints.Aiolia aiolia) {
                if (aiolia.wantsCrystals) {
                    aiolia.wantsCrystals = false;
                    spawnMarks(level, run, aiolia);
                } else if (aiolia.control == 1 && !run.marks.isEmpty()) {
                    run.marks.removeIf(m -> level.getEntity(m) == null || !level.getEntity(m).isAlive());
                    if (run.marks.isEmpty()) {
                        aiolia.free();
                    }
                }
            }
        }
        for (UUID id : run.bosses) {
            if (level.getEntity(id) instanceof GoldSaintBoss boss) {
                for (ServerPlayer p : players) {
                    if (!boss.bossBar().getPlayers().contains(p)) {
                        boss.bossBar().addPlayer(p);
                    }
                }
            }
        }
        if (run.bosses.isEmpty() && run.reviveAt < 0) {
            clearHouse(level, run, players);
        }
    }

    private static double bossHealth(int house, int players, DungeonDifficulty difficulty) {
        return CosmoConfig.HOUSES_BOSS_HEALTH[house].get() * (1 + 0.6 * Math.max(0, players - 1)) * difficulty.bossHealth();
    }

    private static void enterHouse(ServerLevel level, Run run, List<ServerPlayer> players) {
        run.fighting = true;
        BlockPos center = run.at(HousesBuilder.HOUSES[run.house]);
        run.checkpoint = center.offset(0, 0, 9);
        int n = players.size();
        if (run.house == 2) {
            spawnSaga(level, run, n, 0);
            spawnSaga(level, run, n, 1);
        } else if (run.house == 6) {
            run.libraProgress = 0;
            run.libraBar = new net.minecraft.server.level.ServerBossEvent(Component.translatable("message.cosmocraft.libra_bar"),
                    net.minecraft.world.BossEvent.BossBarColor.BLUE, net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
            run.libraBar.setProgress(0);
            players.forEach(run.libraBar::addPlayer);
        } else if (run.house == 8) {
            // no Saint: the traps of Aiolos
        } else {
            GoldSaintBoss boss = switch (run.house) {
                case 0 -> ModRegistries.GOLD_ARIES.get().create(level);
                case 1 -> ModRegistries.GOLD_TAURUS.get().create(level);
                case 3 -> ModRegistries.GOLD_CANCER.get().create(level);
                case 4 -> ModRegistries.GOLD_LEO.get().create(level);
                case 7 -> ModRegistries.GOLD_SCORPIO.get().create(level);
                case 9 -> ModRegistries.GOLD_CAPRICORN.get().create(level);
                case 10 -> ModRegistries.GOLD_AQUARIUS.get().create(level);
                case 11 -> ModRegistries.GOLD_PISCES.get().create(level);
                case 12 -> ModRegistries.GOLD_GRAND_MASTER.get().create(level);
                default -> ModRegistries.GOLD_VIRGO.get().create(level);
            };
            if (boss instanceof GoldSaints.GrandMaster master) {
                master.exile = center.offset(0, 0, 10);
            }
            if (boss instanceof GoldSaints.DeathMask deathMask) {
                deathMask.yomotsu = run.at(HousesBuilder.YOMOTSU);
            }
            place(level, run, boss, center.offset(0, 0, -5), bossHealth(run.house, n, run.difficulty));
        }
        // guards of the House
        int mobLevel = CosmoConfig.HOUSES_LEVEL.get() + Math.round(run.house * 20f / 12) + run.difficulty.levelBonus();
        for (int i = 0; i < (run.house == 8 ? 0 : 1 + n / 2); i++) {
            Mob guard = ModRegistries.SILVER_SOLDIER.get().create(level);
            BlockPos at = DungeonManager.safeSpot(level, center, 6);
            guard.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            MobLevels.apply(guard, mobLevel);
            guard.setPersistenceRequired();
            level.addFreshEntity(guard);
            run.mobs.add(guard.getUUID());
        }
        String key = "house.cosmocraft." + HOUSE_KEYS[run.house];
        for (ServerPlayer p : players) {
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(GoldSaintBoss.GOLD).duration(70).text(key).sendTo(p);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.house_tip." + HOUSE_KEYS[run.house]).withStyle(ChatFormatting.YELLOW));
            p.sendSystemMessage(Component.translatable("message.cosmocraft.house_exit_hint").withStyle(ChatFormatting.GRAY));
        }
        level.playSound(null, center, ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 2f, 0.8f);
    }

    private static void place(ServerLevel level, Run run, GoldSaintBoss boss, BlockPos at, double health) {
        MobLevels.mark(boss, 1);
        BlockPos spot = DungeonManager.safeSpot(level, at, 2);
        boss.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
        boss.scale(health, (float) (run.difficulty.bossDamage() * (1 + 0.06 * run.house)));
        boss.runId = run.id;
        boss.clothChance = (float) (CosmoConfig.HOUSES_CLOTH_CHANCE.get() * (run.startHouse == 0 ? CosmoConfig.HOUSES_FULL_CLIMB_CLOTH.get() : 1));
        boss.setPersistenceRequired();
        level.addFreshEntity(boss);
        run.bosses.add(boss.getUUID());
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(boss.position()).color(GoldSaintBoss.GOLD).duration(40).send(level);
    }

    /** Leo: three dark crystals of the Demon Emperor Fist; Aiolia is free when all are broken. */
    private static void spawnMarks(ServerLevel level, Run run, GoldSaints.Aiolia aiolia) {
        spawnCrystals(level, run, new BlockPos[] {new BlockPos(-7, 0, -3), new BlockPos(7, 0, -3), new BlockPos(0, 0, 7)}, 0x9A3CFF);
    }

    /** Crystals to break around the arena (Leo: the Demon Fist; Pisces: the bloody rose bushes). */
    private static void spawnCrystals(ServerLevel level, Run run, BlockPos[] positions, int color) {
        run.marks.clear();
        BlockPos center = run.at(HousesBuilder.HOUSES[run.house]);
        for (BlockPos rel : positions) {
            var crystal = ModRegistries.RUINS_PIECE.get().create(level);
            BlockPos p = center.offset(rel);
            crystal.setKind(com.cosmocraft.entity.RuinsPiece.CRYSTAL);
            crystal.runId = run.id;
            crystal.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            level.addFreshEntity(crystal);
            run.marks.add(crystal.getUUID());
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(crystal.position()).color(color).duration(30).send(level);
        }
    }

    private static GoldSaints.Saga spawnSaga(ServerLevel level, Run run, int players, int side) {
        GoldSaints.Saga saga = ModRegistries.GOLD_GEMINI.get().create(level);
        saga.side = side;
        BlockPos center = run.at(HousesBuilder.HOUSES[2]);
        place(level, run, saga, center.offset(side == 0 ? -4 : 4, 0, -5), bossHealth(2, players, run.difficulty));
        if (side == 1) {
            saga.setCustomName(Component.translatable("entity.cosmocraft.gold_gemini_dark").withStyle(ChatFormatting.DARK_PURPLE));
            saga.bossBar().setName(Component.translatable("entity.cosmocraft.gold_gemini_dark"));
            saga.bossBar().setColor(net.minecraft.world.BossEvent.BossBarColor.PURPLE);
            saga.setSkin("gemini_dark");
            VfxSender.of(VfxType.AURA).entity(saga).color(0x9A3CFF).duration(100000).scale(1.3f).send(level);
        }
        return saga;
    }

    /** The Gold cloth of a House, by chance, joins the collection of the player. */
    private static void giveCloth(ServerPlayer p, String cloth, float chance) {
        if (p.getRandom().nextFloat() >= chance) {
            return;
        }
        var armor = CosmoArmors.get(cloth);
        var data = PlayerProgress.data(p);
        if (armor != null && data.collection().add(armor.id())) {
            PlayerProgress.sync(p);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.gold_cloth_won", armor.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(GoldSaintBoss.GOLD).duration(80).text("message.cosmocraft.gold_cloth_title").sendTo(p);
        }
    }

    // ---------------- Libra: the Ice Coffin ----------------

    private static void libraStep(ServerLevel level, Run run, List<ServerPlayer> players, long now) {
        BlockPos center = run.at(HousesBuilder.HOUSES[6]);
        Vec3 coffin = Vec3.atBottomCenterOf(center);
        int melting = 0;
        for (ServerPlayer p : players) {
            if (run.libraBar != null && !run.libraBar.getPlayers().contains(p)) {
                run.libraBar.addPlayer(p);
            }
            if (!p.isAlive()) {
                continue;
            }
            boolean near = p.position().distanceTo(coffin) < 5.5;
            if (near && PlayerProgress.data(p).auraOn()) {
                melting++;
            } else if (now % 60 == 0) {
                p.displayClientMessage(Component.translatable(near ? "message.cosmocraft.libra_hint_aura" : "message.cosmocraft.libra_hint_near")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        }
        if (melting > 0) {
            run.libraProgress += Math.min(2, melting) / (20f * CosmoConfig.HOUSES_LIBRA_SECONDS.get());
            if (now % 10 == 0) {
                VfxSender.of(VfxType.SHOCKWAVE).pos(coffin.add(0, 0.2, 0)).color(0xFFB040).scale(2.5f).send(level);
                level.playSound(null, center, net.minecraft.sounds.SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1f, 1.2f);
            }
        }
        if (run.libraBar != null) {
            run.libraBar.setProgress(Math.min(1, run.libraProgress));
        }
        // the cold of the coffin calls soldiers to stop the Saints
        if (now % 240 == 0 && run.mobs.size() < 4) {
            int mobLevel = CosmoConfig.HOUSES_LEVEL.get() + Math.round(run.house * 20f / 12) + run.difficulty.levelBonus();
            for (int i = 0; i < 2; i++) {
                Mob guard = ModRegistries.SILVER_SOLDIER.get().create(level);
                BlockPos at = DungeonManager.safeSpot(level, center.offset(i == 0 ? -6 : 6, 0, -4), 3);
                guard.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                guard.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
                MobLevels.apply(guard, mobLevel);
                guard.setPersistenceRequired();
                level.addFreshEntity(guard);
                run.mobs.add(guard.getUUID());
            }
        }
        if (run.libraProgress >= 1) {
            HousesBuilder.meltCoffin(level, run.origin);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(coffin).color(0x9FE8FF).duration(60).send(level);
            level.playSound(null, center, ModSounds.SHATTER.get(), SoundSource.BLOCKS, 2f, 0.8f);
            for (ServerPlayer p : players) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.libra_melted").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                PlayerProgress.data(p).buffs.put(com.cosmocraft.player.Buff.LIBRA_WEAPONS, now + 20L * 180);
                VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(0xFFE08A).duration(70).text("message.cosmocraft.libra_weapons_title").sendTo(p);
                VfxSender.of(VfxType.AURA).entity(p).color(0x5BD08A).duration(60).send(level);
            }
            if (run.libraBar != null) {
                run.libraBar.removeAllPlayers();
                run.libraBar = null;
            }
            clearHouse(level, run, players);
        }
    }

    // ---------------- Sagittarius: the corridor of arrows ----------------

    private static void sagittariusStep(ServerLevel level, Run run, List<ServerPlayer> players, long now) {
        BlockPos center = run.at(HousesBuilder.HOUSES[8]);
        int cycle = 48;
        for (int r = 0; r < HousesBuilder.SAGITTARIUS_ROWS.length; r++) {
            int phase = (int) ((now + r * 16) % cycle);
            double rowZ = center.getZ() + HousesBuilder.SAGITTARIUS_ROWS[r] + 0.5;
            Vec3 left = new Vec3(center.getX() - 2.5, center.getY() + 1.2, rowZ), right = new Vec3(center.getX() + 2.5, center.getY() + 1.2, rowZ);
            if (phase == cycle - 14) {
                // warning: the launchers glow and click
                VfxSender.of(VfxType.SHOCKWAVE).pos(left).color(GoldSaintBoss.GOLD).scale(0.6f).send(level);
                VfxSender.of(VfxType.SHOCKWAVE).pos(right).color(GoldSaintBoss.GOLD).scale(0.6f).send(level);
                level.playSound(null, BlockPos.containing(left), net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 1f, 1.6f);
            } else if (phase == 0) {
                VfxSender.of(VfxType.BEAM).pos(left).dir(right.subtract(left)).color(GoldSaintBoss.GOLD).scale(0.3f).duration(5).text("horn").send(level);
                level.playSound(null, BlockPos.containing(left), net.minecraft.sounds.SoundEvents.ARROW_SHOOT, SoundSource.BLOCKS, 1.2f, 0.9f);
                for (ServerPlayer p : players) {
                    if (p.isAlive() && !p.isCreative() && Math.abs(p.getZ() - rowZ) < 0.9 && Math.abs(p.getX() - center.getX()) < 3
                            && p.getY() > center.getY() - 0.5 && p.getY() < center.getY() + 2) {
                        p.hurt(p.damageSources().magic(), p.getMaxHealth() * CosmoConfig.HOUSES_ARROW_DAMAGE.get().floatValue());
                        p.setDeltaMovement(p.getDeltaMovement().add(0, 0.3, 0.6));
                        p.hurtMarked = true;
                    }
                }
            }
        }
        for (ServerPlayer p : players) {
            if (p.isAlive() && p.getZ() < center.getZ() - 7.5 && p.getY() > center.getY() - 1) {
                // the end of the corridor: the spirit of Aiolos and his message
                var aiolos = ModRegistries.GOLD_SAGITTARIUS.get().create(level);
                if (aiolos != null) {
                    BlockPos at = center.offset(0, 0, -8);
                    aiolos.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    aiolos.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 240, 0));
                    level.addFreshEntity(aiolos);
                    VfxSender.of(VfxType.LIGHT_PILLAR).pos(aiolos.position()).color(GoldSaintBoss.GOLD).duration(80).send(level);
                    VfxSender.of(VfxType.AURA).entity(aiolos).color(GoldSaintBoss.GOLD).duration(240).scale(1.3f).send(level);
                }
                for (ServerPlayer q : players) {
                    q.sendSystemMessage(Component.translatable("message.cosmocraft.aiolos_message").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
                    VfxSender.of(VfxType.ULTIMATE_TITLE).entity(q).color(GoldSaintBoss.GOLD).duration(90).text("message.cosmocraft.aiolos_title").sendTo(q);
                }
                clearHouse(level, run, players);
                return;
            }
        }
    }

    /** A Gold Saint fell. */
    public static void onGoldDeath(GoldSaintBoss boss) {
        Run run = RUNS.get(boss.runId);
        if (run == null) {
            return;
        }
        run.deadBosses.add(boss.getUUID());
        ServerLevel level = (ServerLevel) boss.level();
        MinecraftServer server = level.getServer();
        // his Gold cloth, by chance, for each player
        for (UUID id : run.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                giveCloth(p, boss.cloth(), boss.clothChance);
            }
        }
        if (boss instanceof GoldSaints.Saga saga) {
            boolean otherAlive = false;
            for (UUID id : run.bosses) {
                Entity e = level.getEntity(id);
                if (e != null && e != boss && e.isAlive()) {
                    otherAlive = true;
                }
            }
            if (otherAlive) {
                run.deadTwin = saga;
                run.twinSide = saga.side;
                run.reviveAt = level.getGameTime() + CosmoConfig.HOUSES_TWIN_SECONDS.get() * 20L;
                for (UUID id : run.players) {
                    ServerPlayer p = server.getPlayerList().getPlayer(id);
                    if (p != null) {
                        p.sendSystemMessage(Component.translatable("message.cosmocraft.saga_hurry", CosmoConfig.HOUSES_TWIN_SECONDS.get()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    }
                }
            } else {
                run.reviveAt = -1;
                run.deadTwin = null;
            }
        }
    }

    private static void clearHouse(ServerLevel level, Run run, List<ServerPlayer> players) {
        int house = run.house;
        run.mobs.forEach(id -> {
            Entity e = level.getEntity(id);
            if (e != null) {
                e.kill();
            }
        });
        HousesBuilder.gate(level, run.origin, house, false);
        BlockPos center = run.at(HousesBuilder.HOUSES[house]);
        // the Hall has no flame of its own: the bonus needs a flame still burning
        boolean bonus = house == HousesBuilder.ZODIAC ? run.flamesOut < HousesBuilder.ZODIAC : run.flamesOut <= house;
        if (bonus) {
            DungeonManager.placeChest(level, center.offset(0, 0, -8), 2 + house + run.difficulty.ordinal());
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(Vec3.atBottomCenterOf(center.offset(0, 0, -8))).color(0xFF8A2A).duration(60).send(level);
        }
        for (ServerPlayer p : players) {
            p.sendSystemMessage(Component.translatable(house == HousesBuilder.ZODIAC ? "message.cosmocraft.hall_cleared" : bonus ? "message.cosmocraft.house_cleared_bonus" : "message.cosmocraft.house_cleared",
                    Component.translatable("house.cosmocraft." + HOUSE_KEYS[house])).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            if (house == 6 || house == 8) {
                giveCloth(p, house == 6 ? "libra" : "sagittarius",
                        (float) (CosmoConfig.HOUSES_CLOTH_CHANCE.get() * (run.startHouse == 0 ? CosmoConfig.HOUSES_FULL_CLIMB_CLOTH.get() : 1)));
            }
            var progress = PlayerProgress.data(p);
            if (progress.housesProgress() < house + 1) {
                progress.setHousesProgress(house + 1);
            }
            if (house == 0) {
                SeventhSense.unlock(p);
                // like in the anime, Mu repairs the cloths: full health and Cosmo
                p.setHealth(p.getMaxHealth());
                var pd = PlayerProgress.data(p);
                pd.setCosmo(PlayerProgress.maxCosmo(pd));
                PlayerProgress.sync(p);
                p.sendSystemMessage(Component.translatable("message.cosmocraft.mu_repair").withStyle(ChatFormatting.LIGHT_PURPLE));
                VfxSender.of(VfxType.REVIVE).entity(p).pos(p.position()).color(0xE6D2FF).duration(30).send(level);
            }
        }
        level.playSound(null, center, ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 1.1f);
        run.house++;
        run.fighting = false;
        run.checkpoint = run.origin.offset(0, HousesBuilder.HOUSES[house].getY(), HousesBuilder.HOUSE_EXIT_Z[house] - 2);
        players.forEach(p -> sendClock(p, run));
        ensureBuilt(level, run, run.house + 1);
        if (run.house >= AVAILABLE) {
            finish(level, run, players);
        }
    }

    private static void finish(ServerLevel level, Run run, List<ServerPlayer> players) {
        long seconds = (level.getGameTime() - run.realStart) / 20;
        BlockPos end = run.at(HousesBuilder.end(AVAILABLE - 1));
        DungeonManager.placeChest(level, end.offset(-2, -1, 0), 4 + run.difficulty.ordinal());
        DungeonManager.placeChest(level, end.offset(2, -1, 0), 3 + run.difficulty.ordinal());
        long flameSeconds = CosmoConfig.HOUSES_FLAME_SECONDS.get();
        // the time grade scales with the number of Houses climbed in this run (S: two thirds of their flames)
        long houses = AVAILABLE - run.startHouse;
        int g = seconds * 3 < flameSeconds * houses * 2 && run.deaths == 0 ? 0 : seconds < flameSeconds * houses && run.deaths <= 2 ? 1
                : seconds * 3 < flameSeconds * houses * 4 && run.deaths <= 4 ? 2 : run.deaths <= 8 ? 3 : 4;
        if (run.startHouse > 0) {
            // grade S is only for the whole climb from Aries
            g = Math.max(g, 1);
        }
        String grade = new String[] {"S", "A", "B", "C", "D"}[g];
        int dracmas = (int) Math.round(CosmoConfig.DUNGEON_GRADE_DRACMAS[g].get() * run.difficulty.reward() * CosmoConfig.HOUSES_REWARD.get());
        run.endTick = level.getGameTime();
        for (ServerPlayer p : players) {
            Economy.give(p, dracmas);
            PlayerProgress.addXp(p, dracmas * 3L);
            var data = PlayerProgress.data(p);
            data.recordDungeonClear(DUNGEON_ID, run.difficulty.ordinal());
            com.cosmocraft.quest.QuestManager.onDungeonClear(p, DUNGEON_ID);
            PlayerProgress.sync(p);
            p.sendSystemMessage(Component.translatable("message.cosmocraft.dungeon_grade", grade, String.format("%d:%02d", seconds / 60, seconds % 60), run.deaths, dracmas)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            if (run.startHouse > 0) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_full_climb_tip").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (AVAILABLE > HousesBuilder.ZODIAC) {
                // the end of Act 3: Athena is saved
                p.sendSystemMessage(Component.translatable("message.cosmocraft.act3_end").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                p.sendSystemMessage(Component.translatable("message.cosmocraft.act3_next").withStyle(ChatFormatting.AQUA));
                // after the title of the grade
                com.cosmocraft.core.ServerScheduler.later(100, () -> VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(GoldSaintBoss.GOLD).duration(120)
                        .text("message.cosmocraft.act3_end_title").sendTo(p));
            } else {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.houses_more").withStyle(ChatFormatting.YELLOW));
            }
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(GoldSaintBoss.GOLD).duration(80).text("dungeon.cosmocraft.grade." + grade.toLowerCase()).sendTo(p);
        }
    }

    public static void leave(ServerPlayer player) {
        Run run = runOf(player);
        PLAYER_RUN.remove(player.getUUID());
        GlobalPos back = run != null ? run.returnTo.get(player.getUUID()) : null;
        if (run != null) {
            run.players.remove(player.getUUID());
            for (UUID id : run.bosses) {
                if (player.serverLevel().getEntity(id) instanceof GoldSaintBoss boss) {
                    boss.bossBar().removePlayer(player);
                }
            }
        }
        if (run != null && run.libraBar != null) {
            run.libraBar.removePlayer(player);
        }
        sendClock(player, null);
        DungeonManager.sendHome(player, back);
    }

    private static void cleanup(ServerLevel level, Run run) {
        List<UUID> all = new ArrayList<>(run.mobs);
        all.addAll(run.bosses);
        if (run.exitAltar != null) {
            all.add(run.exitAltar);
        }
        all.addAll(run.houseExits);
        all.addAll(run.marks);
        if (run.libraBar != null) {
            run.libraBar.removeAllPlayers();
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
            sendClock(player, run);
            if (run.house < AVAILABLE) {
                PacketDistributor.sendToPlayer(player, Payloads.DungeonDeath.INSTANCE);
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
