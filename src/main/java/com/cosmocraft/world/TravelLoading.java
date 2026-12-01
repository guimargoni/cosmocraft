package com.cosmocraft.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.network.Payloads;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Long trips (Athena statues, dungeons): the destination is loaded before the player arrives, the client shows the
 * travel loading screen (tips and a little fight) until the place is ready, and the player cannot be hurt meanwhile.
 */
public final class TravelLoading {
    /** Server tick until which each traveller is protected. */
    private static final Map<UUID, Integer> PROTECTED = new HashMap<>();

    private TravelLoading() {}

    /** Call just before the teleport. {@code always} = show even for a short trip in the same dimension. */
    public static void show(ServerPlayer player, ServerLevel target, BlockPos pos, String destinationKey, boolean always) {
        boolean far = player.level() != target || player.blockPosition().distSqr(pos) > 96 * 96;
        if (!always && !far) {
            return;
        }
        target.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        PROTECTED.put(player.getUUID(), player.server.getTickCount() + CosmoConfig.TRAVEL_PROTECTION.get() * 20);
        PacketDistributor.sendToPlayer(player, new Payloads.TravelLoading(destinationKey, target.dimension().location().toString(), pos.getX(), pos.getZ()));
    }

    /** A few seconds without damage (after respawning, so nothing is already hitting the players as they appear). */
    public static void protect(ServerPlayer player, int seconds) {
        int end = player.server.getTickCount() + seconds * 20;
        PROTECTED.merge(player.getUUID(), end, Math::max);
    }

    /** True while the player is still on the loading screen of a trip (damage is cancelled). */
    public static boolean isProtected(ServerPlayer player) {
        Integer end = PROTECTED.get(player.getUUID());
        if (end == null) {
            return false;
        }
        if (player.server.getTickCount() > end) {
            PROTECTED.remove(player.getUUID());
            return false;
        }
        return true;
    }

    public static void clear() {
        PROTECTED.clear();
    }
}
