package com.cosmocraft.client;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ClothArmorItem;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.UrnItem;
import com.cosmocraft.client.render.MasterRenderer;
import com.cosmocraft.client.vfx.ProjectileVisuals;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.CosmoProjectile;

import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.util.FastColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Client entry point. */
@Mod(value = Cosmocraft.MODID, dist = Dist.CLIENT)
public class CosmocraftClient {
    public CosmocraftClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(KeyBindings::register);
        modBus.addListener(CosmocraftClient::onSetup);
        modBus.addListener(CosmocraftClient::onRenderers);
        modBus.addListener(CosmocraftClient::onGuiLayers);
        modBus.addListener(CosmocraftClient::onItemColors);
        modBus.addListener(CosmocraftClient::onParticles);
        // the Hades model of the title screen is read again after the resources reload
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) -> e.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> com.cosmocraft.client.title.HadesTitleScene.invalidate()));
    }

    private static void onSetup(FMLClientSetupEvent event) {
        CosmoProjectile.clientTick = ProjectileVisuals::tick;
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistries.COSMO_PROJECTILE.get(), com.cosmocraft.client.render.CosmoProjectileRenderer::new);
        event.registerEntityRenderer(ModRegistries.MASTER.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "grand_master", 1.05f, true));
        event.registerEntityRenderer(ModRegistries.GUIDE.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "sanctuary_guide", 1.0f, true));
        event.registerEntityRenderer(ModRegistries.ATHENA_STATUE.get(), com.cosmocraft.client.render.AthenaStatueRenderer::new);
        event.registerEntityRenderer(ModRegistries.RENEGADE_SOLDIER.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "renegade_soldier", 1.0f, true));
        event.registerEntityRenderer(ModRegistries.APPRENTICE_HUNTER.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "apprentice_hunter", 0.95f, true));
        event.registerEntityRenderer(ModRegistries.BLACK_KNIGHT.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "black_knight", 1.0f, true));
        event.registerEntityRenderer(ModRegistries.BLACK_LEADER.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "black_knight", 1.25f, true));
        event.registerEntityRenderer(ModRegistries.HOST.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "tournament_host", 1.0f));
        event.registerEntityRenderer(ModRegistries.VILLAGER.get(), com.cosmocraft.client.render.VillagerRenderer::new);
        event.registerEntityRenderer(ModRegistries.ARENA_FIGHTER.get(), com.cosmocraft.client.render.GoldSaintRenderer::bronze);
        event.registerEntityRenderer(ModRegistries.RUINS_PIECE.get(), com.cosmocraft.client.render.RuinsPieceRenderer::new);
        event.registerEntityRenderer(ModRegistries.SILVER_SAINT_LIZARD.get(), c -> com.cosmocraft.client.render.GoldSaintRenderer.fixed(c, "misty", 1.1f));
        event.registerEntityRenderer(ModRegistries.MARINA_KRAKEN.get(), c -> com.cosmocraft.client.render.GoldSaintRenderer.fixed(c, "isaak", 1.15f));
        event.registerEntityRenderer(ModRegistries.SILVER_SOLDIER.get(), c -> new com.cosmocraft.client.render.NpcRenderer<>(c, "renegade_soldier", 1.0f, true));
        event.registerEntityRenderer(ModRegistries.GOLD_ARIES.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_TAURUS.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.4f));
        event.registerEntityRenderer(ModRegistries.GOLD_GEMINI.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.15f));
        event.registerEntityRenderer(ModRegistries.GOLD_CANCER.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_LEO.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.12f));
        event.registerEntityRenderer(ModRegistries.GOLD_VIRGO.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_SCORPIO.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_CAPRICORN.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_AQUARIUS.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_PISCES.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.1f));
        event.registerEntityRenderer(ModRegistries.GOLD_GRAND_MASTER.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.15f));
        event.registerEntityRenderer(ModRegistries.GOLD_SAGITTARIUS.get(), c -> new com.cosmocraft.client.render.GoldSaintRenderer<>(c, 1.15f));
        event.registerEntityRenderer(ModRegistries.DUNGEON_ALTAR.get(), com.cosmocraft.client.render.DungeonAltarRenderer::new);
    }

    private static void onGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.HOTBAR, Cosmocraft.id("screen_fx"), com.cosmocraft.client.vfx.ScreenFx::render);
        event.registerBelow(VanillaGuiLayers.HOTBAR, Cosmocraft.id("seventh_sense"), SeventhSenseHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Cosmocraft.id("hud"), Hud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Cosmocraft.id("quest_tracker"), QuestHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Cosmocraft.id("fire_clock"), FireClockHud::render);
    }

    private static void onParticles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.GLOW.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::glow);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.SPARK.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::spark);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.FEATHER.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::feather);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.CRYSTAL.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::crystal);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.LINK.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::link);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.FLAME.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::flame);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.STAR.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::star);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.RING.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::ring);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.COSMO_WISP.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::wisp);
        event.registerSpriteSet(com.cosmocraft.core.ModParticles.COSMO_SMOKE.get(), com.cosmocraft.client.vfx.CosmoParticle.Provider::smoke);
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        // gem of the Cosmo items takes the rarity color
        event.register((stack, layer) -> {
            var gear = com.cosmocraft.economy.CosmoGearItem.gearOf(stack);
            return layer == 1 ? FastColor.ARGB32.opaque(gear != null ? gear.rarityType().color : 0xBBBBBB) : 0xFFFFFFFF;
        }, ModRegistries.COSMO_AMULET.get(), ModRegistries.COSMO_BRACELET.get(), ModRegistries.COSMO_RELIC.get());
        // layer 0 of urns and cloth icons is tinted with the Cosmo color of the armor
        event.register((stack, layer) -> {
            CosmoArmor armor = UrnItem.armorOf(stack);
            return layer == 0 && armor != null ? FastColor.ARGB32.opaque(armor.color()) : 0xFFFFFFFF;
        }, ModRegistries.URN.get());
        event.register((stack, layer) -> {
            CosmoArmor armor = ClothArmorItem.armorOf(stack);
            return layer == 0 && armor != null ? FastColor.ARGB32.opaque(armor.color()) : 0xFFFFFFFF;
        }, ModRegistries.CLOTH_HELMET.get(), ModRegistries.CLOTH_CHESTPLATE.get(), ModRegistries.CLOTH_LEGGINGS.get(), ModRegistries.CLOTH_BOOTS.get());
    }
}
