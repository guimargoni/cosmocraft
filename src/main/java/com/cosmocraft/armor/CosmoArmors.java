package com.cosmocraft.armor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All armors of the mod. Order here is the order shown in the roulette and in commands. */
public final class CosmoArmors {
    private static final Map<String, CosmoArmor> BY_ID = new LinkedHashMap<>();

    public static final CosmoArmor PEGASUS = register(new CosmoArmor("pegasus", ArmorTier.BRONZE, 0x6FCBFF, 0xFFFFFF,
            Constellation.builder()
                    .star(0.55f, 0.35f).star(0.85f, 0.33f).star(0.86f, 0.64f).star(0.56f, 0.66f) // great square 0-3
                    .star(0.42f, 0.73f).star(0.30f, 0.79f).star(0.12f, 0.86f) // neck and head 4-6
                    .star(0.42f, 0.24f).star(0.28f, 0.17f).star(0.16f, 0.12f) // front leg 7-9
                    .star(0.38f, 0.44f).star(0.24f, 0.47f).star(0.10f, 0.52f) // front leg 10-12
                    .path(0, 1, 2, 3, 0).path(3, 4, 5, 6).path(0, 7, 8, 9).path(0, 10, 11, 12)
                    .build(),
            List.of("pegasus_meteor", "pegasus_rush", "pegasus_comet", "pegasus_rolling_crash", "pegasus_burning_cosmo"),
            "seiya"));

    public static final CosmoArmor DRAGON = register(new CosmoArmor("dragon", ArmorTier.BRONZE, 0x2EE88A, 0x9BFFD0,
            Constellation.builder()
                    .star(0.12f, 0.88f).star(0.24f, 0.76f).star(0.36f, 0.81f).star(0.46f, 0.66f)
                    .star(0.40f, 0.50f).star(0.55f, 0.40f).star(0.70f, 0.46f).star(0.80f, 0.31f)
                    .star(0.70f, 0.18f).star(0.62f, 0.10f).star(0.76f, 0.06f).star(0.84f, 0.15f)
                    .path(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 8)
                    .build(),
            List.of("dragon_rising_dragon", "dragon_shield", "dragon_flying_dragon", "dragon_awakening", "dragon_hundred_dragons"),
            "shiryu"));

    public static final CosmoArmor CYGNUS = register(new CosmoArmor("cygnus", ArmorTier.BRONZE, 0xCFF4FF, 0x7FD8FF,
            Constellation.builder()
                    .star(0.50f, 0.07f).star(0.50f, 0.40f).star(0.50f, 0.63f).star(0.50f, 0.93f)
                    .star(0.30f, 0.36f).star(0.10f, 0.28f).star(0.70f, 0.44f).star(0.90f, 0.52f)
                    .path(0, 1, 2, 3).path(1, 4, 5).path(1, 6, 7)
                    .build(),
            List.of("cygnus_diamond_dust", "cygnus_aurora_thunder", "cygnus_ice_coffin", "cygnus_ice_hurricane", "cygnus_aurora_execution"),
            "hyoga"));

    public static final CosmoArmor ANDROMEDA = register(new CosmoArmor("andromeda", ArmorTier.BRONZE, 0xFF6FB5, 0xFFC2E0,
            Constellation.builder()
                    .star(0.12f, 0.52f).star(0.34f, 0.46f).star(0.56f, 0.40f).star(0.82f, 0.28f)
                    .star(0.40f, 0.26f).star(0.46f, 0.10f).star(0.62f, 0.60f).star(0.72f, 0.82f)
                    .path(0, 1, 2, 3).path(1, 4, 5).path(2, 6, 7)
                    .build(),
            List.of("andromeda_nebula_chain", "andromeda_rolling_defense", "andromeda_thunder_wave", "andromeda_chain_net", "andromeda_nebula_storm"),
            "shun"));

    public static final CosmoArmor PHOENIX = register(new CosmoArmor("phoenix", ArmorTier.BRONZE, 0xFF7A1A, 0xFFD23F,
            Constellation.builder()
                    .star(0.50f, 0.50f).star(0.22f, 0.36f).star(0.05f, 0.24f).star(0.78f, 0.36f).star(0.95f, 0.24f)
                    .star(0.50f, 0.27f).star(0.50f, 0.12f).star(0.38f, 0.76f).star(0.62f, 0.76f).star(0.50f, 0.93f)
                    .path(2, 1, 0, 3, 4).path(0, 5, 6).path(0, 7, 9, 8, 0)
                    .build(),
            List.of("phoenix_phoenix_wing", "phoenix_flaming_rush", "phoenix_phantom_fist", "phoenix_phoenix_flames", "phoenix_rebirth"),
            "ikki"));

