package com.cosmocraft.world.act2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.entity.MobLevels;
import com.cosmocraft.entity.SilverSaintBoss;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.Quest;
import com.cosmocraft.quest.QuestManager;
import com.cosmocraft.quest.Quests;
import com.cosmocraft.world.WorldData;
import com.cosmocraft.world.act1.Act1Builder;
import com.cosmocraft.world.dungeon.DungeonManager;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Act 2 of the campaign (DESIGN: "Campanha"): the Sanctuary sends Silver Saints after the rebels. The player
 * clears the Death Queen Island, defeats the Silver Soldiers at their outpost, duels Misty of the Lizard on a
 * cliff (he flees wounded to the Silver Ruins) and finishes him there.
 */
public final class Act2 {
    public static final String OUTPOST = "silver_outpost";
    public static final String CLIFF = "duel_cliff";
    /** Target of the DUNGEON objective completed when Misty flees the duel. */
    public static final String DUEL = "lizard_duel";
    private static final int SOLDIERS_NEEDED = 6;

    private static final Map<UUID, List<UUID>> SOLDIERS = new HashMap<>();
    private static final Map<UUID, Long> NEXT_WAVE = new HashMap<>();
    private static final Map<UUID, UUID> DUELS = new HashMap<>();

    private Act2() {}

    // ---------------- places ----------------

