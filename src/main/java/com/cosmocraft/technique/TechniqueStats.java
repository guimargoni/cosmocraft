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
        put("pegasus_meteor", 15, 3, 1.63);
        put("pegasus_rush", 20, 6, 7);
        put("pegasus_comet", 35, 10, 14);
        put("pegasus_rolling_crash", 40, 16, 18);
        put("pegasus_burning_cosmo", 80, 60, 0);
        // Dragon
        put("dragon_rising_dragon", 18, 4, 64.44);
        put("dragon_shield", 25, 14, 0);
        put("dragon_flying_dragon", 25, 8, 10);
        put("dragon_awakening", 40, 45, 0);
        put("dragon_hundred_dragons", 90, 60, 3.55);
        // Cygnus
        put("cygnus_diamond_dust", 15, 3, 2.67);
        put("cygnus_aurora_thunder", 30, 10, 2);
        put("cygnus_ice_coffin", 35, 18, 10);
        put("cygnus_ice_hurricane", 40, 16, 3);
        put("cygnus_aurora_execution", 90, 60, 105.74);
        // Andromeda
        put("andromeda_nebula_chain", 12, 2.5, 41.18);
        put("andromeda_rolling_defense", 25, 14, 3);
        put("andromeda_thunder_wave", 25, 6, 10);
        put("andromeda_chain_net", 35, 16, 4);
        put("andromeda_nebula_storm", 90, 60, 13.24);
        // Phoenix
        put("phoenix_phoenix_wing", 18, 4, 61.77);
        put("phoenix_flaming_rush", 22, 7, 6);
        put("phoenix_phantom_fist", 30, 15, 4);
        put("phoenix_phoenix_flames", 35, 20, 2);
        put("phoenix_rebirth", 0, 300, 0);
        // Silver: between the Bronze and the Gold cloths
        put("lizard_wind_blade", 16, 3, 17.11);
        put("lizard_air_barrier", 25, 13, 0);
        put("lizard_agility", 18, 5, 7);
        put("lizard_marble_tripper", 38, 14, 13);
        put("lizard_marble_tornado", 95, 60, 34.94);
        put("eagle_claw", 15, 3, 5.98);
        put("eagle_toe_flash", 24, 7, 11);
        put("eagle_flight", 20, 20, 0);
        put("eagle_dive", 32, 10, 14);
        put("eagle_meteor", 95, 60, 2.94);
        put("crow_black_feathers", 16, 3, 4.16);
        put("crow_flock", 26, 9, 9);
        put("crow_flight", 18, 5, 7);
        put("crow_black_wing_shaft", 36, 12, 16);
        put("crow_storm", 95, 60, 20);
        // Aries
        put("aries_stardust_revolution", 25, 4, 4.19);
        put("aries_crystal_wall", 30, 14, 0);
        put("aries_teleport", 15, 4, 0);
        put("aries_crystal_net", 40, 16, 6);
        put("aries_starlight_extinction", 100, 60, 103.82);
        // Taurus
        put("cancer_soul_fire", 25, 4, 9.76);
        put("cancer_dead_faces", 30, 16, 5);
        put("cancer_soul_grasp", 40, 12, 18);
        put("cancer_yomotsu_gate", 45, 15, 10);
        put("cancer_underworld_waves", 100, 60, 46);

        put("leo_lightning_bolt", 25, 4, 65.3);
        put("leo_lions_heart", 30, 18, 0);
        put("leo_lightning_fang", 25, 7, 13);
        put("leo_lightning_plasma", 45, 12, 0.86);
        put("leo_photon_burst", 100, 60, 104.38);

        put("virgo_demon_subjugation", 25, 4, 66.53);
        put("virgo_khan", 30, 16, 0);
        put("virgo_six_paths", 40, 12, 9);
        put("virgo_spirit_assault", 45, 14, 8);
        put("virgo_treasure_of_heaven", 100, 60, 44);

        put("libra_twin_swords", 25, 5, 13);
        put("libra_shield", 30, 16, 0);
        put("libra_trident", 35, 9, 16);
        put("libra_tri_staff", 40, 12, 7);
        put("libra_rozan_hundred_dragons", 100, 60, 4.24);

        put("scorpio_scarlet_needle", 15, 1, 15.64);
        put("scorpio_restriction", 30, 14, 4);
        put("scorpio_stinger_dash", 25, 6, 11);
        put("scorpio_fourteen_needles", 40, 12, 2.34);
        put("scorpio_antares", 100, 50, 38.79);

        put("sagittarius_golden_arrow", 25, 4, 70.15);
        put("sagittarius_wings", 25, 20, 0);
        put("sagittarius_atomic_thunderbolt", 40, 10, 1.55);
        put("sagittarius_arrow_rain", 45, 14, 6);
        put("sagittarius_arrow_of_justice", 100, 60, 104.79);

        put("capricorn_excalibur", 25, 4, 64.44);
        put("capricorn_jumping_stone", 20, 6, 10);
        put("capricorn_sacred_sword", 25, 6, 14);
        put("capricorn_cross_cut", 40, 10, 13);
        put("capricorn_holy_excalibur", 100, 60, 54.84);

        put("aquarius_diamond_dust", 25, 4, 66.18);
        put("aquarius_freezing_coffin", 35, 14, 12);
        put("aquarius_cold_tornado", 40, 12, 8);
        put("aquarius_ice_ring", 40, 14, 8);
        put("aquarius_aurora_execution", 100, 60, 104.78);

        put("pisces_royal_demon_rose", 25, 4, 8.29);
        put("pisces_rose_thorns", 30, 18, 0);
        put("pisces_piranha_rose", 35, 9, 2.46);
        put("pisces_rose_garden", 45, 14, 6);
        put("pisces_bloody_rose", 100, 60, 107.21);

        put("taurus_great_horn", 25, 4, 67.17);
        put("taurus_bull_stance", 25, 14, 0);
        put("taurus_bull_charge", 25, 7, 12);
        put("taurus_titans_nova", 45, 14, 16);
        put("taurus_supreme_great_horn", 100, 60, 53.86);
        // Gemini
        put("gemini_demon_emperor_fist", 30, 16, 4);
        put("gemini_labyrinth", 35, 16, 3);
        put("gemini_another_dimension", 40, 18, 6);
        put("gemini_golden_triangle", 45, 16, 4);
        put("gemini_galaxian_explosion", 110, 60, 108.59);
    }

    private TechniqueStats() {}

    private static void put(String id, double cost, double cooldown, double damage) {
        DEFAULTS.put(id, new Defaults(cost, cooldown, damage));
    }
}
