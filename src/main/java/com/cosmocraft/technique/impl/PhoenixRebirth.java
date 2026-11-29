package com.cosmocraft.technique.impl;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.TechniqueManager;
import com.cosmocraft.technique.TechniqueRegistry;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Phoenix T5 — Renascer das Cinzas: passive. Once per long cooldown, the player is reborn from the ashes instead of dying. */
public class PhoenixRebirth extends Technique {
    public static final int SLOT = 4;

    public PhoenixRebirth() {
        super("phoenix_rebirth", 0, true);
    }

    @Override
    public boolean isPassive() {
        return true;
    }

    @Override
    public void execute(TechniqueContext ctx) {}

    /**
     * Called when a player would die.
     *
     * @return true if the death was cancelled
     */
    public static boolean tryRevive(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        CosmoArmor armor = data.equippedArmor();
        if (armor == null) {
            return false;
        }
        Technique technique = TechniqueRegistry.of(armor, SLOT);
        if (!(technique instanceof PhoenixRebirth) || !data.isUnlocked(armor.id(), SLOT)) {
            return false;
        }
        long now = player.level().getGameTime();
        if (data.cooldownEnd(technique.id()) > now) {
            return false;
        }
        data.setCooldownEnd(technique.id(), now + TechniqueManager.cooldownTicks(technique, data));
        data.addMasteryUse(technique.id());
        player.setHealth(player.getMaxHealth() * 0.5f);
        player.removeAllEffects();
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        PlayerProgress.sync(player);

        VfxSender.of(VfxType.REVIVE).entity(player).color(armor.color()).duration(40).send(player.serverLevel());
        VfxSender.of(VfxType.OBJECT).entity(player).color(armor.color()).duration(40).text("phoenix_rebirth").send(player.serverLevel());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2f, 0.5f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.FIRE.get(), SoundSource.PLAYERS, 1.5f, 0.8f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), SoundSource.PLAYERS, 1.5f, 1.2f);
        player.displayClientMessage(Component.translatable("message.cosmocraft.rebirth").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);

        TechniqueContext ctx = new TechniqueContext(player, player.serverLevel(), data, armor, technique, PlayerProgress.cosmoDamageMultiplier(data));
        for (LivingEntity target : Combat.inRadius(ctx, player.position(), 5)) {
            target.igniteForSeconds(6);
            Combat.hit(ctx, target, 8.0f * (float) ctx.power(), player.position(), 1.4, 0.4, 2.5f);
        }
        return true;
    }
}
