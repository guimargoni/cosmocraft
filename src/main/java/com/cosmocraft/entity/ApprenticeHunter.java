package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Apprentice hunter: a young Cosmo user who hunts aspirants from a distance with small Cosmo arrows,
 * keeping away when the player comes close. Day only, near ruins (DESIGN: "Mobs").
 */
public class ApprenticeHunter extends Monster implements RangedAttackMob {
    public static final int COLOR = 0xE8C060;

    public ApprenticeHunter(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        // hunter in green and brown leather with a hood
        MobGear.wear(this, EquipmentSlot.HEAD, Items.LEATHER_HELMET, 0x3E5A2A);
        MobGear.wear(this, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, 0x5C7A34);
        MobGear.wear(this, EquipmentSlot.FEET, Items.LEATHER_BOOTS, 0x4A3020);
        setDropChance(EquipmentSlot.MAINHAND, 0);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 18)
                .add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 4.5f, 1.0, 1.25));
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 30, 50, 14f));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        swing(InteractionHand.MAIN_HAND);
        MobCombat.shoot(this, target, CosmoProjectile.STAR, COLOR, 0.4f, 1.5, 3.0f, 0.06);
        level().playSound(null, getX(), getY(), getZ(), ModSounds.METEOR_SHOT.get(), SoundSource.HOSTILE, 0.8f, 1.3f);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (random.nextFloat() < 0.03f) {
            spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 0));
        }
        if (random.nextFloat() < 0.35f) {
            spawnAtLocation(new ItemStack(ModRegistries.STAR_FRAGMENT.get()));
        }
        if (random.nextFloat() < 0.45f) {
            spawnAtLocation(new ItemStack(ModRegistries.HEALING_HERB.get(), 1 + random.nextInt(2)));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WANDERING_TRADER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
