package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Base of the Gold Saints of the 12 Houses: gold cloth of their House, boss bar with the title, health and damage
 * from the House and the mode, golden death. Each House adds its own mechanic in {@link #fight}.
 */
public abstract class GoldSaintBoss extends Monster {
    public static final int GOLD = 0xFFD54A;
    private static final EntityDataAccessor<String> CLOTH = SynchedEntityData.defineId(GoldSaintBoss.class, EntityDataSerializers.STRING);
    /** Look of the Saint (skin texture saint_<skin>): hair, skin and eyes like in the anime. */
    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(GoldSaintBoss.class, EntityDataSerializers.STRING);

    protected final ServerBossEvent bossBar;
    public float damageScale = 1f;
    /** Health above the cap of 1024 becomes toughness: incoming damage is divided by this. */
    public float toughness = 1f;
    /** Chance to give the Gold cloth of the House to each player (set by the dungeon). */
    public float clothChance = 0.1f;
    public int runId = -1;

    protected GoldSaintBoss(EntityType<? extends Monster> type, Level level, String cloth, String nameKey) {
        super(type, level);
        bossBar = new ServerBossEvent(Component.translatable(nameKey), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
        entityData.set(CLOTH, cloth);
        entityData.set(SKIN, cloth);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (slot == EquipmentSlot.HEAD && !helmet()) {
                continue; // the face and hair show, like in the anime
            }
            var item = switch (slot) {
                case HEAD -> ModRegistries.CLOTH_HELMET.get();
                case CHEST -> ModRegistries.CLOTH_CHESTPLATE.get();
                case LEGS -> ModRegistries.CLOTH_LEGGINGS.get();
                default -> ModRegistries.CLOTH_BOOTS.get();
            };
            ItemStack stack = new ItemStack(item);
            stack.set(ModRegistries.ARMOR_ID.get(), cloth);
            setItemSlot(slot, stack);
            setDropChance(slot, 0);
        }
        xpReward = 500;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLOTH, "aries");
        builder.define(SKIN, "aries");
    }

    public String cloth() {
        return entityData.get(CLOTH);
    }

    public String skin() {
        return entityData.get(SKIN);
    }

    public void setSkin(String skin) {
        entityData.set(SKIN, skin);
    }

    /** Whether the Saint wears the helmet of the cloth (most show their face and hair, like in the anime). */
    protected boolean helmet() {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 16)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95);
    }

    public ServerBossEvent bossBar() {
        return bossBar;
    }

    public void scale(double health, float damage) {
        toughness = (float) Math.max(1, health / 1024);
        health = Math.min(health, 1024);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth((float) health);
        damageScale = damage;
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7 * damage);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        fight((ServerLevel) level(), target != null && target.isAlive() ? target : null);
    }

    /** The mechanic of the House, every tick (target may be null). */
    protected abstract void fight(ServerLevel level, LivingEntity target);

    /** True when the hit comes from the front of the boss. */
    protected boolean fromFront(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return false;
        }
        Vec3 look = getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 to = from.subtract(position()).multiply(1, 0, 1).normalize();
        return look.dot(to) > 0.35;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(new ItemStack(ModRegistries.STAR_FRAGMENT.get(), 8 + random.nextInt(6)));
        spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 4));
        if (random.nextFloat() < 0.4f) {
            spawnAtLocation(new ItemStack(ModRegistries.DESTINY_STONE.get()));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount / toughness);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(GOLD).scale(5).send(level);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(GOLD).duration(60).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.GOLD_FANFARE.get(), SoundSource.HOSTILE, 1.5f, 0.8f);
            com.cosmocraft.world.dungeon.HousesManager.onGoldDeath(this);
        }
        bossBar.removeAllPlayers();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bossBar.removeAllPlayers();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("DamageScale", damageScale);
        tag.putFloat("Toughness", toughness);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damageScale = tag.contains("DamageScale") ? tag.getFloat("DamageScale") : 1f;
        toughness = tag.contains("Toughness") ? Math.max(1, tag.getFloat("Toughness")) : 1f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_EQUIP_GOLD.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }
}
