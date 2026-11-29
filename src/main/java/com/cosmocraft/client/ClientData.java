package com.cosmocraft.client;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.player.PlayerData;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The client copy of the local player's data, as last sent by the server. Read only. */
public final class ClientData {
    /** A statue on the travel map. */
    public record StatueView(String id, String name, BlockPos pos, boolean active) {}

    private static PlayerData data = new PlayerData();
    private static List<StatueView> statues = List.of();
    private static BlockPos marker = null;
    /** Smoothed values for the HUD bars. */
    public static float shownCosmo = 0;
    public static float shownStamina = 0;
    public static float shownHealth = 0;

    private ClientData() {}

    public static PlayerData get() {
        return data;
    }

    public static List<StatueView> statues() {
        return statues;
    }

    /** Destination of the tracked quest in this dimension, or null. */
    public static BlockPos marker() {
        return marker;
    }

    static void update(CompoundTag tag) {
        PlayerData fresh = new PlayerData();
        fresh.deserializeNBT(null, tag);
        data = fresh;
        CompoundTag client = tag.getCompound("client");
        List<StatueView> list = new ArrayList<>();
        for (Tag t : client.getList("statues", Tag.TAG_COMPOUND)) {
            CompoundTag s = (CompoundTag) t;
            list.add(new StatueView(s.getString("id"), s.getString("name"), BlockPos.of(s.getLong("pos")), s.getBoolean("active")));
        }
        statues = list;
        marker = client.contains("marker") ? BlockPos.of(client.getLong("marker")) : null;
    }

    /** Levels of the monsters around, by entity id (sent by the server). */
    public static final java.util.Map<Integer, Integer> MOB_LEVELS = new java.util.HashMap<>();

    public static void reset() {
        MOB_LEVELS.clear();
        data = new PlayerData();
        statues = List.of();
        marker = null;
    }
}