    // ---------------- Silver (4.11g) ----------------

    // Lizard (Lacerta): a thin zigzag of stars, like the lizard climbing
    public static final CosmoArmor LIZARD = register(new CosmoArmor("lizard", ArmorTier.SILVER, 0x6FE0C0, 0xE8F4FF,
            Constellation.builder()
                    .star(0.50f, 0.07f).star(0.40f, 0.20f).star(0.56f, 0.33f).star(0.43f, 0.47f)
                    .star(0.60f, 0.60f).star(0.46f, 0.73f).star(0.62f, 0.85f).star(0.52f, 0.95f)
                    .path(0, 1, 2, 3, 4, 5, 6, 7)
                    .build(),
            List.of("lizard_wind_blade", "lizard_air_barrier", "lizard_agility", "lizard_marble_tripper", "lizard_marble_tornado"),
            "misty"));

    // Eagle (Aquila): bright Altair between its two neighbours, wide wings and the tail
    public static final CosmoArmor EAGLE = register(new CosmoArmor("eagle", ArmorTier.SILVER, 0xFF6A4A, 0xFFE0B0,
            Constellation.builder()
                    .star(0.50f, 0.45f).star(0.56f, 0.37f).star(0.44f, 0.53f) // Altair, Tarazed, Alshain 0-2
                    .star(0.30f, 0.30f).star(0.10f, 0.22f) // left wing 3-4
                    .star(0.70f, 0.62f).star(0.90f, 0.70f) // right wing 5-6
                    .star(0.52f, 0.74f).star(0.47f, 0.92f) // tail 7-8
                    .path(1, 0, 2).path(0, 3, 4).path(0, 5, 6).path(0, 7, 8)
                    .build(),
            List.of("eagle_claw", "eagle_toe_flash", "eagle_flight", "eagle_dive", "eagle_meteor"),
            "marin"));

    // Crow (Corvus): the little sail of four stars and the head
    public static final CosmoArmor CROW = register(new CosmoArmor("crow", ArmorTier.SILVER, 0x9A7AE8, 0x2A2238,
            Constellation.builder()
                    .star(0.26f, 0.34f).star(0.72f, 0.28f).star(0.80f, 0.70f).star(0.32f, 0.76f).star(0.12f, 0.18f)
                    .path(4, 0, 1, 2, 3, 0)
                    .build(),
            List.of("crow_black_feathers", "crow_flock", "crow_flight", "crow_black_wing_shaft", "crow_storm"),
            "jamian"));

    public static final CosmoArmor ARIES = register(new CosmoArmor("aries", ArmorTier.GOLD, 0xFFD54A, 0xD9B8FF,
            Constellation.builder()
                    .star(0.12f, 0.58f).star(0.46f, 0.40f).star(0.70f, 0.42f).star(0.88f, 0.56f)
                    .path(0, 1, 2, 3)
                    .build(),
            List.of("aries_stardust_revolution", "aries_crystal_wall", "aries_teleport", "aries_crystal_net", "aries_starlight_extinction"),
            "mu"));

    public static final CosmoArmor TAURUS = register(new CosmoArmor("taurus", ArmorTier.GOLD, 0xFFC93C, 0xFFF1B0,
            Constellation.builder()
                    .star(0.55f, 0.58f).star(0.45f, 0.63f).star(0.37f, 0.55f).star(0.28f, 0.44f).star(0.10f, 0.12f)
                    .star(0.62f, 0.48f).star(0.75f, 0.35f).star(0.90f, 0.18f).star(0.80f, 0.82f)
                    .path(1, 0, 5, 6, 7).path(1, 2, 3, 4).path(1, 8)
                    .build(),
            List.of("taurus_great_horn", "taurus_bull_stance", "taurus_bull_charge", "taurus_titans_nova", "taurus_supreme_great_horn"),
            "aldebaran"));

