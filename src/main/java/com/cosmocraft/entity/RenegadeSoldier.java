package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Renegade soldier: deserter of the Sanctuary roaming the roads in small groups, day and night (DESIGN: "Mobs"). */
public class RenegadeSoldier extends Monster {
    public RenegadeSoldier(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(level.random.nextInt(3) == 0 ? Items.STONE_SWORD : Items.IRON_SWORD));
        // a readable silhouette: bronze-like helmet and a red tunic
        MobGear.wear(this, EquipmentSlot.HEAD, Items.CHAINMAIL_HELMET, -1);
        MobGear.wear(this, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, 0x8E2222);
        MobGear.wear(this, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, 0x5A3A22);
        setDropChance(EquipmentSlot.MAINHAND, 0);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (random.nextFloat() < 0.03f) {
            spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 0));
        }
        if (random.nextFloat() < 0.4f) {
            spawnAtLocation(new ItemStack(ModRegistries.STAR_FRAGMENT.get(), 1 + random.nextInt(2)));
        }
        if (random.nextFloat() < 0.25f) {
            spawnAtLocation(new ItemStack(ModRegistries.HEALING_HERB.get()));
        }
        if (random.nextFloat() < 0.3f) {
            spawnAtLocation(new ItemStack(Items.IRON_NUGGET, 1 + random.nextInt(3)));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }
}