    public static void ensureBuilt(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (data.anchor(OUTPOST) != null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        // the ground is generated in the background first, so the game does not freeze
        com.cosmocraft.world.AreaLoader.whenLoaded("act2", level, () -> buildNow(server),
                new com.cosmocraft.world.AreaLoader.Area(spawn.offset(CosmoConfig.ACT2_OUTPOST_X.get(), 0, CosmoConfig.ACT2_OUTPOST_Z.get()), 48 + 12 + 16),
                new com.cosmocraft.world.AreaLoader.Area(spawn.offset(CosmoConfig.ACT2_CLIFF_X.get(), 0, CosmoConfig.ACT2_CLIFF_Z.get()), 48 + 12 + 16));
    }

    /** Builds the places of Act 2 right now (the server waits for any missing ground). */
    public static void buildNow(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (data.anchor(OUTPOST) != null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos outpost = Act1Builder.findFlat(level, spawn.offset(CosmoConfig.ACT2_OUTPOST_X.get(), 0, CosmoConfig.ACT2_OUTPOST_Z.get()), 48, 12);
        outpost(level, outpost, level.random);
        data.putAnchor(OUTPOST, GlobalPos.of(level.dimension(), outpost));
        BlockPos cliff = Act1Builder.findFlat(level, spawn.offset(CosmoConfig.ACT2_CLIFF_X.get(), 0, CosmoConfig.ACT2_CLIFF_Z.get()), 48, 12);
        cliff(level, cliff, level.random);
        data.putAnchor(CLIFF, GlobalPos.of(level.dimension(), cliff));
        Cosmocraft.LOGGER.info("Act 2 built: outpost {}, cliff {}", outpost, cliff);
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    /** Outpost of the Sanctuary: white tents with blue banners, a marble floor and a watch tower. */
    private static void outpost(ServerLevel level, BlockPos c, RandomSource random) {
        Act1Builder.flatten(level, c, 13, 12);
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                if (x * x + z * z <= 121 && random.nextInt(3) > 0) {
                    set(level, c.offset(x, -1, z), random.nextBoolean() ? Blocks.POLISHED_DIORITE.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
                }
            }
        }
        int[][] tents = {{6, 0}, {-6, 1}, {0, 7}, {1, -7}};
        for (int[] t : tents) {
            BlockPos p = c.offset(t[0], 0, t[1]);
            for (int y = 0; y <= 2; y++) {
                int r = 2 - y;
                for (int x = -r; x <= r; x++) {
                    for (int z = -2; z <= 2; z++) {
                        set(level, p.offset(x, y, z), Math.abs(x) == r ? Blocks.WHITE_WOOL.defaultBlockState()
                                : y == 0 && z != 2 ? Blocks.AIR.defaultBlockState() : Blocks.LIGHT_GRAY_WOOL.defaultBlockState());
                    }
                }
            }
            set(level, p.offset(0, 3, 0), Blocks.BLUE_WOOL.defaultBlockState());
            set(level, p.offset(0, 0, -2), Blocks.AIR.defaultBlockState());
            set(level, p.offset(0, 1, -2), Blocks.AIR.defaultBlockState());
        }
        // watch tower
        BlockPos t = c.offset(-8, 0, -8);
        for (int y = 0; y < 7; y++) {
            for (int[] k : new int[][] {{0, 0}, {2, 0}, {0, 2}, {2, 2}}) {
                set(level, t.offset(k[0], y, k[1]), Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }
        for (int x = -1; x <= 3; x++) {
            for (int z = -1; z <= 3; z++) {
                set(level, t.offset(x, 7, z), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
            }
        }
        set(level, t.offset(1, 8, 1), Blocks.SOUL_LANTERN.defaultBlockState());
        for (int[] b : new int[][] {{4, 4}, {-4, -4}, {4, -4}, {-4, 4}}) {
            BlockPos p = c.offset(b[0], 0, b[1]);
            for (int y = 0; y < 3; y++) {
                set(level, p.above(y), Blocks.BIRCH_FENCE.defaultBlockState());
            }
            set(level, p.above(3), Blocks.LANTERN.defaultBlockState());
        }
    }

    /** The cliff of the duel: a ring of broken white columns around a cracked marble floor. */
    private static void cliff(ServerLevel level, BlockPos c, RandomSource random) {
        Act1Builder.flatten(level, c, 13, 14, false); // the duel cliff keeps its drop
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                int d2 = x * x + z * z;
                if (d2 <= 144) {
                    set(level, c.offset(x, -1, z), d2 > 121 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : random.nextInt(5) == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
                }
            }
        }
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            BlockPos p = c.offset((int) Math.round(Math.cos(a) * 11), 0, (int) Math.round(Math.sin(a) * 11));
            int h = 2 + random.nextInt(6);
            for (int y = 0; y < h; y++) {
                set(level, p.above(y), Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }
    }

    private static BlockPos anchor(MinecraftServer server, String name) {
        GlobalPos pos = WorldData.get(server).anchor(name);
        return pos != null ? pos.pos() : null;
    }

    // ---------------- quests ----------------

    public static void onQuestStart(ServerPlayer player, Quest quest) {
        if (quest.id().startsWith("act2")) {
            ensureBuilt(player.server);
        }
    }

    /** Every second: soldiers at the outpost, the duel at the cliff, the duel boss bar. */
    public static void tick(ServerPlayer player) {
        if (!player.level().dimension().equals(Level.OVERWORLD)) {
            return;
        }
        PlayerData data = PlayerProgress.data(player);
        ServerLevel level = player.serverLevel();
        // Silver Soldiers at the outpost, only the ones still needed
        if (data.quests.isActive(Quests.ACT2_HUNTERS.id()) && data.quests.stage(Quests.ACT2_HUNTERS.id()) == 1) {
            BlockPos outpost = anchor(player.server, OUTPOST);
            if (outpost != null && player.position().distanceTo(Vec3.atCenterOf(outpost)) < 48) {
                List<UUID> alive = SOLDIERS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
                alive.removeIf(id -> level.getEntity(id) == null || !level.getEntity(id).isAlive());
                if (!alive.isEmpty()) {
                    NEXT_WAVE.put(player.getUUID(), level.getGameTime() + 200);
                } else if (level.getGameTime() >= NEXT_WAVE.getOrDefault(player.getUUID(), 0L)) {
                    int missing = Math.max(1, Math.min(3, SOLDIERS_NEEDED - data.quests.progress(Quests.ACT2_HUNTERS.id())));
                    for (int i = 0; i < missing; i++) {
                        Mob soldier = ModRegistries.SILVER_SOLDIER.get().create(level);
                        BlockPos at = DungeonManager.safeSpot(level, outpost, 7);
                        soldier.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
                        MobLevels.mark(soldier, 1);
                        soldier.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
                        MobLevels.apply(soldier, CosmoConfig.ACT2_SOLDIER_LEVEL.get());
                        soldier.setPersistenceRequired();
                        level.addFreshEntity(soldier);
                        soldier.setTarget(player);
                        alive.add(soldier.getUUID());
                    }
                }
            }
        }
        // the duel: Misty waits at the cliff
        if (data.quests.isActive(Quests.ACT2_DUEL.id()) && data.quests.stage(Quests.ACT2_DUEL.id()) == 1) {
            BlockPos cliff = anchor(player.server, CLIFF);
            UUID id = DUELS.get(player.getUUID());
            boolean alive = id != null && level.getEntity(id) != null && level.getEntity(id).isAlive();
            if (cliff != null && !alive && player.position().distanceTo(Vec3.atCenterOf(cliff)) < 32) {
                SilverSaintBoss misty = ModRegistries.SILVER_SAINT_LIZARD.get().create(level);
                MobLevels.mark(misty, 1);
                misty.moveTo(cliff.getX() + 0.5, cliff.getY(), cliff.getZ() - 4.5, 0, 0);
                misty.scale(1, CosmoConfig.ACT2_DUEL_HEALTH.get(), CosmoConfig.ACT2_DUEL_DAMAGE.get().floatValue());
                misty.campaign = true;
                misty.destinyChance = 0;
                misty.setPersistenceRequired();
                level.addFreshEntity(misty);
                misty.setTarget(player);
                DUELS.put(player.getUUID(), misty.getUUID());
                VfxSender.of(VfxType.ULTIMATE_TITLE).entity(player).color(0xDDE8FF).duration(70).text("boss.cosmocraft.lizard_title").sendTo(player);
                VfxSender.of(VfxType.LIGHT_PILLAR).pos(misty.position()).color(0xFFFFFF).duration(40).send(level);
                level.playSound(null, cliff, ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 2f, 0.9f);
                player.sendSystemMessage(Component.translatable("message.cosmocraft.act2_duel_start").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            }
        }
        UUID duel = DUELS.get(player.getUUID());
        if (duel != null && level.getEntity(duel) instanceof SilverSaintBoss misty && misty.isAlive()) {
            boolean near = player.distanceTo(misty) < 48;
            if (near && !misty.bossBar().getPlayers().contains(player)) {
                misty.bossBar().addPlayer(player);
            } else if (!near) {
                misty.bossBar().removePlayer(player);
            }
        }
    }

    /** Misty is wounded in the duel and flees to the Silver Ruins. */
    public static void onLizardFled(SilverSaintBoss misty) {
        ServerLevel level = (ServerLevel) misty.level();
        for (var entry : Map.copyOf(DUELS).entrySet()) {
            if (entry.getValue().equals(misty.getUUID())) {
                DUELS.remove(entry.getKey());
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.cosmocraft.act2_lizard_fled").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    QuestManager.onDungeonClear(player, DUEL);
                }
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        UUID duel = DUELS.remove(player.getUUID());
        if (duel != null && player.serverLevel().getEntity(duel) != null) {
            player.serverLevel().getEntity(duel).discard();
        }
    }
}
