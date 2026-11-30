package com.cosmocraft.player;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ArmorTier;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Levels, XP, points, attributes and the attribute modifiers they create. Server side. */
public final class PlayerProgress {
    private static final ResourceLocation HEALTH_ID = Cosmocraft.id("attribute_health");
    private static final ResourceLocation STRENGTH_ID = Cosmocraft.id("attribute_strength");
    private static final ResourceLocation DEFENSE_ID = Cosmocraft.id("attribute_defense");
    private static final ResourceLocation SPEED_ID = Cosmocraft.id("attribute_speed");
    private static final ResourceLocation KNOCKBACK_ID = Cosmocraft.id("bull_stance");

    private PlayerProgress() {}

    public static PlayerData data(Player player) {
        return player.getData(ModRegistries.PLAYER_DATA);
    }

    // ---------------- sync ----------------

    public static void sync(ServerPlayer player) {
        PlayerData data = data(player);
        data.dirty = false;
        data.urgent = false;
        data.lastSentCosmo = data.cosmo();
        net.minecraft.nbt.CompoundTag tag = data.serializeNBT(player.registryAccess());
        tag.put("client", com.cosmocraft.world.FastTravel.clientInfo(player));
        PacketDistributor.sendToPlayer(player, new Payloads.SyncData(tag));
    }

    // ---------------- derived values ----------------

