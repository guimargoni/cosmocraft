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
    /** Cancer T2: the faces of the dead drain the enemies close by. */
    DEAD_FACES,
    /** Leo T2: stronger hits. */
    LIONS_HEART,
    /** Virgo T2: the Kahn sphere, very little damage gets through. */
    KHAN,
    /** Sagittarius T2: golden wings (jump, speed, slow falling). */
    SAGITTARIUS_WINGS,
    /** Libra: the weapons of the Libra cloth lent after the Ice Coffin melts. */
    LIBRA_WEAPONS,
    /** Pisces T2: attackers are pierced by the thorns of the roses. */
    ROSE_THORNS,
    /** Seventh Sense: double damage, half damage taken, no cooldowns. */
    SEVENTH_SENSE
}
