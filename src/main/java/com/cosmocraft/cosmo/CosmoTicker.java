package com.cosmocraft.cosmo;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.server.level.ServerPlayer;

/** Cosmo and stamina regeneration, run every server tick for each player. */
public final class CosmoTicker {
    private CosmoTicker() {}

    public static void tick(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);

        if (player.onGround()) {
            data.airJumpUsed = false;
        }
        MovementHandler.tick(player, data);

        // Cosmo
        float max = PlayerProgress.maxCosmo(data);
        if (data.cosmo() < max) {
            double perTick = PlayerProgress.cosmoRegenPerSecond(data) / 20.0;
            boolean still = player.getDeltaMovement().horizontalDistanceSqr() < 0.0025 && player.onGround();
            if (still) {
                perTick *= CosmoConfig.COSMO_IDLE_REGEN_MULTIPLIER.get();
            }
            if (!data.armorEquipped()) {
                perTick *= CosmoConfig.COSMO_REGEN_WITHOUT_ARMOR.get();
            }
            data.setCosmo((float) Math.min(max, data.cosmo() + perTick));
        } else if (data.cosmo() > max) {
            data.setCosmo(max);
        }

        // Stamina
        float maxStamina = CosmoConfig.STAMINA_MAX.get().floatValue();
        if (data.staminaDelay > 0) {
            data.staminaDelay--;
        } else if (data.stamina() < maxStamina) {
            data.setStamina((float) Math.min(maxStamina, data.stamina() + CosmoConfig.STAMINA_REGEN.get() / 20.0));
        }

        // Sync at most every 2 ticks; regen alone only every 10 ticks to save bandwidth
        if (data.dirty && player.tickCount % 2 == 0) {
            boolean onlyRegen = !data.urgent && Math.abs(data.cosmo() - data.lastSentCosmo) < max * 0.25f;
            if (!onlyRegen || player.tickCount % 10 == 0 || data.cosmo() >= max) {
                PlayerProgress.sync(player);
            }
        }
    }
}
