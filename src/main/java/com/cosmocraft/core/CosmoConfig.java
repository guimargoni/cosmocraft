package com.cosmocraft.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.cosmocraft.armor.ArmorTier;
import com.cosmocraft.technique.TechniqueStats;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config with every balancing number of the mod. NeoForge syncs SERVER configs to clients,
 * so screens can show the same costs and cooldowns the server uses.
 */
public final class CosmoConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // ---- Cosmo ----
    public static final ModConfigSpec.DoubleValue COSMO_BASE_MAX;
    public static final ModConfigSpec.DoubleValue COSMO_MAX_PER_POINT;
    public static final ModConfigSpec.DoubleValue COSMO_BASE_REGEN;
    public static final ModConfigSpec.DoubleValue COSMO_REGEN_PER_POINT;
    public static final ModConfigSpec.DoubleValue COSMO_IDLE_REGEN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue COSMO_REGEN_WITHOUT_ARMOR;

    // ---- Stamina (Fôlego) ----
    public static final ModConfigSpec.DoubleValue STAMINA_MAX;
    public static final ModConfigSpec.DoubleValue STAMINA_REGEN;
    public static final ModConfigSpec.DoubleValue STAMINA_REGEN_DELAY;
    public static final ModConfigSpec.DoubleValue DASH_COST;
    public static final ModConfigSpec.DoubleValue DASH_STRENGTH;
    public static final ModConfigSpec.DoubleValue COSMO_JUMP_COST;
    public static final ModConfigSpec.DoubleValue COSMO_JUMP_STRENGTH;

    // ---- Leveling ----
    public static final ModConfigSpec.IntValue MAX_LEVEL;
    public static final ModConfigSpec.IntValue POINTS_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue XP_BASE;
    public static final ModConfigSpec.DoubleValue XP_EXPONENT;
    public static final ModConfigSpec.DoubleValue XP_PER_MOB_HEALTH;
    public static final ModConfigSpec.DoubleValue XP_MOD_MOB_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue XP_BOSS_MULTIPLIER;
    public static final ModConfigSpec.IntValue XP_MIN_PER_KILL;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> MOB_REGIONS;
    public static final ModConfigSpec.IntValue MOB_LEVEL_OTHER_DIMENSIONS;
    public static final ModConfigSpec.DoubleValue MOB_HEALTH_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue MOB_DAMAGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue MOB_XP_PER_LEVEL;
    public static final ModConfigSpec.IntValue DUNGEON_TIER1_LEVEL;
    public static final ModConfigSpec.BooleanValue XP_AS_POTIONS;
    public static final ModConfigSpec.IntValue[] XP_POTION_VALUES = new ModConfigSpec.IntValue[4];

    // ---- Attributes ----
    public static final ModConfigSpec.IntValue MAX_POINTS_PER_ATTRIBUTE;
    public static final ModConfigSpec.DoubleValue HEALTH_PER_POINT;
    public static final ModConfigSpec.DoubleValue STRENGTH_PER_POINT;
    public static final ModConfigSpec.DoubleValue DEFENSE_PER_POINT;
    public static final ModConfigSpec.DoubleValue SPEED_PER_POINT;
    public static final ModConfigSpec.DoubleValue COSMO_DAMAGE_PER_POINT;
    public static final ModConfigSpec.DoubleValue COSMO_RESIST_PER_POINT;
    public static final ModConfigSpec.DoubleValue COSMO_RESIST_CAP;

    // ---- Armor tier bonuses ----
    public static final Map<ArmorTier, TierBonus> TIER_BONUS = new HashMap<>();

    public record TierBonus(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue defense,
                            ModConfigSpec.DoubleValue strength, ModConfigSpec.DoubleValue cosmo,
                            ModConfigSpec.DoubleValue speed, ModConfigSpec.DoubleValue cosmoDamage) {}

    // ---- Techniques ----
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> UNLOCK_LEVELS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> MASTERY_USES;
    public static final ModConfigSpec.DoubleValue MASTERY_DAMAGE_BONUS;
    public static final ModConfigSpec.DoubleValue MASTERY_COOLDOWN_REDUCTION;
    public static final ModConfigSpec.DoubleValue TECHNIQUE_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue TECHNIQUE_COOLDOWN_MULTIPLIER;
    public static final Map<String, TechniqueValues> TECHNIQUES = new HashMap<>();

    public record TechniqueValues(ModConfigSpec.DoubleValue cost, ModConfigSpec.DoubleValue cooldown,
                                  ModConfigSpec.DoubleValue damage) {}

    // ---- Roulette ----
    public static final ModConfigSpec.IntValue ROULETTE_BRONZE_WEIGHT;
    public static final ModConfigSpec.IntValue ROULETTE_SILVER_WEIGHT;
    public static final ModConfigSpec.IntValue ROULETTE_GOLD_WEIGHT;
    public static final ModConfigSpec.IntValue PITY_REROLLS;
    public static final ModConfigSpec.BooleanValue ANNOUNCE_GOLD;

    // ---- World and effects ----
    public static final ModConfigSpec.BooleanValue SPAWN_MASTER_ON_FIRST_JOIN;
    public static final ModConfigSpec.IntValue SANCTUARY_DISTANCE;
    public static final ModConfigSpec.IntValue FAST_TRAVEL_COOLDOWN;
    public static final ModConfigSpec.IntValue TRAVEL_PROTECTION;
    public static final ModConfigSpec.DoubleValue MOB_DAY_CHANCE;
    public static final ModConfigSpec.DoubleValue MOB_NIGHT_CHANCE;
    public static final ModConfigSpec.IntValue SAFE_ZONE_RADIUS;
    public static final ModConfigSpec.IntValue COLLECTION_SWAP_RADIUS;
    public static final ModConfigSpec.IntValue ENCOUNTER_INTERVAL, ENCOUNTER_MAX_NEARBY, ENCOUNTER_MIN_DISTANCE, ENCOUNTER_MAX_DISTANCE;

    // ---- Market ----
    public static final ModConfigSpec.IntValue MARKET_HOURS, MARKET_MAX_LISTINGS, MARKET_MAX_PRICE;
    public static final ModConfigSpec.DoubleValue MARKET_FEE;

    // ---- Orders and PvP ----
    public static final ModConfigSpec.IntValue ORDER_CREATE_COST, ORDER_MAX_MEMBERS, PVP_MIN_SECONDS, PVP_COMBAT_SECONDS, DUEL_MAX_SECONDS, DUEL_MAX_DISTANCE;
    public static final ModConfigSpec.BooleanValue PVP_OPEN_WORLD;
    public static final ModConfigSpec.DoubleValue PVP_XP_SHARE;

    // ---- World boss ----
    public static final ModConfigSpec.BooleanValue WORLD_BOSS_ENABLED;
    public static final ModConfigSpec.IntValue WORLD_BOSS_INTERVAL, WORLD_BOSS_DURATION, WORLD_BOSS_XP, WORLD_BOSS_DRACMAS;
    public static final ModConfigSpec.DoubleValue WORLD_BOSS_HEALTH, WORLD_BOSS_HEALTH_PER_PLAYER, WORLD_BOSS_DAMAGE, WORLD_BOSS_DESTINY_CHANCE;
    public static final ModConfigSpec.DoubleValue ENCOUNTER_DAY_CHANCE, ENCOUNTER_NIGHT_CHANCE;

    // ---- Economy ----
    public static final ModConfigSpec.DoubleValue DRACMAS_MOD_MOB;
    public static final ModConfigSpec.DoubleValue DRACMAS_VANILLA_MOB;
    public static final Map<String, ShopValues> SHOP_PRICES = new HashMap<>();

    public record ShopValues(ModConfigSpec.IntValue buy, ModConfigSpec.IntValue sell) {}

    // ---- Dungeons ----
    public static final ModConfigSpec.IntValue DUNGEON_BOSS_HEALTH;
    public static final ModConfigSpec.DoubleValue DUNGEON_BOSS_HEALTH_PER_PLAYER;
    public static final ModConfigSpec.IntValue DUNGEON_KEY_FRAGMENTS;
    public static final ModConfigSpec.IntValue[] DUNGEON_LEVEL_BONUS = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.DoubleValue[] DUNGEON_BOSS_HEALTH_MULT = new ModConfigSpec.DoubleValue[3];
    public static final ModConfigSpec.DoubleValue[] DUNGEON_BOSS_DAMAGE_MULT = new ModConfigSpec.DoubleValue[3];
    public static final ModConfigSpec.DoubleValue[] DUNGEON_REWARD_MULT = new ModConfigSpec.DoubleValue[3];
    public static final ModConfigSpec.DoubleValue[] DUNGEON_DESTINY_CHANCE = new ModConfigSpec.DoubleValue[3];
    public static final ModConfigSpec.IntValue[] DUNGEON_RECOMMENDED_LEVEL = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.IntValue BLESSING_DEATHS;
    public static final ModConfigSpec.IntValue HOUSES_LEVEL, HOUSES_FLAME_SECONDS, HOUSES_TWIN_SECONDS, SEVENTH_SECONDS, SEVENTH_COOLDOWN;
    public static final ModConfigSpec.IntValue[] HOUSES_RECOMMENDED_LEVEL = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.DoubleValue[] HOUSES_BOSS_HEALTH = new ModConfigSpec.DoubleValue[13];
    public static final ModConfigSpec.DoubleValue HOUSES_CLOTH_CHANCE, HOUSES_REWARD, HOUSES_FULL_CLIMB_CLOTH, HOUSES_ARROW_DAMAGE;
    public static final ModConfigSpec.IntValue HOUSES_LIBRA_SECONDS;
    public static final ModConfigSpec.IntValue RUINS_LEVEL;
    public static final ModConfigSpec.IntValue[] RUINS_RECOMMENDED_LEVEL = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.DoubleValue RUINS_REWARD;
    public static final ModConfigSpec.DoubleValue RUINS_LIZARD_CHANCE;
    public static final ModConfigSpec.DoubleValue SAFE_FALL_EXTRA;
    public static final ModConfigSpec.IntValue AURA_LEVEL, BURST_LEVEL, BURST_COOLDOWN;
    public static final ModConfigSpec.DoubleValue AURA_DRAIN, AURA_ARMOR, AURA_HEAL, BURST_COST, BURST_RADIUS, BURST_DAMAGE, BURST_ALLY_COSMO;
    public static final ModConfigSpec.IntValue ACT1_COLOSSEUM_X, ACT1_COLOSSEUM_Z, ACT1_CAMP_X, ACT1_CAMP_Z;
    public static final ModConfigSpec.DoubleValue ACT1_LEADER_HEALTH, ACT1_LEADER_DAMAGE;
    public static final ModConfigSpec.IntValue ACT1_THEFT_LEVEL, ACT1_THEFT_AT_ONCE;
    public static final ModConfigSpec.DoubleValue ACT1_THEFT_DAMAGE;
    public static final ModConfigSpec.IntValue ACT1_CAMP_GUARDS, ACT1_CAMP_GUARD_LEVEL, ACT1_LEADER_ESCORTS, ACT1_ESCORT_LEVEL;
    public static final ModConfigSpec.DoubleValue ACT1_CAMP_DAMAGE;
    public static final ModConfigSpec.IntValue FEATHER_SECONDS, FEATHER_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue ACT2_OUTPOST_X, ACT2_OUTPOST_Z, ACT2_CLIFF_X, ACT2_CLIFF_Z, ACT2_SOLDIER_LEVEL;
    public static final ModConfigSpec.DoubleValue ACT2_DUEL_HEALTH, ACT2_DUEL_DAMAGE;
    public static final ModConfigSpec.DoubleValue BLESSING_BONUS;
    public static final ModConfigSpec.IntValue[] DUNGEON_GRADE_SECONDS = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.IntValue[] DUNGEON_GRADE_DRACMAS = new ModConfigSpec.IntValue[5];

    // ---- Universal movements ----
    public static final ModConfigSpec.IntValue DODGE_LEVEL;
    public static final ModConfigSpec.IntValue GUARD_LEVEL;
    public static final ModConfigSpec.IntValue COUNTER_LEVEL;
    public static final ModConfigSpec.IntValue WALL_RUN_LEVEL;
    public static final ModConfigSpec.IntValue LANDING_LEVEL;
    public static final ModConfigSpec.IntValue DODGE_TICKS;
    public static final ModConfigSpec.DoubleValue PERFECT_DODGE_COSMO;
    public static final ModConfigSpec.DoubleValue GUARD_REDUCTION;
    public static final ModConfigSpec.DoubleValue GUARD_STAMINA_PER_DAMAGE;
    public static final ModConfigSpec.IntValue PERFECT_GUARD_TICKS;
    public static final ModConfigSpec.DoubleValue WALL_RUN_COST;
    public static final ModConfigSpec.DoubleValue LANDING_COST;
    public static final ModConfigSpec.DoubleValue LANDING_DAMAGE;
    public static final ModConfigSpec.BooleanValue ULTIMATE_SLOW_MOTION;
    public static final ModConfigSpec.DoubleValue SLOW_MOTION_TICK_RATE;
    public static final ModConfigSpec.IntValue SLOW_MOTION_TICKS;
    public static final ModConfigSpec.IntValue HIT_STOP_TICKS;

    public static final ModConfigSpec SPEC;

    static {
        B.comment("Cosmo bar: spent by techniques").push("cosmo");
        COSMO_BASE_MAX = B.defineInRange("baseMax", 100.0, 1, 100000);
        COSMO_MAX_PER_POINT = B.comment("Max Cosmo gained per point in the Max Cosmo attribute").defineInRange("maxPerPoint", 12.0, 0, 10000);
        COSMO_BASE_REGEN = B.comment("Cosmo per second").defineInRange("baseRegen", 3.0, 0, 10000);
        COSMO_REGEN_PER_POINT = B.defineInRange("regenPerPoint", 0.6, 0, 10000);
        COSMO_IDLE_REGEN_MULTIPLIER = B.comment("Regen multiplier while standing still").defineInRange("idleRegenMultiplier", 2.0, 1, 100);
        COSMO_REGEN_WITHOUT_ARMOR = B.comment("Regen multiplier without the armor equipped").defineInRange("regenWithoutArmor", 0.5, 0, 10);
        B.pop();

        B.comment("Stamina (Fôlego): spent by dash and Cosmo jump").push("stamina");
        STAMINA_MAX = B.defineInRange("max", 100.0, 1, 10000);
        STAMINA_REGEN = B.comment("Stamina per second").defineInRange("regen", 35.0, 0, 10000);
        STAMINA_REGEN_DELAY = B.comment("Seconds without regen after spending stamina").defineInRange("regenDelay", 0.6, 0, 60);
        DASH_COST = B.defineInRange("dashCost", 30.0, 0, 10000);
        DASH_STRENGTH = B.defineInRange("dashStrength", 1.5, 0, 10);
        COSMO_JUMP_COST = B.defineInRange("cosmoJumpCost", 25.0, 0, 10000);
        COSMO_JUMP_STRENGTH = B.defineInRange("cosmoJumpStrength", 0.72, 0, 10);
        B.pop();

        B.comment("Levels and experience").push("leveling");
        MAX_LEVEL = B.comment("Level cap. Rises with each saga: 50 up to the 12 Houses, 65 Asgard, 80 Poseidon, 100 Hades").defineInRange("maxLevel", 50, 1, 10000);
        POINTS_PER_LEVEL = B.defineInRange("pointsPerLevel", 3, 0, 1000);
        XP_BASE = B.comment("XP to go from level n to n+1 = base * n^exponent").defineInRange("xpBase", 40.0, 1, 1e9);
        XP_EXPONENT = B.defineInRange("xpExponent", 1.5, 0, 5);
        XP_PER_MOB_HEALTH = B.comment("XP per point of max health of a killed vanilla mob").defineInRange("xpPerMobHealth", 0.6, 0, 1000);
        XP_MOD_MOB_MULTIPLIER = B.comment("Multiplier for Cosmocraft mobs").defineInRange("modMobMultiplier", 3.0, 0, 1000);
        XP_BOSS_MULTIPLIER = B.comment("Multiplier for bosses").defineInRange("bossMultiplier", 10.0, 0, 1000);
        XP_MIN_PER_KILL = B.defineInRange("minXpPerKill", 1, 0, 100000);
        XP_AS_POTIONS = B.comment("Killed mobs drop experience potions instead of giving XP directly (like Black Clover Republic)").define("xpAsPotions", true);
        String[] potionNames = {"minor", "common", "greater", "supreme"};
        int[] potionXp = {10, 50, 200, 1000};
        for (int i = 0; i < 4; i++) {
            XP_POTION_VALUES[i] = B.comment("XP of one " + potionNames[i] + " experience potion").defineInRange("xpPotion_" + potionNames[i], potionXp[i], 1, 10_000_000);
        }
        B.pop();

        B.comment("Monster levels by region (rings around the spawn, one per arc)").push("mobLevels");
        MOB_REGIONS = B.comment("minDistance,maxDistance,minLevel,maxLevel - beyond the last ring monsters have the highest level")
                .defineListAllowEmpty("regions", java.util.List.of("0,350,1,8", "350,940,6,15", "940,1400,15,28", "1400,2400,28,50"),
                        () -> "0,100,1,5", o -> o instanceof String s && s.split(",").length == 4);
        MOB_LEVEL_OTHER_DIMENSIONS = B.comment("Level of monsters in the Nether, the End and other dimensions").defineInRange("otherDimensions", 25, 1, 1000);
        MOB_HEALTH_PER_LEVEL = B.comment("Extra health per level above 1 (0.08 = +8%)").defineInRange("healthPerLevel", 0.08, 0, 10);
        MOB_DAMAGE_PER_LEVEL = B.comment("Extra damage per level above 1").defineInRange("damagePerLevel", 0.05, 0, 10);
        MOB_XP_PER_LEVEL = B.comment("Extra XP per level above 1").defineInRange("xpPerLevel", 0.10, 0, 10);
        DUNGEON_TIER1_LEVEL = B.comment("Level of the monsters of the Death Queen Island").defineInRange("dungeonTier1", 10, 1, 1000);
        B.pop();

        B.comment("Attributes bought with points").push("attributes");
        MAX_POINTS_PER_ATTRIBUTE = B.defineInRange("maxPointsPerAttribute", 50, 1, 10000);
        HEALTH_PER_POINT = B.comment("Max health per point (2 = one heart)").defineInRange("healthPerPoint", 1.0, 0, 100);
        STRENGTH_PER_POINT = B.comment("Melee damage per point").defineInRange("strengthPerPoint", 0.25, 0, 100);
        DEFENSE_PER_POINT = B.comment("Armor points per point").defineInRange("defensePerPoint", 0.4, 0, 100);
        SPEED_PER_POINT = B.comment("Movement speed fraction per point (0.006 = +0.6%)").defineInRange("speedPerPoint", 0.006, 0, 1);
        COSMO_DAMAGE_PER_POINT = B.comment("Technique damage fraction per point").defineInRange("cosmoDamagePerPoint", 0.03, 0, 10);
        COSMO_RESIST_PER_POINT = B.comment("Technique damage reduction fraction per point").defineInRange("cosmoResistPerPoint", 0.015, 0, 1);
        COSMO_RESIST_CAP = B.defineInRange("cosmoResistCap", 0.6, 0, 1);
        B.pop();

        B.comment("Bonus given by the equipped armor, by tier").push("armorTiers");
        tier(ArmorTier.BRONZE, 4, 3, 1, 20, 0.02, 0.0);
        tier(ArmorTier.SILVER, 8, 6, 2.5, 60, 0.04, 0.25);
        tier(ArmorTier.GOLD, 14, 10, 5, 140, 0.07, 0.5);
        B.pop();

        B.comment("Techniques").push("techniques");
        UNLOCK_LEVELS = B.comment("Level at which T1..T5 of every armor unlock for free").defineList("unlockLevels", List.of(1, 5, 10, 15, 25), () -> 1, o -> o instanceof Integer i && i >= 1);
        MASTERY_USES = B.comment("Total uses needed for mastery levels 2..5").defineList("masteryUses", List.of(15, 50, 120, 250), () -> 0, o -> o instanceof Integer i && i >= 0);
        MASTERY_DAMAGE_BONUS = B.comment("Damage bonus per mastery level above 1").defineInRange("masteryDamageBonus", 0.06, 0, 10);
        MASTERY_COOLDOWN_REDUCTION = B.comment("Cooldown reduction per mastery level above 1").defineInRange("masteryCooldownReduction", 0.04, 0, 0.2);
        TECHNIQUE_DAMAGE_MULTIPLIER = B.comment("Global multiplier for all technique damage").defineInRange("damageMultiplier", 1.0, 0, 100);
        TECHNIQUE_COOLDOWN_MULTIPLIER = B.comment("Global multiplier for all cooldowns").defineInRange("cooldownMultiplier", 1.0, 0, 100);
        TechniqueStats.DEFAULTS.forEach((id, d) -> {
            B.push(id);
            TECHNIQUES.put(id, new TechniqueValues(
                    B.defineInRange("cost", d.cost(), 0, 100000),
                    B.comment("Seconds").defineInRange("cooldown", d.cooldown(), 0, 100000),
                    B.defineInRange("damage", d.damage(), 0, 100000)));
            B.pop();
        });
        B.pop();

        B.comment("Armor roulette (gacha). Weights of tiers that have no armor yet are ignored").push("roulette");
        ROULETTE_BRONZE_WEIGHT = B.defineInRange("bronzeWeight", 70, 0, 100000);
        ROULETTE_SILVER_WEIGHT = B.defineInRange("silverWeight", 25, 0, 100000);
        ROULETTE_GOLD_WEIGHT = B.defineInRange("goldWeight", 5, 0, 100000);
        PITY_REROLLS = B.comment("Rerolls without Gold before the next one is a guaranteed Gold (0 = off)").defineInRange("pityRerolls", 10, 0, 1000);
        ANNOUNCE_GOLD = B.comment("Announce Gold armors in chat with a light beam").define("announceGold", true);
        B.pop();

        B.push("world");
        SPAWN_MASTER_ON_FIRST_JOIN = B.comment("Place the prologue (guide, Athena statues, Grand Master) in new worlds and start the campaign")
                .define("prologue", true);
        SANCTUARY_DISTANCE = B.comment("Blocks between the spawn and the Sanctuary statue").defineInRange("sanctuaryDistance", 220, 16, 10000);
        FAST_TRAVEL_COOLDOWN = B.comment("Seconds between fast travels").defineInRange("fastTravelCooldown", 20, 0, 3600);
        TRAVEL_PROTECTION = B.comment("Seconds a player cannot be hurt after a long trip (statue, dungeon), while the loading screen is shown").defineInRange("travelProtection", 6, 0, 60);
        MOB_DAY_CHANCE = B.comment("Chance that a natural spawn attempt of a Cosmocraft monster succeeds during the day (kept low on purpose)")
                .defineInRange("mobDaySpawnChance", 0.25, 0, 1);
        MOB_NIGHT_CHANCE = B.comment("Same, at night").defineInRange("mobNightSpawnChance", 0.6, 0, 1);
        SAFE_ZONE_RADIUS = B.comment("No monster spawns this close to an Athena statue (the hub is safe)").defineInRange("safeZoneRadius", 48, 0, 1000);
        COLLECTION_SWAP_RADIUS = B.comment("Blocks around the Sanctuary plaza where a cloth of the collection (album) can be worn without a Destiny Stone").defineInRange("collectionSwapRadius", 64, 8, 512);
        ENCOUNTER_INTERVAL = B.comment("Encounters: every this many seconds the game may send a small group of Cosmocraft monsters near each player (in the overworld, day and night, never near the Athena statues)")
                .defineInRange("encounterInterval", 25, 5, 3600);
        ENCOUNTER_DAY_CHANCE = B.comment("Chance of an encounter at each check during the day").defineInRange("encounterDayChance", 0.45, 0, 1);
        ENCOUNTER_NIGHT_CHANCE = B.comment("Same, at night").defineInRange("encounterNightChance", 0.7, 0, 1);
        ENCOUNTER_MAX_NEARBY = B.comment("No encounter while this many Cosmocraft monsters are already around the player").defineInRange("encounterMaxNearby", 4, 0, 100);
        ENCOUNTER_MIN_DISTANCE = B.comment("Closest distance (blocks) from the player where an encounter appears").defineInRange("encounterMinDistance", 18, 8, 200);
        ENCOUNTER_MAX_DISTANCE = B.comment("Farthest distance (blocks)").defineInRange("encounterMaxDistance", 30, 8, 200);
        B.pop();

        B.comment("Player Market").push("market");
        MARKET_FEE = B.comment("Fee taken from every sale (0.05 = 5%), it leaves the economy").defineInRange("fee", 0.05, 0, 1);
        MARKET_HOURS = B.comment("Hours a listing stays up before it goes back to the seller's mailbox").defineInRange("listingHours", 48, 1, 24 * 30);
        MARKET_MAX_LISTINGS = B.comment("Listings each player can have at once").defineInRange("maxListings", 10, 1, 1000);
        MARKET_MAX_PRICE = B.comment("Highest price of a listing").defineInRange("maxPrice", 100000000, 1, Integer.MAX_VALUE);
        B.pop();

        B.comment("Orders (guilds) and PvP").push("social");
        ORDER_CREATE_COST = B.comment("Dracmas to found an Order").defineInRange("orderCreateCost", 500, 0, 100000000);
        ORDER_MAX_MEMBERS = B.comment("Members an Order can have").defineInRange("orderMaxMembers", 20, 2, 1000);
        PVP_OPEN_WORLD = B.comment("Allow PvP in the open world between players who both turned on their PvP mode (/pvp). Duels work anyway")
                .define("openWorldPvp", true);
        PVP_MIN_SECONDS = B.comment("Seconds the PvP mode stays on before it can be turned off").defineInRange("pvpMinSeconds", 60, 0, 3600);
        PVP_COMBAT_SECONDS = B.comment("Seconds after the last hit between players before the PvP mode can be turned off").defineInRange("pvpCombatSeconds", 15, 0, 600);
        PVP_XP_SHARE = B.comment("Part of the XP of the next level the loser gives to the winner in open-world PvP (0.03 = 3%)").defineInRange("pvpXpShare", 0.03, 0, 1);
        DUEL_MAX_SECONDS = B.comment("A duel ends in a draw after this many seconds").defineInRange("duelMaxSeconds", 300, 10, 3600);
        DUEL_MAX_DISTANCE = B.comment("A duel ends in a draw when the two are this far apart (blocks)").defineInRange("duelMaxDistance", 48, 8, 1000);
        B.pop();

        B.comment("World boss: Isaak, Marina General of the Kraken, comes out near a player every so often").push("worldBoss");
        WORLD_BOSS_ENABLED = B.define("enabled", true);
        WORLD_BOSS_INTERVAL = B.comment("Minutes between appearances").defineInRange("intervalMinutes", 30, 1, 1440);
        WORLD_BOSS_DURATION = B.comment("Minutes before he goes back to the sea if nobody beats him").defineInRange("durationMinutes", 10, 1, 120);
        WORLD_BOSS_HEALTH = B.comment("Multiplier of his health (900 for one player)").defineInRange("healthMultiplier", 1.0, 0.1, 100);
        WORLD_BOSS_HEALTH_PER_PLAYER = B.comment("Extra health for each other player near him when he appears (0.6 = +60%)").defineInRange("healthPerPlayer", 0.6, 0, 10);
        WORLD_BOSS_DAMAGE = B.comment("Multiplier of his damage").defineInRange("damageMultiplier", 1.0, 0.1, 100);
        WORLD_BOSS_XP = B.comment("XP for each player who hurt him").defineInRange("xpReward", 3000, 0, 10000000);
        WORLD_BOSS_DRACMAS = B.comment("Dracmas for each player who hurt him").defineInRange("dracmasReward", 400, 0, 10000000);
        WORLD_BOSS_DESTINY_CHANCE = B.comment("Chance of a Destiny Stone for each player who hurt him").defineInRange("destinyChance", 0.25, 0, 1);
        B.pop();

        B.comment("Universal movements: level needed and numbers").push("movements");
        DODGE_LEVEL = B.comment("Dash becomes a dodge (invulnerable start)").defineInRange("dodgeLevel", 5, 1, 1000);
        GUARD_LEVEL = B.comment("Hold right click with an empty hand").defineInRange("guardLevel", 10, 1, 1000);
        COUNTER_LEVEL = B.comment("Guard right before a hit stuns the attacker").defineInRange("counterLevel", 12, 1, 1000);
        WALL_RUN_LEVEL = B.defineInRange("wallRunLevel", 15, 1, 1000);
        LANDING_LEVEL = B.comment("Sneak in the air").defineInRange("landingLevel", 20, 1, 1000);
        DODGE_TICKS = B.defineInRange("dodgeTicks", 6, 0, 40);
        PERFECT_DODGE_COSMO = B.defineInRange("perfectDodgeCosmo", 12.0, 0, 1000);
        GUARD_REDUCTION = B.comment("Fraction of damage blocked by the guard").defineInRange("guardReduction", 0.6, 0, 1);
        GUARD_STAMINA_PER_DAMAGE = B.defineInRange("guardStaminaPerDamage", 3.0, 0, 100);
        PERFECT_GUARD_TICKS = B.defineInRange("perfectGuardTicks", 6, 0, 40);
        WALL_RUN_COST = B.comment("Stamina per second").defineInRange("wallRunCost", 30.0, 0, 1000);
        LANDING_COST = B.defineInRange("landingCost", 20.0, 0, 1000);
        LANDING_DAMAGE = B.defineInRange("landingDamage", 6.0, 0, 1000);
        B.pop();

        B.comment("Dungeons (Death Queen Island)").push("dungeons");
        DUNGEON_BOSS_HEALTH = B.comment("Health of the Leader of the Black Knights for one player").defineInRange("bossHealth", 260, 10, 100000);
        DUNGEON_BOSS_HEALTH_PER_PLAYER = B.comment("Extra boss health for each extra player (0.6 = +60%)").defineInRange("bossHealthPerPlayer", 0.6, 0, 10);
        DUNGEON_KEY_FRAGMENTS = B.comment("Star Fragments the altar accepts instead of the key").defineInRange("keyFragments", 9, 1, 64);
        String[] modes = {"normal", "hard", "nightmare"};
        int[] levelBonus = {0, 8, 16};
        double[] bossHealth = {1.0, 1.7, 2.6};
        double[] bossDamage = {1.0, 1.4, 1.9};
        double[] reward = {1.0, 1.6, 2.5};
        double[] destiny = {0.25, 0.4, 0.6};
        int[] recommended = {12, 22, 32};
        for (int i = 0; i < 3; i++) {
            B.comment("Mode " + modes[i]).push(modes[i]);
            DUNGEON_LEVEL_BONUS[i] = B.comment("Levels added to the monsters of the waves").defineInRange("levelBonus", levelBonus[i], 0, 1000);
            DUNGEON_BOSS_HEALTH_MULT[i] = B.comment("Boss health multiplier").defineInRange("bossHealth", bossHealth[i], 0.1, 100);
            DUNGEON_BOSS_DAMAGE_MULT[i] = B.comment("Boss damage multiplier").defineInRange("bossDamage", bossDamage[i], 0.1, 100);
            DUNGEON_REWARD_MULT[i] = B.comment("Dracmas and XP multiplier of the grade reward").defineInRange("reward", reward[i], 0, 100);
            DUNGEON_DESTINY_CHANCE[i] = B.comment("Chance of a Destiny Stone from the boss").defineInRange("destinyChance", destiny[i], 0, 1);
            DUNGEON_RECOMMENDED_LEVEL[i] = B.comment("Recommended level shown at the altar").defineInRange("recommendedLevel", recommended[i], 1, 1000);
            B.pop();
        }
        RUINS_LEVEL = B.comment("Level of the monsters of the Silver Ruins (Normal)").defineInRange("ruinsLevel", 18, 1, 1000);
        int[] ruinsRec = {22, 32, 42};
        String[] ruinsModes = {"Normal", "Hard", "Nightmare"};
        for (int i = 0; i < 3; i++) {
            RUINS_RECOMMENDED_LEVEL[i] = B.comment("Recommended level of the Silver Ruins, " + ruinsModes[i]).defineInRange("ruinsRecommended" + ruinsModes[i], ruinsRec[i], 1, 1000);
        }
        RUINS_REWARD = B.comment("Reward multiplier of the Silver Ruins over the Island").defineInRange("ruinsReward", 1.8, 0, 100);
        RUINS_LIZARD_CHANCE = B.comment("Chance that the Lizard cloth of Misty is offered to each player at the end of the Silver Ruins (times the reward of the mode)").defineInRange("ruinsLizardClothChance", 0.2, 0, 1);
        HOUSES_LEVEL = B.comment("Level of the guards of the first House (Normal); the twelfth is 20 levels higher").defineInRange("housesLevel", 28, 1, 1000);
        HOUSES_FLAME_SECONDS = B.comment("Seconds each flame of the Fire Clock burns").defineInRange("housesFlameSeconds", 300, 10, 100000);
        HOUSES_TWIN_SECONDS = B.comment("Seconds to defeat the second Saga before the first rises again").defineInRange("housesTwinSeconds", 15, 1, 600);
        int[] housesRec = {30, 40, 50};
        double[] housesHealth = {700, 900, 500, 1000, 1150, 1250, 1300, 1450, 1300, 1600, 1700, 1800, 2600};
        String[] names = {"Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces", "GrandMaster"};
        for (int i = 0; i < 3; i++) {
            HOUSES_RECOMMENDED_LEVEL[i] = B.comment("Recommended level of the 12 Houses, mode " + i).defineInRange("housesRecommended" + i, housesRec[i], 1, 1000);
        }
        for (int i = 0; i < housesHealth.length; i++) {
            HOUSES_BOSS_HEALTH[i] = B.comment("Health of the boss of " + names[i] + " (Gemini: each twin)").defineInRange("housesBoss" + names[i], housesHealth[i], 10, 100000);
        }
        HOUSES_CLOTH_CHANCE = B.comment("Chance that a Gold Saint gives his Gold cloth to each player").defineInRange("housesClothChance", 0.12, 0, 1);
        HOUSES_FULL_CLIMB_CLOTH = B.comment("Gold cloth chance multiplier in a full climb (from Aries in one go)").defineInRange("housesFullClimbCloth", 1.5, 1, 10);
        HOUSES_ARROW_DAMAGE = B.comment("Sagittarius: part of the max health taken by each golden arrow of the traps").defineInRange("housesArrowDamage", 0.12, 0, 1);
        HOUSES_LIBRA_SECONDS = B.comment("Libra: seconds one player with the Cosmo Aura needs to melt the Ice Coffin (two players: half)").defineInRange("housesLibraSeconds", 20, 1, 600);
        HOUSES_REWARD = B.comment("Reward multiplier of the 12 Houses over the Island").defineInRange("housesReward", 3.0, 0, 100);
        SEVENTH_SECONDS = B.comment("Seconds of the Seventh Sense").defineInRange("seventhSeconds", 10, 1, 600);
        SEVENTH_COOLDOWN = B.comment("Seconds before the Seventh Sense can be used again").defineInRange("seventhCooldown", 240, 0, 100000);
        BLESSING_DEATHS = B.comment("Deaths against a boss in one run before the Blessing of Athena (0 = never)").defineInRange("blessingDeaths", 3, 0, 100);
        BLESSING_BONUS = B.comment("Blessing of Athena: more damage dealt and less damage taken against the dungeon (0.10 = 10%)").defineInRange("blessingBonus", 0.10, 0, 1);
        String[] gradeNames = {"S", "A", "B"};
        int[] gradeSeconds = {300, 480, 720};
        for (int i = 0; i < 3; i++) {
            DUNGEON_GRADE_SECONDS[i] = B.comment("Max seconds for grade " + gradeNames[i]).defineInRange("seconds" + gradeNames[i], gradeSeconds[i], 1, 100000);
        }
        String[] rewardNames = {"S", "A", "B", "C", "D"};
        int[] rewards = {400, 250, 150, 80, 40};
        for (int i = 0; i < 5; i++) {
            DUNGEON_GRADE_DRACMAS[i] = B.comment("Dracmas and XP for grade " + rewardNames[i]).defineInRange("reward" + rewardNames[i], rewards[i], 0, 1000000);
        }
        B.pop();

        B.comment("Act 1 of the campaign: places (blocks from the world spawn) and the leader at the camp").push("act1");
        ACT1_COLOSSEUM_X = B.defineInRange("colosseumX", -420, -30000, 30000);
        ACT1_COLOSSEUM_Z = B.defineInRange("colosseumZ", 260, -30000, 30000);
        ACT1_CAMP_X = B.defineInRange("campX", -620, -30000, 30000);
        ACT1_CAMP_Z = B.defineInRange("campZ", 600, -30000, 30000);
        ACT1_LEADER_HEALTH = B.comment("Health multiplier of the leader at the camp (1 = dungeon Normal)").defineInRange("leaderHealth", 0.8, 0.1, 100);
        ACT1_LEADER_DAMAGE = B.comment("Damage multiplier of the leader at the camp").defineInRange("leaderDamage", 0.9, 0.1, 100);
        ACT1_THEFT_LEVEL = B.comment("Level of the Black Knights that attack the Colosseum after the tournament").defineInRange("theftKnightLevel", 4, 1, 100);
        ACT1_THEFT_AT_ONCE = B.comment("How many of them fight at the same time (the others come in as they fall)").defineInRange("theftKnightsAtOnce", 2, 1, 4);
        ACT1_THEFT_DAMAGE = B.comment("Damage multiplier of those knights (the Black Knight is built for later fights)").defineInRange("theftKnightDamage", 0.6, 0.05, 10);
        ACT1_CAMP_GUARDS = B.comment("Black Knights guarding the gate of their fortress").defineInRange("campGuards", 2, 0, 6);
        ACT1_CAMP_GUARD_LEVEL = B.comment("Level of the gate guards").defineInRange("campGuardLevel", 10, 1, 100);
        ACT1_LEADER_ESCORTS = B.comment("Black Knights fighting beside the leader").defineInRange("leaderEscorts", 2, 0, 4);
        ACT1_ESCORT_LEVEL = B.comment("Level of the leader's escorts").defineInRange("leaderEscortLevel", 10, 1, 100);
        ACT1_CAMP_DAMAGE = B.comment("Damage multiplier of the Black Knights at the fortress (guards and escorts)").defineInRange("campKnightDamage", 0.5, 0.05, 10);
        FEATHER_SECONDS = B.comment("Flight time of the Celestial Feather").defineInRange("featherSeconds", 120, 5, 100000);
        FEATHER_COOLDOWN_SECONDS = B.comment("Recharge time after the flight ends").defineInRange("featherCooldownSeconds", 180, 0, 100000);
        B.pop();

        B.comment("Act 2 of the campaign: places (blocks from the world spawn) and the duel with Misty").push("act2");
        ACT2_OUTPOST_X = B.defineInRange("outpostX", 700, -30000, 30000);
        ACT2_OUTPOST_Z = B.defineInRange("outpostZ", 650, -30000, 30000);
        ACT2_CLIFF_X = B.defineInRange("cliffX", 950, -30000, 30000);
        ACT2_CLIFF_Z = B.defineInRange("cliffZ", 760, -30000, 30000);
        ACT2_SOLDIER_LEVEL = B.comment("Level of the Silver Soldiers at the outpost").defineInRange("soldierLevel", 16, 1, 1000);
        ACT2_DUEL_HEALTH = B.comment("Health multiplier of Misty in the duel (he flees at 15%)").defineInRange("duelHealth", 0.6, 0.1, 100);
        ACT2_DUEL_DAMAGE = B.comment("Damage multiplier of Misty in the duel").defineInRange("duelDamage", 0.8, 0.1, 100);
        B.pop();

        SAFE_FALL_EXTRA = B.comment("Extra blocks a player with an armor can fall without damage (the Saints jump high)").defineInRange("safeFallExtra", 6.0, 0, 1000);
        B.comment("Special modes: Cosmo Aura (tap G) and Cosmo Burst (hold G)").push("modes");
        AURA_LEVEL = B.comment("Level to unlock the Cosmo Aura").defineInRange("auraLevel", 3, 1, 1000);
        AURA_DRAIN = B.comment("Cosmo per second while the aura is on").defineInRange("auraDrain", 3.0, 0, 1000);
        AURA_ARMOR = B.comment("Armor points while the aura is on").defineInRange("auraArmor", 4.0, 0, 1000);
        AURA_HEAL = B.comment("Health per second while the aura is on").defineInRange("auraHeal", 0.5, 0, 1000);
        BURST_LEVEL = B.comment("Level to unlock the Cosmo Burst").defineInRange("burstLevel", 15, 1, 1000);
        BURST_COST = B.comment("Cosmo cost of the burst").defineInRange("burstCost", 35.0, 0, 10000);
        BURST_COOLDOWN = B.comment("Seconds between bursts").defineInRange("burstCooldown", 30, 0, 100000);
        BURST_RADIUS = B.defineInRange("burstRadius", 7.0, 1, 64);
        BURST_DAMAGE = B.comment("Base damage of the burst (times the Cosmo damage multiplier)").defineInRange("burstDamage", 5.0, 0, 10000);
        BURST_ALLY_COSMO = B.comment("Cosmo given to allies in the wave").defineInRange("burstAllyCosmo", 20.0, 0, 10000);
        B.pop();

        B.comment("Dracmas and the Shop").push("economy");
        DRACMAS_MOD_MOB = B.comment("Dracmas per point of max health of a defeated Cosmocraft monster").defineInRange("dracmasModMob", 0.6, 0, 1000);
        DRACMAS_VANILLA_MOB = B.comment("Dracmas per point of max health of a defeated vanilla monster").defineInRange("dracmasVanillaMob", 0.15, 0, 1000);
        B.comment("Prices of the Shop: buy = price to buy one (0 = not sold), sell = paid for one (0 = not bought)").push("shop");
        com.cosmocraft.economy.ShopCatalog.DEFAULTS.forEach(e -> {
            if (SHOP_PRICES.containsKey(e.key())) {
                return;
            }
            B.push(e.key());
            SHOP_PRICES.put(e.key(), new ShopValues(B.defineInRange("buy", e.buy(), 0, 1_000_000), B.defineInRange("sell", e.sell(), 0, 1_000_000)));
            B.pop();
        });
        B.pop();
        B.pop();

        B.push("effects");
        ULTIMATE_SLOW_MOTION = B.comment("Real slow motion on ultimates. Only in singleplayer").define("ultimateSlowMotion", true);
        SLOW_MOTION_TICK_RATE = B.defineInRange("slowMotionTickRate", 8.0, 1, 20);
        SLOW_MOTION_TICKS = B.comment("Duration in (slowed) ticks").defineInRange("slowMotionTicks", 7, 1, 100);
        HIT_STOP_TICKS = B.comment("Ticks a target is frozen on strong hits (0 = off)").defineInRange("hitStopTicks", 3, 0, 20);
        B.pop();

        SPEC = B.build();
    }

    private CosmoConfig() {}

    private static void tier(ArmorTier tier, double health, double defense, double strength, double cosmo, double speed, double cosmoDamage) {
        B.push(tier.id());
        TIER_BONUS.put(tier, new TierBonus(
                B.defineInRange("health", health, 0, 1000),
                B.defineInRange("defense", defense, 0, 1000),
                B.defineInRange("strength", strength, 0, 1000),
                B.defineInRange("cosmo", cosmo, 0, 100000),
                B.defineInRange("speed", speed, 0, 1),
                B.comment("Extra technique damage fraction").defineInRange("cosmoDamage", cosmoDamage, 0, 10)));
        B.pop();
    }

    public static TechniqueValues technique(String id) {
        return TECHNIQUES.get(id);
    }

    /** Level at which a technique slot unlocks. */
    public static int unlockLevel(int slot) {
        List<? extends Integer> levels = UNLOCK_LEVELS.get();
        return slot < levels.size() ? levels.get(slot) : 999;
    }
}
