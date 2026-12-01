package com.cosmocraft.quest;

import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.Quest.Objective;
import com.cosmocraft.quest.Quest.Type;
import com.cosmocraft.world.WorldData;

import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/** Quest progression on the server: hooks called by the game, objective completion, rewards and markers. */
public final class QuestManager {
    private QuestManager() {}

    public static void start(ServerPlayer player, Quest quest) {
        QuestState state = PlayerProgress.data(player).quests;
        if (quest == null || state.isActive(quest.id()) || state.isDone(quest.id())) {
            return;
        }
        state.start(quest.id());
        if (quest == Quests.STATUE) {
            // the guide links the Sanctuary statue to the player, so the trip is possible
            com.cosmocraft.world.FastTravel.activate(player, com.cosmocraft.world.PrologueSetup.SANCTUARY);
        }
        com.cosmocraft.world.act1.Act1.onQuestStart(player, quest);
        com.cosmocraft.world.act2.Act2.onQuestStart(player, quest);
        player.displayClientMessage(Component.translatable("message.cosmocraft.quest_started", quest.title()).withStyle(ChatFormatting.GOLD), false);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 0.9f);
        // some objectives may already be complete (level, awakened...)
        checkPassive(player);
        PlayerProgress.sync(player);
    }

    /** Starts the campaign for a new player. */
    public static void startCampaign(ServerPlayer player) {
        QuestState state = PlayerProgress.data(player).quests;
        if (state.active().isEmpty() && state.done().isEmpty()) {
            start(player, Quests.ARRIVAL);
        }
    }

    // ---------------- hooks ----------------

    public static void onTalk(ServerPlayer player, String npc) {
        progress(player, Type.TALK, npc, 1);
    }

    public static void onActivate(ServerPlayer player, String statue) {
        progress(player, Type.ACTIVATE, statue, 1);
    }

    public static void onTravel(ServerPlayer player, String statue) {
        progress(player, Type.TRAVEL, statue, 1);
    }

    public static void onAwaken(ServerPlayer player) {
        progress(player, Type.AWAKEN, "", 1);
    }

    public static void onTechnique(ServerPlayer player) {
        progress(player, Type.TECHNIQUE, "", 1);
    }

    public static void onKill(ServerPlayer player, LivingEntity killed) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType()).toString();
        progress(player, Type.KILL, killed instanceof Enemy ? "*|" + id : id, 1);
    }

    /** Called every second with the distance to a place: completes a REACH objective when close enough. */
    public static void onReach(ServerPlayer player, String place, double distance) {
        if (distance <= 20) {
            progress(player, Type.REACH, place, 1);
        }
    }

    public static void onDungeonClear(ServerPlayer player, String dungeon) {
        progress(player, Type.DUNGEON, dungeon, 1);
    }

    public static void onArenaWin(ServerPlayer player) {
        progress(player, Type.ARENA, "", 1);
    }

    public static void onLevel(ServerPlayer player) {
        checkPassive(player);
    }

    /** Objectives that depend on a state (level, armor) rather than an event. */
    private static void checkPassive(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        for (String id : java.util.List.copyOf(data.quests.active())) {
            Quest quest = Quests.get(id);
            if (quest == null) {
                continue;
            }
            Objective objective = quest.objectives().get(Math.min(data.quests.stage(id), quest.objectives().size() - 1));
            if (objective.type() == Type.LEVEL && data.level() >= objective.count()
                    || objective.type() == Type.AWAKEN && data.hasArmor()) {
                advance(player, quest);
            }
        }
    }

    private static boolean matches(Objective objective, String target) {
        if (objective.target().isEmpty() || objective.target().equals(target)) {
            return true;
        }
        if (objective.target().equals("*")) {
            return objective.type() != Type.KILL || target.startsWith("*|");
        }
        return target.startsWith("*|") && target.substring(2).equals(objective.target());
    }

    private static void progress(ServerPlayer player, Type type, String target, int amount) {
        PlayerData data = PlayerProgress.data(player);
        for (String id : java.util.List.copyOf(data.quests.active())) {
            Quest quest = Quests.get(id);
            if (quest == null) {
                continue;
            }
            int stage = data.quests.stage(id);
            if (stage >= quest.objectives().size()) {
                continue;
            }
            Objective objective = quest.objectives().get(stage);
            if (type == Type.KILL && objective.type() == Type.REACH && stage + 1 < quest.objectives().size()
                    && quest.objectives().get(stage + 1).type() == Type.KILL && matches(quest.objectives().get(stage + 1), target)) {
                // the enemies of "go there and defeat them" met the player on the way: the place counts as reached
                advance(player, quest);
                stage = data.quests.stage(id);
                if (stage >= quest.objectives().size()) {
                    continue;
                }
                objective = quest.objectives().get(stage);
            }
            if (objective.type() != type || !matches(objective, target)) {
                continue;
            }
            int value = data.quests.progress(id) + amount;
            if (value >= objective.count()) {
                advance(player, quest);
            } else {
                data.quests.setProgress(id, value);
                player.displayClientMessage(Component.translatable("message.cosmocraft.quest_progress", quest.objectiveText(stage), value, objective.count())
                        .withStyle(ChatFormatting.YELLOW), true);
                PlayerProgress.sync(player);
            }
        }
    }

    /** Completes the current objective; finishes the quest after the last one. */
    private static void advance(ServerPlayer player, Quest quest) {
        PlayerData data = PlayerProgress.data(player);
        int next = data.quests.stage(quest.id()) + 1;
        if (next < quest.objectives().size()) {
            data.quests.setStage(quest.id(), next);
            player.displayClientMessage(Component.translatable("message.cosmocraft.quest_objective", quest.objectiveText(next))
                    .withStyle(ChatFormatting.YELLOW), false);
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
            checkPassive(player);
            PlayerProgress.sync(player);
            return;
        }
        data.quests.finish(quest.id());
        player.displayClientMessage(Component.translatable("message.cosmocraft.quest_done", quest.title()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.2f);
        if (quest.rewardPoints() > 0) {
            data.setPoints(data.points() + quest.rewardPoints());
        }
        PlayerProgress.addXp(player, quest.rewardXp());
        com.cosmocraft.world.act1.Act1.onQuestDone(player, quest);
        com.cosmocraft.world.Rodorio.onQuestDone(player, quest);
        if (!quest.next().isEmpty()) {
            start(player, Quests.get(quest.next()));
        }
        PlayerProgress.sync(player);
    }

    public static void track(ServerPlayer player, String id) {
        PlayerData data = PlayerProgress.data(player);
        if (data.quests.isActive(id)) {
            data.quests.setTracked(id);
            PlayerProgress.sync(player);
        }
    }

    // ---------------- markers and dialog ----------------

    /** Where the tracked quest wants the player to go, or null. */
    public static GlobalPos marker(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        Quest quest = Quests.get(data.quests.tracked());
        if (quest == null) {
            return null;
        }
        int stage = data.quests.stage(quest.id());
        if (stage >= quest.objectives().size()) {
            return null;
        }
        Objective objective = quest.objectives().get(stage);
        WorldData world = WorldData.get(player.server);
        return switch (objective.type()) {
            case TALK -> world.anchor(objective.target());
            case REACH -> world.anchor(objective.target());
            case ARENA -> world.anchor("host");
            case DUNGEON -> switch (objective.target()) {
                case "death_queen_island" -> world.anchor("dungeon_altar");
                case "silver_ruins" -> world.anchor("ruins_altar");
                case "twelve_houses" -> world.anchor("houses_altar");
                case "lizard_duel" -> world.anchor("duel_cliff");
                default -> null;
            };
            case KILL -> quest.id().equals("training_hunt") ? world.anchor("bandit_camp")
                    : quest.id().equals("act2_hunters") ? world.anchor("silver_outpost")
                    : objective.target().equals("cosmocraft:black_leader") && quest.id().startsWith("act1") ? world.anchor("black_camp")
                    : objective.target().equals("cosmocraft:black_knight") && quest.id().startsWith("act1") ? world.anchor("colosseum") : null;
            case AWAKEN -> world.anchor("master");
            case ACTIVATE, TRAVEL -> {
                WorldData.Statue statue = world.statue(objective.target());
                yield statue != null ? statue.pos() : null;
            }
            default -> null;
        };
    }

    /** What the guide says depends on the prologue step. */
    public static String guideLine(ServerPlayer player) {
        QuestState state = PlayerProgress.data(player).quests;
        if (state.isActive(Quests.ARRIVAL.id()) || state.active().isEmpty() && state.done().isEmpty()) {
            return "dialog.cosmocraft.guide.welcome";
        }
        if (state.isActive(Quests.STATUE.id())) {
            return "dialog.cosmocraft.guide.statue";
        }
        if (state.isActive(Quests.MASTER.id())) {
            return "dialog.cosmocraft.guide.master";
        }
        return "dialog.cosmocraft.guide.later";
    }
}
