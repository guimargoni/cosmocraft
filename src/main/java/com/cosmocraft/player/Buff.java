package com.cosmocraft.player;

/** Temporary states created by techniques. Kept only in memory on the server. */
public enum Buff {
    /** Pegasus T5: more damage. */
    BURNING_COSMO,
    /** Dragon T2 / Aries T2: less damage taken and projectiles reflected. */
    REFLECT_SHIELD,
    /** Dragon T4: stronger and tougher, more when health is low. */
    DRAGON_AWAKENING,
    /** Andromeda T2: projectiles blocked, attackers shocked. */
    ROLLING_DEFENSE,
    /** Phoenix T4: burns everyone nearby. */
    PHOENIX_FLAMES,
    /** Taurus T2: less damage taken, no knockback. */
    BULL_STANCE,
    /** Seventh Sense: double damage, half damage taken, no cooldowns. */
    SEVENTH_SENSE
}
