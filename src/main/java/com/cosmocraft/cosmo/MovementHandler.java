package com.cosmocraft.cosmo;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Universal movements (DESIGN: "Movimentos universais"): Dash and Cosmo Jump, spending stamina. */
public final class MovementHandler {
    private MovementHandler() {}

    public static void handle(ServerPlayer player, Payloads.Movement request) {
        if (player.isSpectator() || player.isPassenger() || player.isSleeping() || !player.isAlive()) {
            return;
        }
        switch (request.action()) {
            case Payloads.Movement.DASH -> dash(player, request.dx(), request.dz());
            case Payloads.Movement.COSMO_JUMP -> cosmoJump(player);
            default -> {}
        }
    }

    public static int cosmoColor(PlayerData data) {
        CosmoArmor armor = data.armor();
        return armor != null ? armor.color() : 0xFFE08A;
    }

    private static boolean spend(PlayerData data, double cost) {
        if (data.stamina() < cost) {
            return false;
        }
        data.setStamina((float) (data.stamina() - cost));
        data.staminaDelay = (int) Math.round(CosmoConfig.STAMINA_REGEN_DELAY.get() * 20);
        return true;
    }

    private static void dash(ServerPlayer player, float dx, float dz) {
        PlayerData data = PlayerProgress.data(player);
        Vec3 dir = new Vec3(dx, 0, dz);
        if (dir.lengthSqr() < 1.0E-4) {
            Vec3 look = player.getLookAngle();
            dir = new Vec3(look.x, 0, look.z);
        }
        if (dir.lengthSqr() < 1.0E-4 || !spend(data, CosmoConfig.DASH_COST.get())) {
            return;
        }
        dir = dir.normalize();
        // faster players dash a bit farther
        double speedFactor = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / 0.1;
        double strength = CosmoConfig.DASH_STRENGTH.get() * (0.85 + 0.15 * speedFactor);
        double up = player.onGround() ? 0.18 : 0.05;
        player.setDeltaMovement(dir.x * strength, up, dir.z * strength);
        player.hurtMarked = true;
        player.fallDistance = 0;
        VfxSender.of(VfxType.DASH).entity(player).color(cosmoColor(data)).duration(7).text("dash").send(player.serverLevel());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.6f);
    }

    private static void cosmoJump(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (player.onGround() || data.airJumpUsed || player.getAbilities().flying || player.isInWater() || player.onClimbable()) {
            return;
        }
        if (!spend(data, CosmoConfig.COSMO_JUMP_COST.get())) {
            return;
        }
        data.airJumpUsed = true;
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x * 1.15, CosmoConfig.COSMO_JUMP_STRENGTH.get(), motion.z * 1.15);
        player.hurtMarked = true;
        player.fallDistance = 0;
        VfxSender.of(VfxType.JUMP).pos(player.position()).color(cosmoColor(data)).send(player.serverLevel());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.6f, 1.5f);
    }
}