    public static float maxCosmo(PlayerData data) {
        double max = CosmoConfig.COSMO_BASE_MAX.get() + data.attribute(CosmoAttribute.MAX_COSMO) * CosmoConfig.COSMO_MAX_PER_POINT.get();
        CosmoArmor armor = data.armor();
        if (armor != null && data.armorEquipped()) {
            max += CosmoConfig.TIER_BONUS.get(armor.tier()).cosmo().get();
        }
        max += com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.MAX_COSMO);
        return (float) max;
    }

    public static float cosmoRegenPerSecond(PlayerData data) {
        return (float) (CosmoConfig.COSMO_BASE_REGEN.get() + data.attribute(CosmoAttribute.COSMO_REGEN) * CosmoConfig.COSMO_REGEN_PER_POINT.get()
                + com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.COSMO_REGEN));
    }

    /** Technique damage multiplier from the Cosmo Damage attribute and the armor tier. */
    public static double cosmoDamageMultiplier(PlayerData data) {
        double mult = 1 + data.attribute(CosmoAttribute.COSMO_DAMAGE) * CosmoConfig.COSMO_DAMAGE_PER_POINT.get();
        CosmoArmor armor = data.armor();
        if (armor != null && data.armorEquipped()) {
            mult += CosmoConfig.TIER_BONUS.get(armor.tier()).cosmoDamage().get();
        }
        mult += com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.COSMO_DAMAGE);
        return mult;
    }

    /** Fraction of technique damage ignored. */
    public static double cosmoResistance(PlayerData data) {
        return Math.min(CosmoConfig.COSMO_RESIST_CAP.get(), data.attribute(CosmoAttribute.COSMO_RESISTANCE) * CosmoConfig.COSMO_RESIST_PER_POINT.get());
    }

    public static long xpForNextLevel(int level) {
        return Math.max(1, Math.round(CosmoConfig.XP_BASE.get() * Math.pow(level, CosmoConfig.XP_EXPONENT.get())));
    }

    // ---------------- XP and levels ----------------

    public static void addXp(ServerPlayer player, long amount) {
        if (amount <= 0) {
            return;
        }
        PlayerData data = data(player);
        int maxLevel = CosmoConfig.MAX_LEVEL.get();
        if (data.level() >= maxLevel) {
            return;
        }
        long xp = data.xp() + amount;
        int levelsGained = 0;
        while (data.level() + levelsGained < maxLevel && xp >= xpForNextLevel(data.level() + levelsGained)) {
            xp -= xpForNextLevel(data.level() + levelsGained);
            levelsGained++;
        }
        data.setXp(data.level() + levelsGained >= maxLevel ? 0 : xp);
        if (levelsGained > 0) {
            setLevel(player, data.level() + levelsGained, true);
        }
    }

    /** Sets the level, giving the points of the levels gained (or taking them back when lowering). */
    public static void setLevel(ServerPlayer player, int newLevel, boolean celebrate) {
        PlayerData data = data(player);
        newLevel = Math.max(1, Math.min(CosmoConfig.MAX_LEVEL.get(), newLevel));
        int oldLevel = data.level();
        int diff = newLevel - data.level();
        data.setLevel(newLevel);
        data.setPoints(data.points() + diff * CosmoConfig.POINTS_PER_LEVEL.get());
        if (diff > 0 && celebrate) {
            CosmoArmor armor = data.armor();
            int color = armor != null ? armor.color() : 0xFFE08A;
            VfxSender.of(VfxType.LEVEL_UP).entity(player).color(color).duration(40).send(player.serverLevel());
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 0.8f);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.LEVEL_UP.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
            player.displayClientMessage(Component.translatable("message.cosmocraft.level_up", newLevel,
                    diff * CosmoConfig.POINTS_PER_LEVEL.get()).withStyle(ChatFormatting.GOLD), false);
            player.setHealth(player.getMaxHealth());
            data.setCosmo(maxCosmo(data));
            announceUnlocks(player, oldLevel, newLevel);
        }
        com.cosmocraft.quest.QuestManager.onLevel(player);
        applyModifiers(player);
    }

    /** After a level up: announce the techniques that unlocked on the way (DESIGN: techniques unlock by level). */
    public static void announceUnlocks(ServerPlayer player, int oldLevel, int newLevel) {
        CosmoArmor armor = data(player).armor();
        if (armor == null) {
            return;
        }
        for (int slot = 0; slot < 5; slot++) {
            int at = CosmoConfig.unlockLevel(slot);
            if (oldLevel < at && newLevel >= at) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.technique_unlocked",
                        Component.translatable("technique.cosmocraft." + armor.techniques().get(slot))).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
                player.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
        }
    }

    /**
     * Players from before the change got their techniques with points: give those points back once
     * (old costs 0, 2, 3, 4, 6) and clear the paid unlocks, now that the level unlocks them.
     */
    public static void refundOldTechniquePoints(ServerPlayer player) {
        PlayerData data = data(player);
        if (data.techniqueRefundDone()) {
            return;
        }
        int[] oldCosts = {0, 2, 3, 4, 6};
        int refund = 0;
        for (String armorId : data.collection()) {
            int mask = data.unlockedMask(armorId);
            for (int slot = 0; slot < 5; slot++) {
                if ((mask & (1 << slot)) != 0) {
                    refund += oldCosts[slot];
                }
            }
            data.resetUnlocks(armorId);
        }
        data.setTechniqueRefundDone(true);
        if (refund > 0) {
            data.setPoints(data.points() + refund);
            player.displayClientMessage(Component.translatable("message.cosmocraft.technique_refund", refund).withStyle(ChatFormatting.GOLD), false);
        }
    }

    // ---------------- points ----------------

    public static void spendPoint(ServerPlayer player, int attributeIndex) {
        if (attributeIndex < 0 || attributeIndex >= CosmoAttribute.VALUES.length) {
            return;
        }
        PlayerData data = data(player);
        CosmoAttribute attribute = CosmoAttribute.VALUES[attributeIndex];
        if (data.points() <= 0 || data.attribute(attribute) >= CosmoConfig.MAX_POINTS_PER_ATTRIBUTE.get()) {
            return;
        }
        data.setPoints(data.points() - 1);
        data.setAttribute(attribute, data.attribute(attribute) + 1);
        applyModifiers(player);
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    /** Techniques now unlock by level: an old unlock request only says at which level. */
    public static void unlockTechnique(ServerPlayer player, int slot) {
        if (slot >= 0 && slot < 5) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.technique_locked", CosmoConfig.unlockLevel(slot)).withStyle(ChatFormatting.RED), true);
        }
    }

    /** Gives back every point spent in attributes and in techniques of every armor. */
    public static void refundAllPoints(ServerPlayer player) {
        PlayerData data = data(player);
        int refund = data.spentAttributePoints();
        for (CosmoAttribute attribute : CosmoAttribute.VALUES) {
            data.setAttribute(attribute, 0);
        }
        data.setPoints(data.points() + refund);
        applyModifiers(player);
    }

    // ---------------- attribute modifiers ----------------

    /** Re-applies every modifier from attributes, armor tier and buffs. Call after any change. */
    public static void applyModifiers(ServerPlayer player) {
        PlayerData data = data(player);
        CosmoArmor armor = data.equippedArmor();
        CosmoConfig.TierBonus tier = armor != null ? CosmoConfig.TIER_BONUS.get(armor.tier()) : null;

        double health = data.attribute(CosmoAttribute.HEALTH) * CosmoConfig.HEALTH_PER_POINT.get() + (tier != null ? tier.health().get() : 0);
        double strength = data.attribute(CosmoAttribute.STRENGTH) * CosmoConfig.STRENGTH_PER_POINT.get() + (tier != null ? tier.strength().get() : 0);
        double defense = data.attribute(CosmoAttribute.DEFENSE) * CosmoConfig.DEFENSE_PER_POINT.get() + (tier != null ? tier.defense().get() : 0);
        double speed = data.attribute(CosmoAttribute.SPEED) * CosmoConfig.SPEED_PER_POINT.get() + (tier != null ? tier.speed().get() : 0);
        health += com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.HEALTH);
        defense += com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.DEFENSE);
        if (data.auraOn()) {
            defense += CosmoConfig.AURA_ARMOR.get();
        }
        speed += com.cosmocraft.economy.GearManager.bonus(data, com.cosmocraft.economy.Gear.StatType.SPEED);

        set(player, Attributes.MAX_HEALTH, HEALTH_ID, health, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, STRENGTH_ID, strength, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ARMOR, DEFENSE_ID, defense, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, SPEED_ID, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        boolean stance = data.hasBuff(Buff.BULL_STANCE, player.level().getGameTime());
        set(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, stance ? 1.0 : 0.0, AttributeModifier.Operation.ADD_VALUE);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        float max = maxCosmo(data);
        if (data.cosmo() > max) {
            data.setCosmo(max);
        }
        data.dirty = true;
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (amount == 0) {
            instance.removeModifier(id);
        } else {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    /** Tier helper for messages. */
    public static Component tierName(ArmorTier tier) {
        return Component.translatable(tier.translationKey()).withStyle(tier.formatting());
    }
}
