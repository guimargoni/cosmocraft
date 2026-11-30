package com.cosmocraft.quest;

import java.util.List;

import net.minecraft.network.chat.Component;

/**
 * A quest: an ordered list of objectives, a reward and the quest that starts after it.
 *
 * @param act   campaign act shown in the tracker (0 = prologue)
 * @param next  quest started when this one ends ("" = none)
 */
public record Quest(String id, int act, List<Objective> objectives, long rewardXp, int rewardPoints, String next) {

    public enum Type {
        /** Talk to an NPC role ("guide", "master"). */
        TALK,
        /** Activate an Athena statue (target = statue id, "*" = any). */
        ACTIVATE,
        /** Fast travel to a statue. */
        TRAVEL,
        /** Awaken the Cosmo with the Grand Master. */
        AWAKEN,
        /** Use any technique. */
        TECHNIQUE,
        /** Kill monsters (target = entity id or "*" = any monster). */
        KILL,
        /** Reach a level (count = level). */
        LEVEL,
        /** Get near a place (target = anchor name). */
        REACH,
        /** Win fights in the arena (count = fights). */
        ARENA,
        /** Clear a dungeon (target = dungeon id). */
        DUNGEON
    }

    /** One step. Text key: quest.cosmocraft.&lt;quest&gt;.&lt;index&gt;. */
    public record Objective(Type type, String target, int count) {}

    public Component title() {
        return Component.translatable("quest.cosmocraft." + id);
    }

    public Component objectiveText(int index) {
        return Component.translatable("quest.cosmocraft." + id + "." + index);
    }

    public Component description() {
        return Component.translatable("quest.cosmocraft." + id + ".desc");
    }
}
