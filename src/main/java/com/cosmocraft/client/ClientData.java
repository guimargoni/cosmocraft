package com.cosmocraft.client;

import com.cosmocraft.player.PlayerData;

import net.minecraft.nbt.CompoundTag;

/** The client copy of the local player's data, as last sent by the server. Read only. */
public final class ClientData {
    private static PlayerData data = new PlayerData();
    /** Smoothed values for the HUD bars. */
    public static float shownCosmo = 0;
    public static float shownStamina = 0;
    public static float shownHealth = 0;

    private ClientData() {}

    public static PlayerData get() {
        return data;
    }

    static void update(CompoundTag tag) {
        PlayerData fresh = new PlayerData();
        fresh.deserializeNBT(null, tag);
        data = fresh;
    }

    public static void reset() {
        data = new PlayerData();
    }
}
