package com.cosmocraft.network;

/** Visual effects the server asks clients to play. The client decides how many particles to spawn. */
public enum VfxType {
    /** Preparation layer: aura converging on the entity and the constellation behind it. text = armor id, extra style. */
    CHARGE,
    /** Ultimate: constellation drawn line by line in the sky above the entity. text = armor id. */
    SKY_CONSTELLATION,
    /** Ultimate technique name on the screen of its user. text = technique translation key. */
    ULTIMATE_TITLE,
    /** Column of light when leveling up. */
    LEVEL_UP,
    /** Armor assembling on the body. */
    ARMOR_EQUIP,
    /** Armor returning to the urn. */
    ARMOR_REMOVE,
    /** Sparks, flash and screen shake. scale = strength. */
    IMPACT,
    /** Big explosion. scale = radius. */
    EXPLOSION,
    /** Ring on the ground. scale = radius. */
    SHOCKWAVE,
    /** Trail following the entity. duration = ticks, text = style. */
    DASH,
    /** Burst of light under the feet (Cosmo jump). */
    JUMP,
    /** Aura around the entity while a buff lasts. text = style. */
    AURA,
    /** Beam from pos along dir. scale = width, text = style. */
    BEAM,
    /** Chain from pos to pos + dir. */
    CHAIN,
    /** Ice crystal around the entity. */
    ICE_PRISON,
    /** Chains or crystals holding the entity. text = style. */
    ROOT,
    /** Rotating vortex. scale = radius, text = style. */
    VORTEX,
    /** Dragon rising in a spiral of water. */
    DRAGON_RISE,
    /** Residue on the ground (fire, ice, gold dust). scale = radius, text = style. */
    LINGER,
    /** Vanish/appear sparkle. */
    TELEPORT,
    /** Phoenix rebirth from the ashes. */
    REVIVE,
    /** Vertical beam of light (Gold armor announcement). */
    LIGHT_PILLAR,
    /** Spiral of light around the entity (Rolling Crash). */
    SPIRAL,
    /** Screen shake only. scale = strength. */
    SHAKE,
    /** Animated 3D objects: text = script name (technique id or a named effect), entity = caster or target. */
    OBJECT
}
