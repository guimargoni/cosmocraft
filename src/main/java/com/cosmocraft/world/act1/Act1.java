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
    /** Player -> round announced by the host, waiting for the player to close the dialog. */
    private static final Map<UUID, Integer> PENDING = new HashMap<>();
    /** Opponent -> seconds left in the "3, 2, 1, Fight!" countdown (it stands still meanwhile). */
    private static final Map<UUID, Integer> COUNTDOWN = new HashMap<>();
    /** Tag of the Black Knights of the theft: they stay inside the Colosseum. */
    private static final String THEFT_TAG = "cosmocraft_theft";

    private Act1() {}

    // ---------------- places ----------------

    /**
     * Builds the Colosseum (with its statue and host) and the camp, once per world, far from the spawn. The ground
     * there is generated in the background first (a few seconds), so the game does not freeze meanwhile.
     */
    public static void ensureBuilt(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (data.anchor(HOST) != null) {
            repair(server, data);
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos col = spawn.offset(CosmoConfig.ACT1_COLOSSEUM_X.get(), 0, CosmoConfig.ACT1_COLOSSEUM_Z.get());
        BlockPos camp = spawn.offset(CosmoConfig.ACT1_CAMP_X.get(), 0, CosmoConfig.ACT1_CAMP_Z.get());
        // the search for flat ground plus the place and the slope around it
        com.cosmocraft.world.AreaLoader.whenLoaded("act1", level, () -> buildNow(server),
                new com.cosmocraft.world.AreaLoader.Area(col, 64 + Act1Builder.OUTER + 16),
                new com.cosmocraft.world.AreaLoader.Area(camp, 48 + BlackFortress.WALL + 16));
    }

    /** Builds the places of Act 1 right now (the server waits for any missing ground). */
    public static void buildNow(MinecraftServer server) {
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
        data.setFlag("colosseum_blended");
        ColosseumDecor.build(level, col, level.random);
        data.setFlag(ColosseumDecor.FLAG);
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
        camp = Act1Builder.findFlat(level, camp, 48, BlackFortress.WALL);
        BlackFortress.build(level, camp, level.random);
        data.setFlag("camp_fortress");
        data.putAnchor(CAMP, GlobalPos.of(level.dimension(), camp));
        Cosmocraft.LOGGER.info("Act 1 built: Colosseum {}, camp {}", col, camp);
    }

    /** Fixes of places built by older versions (once per world). */
    public static void repair(MinecraftServer server, WorldData data) {
        BlockPos col = anchor(server, COLOSSEUM);
        if (col != null && !data.flag("colosseum_blended")) {
            // older worlds: the wall of earth around the Colosseum becomes a slope; its statue stands on the new ground
            ServerLevel level = server.overworld();
            Act1Builder.blendEdge(level, col, Act1Builder.OUTER + 4, 8);
            WorldData.Statue st = data.statue(COLOSSEUM);
            if (st != null) {
                BlockPos at = st.pos().pos();
                BlockPos to = new BlockPos(at.getX(), Act1Builder.ground(level, at.getX(), at.getZ()), at.getZ());
                for (var e : level.getEntitiesOfClass(com.cosmocraft.entity.AthenaStatueEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3, 12, 3))) {
                    e.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                }
                data.putStatue(new WorldData.Statue(st.id(), st.name(), GlobalPos.of(level.dimension(), to)));
            }
            data.setFlag("colosseum_blended");
        }
        if (col != null && !data.flag(ColosseumDecor.FLAG)) {
            ColosseumDecor.build(server.overworld(), col, server.overworld().random);
            data.setFlag(ColosseumDecor.FLAG);
        }
        BlockPos oldCamp = anchor(server, CAMP);
        if (oldCamp != null && !data.flag("camp_fortress")) {
            // older worlds: the camp of tents becomes the fortress of the Black Knights
            BlackFortress.build(server.overworld(), oldCamp, server.overworld().random);
            data.setFlag("camp_fortress");
            Cosmocraft.LOGGER.info("Black Knight camp rebuilt as a fortress at {}", oldCamp);
        }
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
        PlayerData data = PlayerProgress.data(player);
        // after the theft, the host tells where the Black Knights went (before the chase begins)
        boolean report = data.quests.isActive(Quests.ACT1_REPORT.id());
        QuestManager.onTalk(player, HOST);
        String line;
        if (report) {
            line = "dialog.cosmocraft.host.report";
        } else if (data.quests.isActive(Quests.ACT1_TOURNAMENT.id())) {
            if (FIGHTS.containsKey(player.getUUID())) {
                line = "dialog.cosmocraft.host.fighting";
            } else {
                // the fight begins when the player closes this dialog (see onDialogClosed)
                int round = data.quests.progress(Quests.ACT1_TOURNAMENT.id());
                line = "dialog.cosmocraft.host.round" + (round + 1);
                PENDING.put(player.getUUID(), round);
            }
        } else if (data.quests.isDone(Quests.ACT1_TOURNAMENT.id())) {
            line = "dialog.cosmocraft.host.after";
        } else {
            line = "dialog.cosmocraft.host.welcome";
        }
        PacketDistributor.sendToPlayer(player, new Payloads.OpenDialog(host.getId(), HOST, line));
    }

    /** The player closed a dialog: the round announced by the host starts now. */
    public static void onDialogClosed(ServerPlayer player, String npc) {
        if (!HOST.equals(npc)) {
            return;
        }
        Integer round = PENDING.remove(player.getUUID());
        if (round != null && !FIGHTS.containsKey(player.getUUID())
                && PlayerProgress.data(player).quests.isActive(Quests.ACT1_TOURNAMENT.id())) {
            startFight(player, round);
        }
    }

    private static void title(ServerPlayer player, Component text, int stay) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(2, stay, 6));
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(text));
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
        // still and untouchable during the countdown
        fighter.setNoAi(true);
        fighter.setInvulnerable(true);
        level.addFreshEntity(fighter);
        FIGHTS.put(player.getUUID(), fighter.getUUID());
        COUNTDOWN.put(fighter.getUUID(), 3);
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
            Integer count = COUNTDOWN.get(fight);
            if (count != null && fighter instanceof Mob mob && mob.isAlive()) {
                // "3, 2, 1, Fight!": the opponent wakes up at the end
                if (count > 0) {
                    title(player, Component.literal(String.valueOf(count)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), 14);
                    player.serverLevel().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1f, 1f);
                    COUNTDOWN.put(fight, count - 1);
                } else {
                    title(player, Component.translatable("message.cosmocraft.arena_fight").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), 20);
                    player.serverLevel().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 1.2f);
                    COUNTDOWN.remove(fight);
                    mob.setNoAi(false);
                    mob.setInvulnerable(false);
                    mob.setTarget(player);
                }
            }
            if (fighter == null || !fighter.isAlive()) {
                FIGHTS.remove(player.getUUID()); // a win is handled by onFighterDeath
                COUNTDOWN.remove(fight);
            } else if (!player.isAlive() || col == null || player.position().distanceTo(Vec3.atCenterOf(col)) > Act1Builder.OUTER + 6) {
                // lost or ran away: the fight is cancelled, talk to the host again
                fighter.discard();
                FIGHTS.remove(player.getUUID());
                COUNTDOWN.remove(fight);
                player.displayClientMessage(Component.translatable("message.cosmocraft.arena_lost").withStyle(ChatFormatting.RED), false);
            }
        }
        leashTheftKnights(player);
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
            if (camp != null && data.quests.isActive(Quests.ACT1_CHASE.id())) {
                Vec3 diff = player.position().subtract(Vec3.atBottomCenterOf(camp));
                double flat = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
                if (flat < 56) {
                    spawnGuards(player, camp); // the gate guards come out first
                }
                if (data.quests.stage(Quests.ACT1_CHASE.id()) == 1 && flat < BlackFortress.WALL - 2) {
                    spawnLeader(player, camp); // the leader waits for the player inside, by the altar
                }
            }
            leashGuards(player, camp);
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

    /**
     * The Black Knights of the theft fight inside the Colosseum: they never chase the player outside its walls
     * (the statue where the player comes back after dying is right next to it), and go back in if they get out.
     */
    private static void leashTheftKnights(ServerPlayer player) {
        BlockPos col = anchor(player.server, COLOSSEUM);
        if (col == null || !player.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
                || player.position().distanceTo(Vec3.atCenterOf(col)) > 160) {
            return;
        }
        if (player.position().distanceTo(Vec3.atCenterOf(col)) < Act1Builder.OUTER + 10) {
            refillTheft(player, col); // the next knights come in while the player is in the arena
        }
        Vec3 center = Vec3.atBottomCenterOf(col);
        double inside = Act1Builder.OUTER - 3;
        for (Mob knight : player.serverLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(col).inflate(Act1Builder.OUTER + 60, 30, Act1Builder.OUTER + 60),
                e -> e.getTags().contains(THEFT_TAG) && e.isAlive())) {
            double d = Math.sqrt(knight.distanceToSqr(center.x, knight.getY(), center.z));
            var target = knight.getTarget();
            if (target != null && Math.sqrt(target.distanceToSqr(center.x, target.getY(), center.z)) > Act1Builder.OUTER + 1) {
                knight.setTarget(null); // the player left the arena: they do not follow
            }
            if (d > Act1Builder.OUTER + 6) {
                double a = Math.atan2(knight.getZ() - center.z, knight.getX() - center.x);
                knight.teleportTo(center.x + Math.cos(a) * 10, col.getY(), center.z + Math.sin(a) * 10);
                knight.getNavigation().stop();
            } else if (d > inside && knight.getTarget() == null) {
                knight.getNavigation().moveTo(center.x, col.getY(), center.z, 1.0);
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

    /** The Black Knight is built for later fights: in Act 1 its blows are softened (config). */
    private static void scaleDamage(Mob knight, String id, double multiplier) {
        var damage = knight.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Cosmocraft.id(id), multiplier - 1,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Tag of the guards of the Black Knight fortress. */
    private static final String GUARD_TAG = "cosmocraft_camp_guard";
    /** Players for whom the gate guards already came out (they come once per visit of the server). */
    private static final java.util.Set<UUID> GUARDED = new java.util.HashSet<>();

    /** Two Black Knights stand at the gate and come at the player on the way in. */
    private static void spawnGuards(ServerPlayer player, BlockPos camp) {
        if (!GUARDED.add(player.getUUID())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int alive = level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(camp).inflate(48, 20, 48),
                e -> e.getTags().contains(GUARD_TAG) && e.isAlive()).size();
        for (int i = alive; i < CosmoConfig.ACT1_CAMP_GUARDS.get(); i++) {
            Mob knight = ModRegistries.BLACK_KNIGHT.get().create(level);
            if (knight == null) {
                continue;
            }
            int side = i % 2 == 0 ? -1 : 1;
            knight.moveTo(camp.getX() + 0.5 + side * 3, camp.getY(), camp.getZ() + 0.5 - BlackFortress.WALL - 3 - (i / 2) * 2, 180, 0);
            knight.setYHeadRot(180);
            MobLevels.apply(knight, CosmoConfig.ACT1_CAMP_GUARD_LEVEL.get());
            scaleDamage(knight, "act1_camp_damage", CosmoConfig.ACT1_CAMP_DAMAGE.get());
            knight.finalizeSpawn(level, level.getCurrentDifficultyAt(knight.blockPosition()), MobSpawnType.EVENT, null);
            knight.addTag(GUARD_TAG);
            knight.setPersistenceRequired();
            level.addFreshEntity(knight);
        }
    }

    /** The guards keep to the fortress: they do not chase the player across the land. */
    private static void leashGuards(ServerPlayer player, BlockPos camp) {
        if (camp == null || player.position().distanceTo(Vec3.atCenterOf(camp)) > 160) {
            return;
        }
        Vec3 gate = new Vec3(camp.getX() + 0.5, camp.getY(), camp.getZ() + 0.5 - BlackFortress.WALL - 3);
        for (Mob knight : player.serverLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(camp).inflate(100, 30, 100),
                e -> e.getTags().contains(GUARD_TAG) && e.isAlive())) {
            var target = knight.getTarget();
            if (target != null && target.position().distanceTo(gate) > 36) {
                knight.setTarget(null);
            }
            double d = knight.position().distanceTo(gate);
            if (d > 48) {
                knight.teleportTo(gate.x, gate.y, gate.z);
                knight.getNavigation().stop();
            } else if (d > 6 && knight.getTarget() == null) {
                knight.getNavigation().moveTo(gate.x, gate.y, gate.z, 1.0);
            }
        }
    }

    private static void spawnLeader(ServerPlayer player, BlockPos camp) {
        UUID existing = LEADERS.get(player.getUUID());
        if (existing != null && player.serverLevel().getEntity(existing) != null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlackFortress.placeUrn(level, camp);
        BlackLeader leader = ModRegistries.BLACK_LEADER.get().create(level);
        if (leader == null) {
            return;
        }
        MobLevels.mark(leader, 1);
        leader.moveTo(camp.getX() + 0.5, camp.getY(), camp.getZ() + 7.5, 180, 0);
        leader.setYHeadRot(180);
        leader.scaleForPlayers(1);
        leader.scaleHealth(CosmoConfig.ACT1_LEADER_HEALTH.get());
        leader.setDamageScale(CosmoConfig.ACT1_LEADER_DAMAGE.get().floatValue());
        leader.destinyChance = 0;
        leader.campaign = true;
        leader.setPersistenceRequired();
        level.addFreshEntity(leader);
        LEADERS.put(player.getUUID(), leader.getUUID());
        for (int i = 0; i < CosmoConfig.ACT1_LEADER_ESCORTS.get(); i++) {
            Mob knight = ModRegistries.BLACK_KNIGHT.get().create(level);
            if (knight != null) {
                knight.moveTo(camp.getX() + (i % 2 == 0 ? -3 : 3) + 0.5, camp.getY(), camp.getZ() + 6.5, 180, 0);
                MobLevels.apply(knight, CosmoConfig.ACT1_ESCORT_LEVEL.get());
                scaleDamage(knight, "act1_camp_damage", CosmoConfig.ACT1_CAMP_DAMAGE.get());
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
        refillTheft(player, col);
    }

    /**
     * Keeps the Black Knights of the theft in the arena: only a few fight at the same time, the next ones come in
     * as they fall, and lost or missing ones are replaced, so the four needed by the quest are always there.
     */
    private static void refillTheft(ServerPlayer player, BlockPos col) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.quests.isActive(Quests.ACT1_THEFT.id())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int needed = 4 - data.quests.progress(Quests.ACT1_THEFT.id());
        int alive = level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(col).inflate(Act1Builder.OUTER + 10, 30, Act1Builder.OUTER + 10),
                e -> e.getTags().contains(THEFT_TAG) && e.isAlive()).size();
        int want = Math.min(CosmoConfig.ACT1_THEFT_AT_ONCE.get(), needed) - alive;
        for (int i = 0; i < want; i++) {
            Mob knight = ModRegistries.BLACK_KNIGHT.get().create(level);
            if (knight == null) {
                continue;
            }
            double a = level.random.nextDouble() * Math.PI * 2;
            knight.moveTo(col.getX() + 0.5 + Math.cos(a) * 9, col.getY(), col.getZ() + 0.5 + Math.sin(a) * 9, 0, 0);
            MobLevels.apply(knight, CosmoConfig.ACT1_THEFT_LEVEL.get());
            scaleDamage(knight, "act1_theft_damage", CosmoConfig.ACT1_THEFT_DAMAGE.get());
            knight.finalizeSpawn(level, level.getCurrentDifficultyAt(knight.blockPosition()), MobSpawnType.EVENT, null);
            knight.addTag(THEFT_TAG);
            knight.setPersistenceRequired();
            level.addFreshEntity(knight);
            if (player.position().distanceTo(Vec3.atCenterOf(col)) < Act1Builder.OUTER) {
                knight.setTarget(player);
            }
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

    public static void clear() {
        GUARDED.clear();
        LEADERS.clear();
        FIGHTS.clear();
        PENDING.clear();
        COUNTDOWN.clear();
    }

    /** The leader of the camp died. */
    public static void onLeaderDeath(BlackLeader leader) {
        LEADERS.values().removeIf(id -> id.equals(leader.getUUID()));
        BlockPos camp = leader.getServer() == null ? null : anchor(leader.getServer(), CAMP);
        if (camp != null && leader.level() instanceof ServerLevel level) {
            // the urn goes with the player: a golden light where it stood
            BlockPos urn = camp.offset(0, 3, 13);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(Vec3.atBottomCenterOf(urn)).color(0xFFE8A0).duration(40).send(level);
            level.playSound(null, urn, ModSounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1.2f, 1.4f);
            BlackFortress.takeUrn(level, camp);
        }
    }

    public static void onLogout(ServerPlayer player) {
        UUID fight = FIGHTS.remove(player.getUUID());
        if (fight != null && player.serverLevel().getEntity(fight) != null) {
            player.serverLevel().getEntity(fight).discard();
        }
    }
}
