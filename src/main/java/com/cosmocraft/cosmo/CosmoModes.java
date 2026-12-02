package com.cosmocraft.cosmo;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.Combat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Special modes (DESIGN: "Modos especiais"): the Cosmo Aura (tap G: on/off, drains Cosmo for more defense and
 * regeneration) and the Cosmo Burst (hold G: a wave that pushes enemies away and refills the Cosmo of allies).
 */
public final class CosmoModes {
    private static final String BURST_ID = "cosmo_burst";

    private CosmoModes() {}

    private static int color(PlayerData data) {
        CosmoArmor armor = data.armor();
        return armor != null ? armor.color() : 0xFFE08A;
    }

    public static void toggleAura(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.auraOn() && data.level() < CosmoConfig.AURA_LEVEL.get()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.mode_locked", CosmoConfig.AURA_LEVEL.get()).withStyle(ChatFormatting.RED), true);
            return;
        }
        setAura(player, !data.auraOn());
    }

    public static void setAura(ServerPlayer player, boolean on) {
        PlayerData data = PlayerProgress.data(player);
        if (data.auraOn() == on) {
            return;
        }
        data.setAuraOn(on);
        PlayerProgress.applyModifiers(player);
        PlayerProgress.sync(player);
        ServerLevel level = player.serverLevel();
        if (on) {
            VfxSender.of(VfxType.AURA).entity(player).color(color(data)).duration(60).scale(1.2f).send(level);
            VfxSender.of(VfxType.SHOCKWAVE).pos(player.position()).color(color(data)).scale(3).send(level);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.COSMO_AURA.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            player.displayClientMessage(Component.translatable("message.cosmocraft.aura_on").withStyle(ChatFormatting.GOLD), true);
        } else {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6f, 1.4f);
            player.displayClientMessage(Component.translatable("message.cosmocraft.aura_off").withStyle(ChatFormatting.GRAY), true);
        }
    }

    /** Every tick: drains the Cosmo, heals a little, keeps the aura visible for everyone. */
    public static void tick(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.auraOn()) {
            return;
        }
        float drain = CosmoConfig.AURA_DRAIN.get().floatValue() / 20f;
        if (data.cosmo() < drain || !player.isAlive()) {
            setAura(player, false);
            return;
        }
        data.setCosmo(data.cosmo() - drain);
        if (player.tickCount % 20 == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(CosmoConfig.AURA_HEAL.get().floatValue());
        }
        if (player.tickCount % 50 == 0) {
            VfxSender.of(VfxType.AURA).entity(player).color(color(data)).duration(60).scale(1.2f).send(player.serverLevel());
        }
    }

    public static void burst(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (data.level() < CosmoConfig.BURST_LEVEL.get()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.mode_locked", CosmoConfig.BURST_LEVEL.get()).withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (data.cooldownEnd(BURST_ID) > now) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.burst_cooldown", (data.cooldownEnd(BURST_ID) - now + 19) / 20).withStyle(ChatFormatting.RED), true);
            return;
        }
        float cost = CosmoConfig.BURST_COST.get().floatValue();
        if (data.cosmo() < cost) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.not_enough_cosmo").withStyle(ChatFormatting.RED), true);
            return;
        }
        data.setCosmo(data.cosmo() - cost);
        data.setCooldownEnd(BURST_ID, now + CosmoConfig.BURST_COOLDOWN.get() * 20L);
        // the burst clears the marks of the Scarlet Needle (Milo of Scorpio)
        com.cosmocraft.entity.GoldSaints.Milo.clearMarks(player);
        int color = color(data);
        double radius = CosmoConfig.BURST_RADIUS.get();
        Vec3 center = player.position();
        float damage = (float) (CosmoConfig.BURST_DAMAGE.get() * PlayerProgress.cosmoDamageMultiplier(data));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), e -> e != player)) {
            if (e.position().distanceTo(center) > radius) {
                continue;
            }
            if (e instanceof ServerPlayer ally && !Combat.canHit(player, ally)) {
                // allies get Cosmo back
                PlayerData allyData = PlayerProgress.data(ally);
                allyData.setCosmo(Math.min(PlayerProgress.maxCosmo(allyData), allyData.cosmo() + CosmoConfig.BURST_ALLY_COSMO.get().floatValue()));
                PlayerProgress.sync(ally);
                VfxSender.of(VfxType.AURA).entity(ally).color(color).duration(20).send(level);
                continue;
            }
            if (Combat.canHit(player, e)) {
                e.invulnerableTime = 0;
                e.hurt(Combat.cosmoSource(level, player), damage);
                Vec3 push = e.position().subtract(center);
                push = new Vec3(push.x, 0, push.z);
                push = push.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : push.normalize();
                Combat.applyVelocity(e, push.scale(1.4).add(0, 0.45, 0));
            }
        }
        VfxSender.of(VfxType.OBJECT).entity(player).pos(center.add(0, 1, 0)).color(color).duration(24).scale((float) radius).text("cosmo_burst").send(level);
        VfxSender.of(VfxType.SHOCKWAVE).pos(center).color(color).scale((float) radius + 1).send(level);
        VfxSender.of(VfxType.EXPLOSION).pos(center.add(0, 1, 0)).color(color).scale(2).send(level);
        VfxSender.of(VfxType.SHAKE).pos(center).scale(0.8f).duration(10).send(level);
        level.playSound(null, center.x, center.y, center.z, ModSounds.COSMO_BURST.get(), SoundSource.PLAYERS, 1.6f, 0.8f);
        level.playSound(null, center.x, center.y, center.z, ModSounds.IMPACT_HEAVY.get(), SoundSource.PLAYERS, 1.2f, 0.7f);
        PlayerProgress.sync(player);
    }
}
