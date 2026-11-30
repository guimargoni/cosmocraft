package com.cosmocraft.world.act1;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.entity.ArenaFighter;
import com.cosmocraft.entity.BlackLeader;
import com.cosmocraft.entity.MobLevels;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.Quest;
import com.cosmocraft.quest.QuestManager;
import com.cosmocraft.quest.Quests;
import com.cosmocraft.world.PrologueSetup;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Act 1 of the campaign (DESIGN: "Campanha"): the Galactic War at the Colosseum, the theft of the Sagittarius Gold
 * Cloth by the Black Knights, the chase to their camp and the fight with their leader. Rewards: the Celestial
 * Feather (flight) and the key of the Death Queen Island.
 */
public final class Act1 {
    public static final String COLOSSEUM = "colosseum";
    public static final String HOST = "host";
    public static final String CAMP = "black_camp";
    /** Levels of the three tournament opponents. */
    private static final int[] FIGHT_LEVELS = {6, 9, 12};

    /** Player -> current arena opponent. */
    private static final Map<UUID, UUID> FIGHTS = new HashMap<>();
    /** Player -> leader waiting at the camp. */
    private static final Map<UUID, UUID> LEADERS = new HashMap<>();

    private Act1() {}

    // ---------------- places ----------------

    /** Builds the Colosseum (with its statue and host) and the camp, once per world, far from the spawn. */
    public static void ensureBuilt(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (data.anchor(HOST) != null) {
            repair(server, data);
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos col = spawn.offset(CosmoConfig.ACT1_COLOSSEUM_X.get(), 0, CosmoConfig.ACT1_COLOSSEUM_Z.get());
        col = Act1Builder.findFlat(level, col, 64, Act1Builder.OUTER);
        Act1Builder.colosseum(level, col, level.random);
        data.setFlag("colosseum_gates");
        data.setFlag("colosseum_statue_side");
        BlockPos statue = col.offset(Act1Builder.OUTER + 5, 0, 7);
        statue = new BlockPos(statue.getX(), Act1Builder.ground(level, statue.getX(), statue.getZ()), statue.getZ());
        PrologueSetup.statue(level, data, COLOSSEUM, "statue.cosmocraft.colosseum", statue);
        BlockPos hostPos = col.offset(Act1Builder.FLOOR - 2, 0, 3);
        var host = ModRegistries.HOST.get().create(level);
        if (host != null) {
            host.moveTo(hostPos.getX() + 0.5, hostPos.getY(), hostPos.getZ() + 0.5, 90, 0);
            level.addFreshEntity(host);
        }
        data.putAnchor(HOST, GlobalPos.of(level.dimension(), hostPos));
        data.putAnchor(COLOSSEUM, GlobalPos.of(level.dimension(), col));

        BlockPos camp = spawn.offset(CosmoConfig.ACT1_CAMP_X.get(), 0, CosmoConfig.ACT1_CAMP_Z.get());
        camp = Act1Builder.findFlat(level, camp, 48, 12);
        Act1Builder.camp(level, camp, level.random);
        data.putAnchor(CAMP, GlobalPos.of(level.dimension(), camp));
        Cosmocraft.LOGGER.info("Act 1 built: Colosseum {}, camp {}", col, camp);
    }

    /** Fixes of places built by older versions (once per world). */
    public static void repair(MinecraftServer server, WorldData data) {
        BlockPos col = anchor(server, COLOSSEUM);
        if (col != null && !data.flag("colosseum_gates")) {
            Act1Builder.carveGates(server.overworld(), col);
            data.setFlag("colosseum_gates");
            Cosmocraft.LOGGER.info("Colosseum gates opened at {}", col);
        }
        if (col != null && !data.flag("colosseum_statue_side")) {
            // older worlds: the statue stood in front of the east gate
            ServerLevel level = server.overworld();
            WorldData.Statue st = data.statue(COLOSSEUM);
            if (st != null) {
                BlockPos to = col.offset(Act1Builder.OUTER + 5, 0, 7);
                to = new BlockPos(to.getX(), Act1Builder.ground(level, to.getX(), to.getZ()), to.getZ());
                for (var e : level.getEntitiesOfClass(com.cosmocraft.entity.AthenaStatueEntity.class, new net.minecraft.world.phys.AABB(st.pos().pos()).inflate(3))) {
                    e.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                }
                Cosmocraft.LOGGER.info("Colosseum statue moved from {} to {}", st.pos().pos(), to);
                data.putStatue(new WorldData.Statue(st.id(), st.name(), GlobalPos.of(level.dimension(), to)));
            }
            data.setFlag("colosseum_statue_side");
        }
    }

    private static BlockPos anchor(MinecraftServer server, String name) {
        GlobalPos pos = WorldData.get(server).anchor(name);
        return pos != null ? pos.pos() : null;
    }

    // ---------------- host and tournament ----------------

    /** Talking to the host: story lines and, during the tournament, the next fight. */
    public static void talkToHost(ServerPlayer player, Entity host) {
        QuestManager.onTalk(player, HOST);
        PlayerData data = PlayerProgress.data(player);
        String line;
        if (data.quests.isActive(Quests.ACT1_TOURNAMENT.id())) {
            if (FIGHTS.containsKey(player.getUUID())) {
                line = "dialog.cosmocraft.host.fighting";
            } else {
                int round = data.quests.progress(Quests.ACT1_TOURNAMENT.id());
                line = "dialog.cosmocraft.host.round" + (round + 1);
                startFight(player, round);
            }
        } else if (data.quests.isDone(Quests.ACT1_TOURNAMENT.id())) {
            line = "dialog.cosmocraft.host.after";
        } else {
            line = "dialog.cosmocraft.host.welcome";
        }
        PacketDistributor.sendToPlayer(player, new Payloads.OpenDialog(host.getId(), HOST, line));
    }

    private static void startFight(ServerPlayer player, int round) {
        BlockPos col = anchor(player.server, COLOSSEUM);
        if (col == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        ArenaFighter fighter = ModRegistries.ARENA_FIGHTER.get().create(level);
        if (fighter == null) {
            return;
        }
        // never the same cloth as the player
        int style = level.random.nextInt(5);
        String own = PlayerProgress.data(player).armor() != null ? PlayerProgress.data(player).armor().id() : "";
        fighter.setStyle(style);
        if (fighter.cloth().equals(own)) {
            fighter.setStyle(style + 1);
        }
        MobLevels.mark(fighter, 1);
        fighter.moveTo(col.getX() + 0.5, col.getY(), col.getZ() - 6 + 0.5, 0, 0);
        MobLevels.apply(fighter, FIGHT_LEVELS[Math.min(round, FIGHT_LEVELS.length - 1)]);
        fighter.setPersistenceRequired();
        level.addFreshEntity(fighter);
        fighter.setTarget(player);
        FIGHTS.put(player.getUUID(), fighter.getUUID());
        // the player goes to the other side of the ring
        player.teleportTo(level, col.getX() + 0.5, col.getY(), col.getZ() + 6.5, 180, 0);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(fighter.position()).color(0xFFD54A).duration(30).send(level);
        VfxSender.of(VfxType.ULTIMATE_TITLE).entity(player).color(0xFFD54A).duration(60).text("message.cosmocraft.arena_round_" + (round + 1)).sendTo(player);
        level.playSound(null, col, ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 1.0f);
    }

    // ---------------- tick ----------------

    /** Every second for each player: fights, reaching the camp, the leader's boss bar. */
    public static void tick(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        UUID fight = FIGHTS.get(player.getUUID());
        if (fight != null) {
            Entity fighter = level.getEntity(fight);
            BlockPos col = anchor(server, COLOSSEUM);
            if (fighter == null || !fighter.isAlive()) {
                FIGHTS.remove(player.getUUID()); // a win is handled by onFighterDeath
            } else if (!player.isAlive() || col == null || player.position().distanceTo(Vec3.atCenterOf(col)) > Act1Builder.OUTER + 6) {
                // lost or ran away: the fight is cancelled, talk to the host again
                fighter.discard();
                FIGHTS.remove(player.getUUID());
                player.displayClientMessage(Component.translatable("message.cosmocraft.arena_lost").withStyle(ChatFormatting.RED), false);
            }
        }
        PlayerData data = PlayerProgress.data(player);
        if (player.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
            // REACH objectives of any active quest
            for (String id : java.util.List.copyOf(data.quests.active())) {
                Quest quest = Quests.get(id);
                int stage = data.quests.stage(id);
                if (quest != null && stage < quest.objectives().size() && quest.objectives().get(stage).type() == Quest.Type.REACH) {
                    BlockPos place = anchor(server, quest.objectives().get(stage).target());
                    if (place != null) {
                        // horizontal distance: places on hills must count from below or above too
                        Vec3 diff = player.position().subtract(Vec3.atCenterOf(place));
                        QuestManager.onReach(player, quest.objectives().get(stage).target(), Math.sqrt(diff.x * diff.x + diff.z * diff.z));
                    }
                }
            }
            BlockPos camp = anchor(server, CAMP);
            if (camp != null && data.quests.isActive(Quests.ACT1_CHASE.id()) && data.quests.stage(Quests.ACT1_CHASE.id()) == 1
                    && player.position().distanceTo(Vec3.atCenterOf(camp)) < 40) {
                spawnLeader(player, camp);
            }
        }
        UUID leaderId = LEADERS.get(player.getUUID());
        if (leaderId != null && level.getEntity(leaderId) instanceof BlackLeader leader && leader.isAlive()) {
            boolean near = player.distanceTo(leader) < 48;
            if (near && !leader.bossBar().getPlayers().contains(player)) {
                leader.bossBar().addPlayer(player);
            } else if (!near) {
                leader.bossBar().removePlayer(player);
            }
        }
    }

    /** Called when an arena fighter dies. */
    public static void onFighterDeath(ArenaFighter fighter) {
        for (var entry : Map.copyOf(FIGHTS).entrySet()) {
            if (entry.getValue().equals(fighter.getUUID())) {
                FIGHTS.remove(entry.getKey());
                ServerPlayer player = fighter.getServer().getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    winRound(player);
                }
            }
        }
    }

    private static void winRound(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.cosmocraft.arena_won").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1.0f, 1.3f);
        QuestManager.onArenaWin(player);
    }

    private static void spawnLeader(ServerPlayer player, BlockPos camp) {
        UUID existing = LEADERS.get(player.getUUID());
        if (existing != null && player.serverLevel().getEntity(existing) != null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlackLeader leader = ModRegistries.BLACK_LEADER.get().create(level);
        if (leader == null) {
            return;
        }
        MobLevels.mark(leader, 1);
        leader.moveTo(camp.getX() + 0.5, camp.getY(), camp.getZ() + 3.5, 0, 0);
        leader.scaleForPlayers(1);
        leader.scaleHealth(CosmoConfig.ACT1_LEADER_HEALTH.get());
        leader.setDamageScale(CosmoConfig.ACT1_LEADER_DAMAGE.get().floatValue());
        leader.destinyChance = 0;
        leader.campaign = true;
        leader.setPersistenceRequired();
        level.addFreshEntity(leader);
        LEADERS.put(player.getUUID(), leader.getUUID());
        for (int i = 0; i < 2; i++) {
            Mob knight = ModRegistries.BLACK_KNIGHT.get().create(level);
            if (knight != null) {
                knight.moveTo(camp.getX() + (i == 0 ? -4 : 4) + 0.5, camp.getY(), camp.getZ() + 0.5, 0, 0);
                MobLevels.apply(knight, 10);
                knight.finalizeSpawn(level, level.getCurrentDifficultyAt(knight.blockPosition()), MobSpawnType.EVENT, null);
                level.addFreshEntity(knight);
                knight.setTarget(player);
            }
        }
        VfxSender.of(VfxType.ULTIMATE_TITLE).entity(player).color(0xC23CFF).duration(70).text("entity.cosmocraft.black_leader").sendTo(player);
        level.playSound(null, camp, ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 2.0f, 0.7f);
        player.sendSystemMessage(Component.translatable("message.cosmocraft.act1_leader_found").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
    }

    // ---------------- quest events ----------------

    /** Quest started: build the places it needs and stage its events. */
    public static void onQuestStart(ServerPlayer player, Quest quest) {
        if (quest == Quests.ACT1_JOURNEY) {
            ensureBuilt(player.server);
        } else if (quest == Quests.ACT1_THEFT) {
            theft(player);
        }
    }

    /** The Black Knights attack the Colosseum and steal the Sagittarius Gold Cloth. */
    private static void theft(ServerPlayer player) {
        BlockPos col = anchor(player.server, COLOSSEUM);
        if (col == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        player.sendSystemMessage(Component.translatable("message.cosmocraft.act1_theft").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        VfxSender.of(VfxType.ULTIMATE_TITLE).entity(player).color(0x9A3CFF).duration(70).text("message.cosmocraft.act1_theft_title").sendTo(player);
        level.playSound(null, col, ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 2.0f, 0.6f);
        for (int i = 0; i < 4; i++) {
            Mob knight = ModRegistries.BLACK_KNIGHT.get().create(level);
            if (knight == null) {
                continue;
            }
            double a = i * Math.PI / 2;
            knight.moveTo(col.getX() + 0.5 + Math.cos(a) * 9, col.getY(), col.getZ() + 0.5 + Math.sin(a) * 9, 0, 0);
            MobLevels.apply(knight, 8);
            knight.finalizeSpawn(level, level.getCurrentDifficultyAt(knight.blockPosition()), MobSpawnType.EVENT, null);
            knight.setPersistenceRequired();
            level.addFreshEntity(knight);
            knight.setTarget(player);
            VfxSender.of(VfxType.TELEPORT).pos(knight.position().add(0, 1, 0)).color(0x7A3CFF).send(level);
        }
    }

    /** Quest finished: item rewards of the act. */
    public static void onQuestDone(ServerPlayer player, Quest quest) {
        if (quest == Quests.ACT1_RETURN) {
            give(player, new ItemStack(ModRegistries.CELESTIAL_FEATHER.get()));
            give(player, new ItemStack(ModRegistries.DEATH_QUEEN_KEY.get()));
            player.sendSystemMessage(Component.translatable("message.cosmocraft.act1_reward").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(player.position()).color(0xFFE8A0).duration(50).send(player.serverLevel());
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** The leader of the camp died. */
    public static void onLeaderDeath(BlackLeader leader) {
        LEADERS.values().removeIf(id -> id.equals(leader.getUUID()));
    }

    public static void onLogout(ServerPlayer player) {
        UUID fight = FIGHTS.remove(player.getUUID());
        if (fight != null && player.serverLevel().getEntity(fight) != null) {
            player.serverLevel().getEntity(fight).discard();
        }
    }
}