    public static final CosmoArmor GEMINI = register(new CosmoArmor("gemini", ArmorTier.GOLD, 0xFFDB6E, 0xB58CFF,
            Constellation.builder()
                    .star(0.30f, 0.10f).star(0.56f, 0.12f)
                    .star(0.26f, 0.36f).star(0.21f, 0.62f).star(0.15f, 0.90f)
                    .star(0.56f, 0.38f).star(0.60f, 0.63f).star(0.66f, 0.90f)
                    .path(0, 2, 3, 4).path(1, 5, 6, 7).path(2, 5).path(3, 6)
                    .build(),
            List.of("gemini_demon_emperor_fist", "gemini_labyrinth", "gemini_another_dimension", "gemini_golden_triangle", "gemini_galaxian_explosion"),
            "saga"));

    // Cancer: a faint inverted Y (Acubens, Asellus, Praesepe, Tegmine)
    public static final CosmoArmor CANCER = register(new CosmoArmor("cancer", ArmorTier.GOLD, 0x5BE0B0, 0xFFD54A,
            Constellation.builder()
                    .star(0.50f, 0.45f).star(0.48f, 0.12f).star(0.22f, 0.85f).star(0.80f, 0.80f).star(0.55f, 0.60f)
                    .path(1, 0, 4, 3).path(0, 2)
                    .build(),
            List.of("cancer_soul_fire", "cancer_dead_faces", "cancer_soul_grasp", "cancer_yomotsu_gate", "cancer_underworld_waves"),
            "deathmask"));

    // Leo: the sickle (Regulus up to Ras Elased) and the triangle of the hind (Denebola)
    public static final CosmoArmor LEO = register(new CosmoArmor("leo", ArmorTier.GOLD, 0xFFE070, 0xFFFFFF,
            Constellation.builder()
                    .star(0.30f, 0.72f).star(0.32f, 0.50f).star(0.26f, 0.32f).star(0.32f, 0.16f).star(0.42f, 0.12f)
                    .star(0.40f, 0.40f).star(0.70f, 0.42f).star(0.92f, 0.58f).star(0.72f, 0.66f)
                    .path(0, 1, 5, 2, 3, 4).path(5, 6, 7, 8, 0).path(1, 2)
                    .build(),
            List.of("leo_lightning_bolt", "leo_lions_heart", "leo_lightning_fang", "leo_lightning_plasma", "leo_photon_burst"),
            "aiolia"));

    // Virgo: the long figure from Zavijava through Porrima to Spica and Vindemiatrix
    public static final CosmoArmor VIRGO = register(new CosmoArmor("virgo", ArmorTier.GOLD, 0xFFF4C0, 0xF7D664,
            Constellation.builder()
                    .star(0.10f, 0.30f).star(0.26f, 0.38f).star(0.42f, 0.44f).star(0.55f, 0.30f).star(0.62f, 0.12f)
                    .star(0.60f, 0.62f).star(0.48f, 0.88f).star(0.78f, 0.56f).star(0.92f, 0.70f)
                    .path(0, 1, 2, 3, 4).path(2, 5, 6).path(5, 7, 8)
                    .build(),
            List.of("virgo_demon_subjugation", "virgo_khan", "virgo_six_paths", "virgo_spirit_assault", "virgo_treasure_of_heaven"),
            "shaka"));

    // Libra: the scales (Zubenelgenubi, Zubeneschamali, Brachium, Zubenelhakrabi)
    public static final CosmoArmor LIBRA = register(new CosmoArmor("libra", ArmorTier.GOLD, 0xFFE08A, 0x5BD08A,
            Constellation.builder()
                    .star(0.52f, 0.10f).star(0.28f, 0.36f).star(0.74f, 0.40f).star(0.40f, 0.68f).star(0.20f, 0.86f).star(0.80f, 0.72f)
                    .path(1, 0, 2, 1).path(1, 3, 4).path(2, 5)
                    .build(),
            List.of("libra_twin_swords", "libra_shield", "libra_trident", "libra_tri_staff", "libra_rozan_hundred_dragons"),
            "dohko"));

    // Scorpio: the head, Antares in the heart, the long curved tail to Shaula
    public static final CosmoArmor SCORPIO = register(new CosmoArmor("scorpio", ArmorTier.GOLD, 0xFF3A4A, 0xFFD54A,
            Constellation.builder()
                    .star(0.18f, 0.10f).star(0.12f, 0.22f).star(0.22f, 0.30f).star(0.32f, 0.34f).star(0.40f, 0.44f).star(0.46f, 0.58f)
                    .star(0.48f, 0.74f).star(0.58f, 0.86f).star(0.74f, 0.90f).star(0.86f, 0.82f).star(0.88f, 0.68f)
                    .path(0, 3).path(1, 3).path(2, 3).path(3, 4, 5, 6, 7, 8, 9, 10)
                    .build(),
            List.of("scorpio_scarlet_needle", "scorpio_restriction", "scorpio_stinger_dash", "scorpio_fourteen_needles", "scorpio_antares"),
            "milo"));

