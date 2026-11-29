package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Black Knight (Ankoku Seinto): dark copy of a Bronze Saint with a black cloth, night only and rarer
 * (DESIGN: "Mobs"). Uses dark versions of the Pegasus techniques: the Black Meteor (a barrage of dark fists)
 * and the Shadow Rush.
 */
public class BlackKnight extends Monster {
    public static final int COLOR = 0x7A3CFF;
    public static final String CLOTH = "black_knight";

    private int meteorCooldown = 60;
    private int rushCooldown = 100;
    /** Ticks left of the current technique (windup + execution), 0 = none. */
    private int casting = 0;
    private int castType = 0;

    public BlackKnight(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        dress(EquipmentSlot.HEAD, ModRegistries.CLOTH_HELMET.get());
        dress(EquipmentSlot.CHEST, ModRegistries.CLOTH_CHESTPLATE.get());
        dress(EquipmentSlot.LEGS, ModRegistries.CLOTH_LEGGINGS.get());
        dress(EquipmentSlot.FEET, ModRegistries.CLOTH_BOOTS.get());
        xpReward = 20;
    }

    private void dress(EquipmentSlot slot, net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModRegistries.ARMOR_ID.get(), CLOTH);
        setItemSlot(slot, stack);
        setDropChance(slot, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (meteorCooldown > 0) {
            meteorCooldown--;
        }
        if (rushCooldown > 0) {
            rushCooldown--;
        }
        if (casting > 0) {
            casting--;
            if (target != null && target.isAlive()) {
                getLookControl().setLookAt(target, 60, 60);
                runTechnique(target);
            }
            return;
        }
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
            return;
        }
        double distance = distanceTo(target);
        if (meteorCooldown <= 0 && distance < 14) {
            startTechnique(1, 26);
            meteorCooldown = 140 + random.nextInt(60);
        } else if (rushCooldown <= 0 && distance > 4 && distance < 12) {
            startTechnique(2, 18);
            rushCooldown = 160 + random.nextInt(60);
        }
    }

    private void startTechnique(int type, int ticks) {
        castType = type;
        casting = ticks;
        getNavigation().stop();
        ServerLevel level = (ServerLevel) level();
        VfxSender.of(VfxType.CHARGE).entity(this).color(COLOR).duration(12).scale(1.0f).text("pegasus").send(level);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.0f, 0.7f);
    }

    /** Called every tick while casting; the first 12 ticks are the preparation. */
    private void runTechnique(LivingEntity target) {
        int elapsed = (castType == 1 ? 26 : 18) - casting;
        if (elapsed < 12) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (castType == 1) {
            // Black Meteor: dark fists and meteors
            if (elapsed == 12) {
                MobCombat.object(this, "pegasus_meteor", COLOR, 30);
            }
            swing(elapsed % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            MobCombat.shoot(this, target, CosmoProjectile.METEOR, COLOR, 0.5f, 2.0, 2.5f, 0.18);
            if (elapsed % 2 == 0) {
                level.playSound(null, getX(), getY(), getZ(), ModSounds.METEOR_SHOT.get(), SoundSource.HOSTILE, 0.6f, 1.2f);
            }
        } else if (castType == 2) {
            // Shadow Rush: dash through the target
            Vec3 dir = target.position().subtract(position());
            dir = new Vec3(dir.x, 0, dir.z).normalize();
            if (elapsed == 12) {
                VfxSender.of(VfxType.DASH).entity(this).color(COLOR).duration(8).text("dash").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.DASH.get(), SoundSource.HOSTILE, 1.0f, 0.8f);
            }
            setDeltaMovement(dir.scale(1.3).add(0, 0.05, 0));
            hurtMarked = true;
            if (distanceTo(target) < 1.8) {
                MobCombat.hit(this, target, 7, position(), 1.2, 1.8f, COLOR);
                casting = 0;
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(new ItemStack(ModRegistries.SHADOW_FRAGMENT.get(), 1 + random.nextInt(2)));
        if (random.nextFloat() < 0.15f) {
            spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 1));
        }
        if (random.nextFloat() < 0.3f) {
            spawnAtLocation(new ItemStack(ModRegistries.STAR_FRAGMENT.get(), 2));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_EQUIP_NETHERITE.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }
}
