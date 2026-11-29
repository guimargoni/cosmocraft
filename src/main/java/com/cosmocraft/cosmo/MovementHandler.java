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
            case Payloads.Movement.WALL_RUN -> wallRun(player);
            case Payloads.Movement.LANDING -> landing(player);
            case Payloads.Movement.OPEN_MAP -> net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new Payloads.OpenMap(""));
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
        if (data.level() >= CosmoConfig.DODGE_LEVEL.get()) {
            data.dodgeUntil = player.level().getGameTime() + CosmoConfig.DODGE_TICKS.get();
        }
        player.hurtMarked = true;
        player.fallDistance = 0;
        VfxSender.of(VfxType.DASH).entity(player).color(cosmoColor(data)).duration(7).text("dash").send(player.serverLevel());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.DASH.get(), SoundSource.PLAYERS, 0.9f, 1.0f + player.getRandom().nextFloat() * 0.15f);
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
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.JUMP.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
    }

    // ---------------- Phase 3 movements ----------------

    /** Guard: hold right click with an empty hand. The start of the guard is the window for a counter. */
    public static void guard(ServerPlayer player, boolean active) {
        PlayerData data = PlayerProgress.data(player);
        if (!active || data.level() < CosmoConfig.GUARD_LEVEL.get() || data.stamina() < 5) {
            if (data.isGuarding()) {
                data.guardStart = -1;
                PlayerProgress.sync(player);
            }
            return;
        }
        if (!data.isGuarding()) {
            data.guardStart = player.level().getGameTime();
            VfxSender.of(VfxType.AURA).entity(player).color(cosmoColor(data)).duration(12).text("shield").send(player.serverLevel());
        }
    }

    /** Wall run: the client moves the player up the wall and pays stamina every few ticks. */
    private static void wallRun(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (data.level() < CosmoConfig.WALL_RUN_LEVEL.get()) {
            return;
        }
        spend(data, CosmoConfig.WALL_RUN_COST.get() / 5.0);
        player.fallDistance = 0;
        if (player.tickCount % 2 == 0) {
            VfxSender.of(VfxType.JUMP).pos(player.position().add(0, 0.5, 0)).color(cosmoColor(data)).send(player.serverLevel());
        }
    }

    /** Cosmo landing: fast fall that ends in a small shockwave and no fall damage. */
    private static void landing(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (data.level() < CosmoConfig.LANDING_LEVEL.get() || player.onGround() || data.landing
                || !spend(data, CosmoConfig.LANDING_COST.get())) {
            return;
        }
        data.landing = true;
        player.setDeltaMovement(player.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, -1.8, 0));
        player.hurtMarked = true;
        VfxSender.of(VfxType.DASH).entity(player).color(cosmoColor(data)).duration(20).text("dash").send(player.serverLevel());
    }

    /** Called every tick from the Cosmo ticker. */
    public static void tick(ServerPlayer player, PlayerData data) {
        if (data.isGuarding()) {
            if (data.stamina() <= 1 || !player.getMainHandItem().isEmpty()) {
                data.guardStart = -1;
            } else if (player.tickCount % 4 == 0) {
                data.setStamina(Math.max(0, data.stamina() - 1));
                data.staminaDelay = 10;
            }
        }
        if (data.landing && (player.onGround() || player.isInWater())) {
            data.landing = false;
            player.fallDistance = 0;
            var level = player.serverLevel();
            net.minecraft.world.phys.Vec3 pos = player.position();
            VfxSender.of(VfxType.SHOCKWAVE).pos(pos).color(cosmoColor(data)).scale(4).send(level);
            VfxSender.of(VfxType.IMPACT).pos(pos.add(0, 0.2, 0)).color(cosmoColor(data)).scale(2).send(level);
            level.playSound(null, pos.x, pos.y, pos.z, com.cosmocraft.core.ModSounds.LANDING.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            var source = com.cosmocraft.technique.Combat.cosmoSource(level, player);
            for (var target : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(3.5),
                    e -> com.cosmocraft.technique.Combat.canHit(player, e))) {
                target.hurt(source, CosmoConfig.LANDING_DAMAGE.get().floatValue());
                com.cosmocraft.technique.Combat.applyVelocity(target, target.position().subtract(pos).normalize().scale(0.8).add(0, 0.4, 0));
            }
        }
    }
}
