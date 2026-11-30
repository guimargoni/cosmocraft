package com.cosmocraft.quest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.cosmocraft.quest.Quest.Objective;
import com.cosmocraft.quest.Quest.Type;

/** Every quest of the campaign (DESIGN: "Início do jogo", "Campanha"). */
public final class Quests {
    private static final Map<String, Quest> BY_ID = new LinkedHashMap<>();

    /** Prologue 1: arrival at the Sanctuary, talk to the guide. */
    public static final Quest ARRIVAL = add(new Quest("prologue_arrival", 0,
            List.of(new Objective(Type.TALK, "guide", 1)), 10, 0, "prologue_statue"));

    /** Prologue 2: the fast travel lesson (less than a minute). */
    public static final Quest STATUE = add(new Quest("prologue_statue", 0,
            List.of(new Objective(Type.ACTIVATE, "rodorio", 1), new Objective(Type.TRAVEL, "sanctuary", 1)), 20, 0, "prologue_master"));

    /** Prologue 3: the Grand Master and the roulette. */
    public static final Quest MASTER = add(new Quest("prologue_master", 0,
            List.of(new Objective(Type.TALK, "master", 1), new Objective(Type.AWAKEN, "", 1)), 30, 0, "prologue_technique"));

    /** Prologue 4: first technique. */
    public static final Quest TECHNIQUE = add(new Quest("prologue_technique", 0,
            List.of(new Objective(Type.TECHNIQUE, "", 1)), 60, 0, "training_hunt"));

    /** First free quest: hunt some monsters to learn leveling. */
    public static final Quest HUNT = add(new Quest("training_hunt", 1,
            List.of(new Objective(Type.REACH, "bandit_camp", 1), new Objective(Type.KILL, "cosmocraft:renegade_soldier", 5),
                    new Objective(Type.LEVEL, "", 3)), 150, 2, "act1_journey"));

    // ---------------- Act 1: Galactic War ----------------

    /** Act 1: travel to the Colosseum (far away: monsters on the way) and talk to the host. */
    public static final Quest ACT1_JOURNEY = add(new Quest("act1_journey", 1,
            List.of(new Objective(Type.REACH, "colosseum", 1), new Objective(Type.TALK, "host", 1)), 200, 0, "act1_tournament"));

    /** Act 1: win three fights of the Galactic War. */
    public static final Quest ACT1_TOURNAMENT = add(new Quest("act1_tournament", 1,
            List.of(new Objective(Type.ARENA, "", 3)), 500, 0, "act1_theft"));

    /** Act 1: the Black Knights attack the Colosseum and steal the Sagittarius Gold Cloth. */
    public static final Quest ACT1_THEFT = add(new Quest("act1_theft", 1,
            List.of(new Objective(Type.KILL, "cosmocraft:black_knight", 4)), 400, 0, "act1_chase"));

    /** Act 1: follow the trail to the camp and defeat the leader of the Black Knights. */
    public static final Quest ACT1_CHASE = add(new Quest("act1_chase", 1,
            List.of(new Objective(Type.REACH, "black_camp", 1), new Objective(Type.KILL, "cosmocraft:black_leader", 1)), 800, 0, "act1_return"));

    /** Act 1: bring the cloth back to the Grand Master. Reward: Celestial Feather and the Island key. */
    public static final Quest ACT1_RETURN = add(new Quest("act1_return", 1,
            List.of(new Objective(Type.TALK, "master", 1)), 300, 0, ""));

    private Quests() {}

    private static Quest add(Quest quest) {
        BY_ID.put(quest.id(), quest);
        return quest;
    }

    public static Quest get(String id) {
        return BY_ID.get(id);
    }

    public static Iterable<Quest> all() {
        return BY_ID.values();
    }
}
