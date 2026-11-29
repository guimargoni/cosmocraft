package com.cosmocraft.technique;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Default balancing numbers of every technique. These are only the defaults written to the server config
 * the first time; the values actually used are read from {@link com.cosmocraft.core.CosmoConfig}.
 */
public final class TechniqueStats {
    /** @param cost Cosmo cost, @param cooldown seconds, @param damage base damage (meaning depends on the technique) */
    public record Defaults(double cost, double cooldown, double damage) {}

    public static final Map<String, Defaults> DEFAULTS = new LinkedHashMap<>();

    static {
        // Pegasus
        put("pegasus_meteor", 15, 3, 2.5);
        put("pegasus_rush", 20, 6, 7);
        put("pegasus_comet", 35, 10, 14);
        put("pegasus_rolling_crash", 40, 16, 18);
        put("pegasus_burning_cosmo", 80, 60, 0);
        // Dragon
        put("dragon_rising_dragon", 18, 4, 9);
        put("dragon_shield", 25, 14, 0);
        put("dragon_flying_dragon", 25, 8, 10);
        put("dragon_awakening", 40, 45, 0);
        put("dragon_hundred_dragons", 90, 60, 3);
        // Cygnus
        put("cygnus_diamond_dust", 15, 3, 4);
        put("cygnus_aurora_thunder", 30, 10, 2);
        put("cygnus_ice_coffin", 35, 18, 10);
        put("cygnus_ice_hurricane", 40, 16, 3);
        put("cygnus_aurora_execution", 90, 60, 40);
        // Andromeda
        put("andromeda_nebula_chain", 12, 2.5, 6);
        put("andromeda_rolling_defense", 25, 14, 3);
        put("andromeda_thunder_wave", 25, 6, 10);
        put("andromeda_chain_net", 35, 16, 4);
        put("andromeda_nebula_storm", 90, 60, 5);
        // Phoenix
        put("phoenix_phoenix_wing", 18, 4, 9);
        put("phoenix_flaming_rush", 22, 7, 6);
        put("phoenix_phantom_fist", 30, 15, 4);
        put("phoenix_phoenix_flames", 35, 20, 2);
        put("phoenix_rebirth", 0, 300, 0);
        // Aries
        put("aries_stardust_revolution", 25, 4, 4);
        put("aries_crystal_wall", 30, 14, 0);
        put("aries_teleport", 15, 4, 0);
        put("aries_crystal_net", 40, 16, 6);
        put("aries_starlight_extinction", 100, 60, 45);
        // Taurus
        put("taurus_great_horn", 25, 4, 12);
        put("taurus_bull_stance", 25, 14, 0);
        put("taurus_bull_charge", 25, 7, 12);
        put("taurus_titans_nova", 45, 14, 16);
        put("taurus_supreme_great_horn", 100, 60, 40);
        // Gemini
        put("gemini_demon_emperor_fist", 30, 16, 4);
        put("gemini_labyrinth", 35, 16, 3);
        put("gemini_another_dimension", 40, 18, 6);
        put("gemini_golden_triangle", 45, 16, 4);
        put("gemini_galaxian_explosion", 110, 60, 50);
    }

    private TechniqueStats() {}

    private static void put(String id, double cost, double cooldown, double damage) {
        DEFAULTS.put(id, new Defaults(cost, cooldown, damage));
    }
}
