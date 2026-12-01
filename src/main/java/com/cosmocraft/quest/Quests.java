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

    // ---------------- side quests of the people of Rodorio (act -1) ----------------

    /** Bóreas the smith: the renegades rob the ore carts. */
    public static final Quest SIDE_SMITH = add(new Quest("side_smith", -1,
            List.of(new Objective(Type.KILL, "cosmocraft:renegade_soldier", 6), new Objective(Type.TALK, "smith", 1)), 150, 0, ""));

    /** Hélia the baker: the apprentice hunters stole her flour. */
    public static final Quest SIDE_BAKER = add(new Quest("side_baker", -1,
            List.of(new Objective(Type.KILL, "cosmocraft:apprentice_hunter", 4), new Objective(Type.TALK, "baker", 1)), 150, 0, ""));

    /** Dafne the tailor: a message for the innkeeper. */
    public static final Quest SIDE_TAILOR = add(new Quest("side_tailor", -1,
            List.of(new Objective(Type.TALK, "innkeeper", 1), new Objective(Type.TALK, "tailor", 1)), 60, 0, ""));

    /** The side quest a person of Rodorio gives, or null. */
    public static Quest givenBy(String role) {
        return switch (role) {
            case "smith" -> SIDE_SMITH;
            case "baker" -> SIDE_BAKER;
            case "tailor" -> SIDE_TAILOR;
            default -> null;
        };
    }

    // ---------------- Act 1: Galactic War ----------------

    /** Act 1: travel to the Colosseum (far away: monsters on the way) and talk to the host. */
    public static final Quest ACT1_JOURNEY = add(new Quest("act1_journey", 1,
            List.of(new Objective(Type.REACH, "colosseum", 1), new Objective(Type.TALK, "host", 1)), 200, 0, "act1_tournament"));

    /** Act 1: win three fights of the Galactic War. */
    public static final Quest ACT1_TOURNAMENT = add(new Quest("act1_tournament", 1,
            List.of(new Objective(Type.ARENA, "", 3)), 500, 0, "act1_theft"));

    /** Act 1: the Black Knights attack the Colosseum and steal the Sagittarius Gold Cloth. */
    public static final Quest ACT1_THEFT = add(new Quest("act1_theft", 1,
            List.of(new Objective(Type.KILL, "cosmocraft:black_knight", 4)), 400, 0, "act1_report"));

    /** Act 1: the host tells where the Black Knights fled with the cloth (so the chase makes sense). */
    public static final Quest ACT1_REPORT = add(new Quest("act1_report", 1,
            List.of(new Objective(Type.TALK, "host", 1)), 100, 0, "act1_chase"));

    /** Act 1: follow the trail to the camp and defeat the leader of the Black Knights. */
    public static final Quest ACT1_CHASE = add(new Quest("act1_chase", 1,
            List.of(new Objective(Type.REACH, "black_camp", 1), new Objective(Type.KILL, "cosmocraft:black_leader", 1)), 800, 0, "act1_return"));

    /** Act 1: bring the cloth back to the Grand Master. Reward: Celestial Feather and the Island key. */
    public static final Quest ACT1_RETURN = add(new Quest("act1_return", 1,
            List.of(new Objective(Type.TALK, "master", 1)), 300, 0, "act2_island"));

    // ---------------- Act 2: the Silver Saints ----------------

    /** Act 2: the Black Knights hide on the Death Queen Island; clearing it gives the Island Core. */
    public static final Quest ACT2_ISLAND = add(new Quest("act2_island", 2,
            List.of(new Objective(Type.DUNGEON, "death_queen_island", 1)), 600, 0, "act2_hunters"));

    /** Act 2: the Sanctuary sent Silver Saints after the rebels; their soldiers hold an outpost. */
    public static final Quest ACT2_HUNTERS = add(new Quest("act2_hunters", 2,
            List.of(new Objective(Type.REACH, "silver_outpost", 1), new Objective(Type.KILL, "cosmocraft:silver_soldier", 6)), 900, 0, "act2_duel"));

    /** Act 2: Misty of the Lizard waits on the cliff; wounded, he flees to the Silver Ruins. */
    public static final Quest ACT2_DUEL = add(new Quest("act2_duel", 2,
            List.of(new Objective(Type.REACH, "duel_cliff", 1), new Objective(Type.DUNGEON, "lizard_duel", 1)), 1200, 0, "act2_ruins"));

    /** Act 2: finish Misty in the Silver Ruins. */
    public static final Quest ACT2_RUINS = add(new Quest("act2_ruins", 2,
            List.of(new Objective(Type.DUNGEON, "silver_ruins", 1)), 2000, 3, "act3_houses"));

    // ---------------- Act 3: the 12 Houses ----------------

    /** Act 3: climb the first Houses of the Zodiac before the Fire Clock burns out. */
    public static final Quest ACT3_HOUSES = add(new Quest("act3_houses", 3,
            List.of(new Objective(Type.DUNGEON, "twelve_houses", 1)), 5000, 5, ""));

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
