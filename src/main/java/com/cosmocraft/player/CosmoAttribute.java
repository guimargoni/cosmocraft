package com.cosmocraft.player;

/** The 8 attributes bought with level points (DESIGN: "Cosmo, níveis e atributos"). */
public enum CosmoAttribute {
    MAX_COSMO("max_cosmo"),
    COSMO_REGEN("cosmo_regen"),
    HEALTH("health"),
    COSMO_DAMAGE("cosmo_damage"),
    COSMO_RESISTANCE("cosmo_resistance"),
    STRENGTH("strength"),
    DEFENSE("defense"),
    SPEED("speed");

    public static final CosmoAttribute[] VALUES = values();

    private final String id;

    CosmoAttribute(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "attribute.cosmocraft." + id;
    }

    public String descriptionKey() {
        return "attribute.cosmocraft." + id + ".desc";
    }
}
