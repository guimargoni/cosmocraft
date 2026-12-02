package com.cosmocraft;

import org.slf4j.Logger;

import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.MasterEntity;
import com.cosmocraft.network.ModNetwork;
import com.cosmocraft.technique.TechniqueRegistry;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/** Cosmocraft — a Saint Seiya RPG mod. */
@Mod(Cosmocraft.MODID)
public class Cosmocraft {
    public static final String MODID = "cosmocraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Cosmocraft(IEventBus modBus, ModContainer container) {
        ModRegistries.register(modBus);
        com.cosmocraft.core.ModParticles.register(modBus);
        com.cosmocraft.core.ModSounds.register(modBus);
        TechniqueRegistry.register(modBus);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(Cosmocraft::onAttributes);
        modBus.addListener(com.cosmocraft.world.MobSpawns::register);

        container.registerConfig(ModConfig.Type.SERVER, CosmoConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModRegistries.MASTER.get(), MasterEntity.createAttributes().build());
        event.put(ModRegistries.GUIDE.get(), com.cosmocraft.entity.NpcBase.createAttributes().build());
        event.put(ModRegistries.ATHENA_STATUE.get(), com.cosmocraft.entity.NpcBase.createAttributes().build());
        event.put(ModRegistries.RENEGADE_SOLDIER.get(), com.cosmocraft.entity.RenegadeSoldier.createAttributes().build());
        event.put(ModRegistries.APPRENTICE_HUNTER.get(), com.cosmocraft.entity.ApprenticeHunter.createAttributes().build());
        event.put(ModRegistries.BLACK_KNIGHT.get(), com.cosmocraft.entity.BlackKnight.createAttributes().build());
        event.put(ModRegistries.BLACK_LEADER.get(), com.cosmocraft.entity.BlackLeader.createAttributes().build());
        event.put(ModRegistries.DUNGEON_ALTAR.get(), com.cosmocraft.entity.NpcBase.createAttributes().build());
        event.put(ModRegistries.HOST.get(), com.cosmocraft.entity.NpcBase.createAttributes().build());
        event.put(ModRegistries.VILLAGER.get(), com.cosmocraft.entity.VillagerNpc.createAttributes().build());
        event.put(ModRegistries.RUINS_PIECE.get(), com.cosmocraft.entity.NpcBase.createAttributes().build());
        event.put(ModRegistries.SILVER_SAINT_LIZARD.get(), com.cosmocraft.entity.SilverSaintBoss.createAttributes().build());
        event.put(ModRegistries.MARINA_KRAKEN.get(), com.cosmocraft.entity.KrakenBoss.createAttributes().build());
        event.put(ModRegistries.SILVER_SOLDIER.get(), com.cosmocraft.entity.SilverSoldier.createAttributes().build());
        event.put(ModRegistries.GOLD_ARIES.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_TAURUS.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_GEMINI.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_CANCER.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_LEO.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_VIRGO.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_SCORPIO.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_CAPRICORN.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_AQUARIUS.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_PISCES.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_GRAND_MASTER.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.GOLD_SAGITTARIUS.get(), com.cosmocraft.entity.GoldSaintBoss.createAttributes().build());
        event.put(ModRegistries.ARENA_FIGHTER.get(), com.cosmocraft.entity.ArenaFighter.createAttributes().build());
    }
}
