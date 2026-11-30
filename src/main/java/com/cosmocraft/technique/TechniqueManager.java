package com.cosmocraft.technique;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.player.Buff;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Casting techniques on the server: checks, Cosmo cost, cooldowns, mastery and the windup. */
public final class TechniqueManager {
    /** Players in the middle of a windup, with the game time when it ends. */
    private static final Map<UUID, Long> CASTING = new HashMap<>();

    private TechniqueManager() {}

    public static void tryUse(ServerPlayer player, int slot) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        PlayerData data = PlayerProgress.data(player);
        CosmoArmor armor = data.armor();
        if (armor == null) {
            fail(player, "message.cosmocraft.no_armor");
            return;
        }
        if (!data.armorEquipped()) {
            fail(player, "message.cosmocraft.wear_armor");
            return;
        }
        Technique technique = TechniqueRegistry.of(armor, slot);
        if (technique == null) {
            return;
        }
        if (!data.isUnlocked(armor.id(), slot)) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.technique_locked", com.cosmocraft.core.CosmoConfig.unlockLevel(slot)).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (technique.isPassive()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.passive", technique.displayName()).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        long now = player.level().getGameTime();
        Long castEnd = CASTING.get(player.getUUID());
        if (castEnd != null && castEnd > now) {
            return;
        }
        if (data.cooldownEnd(technique.id()) > now) {
            return;
        }
        double cost = technique.cost();
        if (data.cosmo() < cost) {
            fail(player, "message.cosmocraft.not_enough_cosmo");
            return;
        }

        data.setCosmo((float) (data.cosmo() - cost));
        // the Seventh Sense: techniques without cooldown
        data.setCooldownEnd(technique.id(), now + technique.windup() + (data.hasBuff(Buff.SEVENTH_SENSE, now) ? 4 : cooldownTicks(technique, data)));
        data.addMasteryUse(technique.id());
        PlayerProgress.sync(player);

        TechniqueContext ctx = new TechniqueContext(player, player.serverLevel(), data, armor, technique, power(player, data, technique));
        technique.prepare(ctx);
        com.cosmocraft.quest.QuestManager.onTechnique(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), (technique.isUltimate() ? com.cosmocraft.core.ModSounds.CHARGE_ULTIMATE : com.cosmocraft.core.ModSounds.CHARGE).get(), SoundSource.PLAYERS,
                technique.isUltimate() ? 1.4f : 0.7f, 0.95f + player.getRandom().nextFloat() * 0.1f);

        if (technique.windup() <= 0) {
            run(ctx);
        } else {
            CASTING.put(player.getUUID(), now + technique.windup());
            ServerScheduler.later(technique.windup(), () -> run(ctx));
        }
    }

    private static void run(TechniqueContext ctx) {
        ServerPlayer player = ctx.player();
        CASTING.remove(player.getUUID());
        if (!player.isAlive() || player.isRemoved() || !ctx.data().armorEquipped() || ctx.data().armor() != ctx.armor()) {
            return;
        }
        if (ctx.technique().isUltimate()) {
            Combat.slowMotion(ctx);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.ULTIMATE_STING.get(), SoundSource.PLAYERS, 1.6f, 1.0f);
        }
        // object layer of the technique (fists, dragons, bulls, crystals...)
        Fx.object(ctx, ctx.technique().id(), player, player.getEyePosition(), player.getLookAngle(), ctx.technique().windup() + 40, 1);
        ctx.technique().execute(ctx);
    }

    private static void fail(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
        player.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6f, 0.6f);
    }

    // ---------------- numbers (also used by the client screens) ----------------

    /** Mastery level 1..5 from the number of uses. */
    public static int masteryLevel(int uses) {
        List<? extends Integer> thresholds = CosmoConfig.MASTERY_USES.get();
        int level = 1;
        for (int threshold : thresholds) {
            if (uses >= threshold) {
                level++;
            }
        }
        return Math.min(level, 1 + thresholds.size());
    }

    public static int cooldownTicks(Technique technique, PlayerData data) {
        int mastery = masteryLevel(data.masteryUses(technique.id()));
        double reduction = (mastery - 1) * CosmoConfig.MASTERY_COOLDOWN_REDUCTION.get()
                + Math.min(0.5, com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.COOLDOWN));
        return (int) Math.round(technique.baseCooldownTicks() * Math.max(0.2, 1 - reduction));
    }

    public static double power(ServerPlayer player, PlayerData data, Technique technique) {
        int mastery = masteryLevel(data.masteryUses(technique.id()));
        double power = PlayerProgress.cosmoDamageMultiplier(data)
                * (1 + (mastery - 1) * CosmoConfig.MASTERY_DAMAGE_BONUS.get())
                * CosmoConfig.TECHNIQUE_DAMAGE_MULTIPLIER.get();
        return power * buffDamageMultiplier(player, data);
    }

    /** Damage multiplier from active buffs, used for techniques and melee. */
    public static double buffDamageMultiplier(ServerPlayer player, PlayerData data) {
        long now = player.level().getGameTime();
        double mult = 1;
        if (data.hasBuff(Buff.LIBRA_WEAPONS, now)) {
            mult *= 1.35;
        }
        if (data.hasBuff(Buff.LIONS_HEART, now)) {
            mult *= 1.3;
        }
        if (data.hasBuff(Buff.BURNING_COSMO, now)) {
            mult *= 1.4;
        }
        if (data.hasBuff(Buff.SEVENTH_SENSE, now)) {
            mult *= 2.0;
        }
        if (data.hasBuff(Buff.DRAGON_AWAKENING, now)) {
            mult *= player.getHealth() < player.getMaxHealth() * 0.5f ? 1.5 : 1.2;
        }
        return mult;
    }

    public static void clear(UUID player) {
        CASTING.remove(player);
    }
}
