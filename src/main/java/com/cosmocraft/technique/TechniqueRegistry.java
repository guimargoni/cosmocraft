package com.cosmocraft.technique;

import java.util.function.Supplier;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.technique.impl.*;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

/** The technique registry ({@code cosmocraft:techniques}). One class per technique. */
public final class TechniqueRegistry {
    public static final ResourceKey<Registry<Technique>> KEY = ResourceKey.createRegistryKey(Cosmocraft.id("techniques"));
    public static final Registry<Technique> REGISTRY = new RegistryBuilder<>(KEY).sync(true).create();
    public static final DeferredRegister<Technique> TECHNIQUES = DeferredRegister.create(REGISTRY, Cosmocraft.MODID);

    static {
        // Pegasus
        reg("pegasus_meteor", PegasusMeteor::new);
        reg("pegasus_rush", PegasusRush::new);
        reg("pegasus_comet", PegasusComet::new);
        reg("pegasus_rolling_crash", PegasusRollingCrash::new);
        reg("pegasus_burning_cosmo", PegasusBurningCosmo::new);
        // Dragon
        reg("dragon_rising_dragon", DragonRisingDragon::new);
        reg("dragon_shield", DragonShield::new);
        reg("dragon_flying_dragon", DragonFlyingDragon::new);
        reg("dragon_awakening", DragonAwakening::new);
        reg("dragon_hundred_dragons", DragonHundredDragons::new);
        // Cygnus
        reg("cygnus_diamond_dust", CygnusDiamondDust::new);
        reg("cygnus_aurora_thunder", CygnusAuroraThunder::new);
        reg("cygnus_ice_coffin", CygnusIceCoffin::new);
        reg("cygnus_ice_hurricane", CygnusIceHurricane::new);
        reg("cygnus_aurora_execution", CygnusAuroraExecution::new);
        // Andromeda
        reg("andromeda_nebula_chain", AndromedaNebulaChain::new);
        reg("andromeda_rolling_defense", AndromedaRollingDefense::new);
        reg("andromeda_thunder_wave", AndromedaThunderWave::new);
        reg("andromeda_chain_net", AndromedaChainNet::new);
        reg("andromeda_nebula_storm", AndromedaNebulaStorm::new);
        // Phoenix
        reg("phoenix_phoenix_wing", PhoenixPhoenixWing::new);
        reg("phoenix_flaming_rush", PhoenixFlamingRush::new);
        reg("phoenix_phantom_fist", PhoenixPhantomFist::new);
        reg("phoenix_phoenix_flames", PhoenixPhoenixFlames::new);
        reg("phoenix_rebirth", PhoenixRebirth::new);
        // Lizard (Silver)
        reg("lizard_wind_blade", LizardWindBlade::new);
        reg("lizard_air_barrier", LizardAirBarrier::new);
        reg("lizard_agility", LizardAgility::new);
        reg("lizard_marble_tripper", LizardMarbleTripper::new);
        reg("lizard_marble_tornado", LizardMarbleTornado::new);
        // Eagle (Silver)
        reg("eagle_claw", EagleClaw::new);
        reg("eagle_toe_flash", EagleToeFlash::new);
        reg("eagle_flight", EagleFlight::new);
        reg("eagle_dive", EagleDive::new);
        reg("eagle_meteor", EagleMeteor::new);
        // Crow (Silver)
        reg("crow_black_feathers", CrowBlackFeathers::new);
        reg("crow_flock", CrowFlock::new);
        reg("crow_flight", CrowFlight::new);
        reg("crow_black_wing_shaft", CrowBlackWingShaft::new);
        reg("crow_storm", CrowStorm::new);
        // Aries
        reg("aries_stardust_revolution", AriesStardustRevolution::new);
        reg("aries_crystal_wall", AriesCrystalWall::new);
        reg("aries_teleport", AriesTeleport::new);
        reg("aries_crystal_net", AriesCrystalNet::new);
        reg("aries_starlight_extinction", AriesStarlightExtinction::new);
        // Taurus
        reg("cancer_soul_fire", CancerSoulFire::new);
        reg("cancer_dead_faces", CancerDeadFaces::new);
        reg("cancer_soul_grasp", CancerSoulGrasp::new);
        reg("cancer_yomotsu_gate", CancerYomotsuGate::new);
        reg("cancer_underworld_waves", CancerUnderworldWaves::new);

        reg("leo_lightning_bolt", LeoLightningBolt::new);
        reg("leo_lions_heart", LeoLionsHeart::new);
        reg("leo_lightning_fang", LeoLightningFang::new);
        reg("leo_lightning_plasma", LeoLightningPlasma::new);
        reg("leo_photon_burst", LeoPhotonBurst::new);

        reg("virgo_demon_subjugation", VirgoDemonSubjugation::new);
        reg("virgo_khan", VirgoKhan::new);
        reg("virgo_six_paths", VirgoSixPaths::new);
        reg("virgo_spirit_assault", VirgoSpiritAssault::new);
        reg("virgo_treasure_of_heaven", VirgoTreasureOfHeaven::new);

        reg("libra_twin_swords", LibraTwinSwords::new);
        reg("libra_shield", LibraShield::new);
        reg("libra_trident", LibraTrident::new);
        reg("libra_tri_staff", LibraTriStaff::new);
        reg("libra_rozan_hundred_dragons", LibraRozanHundredDragons::new);

        reg("scorpio_scarlet_needle", ScorpioScarletNeedle::new);
        reg("scorpio_restriction", ScorpioRestriction::new);
        reg("scorpio_stinger_dash", ScorpioStingerDash::new);
        reg("scorpio_fourteen_needles", ScorpioFourteenNeedles::new);
        reg("scorpio_antares", ScorpioAntares::new);

        reg("sagittarius_golden_arrow", SagittariusGoldenArrow::new);
        reg("sagittarius_wings", SagittariusWings::new);
        reg("sagittarius_atomic_thunderbolt", SagittariusAtomicThunderbolt::new);
        reg("sagittarius_arrow_rain", SagittariusArrowRain::new);
        reg("sagittarius_arrow_of_justice", SagittariusArrowOfJustice::new);

        reg("capricorn_excalibur", CapricornExcalibur::new);
        reg("capricorn_jumping_stone", CapricornJumpingStone::new);
        reg("capricorn_sacred_sword", CapricornSacredSword::new);
        reg("capricorn_cross_cut", CapricornCrossCut::new);
        reg("capricorn_holy_excalibur", CapricornHolyExcalibur::new);

        reg("aquarius_diamond_dust", AquariusDiamondDust::new);
        reg("aquarius_freezing_coffin", AquariusFreezingCoffin::new);
        reg("aquarius_cold_tornado", AquariusColdTornado::new);
        reg("aquarius_ice_ring", AquariusIceRing::new);
        reg("aquarius_aurora_execution", AquariusAuroraExecution::new);

        reg("pisces_royal_demon_rose", PiscesRoyalDemonRose::new);
        reg("pisces_rose_thorns", PiscesRoseThorns::new);
        reg("pisces_piranha_rose", PiscesPiranhaRose::new);
        reg("pisces_rose_garden", PiscesRoseGarden::new);
        reg("pisces_bloody_rose", PiscesBloodyRose::new);

        reg("taurus_great_horn", TaurusGreatHorn::new);
        reg("taurus_bull_stance", TaurusBullStance::new);
        reg("taurus_bull_charge", TaurusBullCharge::new);
        reg("taurus_titans_nova", TaurusTitansNova::new);
        reg("taurus_supreme_great_horn", TaurusSupremeGreatHorn::new);
        // Gemini
        reg("gemini_demon_emperor_fist", GeminiDemonEmperorFist::new);
        reg("gemini_labyrinth", GeminiLabyrinth::new);
        reg("gemini_another_dimension", GeminiAnotherDimension::new);
        reg("gemini_golden_triangle", GeminiGoldenTriangle::new);
        reg("gemini_galaxian_explosion", GeminiGalaxianExplosion::new);
    }

    private TechniqueRegistry() {}

    private static void reg(String id, Supplier<Technique> factory) {
        TECHNIQUES.register(id, factory);
    }

    public static void register(IEventBus bus) {
        bus.addListener(NewRegistryEvent.class, e -> e.register(REGISTRY));
        TECHNIQUES.register(bus);
    }

    /** @return the technique of an armor slot, or {@code null}. */
    public static Technique of(CosmoArmor armor, int slot) {
        if (armor == null || slot < 0 || slot >= armor.techniques().size()) {
            return null;
        }
        return REGISTRY.get(armor.techniqueId(slot));
    }
}
