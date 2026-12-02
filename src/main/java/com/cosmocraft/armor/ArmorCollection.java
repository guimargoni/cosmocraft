package com.cosmocraft.armor;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.world.SanctuaryHub;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Wearing an armor of the collection (album) in the Sanctuary, without a Destiny Stone (DESIGN: Reroll, "armaduras
 * conquistadas ficam salvas numa coleção e podem ser trocadas no Santuário"). The roulette still is the way to win new
 * ones; this only lets the player use what is already his. Level, attribute points, unlocks and mastery are kept:
 * they belong to the player or to each technique, not to the armor being worn. Server only.
 */
public final class ArmorCollection {
    public enum Result { OK, NO_ARMOR, UNKNOWN, NOT_OWNED, ALREADY_WORN, CHOICE_OPEN, NOT_IN_SANCTUARY, DEAD }

    private ArmorCollection() {}

    /** Inside the Sanctuary hub (overworld, near the plaza of the Fire Clock). */
    public static boolean inSanctuary(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return false;
        }
        BlockPos c = SanctuaryHub.center(player.server);
        if (c == null) {
            return false;
        }
        int r = CosmoConfig.COLLECTION_SWAP_RADIUS.get();
        double dx = player.getX() - (c.getX() + 0.5), dz = player.getZ() - (c.getZ() + 0.5);
        return dx * dx + dz * dz <= (double) r * r && Math.abs(player.getY() - c.getY()) <= 48;
    }

    /** Every rule except the place. */
    public static Result check(ServerPlayer player, String armorId) {
        PlayerData data = PlayerProgress.data(player);
        CosmoArmor armor = CosmoArmors.get(armorId);
        if (!player.isAlive()) {
            return Result.DEAD;
        }
        if (!data.hasArmor()) {
            return Result.NO_ARMOR;
        }
        if (armor == null) {
            return Result.UNKNOWN;
        }
        if (!data.collection().contains(armor.id())) {
            return Result.NOT_OWNED;
        }
        if (armor.id().equals(data.armorId())) {
            return Result.ALREADY_WORN;
        }
        if (!data.pendingReroll().isEmpty()) {
            return Result.CHOICE_OPEN;
        }
        return Result.OK;
    }

    /** Request from the album (network). Validates everything, then wears the armor. */
    public static Result request(ServerPlayer player, String armorId) {
        Result result = check(player, armorId);
        if (result == Result.OK && !inSanctuary(player)) {
            result = Result.NOT_IN_SANCTUARY;
        }
        if (result != Result.OK) {
            if (result != Result.DEAD) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.collection." + result.name().toLowerCase())
                        .withStyle(ChatFormatting.RED), false);
            }
            PlayerProgress.sync(player); // the album shows the true state again
            return result;
        }
        wear(player, CosmoArmors.get(armorId));
        return Result.OK;
    }

    /** Wears an owned armor. Nothing of the progression is reset. Callers checked the rules. */
    static void wear(ServerPlayer player, CosmoArmor armor) {
        PlayerData data = PlayerProgress.data(player);
        ArmorManager.switchArmor(player, armor, true);
        player.displayClientMessage(Component.translatable("message.cosmocraft.collection.worn", armor.displayName(), data.level())
                .withStyle(ChatFormatting.GOLD), false);
    }

    /** For the automated tests: the same path as {@link #request} without the place rule. */
    public static Result requestAnywhere(ServerPlayer player, String armorId) {
        Result result = check(player, armorId);
        if (result == Result.OK) {
            wear(player, CosmoArmors.get(armorId));
        }
        return result;
    }
}
