package com.cosmocraft.client;

import com.cosmocraft.client.screen.MasterDialogScreen;
import com.cosmocraft.client.screen.RouletteScreen;
import com.cosmocraft.client.vfx.VfxManager;
import com.cosmocraft.network.Payloads;

import net.minecraft.client.Minecraft;

/** Client side of the server -> client payloads. Only loaded on the client. */
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void syncData(Payloads.SyncData payload) {
        ClientData.update(payload.tag());
    }

    public static void vfx(Payloads.Vfx payload) {
        VfxManager.handle(payload);
    }

    public static void openMaster(Payloads.OpenMaster payload) {
        Minecraft.getInstance().setScreen(new MasterDialogScreen(payload.entityId(), payload.hasArmor()));
    }

    public static void rouletteResult(Payloads.RouletteResult payload) {
        Minecraft.getInstance().setScreen(new RouletteScreen(payload));
    }

    public static void openDialog(Payloads.OpenDialog payload) {
        Minecraft.getInstance().setScreen(new com.cosmocraft.client.screen.NpcDialogScreen(payload.npc(), payload.textKey()));
    }

    public static void openAltar(Payloads.OpenAltar payload) {
        Minecraft.getInstance().setScreen(new com.cosmocraft.client.screen.AltarScreen(payload));
    }

    public static void dungeonDeath() {
        Minecraft.getInstance().setScreen(new com.cosmocraft.client.screen.DungeonDeathScreen());
    }

    public static void travelLoading(Payloads.TravelLoading payload) {
        com.cosmocraft.client.screen.TravelLoadingScreen.open(payload);
    }

    public static void openMap(Payloads.OpenMap payload) {
        Minecraft.getInstance().setScreen(new com.cosmocraft.client.screen.TravelMapScreen(payload.fromStatue()));
    }
}
