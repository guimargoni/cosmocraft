package com.cosmocraft.core;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * What each of the 100 techniques must prove in the automated armor tests (audit Q02, 02/12/2026). Running without an
 * exception is not enough: an attack must hurt, a control must hold or slow the target, a defense must reduce or stop
 * damage, a buff must be active and change what it promises, a movement must move the player, a passive must be
 * passive. The table is explicit so a technique whose effect disappears fails its own line.
 */
public final class TechniqueContracts {
    public enum Expect {
        /** The target in front (2.5 blocks) loses health. */
        DAMAGE,
        /** The target is held in place (Combat.lock) or gets a control effect (slowness, blindness, nausea, weakness, levitation). */
        CONTROL,
        /** The player moves at least 2.5 blocks (dash, teleport, dive), with the client movement emulated in the test. */
        MOVE,
        /** Incoming damage from a monster is reduced (the real damage event of the mod is posted). */
        REDUCE,
        /** A projectile that hits the player is stopped or sent back (the real projectile event is posted). */
        BLOCK_PROJECTILE,
        /** The player's damage multiplier goes above 1. */
        EMPOWER,
        /** A monster that hits the player is hurt back. */
        THORNS,
        /** The player gets jump boost and slow falling. */
        MOBILITY,
        /** A monster that was after the player turns away from him (mind control). */
        TURN,
        /** The target gets Scarlet Needle marks. */
        MARKS,
        /** The technique is passive (cannot be cast; tested by its own GameTest). */
        PASSIVE
    }

    private static final Map<String, Set<Expect>> CONTRACTS = new HashMap<>();

    private static void c(String id, Expect... expects) {
        CONTRACTS.put(id, expects.length == 0 ? EnumSet.noneOf(Expect.class) : EnumSet.of(expects[0], expects));
    }

    static {
        Expect D = Expect.DAMAGE, C = Expect.CONTROL, M = Expect.MOVE, R = Expect.REDUCE, P = Expect.BLOCK_PROJECTILE,
                A = Expect.EMPOWER, T = Expect.THORNS, W = Expect.MOBILITY, K = Expect.MARKS, V = Expect.PASSIVE, U = Expect.TURN;
        // Pegasus
        c("pegasus_meteor", D); c("pegasus_rush", M, D); c("pegasus_comet", D); c("pegasus_rolling_crash", D); c("pegasus_burning_cosmo", A);
        // Dragon
        c("dragon_rising_dragon", D); c("dragon_shield", R, P); c("dragon_flying_dragon", M, D); c("dragon_awakening", A, R); c("dragon_hundred_dragons", D);
        // Cygnus
        c("cygnus_diamond_dust", D, C); c("cygnus_aurora_thunder", D, C); c("cygnus_ice_coffin", D, C); c("cygnus_ice_hurricane", D); c("cygnus_aurora_execution", D, C);
        // Andromeda
        c("andromeda_nebula_chain", D); c("andromeda_rolling_defense", P); c("andromeda_thunder_wave", D, C); c("andromeda_chain_net", D, C); c("andromeda_nebula_storm", D);
        // Phoenix
        c("phoenix_phoenix_wing", D); c("phoenix_flaming_rush", M, D); c("phoenix_phantom_fist", D, C); c("phoenix_phoenix_flames", D); c("phoenix_rebirth", V);
        // Lizard
        c("lizard_wind_blade", D); c("lizard_air_barrier", R, P); c("lizard_agility", M); c("lizard_marble_tripper", D); c("lizard_marble_tornado", D);
        // Eagle
        c("eagle_claw", D); c("eagle_toe_flash", M, D); c("eagle_flight", W); c("eagle_dive", D); c("eagle_meteor", D);
        // Crow
        c("crow_black_feathers", D); c("crow_flock", D, C); c("crow_flight", M); c("crow_black_wing_shaft", D); c("crow_storm", D, C);
        // Aries
        c("aries_stardust_revolution", D); c("aries_crystal_wall", R, P); c("aries_teleport", M); c("aries_crystal_net", D, C); c("aries_starlight_extinction", D);
        // Taurus
        c("taurus_great_horn", D); c("taurus_bull_stance", R); c("taurus_bull_charge", M, D); c("taurus_titans_nova", D); c("taurus_supreme_great_horn", D);
        // Gemini
        c("gemini_demon_emperor_fist", D, U); c("gemini_labyrinth", D, C); c("gemini_another_dimension", C); c("gemini_golden_triangle", D); c("gemini_galaxian_explosion", D);
        // Cancer
        c("cancer_soul_fire", D); c("cancer_dead_faces", D); c("cancer_soul_grasp", D); c("cancer_yomotsu_gate", D, C); c("cancer_underworld_waves", D, C);
        // Leo
        c("leo_lightning_bolt", D); c("leo_lions_heart", A); c("leo_lightning_fang", M, D); c("leo_lightning_plasma", D); c("leo_photon_burst", D);
        // Virgo
        c("virgo_demon_subjugation", D); c("virgo_khan", R); c("virgo_six_paths", D, C); c("virgo_spirit_assault", D); c("virgo_treasure_of_heaven", D, C);
        // Libra
        c("libra_twin_swords", M, D); c("libra_shield", R, P); c("libra_trident", D); c("libra_tri_staff", D); c("libra_rozan_hundred_dragons", D);
        // Scorpio
        c("scorpio_scarlet_needle", D, K); c("scorpio_restriction", C); c("scorpio_stinger_dash", M, D, K); c("scorpio_fourteen_needles", D, K); c("scorpio_antares", D);
        // Sagittarius
        c("sagittarius_golden_arrow", D); c("sagittarius_wings", W); c("sagittarius_atomic_thunderbolt", D); c("sagittarius_arrow_rain", D); c("sagittarius_arrow_of_justice", D);
        // Capricorn
        c("capricorn_excalibur", D); c("capricorn_jumping_stone", D); c("capricorn_sacred_sword", M, D); c("capricorn_cross_cut", D); c("capricorn_holy_excalibur", D);
        // Aquarius
        c("aquarius_diamond_dust", D, C); c("aquarius_freezing_coffin", D, C); c("aquarius_cold_tornado", D); c("aquarius_ice_ring", D, C); c("aquarius_aurora_execution", D, C);
        // Pisces
        c("pisces_royal_demon_rose", D); c("pisces_rose_thorns", T); c("pisces_piranha_rose", D); c("pisces_rose_garden", D); c("pisces_bloody_rose", D);
    }

    private TechniqueContracts() {}

    /** @return the expectations of a technique, or null when the table has no line for it (a test failure by itself). */
    public static Set<Expect> of(String techniqueId) {
        return CONTRACTS.get(techniqueId);
    }

    public static int size() {
        return CONTRACTS.size();
    }
}
