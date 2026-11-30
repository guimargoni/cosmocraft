package com.cosmocraft.world.dungeon;

import com.cosmocraft.core.CosmoConfig;

/**
 * Modes of a dungeon (DESIGN: "Dificuldade"): Normal, Hard and Nightmare. Each mode unlocks after winning the
 * previous one; harder modes have stronger monsters and a stronger boss, and pay more. Numbers in the config.
 */
public enum DungeonDifficulty {
    NORMAL, HARD, NIGHTMARE;

    public static final DungeonDifficulty[] VALUES = values();

    public static DungeonDifficulty of(int index) {
        return VALUES[Math.max(0, Math.min(VALUES.length - 1, index))];
    }

    public String key() {
        return name().toLowerCase();
    }

    /** Levels added to the monsters of the waves. */
    public int levelBonus() {
        return CosmoConfig.DUNGEON_LEVEL_BONUS[ordinal()].get();
    }

    public double bossHealth() {
        return CosmoConfig.DUNGEON_BOSS_HEALTH_MULT[ordinal()].get();
    }

    public double bossDamage() {
        return CosmoConfig.DUNGEON_BOSS_DAMAGE_MULT[ordinal()].get();
    }

    public double reward() {
        return CosmoConfig.DUNGEON_REWARD_MULT[ordinal()].get();
    }

    public double destinyChance() {
        return CosmoConfig.DUNGEON_DESTINY_CHANCE[ordinal()].get();
    }

    public int recommendedLevel() {
        return CosmoConfig.DUNGEON_RECOMMENDED_LEVEL[ordinal()].get();
    }
}