    // Sagittarius: the teapot with the bow and the arrow
    public static final CosmoArmor SAGITTARIUS = register(new CosmoArmor("sagittarius", ArmorTier.GOLD, 0xFFC84A, 0xFFFFFF,
            Constellation.builder()
                    .star(0.30f, 0.60f).star(0.42f, 0.70f).star(0.58f, 0.66f).star(0.66f, 0.50f).star(0.52f, 0.38f).star(0.40f, 0.46f)
                    .star(0.48f, 0.20f).star(0.20f, 0.40f).star(0.80f, 0.30f)
                    .path(0, 1, 2, 3, 4, 5, 0).path(4, 6).path(5, 7).path(3, 8)
                    .build(),
            List.of("sagittarius_golden_arrow", "sagittarius_wings", "sagittarius_atomic_thunderbolt", "sagittarius_arrow_rain", "sagittarius_arrow_of_justice"),
            "aiolos"));

    // Capricorn: the sea-goat (Algedi, Dabih, Nashira, Deneb Algedi)
    public static final CosmoArmor CAPRICORN = register(new CosmoArmor("capricorn", ArmorTier.GOLD, 0xE8F4FF, 0xFFD54A,
            Constellation.builder()
                    .star(0.12f, 0.20f).star(0.20f, 0.32f).star(0.42f, 0.78f).star(0.58f, 0.80f).star(0.86f, 0.30f).star(0.70f, 0.40f).star(0.48f, 0.42f)
                    .path(0, 1, 2, 3, 4, 5, 6, 1)
                    .build(),
            List.of("capricorn_excalibur", "capricorn_jumping_stone", "capricorn_sacred_sword", "capricorn_cross_cut", "capricorn_holy_excalibur"),
            "shura"));

    // Aquarius: the water bearer and the jar with the flowing stream
    public static final CosmoArmor AQUARIUS = register(new CosmoArmor("aquarius", ArmorTier.GOLD, 0x9FE8FF, 0xFFD54A,
            Constellation.builder()
                    .star(0.20f, 0.20f).star(0.38f, 0.28f).star(0.52f, 0.22f).star(0.60f, 0.36f).star(0.48f, 0.50f).star(0.62f, 0.66f)
                    .star(0.40f, 0.78f).star(0.80f, 0.74f).star(0.90f, 0.88f)
                    .path(0, 1, 2, 3, 4, 5, 6).path(5, 7, 8)
                    .build(),
            List.of("aquarius_diamond_dust", "aquarius_freezing_coffin", "aquarius_cold_tornado", "aquarius_ice_ring", "aquarius_aurora_execution"),
            "camus"));

    // Pisces: two fishes tied by a long cord (the circlet and the knot of Alrescha)
    public static final CosmoArmor PISCES = register(new CosmoArmor("pisces", ArmorTier.GOLD, 0xFF6FA0, 0xFFD54A,
            Constellation.builder()
                    .star(0.10f, 0.62f).star(0.16f, 0.52f).star(0.24f, 0.58f).star(0.20f, 0.68f).star(0.46f, 0.74f).star(0.72f, 0.86f)
                    .star(0.78f, 0.60f).star(0.74f, 0.36f).star(0.68f, 0.14f)
                    .path(0, 1, 2, 3, 0).path(2, 4, 5, 6, 7, 8)
                    .build(),
            List.of("pisces_royal_demon_rose", "pisces_rose_thorns", "pisces_piranha_rose", "pisces_rose_garden", "pisces_bloody_rose"),
            "aphrodite"));

    private CosmoArmors() {}

    private static CosmoArmor register(CosmoArmor armor) {
        BY_ID.put(armor.id(), armor);
        return armor;
    }

    /** @return the armor with this id, or {@code null} for an empty or unknown id. */
    public static CosmoArmor get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<CosmoArmor> all() {
        return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
    }

    public static List<CosmoArmor> ofTier(ArmorTier tier) {
        return BY_ID.values().stream().filter(a -> a.tier() == tier).toList();
    }
}
