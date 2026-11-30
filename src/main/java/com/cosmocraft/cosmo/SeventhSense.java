package com.cosmocraft.cosmo;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.Buff;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Seventh Sense (DESIGN: "Modos especiais"): unlocked by defeating the first Gold Saint, key H. For a few seconds
 * the Cosmo burns gold: double damage, half damage taken and techniques without cooldown. The epic moment of the
 * mod: golden flash, tall golden aura, the constellation in the sky and a strong sound.
 */
public final class SeventhSense {
    private static final String COOLDOWN_ID = "seventh_sense";

    private SeventhSense() {}

    public static boolean active(ServerPlayer player) {
        return PlayerProgress.data(player).hasBuff(Buff.SEVENTH_SENSE, player.level().getGameTime());
    }

    public static void unlock(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (data.seventhSense()) {
            return;
        }
        data.setSeventhSense(true);
        PlayerProgress.sync(player);
        player.sendSystemMessage(Component.translatable("message.cosmocraft.seventh_unlocked").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        VfxSender.of(VfxType.ULTIMATE_TITLE).entity(player).color(0xFFD54A).duration(90).text("message.cosmocraft.seventh_title").sendTo(player);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.5f, 0.9f);
    }

    public static void activate(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.seventhSense()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.seventh_locked").withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (data.cooldownEnd(COOLDOWN_ID) > now) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.seventh_cooldown", (data.cooldownEnd(COOLDOWN_ID) - now + 19) / 20).withStyle(ChatFormatting.RED), true);
            return;
        }
        int seconds = CosmoConfig.SEVENTH_SECONDS.get();
        data.buffs.put(Buff.SEVENTH_SENSE, now + seconds * 20L);
        data.setCooldownEnd(COOLDOWN_ID, now + (seconds + CosmoConfig.SEVENTH_COOLDOWN.get()) * 20L);
        data.clearCooldowns();
        data.setCooldownEnd(COOLDOWN_ID, now + (seconds + CosmoConfig.SEVENTH_COOLDOWN.get()) * 20L);
        data.setCosmo(PlayerProgress.maxCosmo(data));
        PlayerProgress.sync(player);
        int gold = 0xFFD54A;
        VfxSender.of(VfxType.ULTIMATE_TITLE).entity(player).color(gold).duration(60).text("message.cosmocraft.seventh_title").send(level);
        VfxSender.of(VfxType.AURA).entity(player).color(gold).duration(seconds * 20).scale(2.2f).text("burning").send(level);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(player.position()).color(gold).duration(40).send(level);
        VfxSender.of(VfxType.SHOCKWAVE).pos(player.position()).color(gold).scale(9).send(level);
        VfxSender.of(VfxType.SKY_CONSTELLATION).entity(player).pos(player.position()).color(gold).duration(80)
                .text(data.armor() != null ? data.armor().id() : "pegasus").send(level);
        VfxSender.of(VfxType.SHAKE).pos(player.position()).scale(0.6f).duration(12).send(level);
        level.playSound(null, player.blockPosition(), ModSounds.ULTIMATE_STING.get(), SoundSource.PLAYERS, 1.6f, 1.2f);
        level.playSound(null, player.blockPosition(), ModSounds.GOLD_FANFARE.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 0.8f);
        player.displayClientMessage(Component.translatable("message.cosmocraft.seventh_on", seconds).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
    }
}
