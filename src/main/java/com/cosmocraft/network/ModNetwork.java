package com.cosmocraft.network;

import com.cosmocraft.armor.ArmorManager;
import com.cosmocraft.armor.Roulette;
import com.cosmocraft.client.ClientPayloadHandler;
import com.cosmocraft.cosmo.MovementHandler;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.TechniqueManager;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The single place where every payload is registered. */
public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");

        // server -> client (client handlers are only called on the client, so the client class is never loaded on a server)
        r.playToClient(Payloads.SyncData.TYPE, Payloads.SyncData.CODEC, (p, c) -> ClientPayloadHandler.syncData(p));
        r.playToClient(Payloads.Vfx.TYPE, Payloads.Vfx.CODEC, (p, c) -> ClientPayloadHandler.vfx(p));
        r.playToClient(Payloads.OpenMaster.TYPE, Payloads.OpenMaster.CODEC, (p, c) -> ClientPayloadHandler.openMaster(p));
        r.playToClient(Payloads.RouletteResult.TYPE, Payloads.RouletteResult.CODEC, (p, c) -> ClientPayloadHandler.rouletteResult(p));
        r.playToClient(Payloads.OpenDialog.TYPE, Payloads.OpenDialog.CODEC, (p, c) -> ClientPayloadHandler.openDialog(p));
        r.playToClient(Payloads.OpenMap.TYPE, Payloads.OpenMap.CODEC, (p, c) -> ClientPayloadHandler.openMap(p));
        r.playToClient(Payloads.PlayerTags.TYPE, Payloads.PlayerTags.CODEC, (p, c) -> com.cosmocraft.client.NamePlates.receive(p.tag()));
        r.playToClient(Payloads.MarketPage.TYPE, Payloads.MarketPage.CODEC, (p, c) -> com.cosmocraft.client.screen.MarketScreen.receive(p.tag()));
        r.playToClient(Payloads.MobLevel.TYPE, Payloads.MobLevel.CODEC, (p, c) -> com.cosmocraft.client.ClientData.MOB_LEVELS.put(p.entityId(), p.level()));
        r.playToClient(Payloads.OpenAltar.TYPE, Payloads.OpenAltar.CODEC, (p, c) -> ClientPayloadHandler.openAltar(p));
        r.playToClient(Payloads.Senses.TYPE, Payloads.Senses.CODEC, (p, c) -> com.cosmocraft.client.ClientSenses.take(p.sense(), p.ticks()));
        r.playToClient(Payloads.FireClock.TYPE, Payloads.FireClock.CODEC, (p, c) -> {
            com.cosmocraft.client.FireClockHud.start = p.start();
            com.cosmocraft.client.FireClockHud.flameSeconds = p.flameSeconds();
            com.cosmocraft.client.FireClockHud.housesCleared = p.houses();
        });
        r.playToClient(Payloads.DungeonDeath.TYPE, Payloads.DungeonDeath.CODEC, (p, c) -> ClientPayloadHandler.dungeonDeath());
        r.playToClient(Payloads.TravelLoading.TYPE, Payloads.TravelLoading.CODEC, (p, c) -> ClientPayloadHandler.travelLoading(p));

        // client -> server
        r.playToServer(Payloads.UseTechnique.TYPE, Payloads.UseTechnique.CODEC,
                (p, c) -> server(c, player -> TechniqueManager.tryUse(player, p.slot())));
        r.playToServer(Payloads.Movement.TYPE, Payloads.Movement.CODEC,
                (p, c) -> server(c, player -> MovementHandler.handle(player, p)));
        r.playToServer(Payloads.SpendPoint.TYPE, Payloads.SpendPoint.CODEC,
                (p, c) -> server(c, player -> PlayerProgress.spendPoint(player, p.attribute())));
        r.playToServer(Payloads.UnlockTechnique.TYPE, Payloads.UnlockTechnique.CODEC,
                (p, c) -> server(c, player -> PlayerProgress.unlockTechnique(player, p.slot())));
        r.playToServer(Payloads.ToggleArmor.TYPE, Payloads.ToggleArmor.CODEC,
                (p, c) -> server(c, ArmorManager::toggle));
        r.playToServer(Payloads.Awaken.TYPE, Payloads.Awaken.CODEC,
                (p, c) -> server(c, player -> Roulette.awaken(player, p.masterId())));
        r.playToServer(Payloads.RerollChoice.TYPE, Payloads.RerollChoice.CODEC,
                (p, c) -> server(c, player -> Roulette.choose(player, p.keepNew())));
        r.playToServer(Payloads.WearCollected.TYPE, Payloads.WearCollected.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.armor.ArmorCollection.request(player, p.armorId())));

        r.playToServer(Payloads.DialogClosed.TYPE, Payloads.DialogClosed.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.world.act1.Act1.onDialogClosed(player, p.npc())));
        r.playToServer(Payloads.HubAction.TYPE, Payloads.HubAction.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.world.SanctuaryHub.action(player, p.action())));
        r.playToServer(Payloads.MarketQuery.TYPE, Payloads.MarketQuery.CODEC,
                (p, c) -> server(c, com.cosmocraft.economy.Market::send));
        r.playToServer(Payloads.MarketAction.TYPE, Payloads.MarketAction.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.economy.Market.handle(player, p)));
        r.playToServer(Payloads.Travel.TYPE, Payloads.Travel.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.world.FastTravel.travel(player, p.statueId())));
        r.playToServer(Payloads.Guard.TYPE, Payloads.Guard.CODEC,
                (p, c) -> server(c, player -> MovementHandler.guard(player, p.active())));
        r.playToServer(Payloads.ShopTrade.TYPE, Payloads.ShopTrade.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.economy.Economy.trade(player, p.item(), p.category(), p.quantity(), p.buy())));
        r.playToServer(Payloads.Craft.TYPE, Payloads.Craft.CODEC, (p, c) -> server(c, player -> {
            if (com.cosmocraft.economy.Economy.craft(player, p.recipe())) {
                com.cosmocraft.player.PlayerProgress.sync(player);
            }
        }));
        r.playToServer(Payloads.UnequipGear.TYPE, Payloads.UnequipGear.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.economy.GearManager.unequip(player, p.slot())));
        r.playToServer(Payloads.EnterDungeon.TYPE, Payloads.EnterDungeon.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.world.dungeon.DungeonManager.enterFromAltar(player, p.mode())));
        r.playToServer(Payloads.CosmoMode.TYPE, Payloads.CosmoMode.CODEC, (p, c) -> server(c, player -> {
            if (p.action() == 2) {
                com.cosmocraft.cosmo.SeventhSense.activate(player);
            } else if (p.action() == 1) {
                com.cosmocraft.cosmo.CosmoModes.burst(player);
            } else {
                com.cosmocraft.cosmo.CosmoModes.toggleAura(player);
            }
        }));
        r.playToServer(Payloads.DungeonGiveUp.TYPE, Payloads.DungeonGiveUp.CODEC,
                (p, c) -> server(c, player -> {
                    com.cosmocraft.world.dungeon.DungeonManager.giveUp(player);
                    com.cosmocraft.world.dungeon.RuinsManager.giveUp(player);
                    com.cosmocraft.world.dungeon.HousesManager.giveUp(player);
                }));
        r.playToServer(Payloads.TrackQuest.TYPE, Payloads.TrackQuest.CODEC,
                (p, c) -> server(c, player -> com.cosmocraft.quest.QuestManager.track(player, p.questId())));
    }

    private static void server(IPayloadContext context, java.util.function.Consumer<ServerPlayer> action) {
        if (context.player() instanceof ServerPlayer player) {
            action.accept(player);
        }
    }
}
