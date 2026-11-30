package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Bronze Saint of the Galactic War tournament (Act 1). Wears one of the Bronze cloths and fights with a weaker
 * version of its first technique, with the same 3D effect. Only fights the player who challenged it.
 */
public class ArenaFighter extends Monster {
    /** cloth id, projectile style, object script, color */
    private static final Object[][] STYLES = {
            {"pegasus", CosmoProjectile.METEOR, "pegasus_meteor", 0x7FD8FF},
            {"dragon", CosmoProjectile.DRAGON, "dragon_rising_dragon", 0x3DDC84},
            {"cygnus", CosmoProjectile.ICE_SHARD, "cygnus_diamond_dust", 0xCFF4FF},
            {"andromeda", CosmoProjectile.STAR, "andromeda_nebula_chain", 0xFF7FC8},
            {"phoenix", CosmoProjectile.FIRE_BIRD, "phoenix_phoenix_wing", 0xFF8A2A},
    };
    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(ArenaFighter.class, EntityDataSerializers.INT);

    private int techniqueCooldown = 50;
    private int casting = 0;

    public ArenaFighter(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STYLE, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    /** Chooses the cloth (0 Pegasus .. 4 Phoenix) and dresses the fighter. */
    public void setStyle(int style) {
        style = Math.floorMod(style, STYLES.length);
        entityData.set(STYLE, style);
        String cloth = (String) STYLES[style][0];
        dress(EquipmentSlot.HEAD, ModRegistries.CLOTH_HELMET.get(), cloth);
        dress(EquipmentSlot.CHEST, ModRegistries.CLOTH_CHESTPLATE.get(), cloth);
        dress(EquipmentSlot.LEGS, ModRegistries.CLOTH_LEGGINGS.get(), cloth);
        dress(EquipmentSlot.FEET, ModRegistries.CLOTH_BOOTS.get(), cloth);
    }

    public int style() {
        return entityData.get(STYLE);
    }

    public String cloth() {
        return (String) STYLES[style()][0];
    }

    private void dress(EquipmentSlot slot, net.minecraft.world.item.Item item, String cloth) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModRegistries.ARMOR_ID.get(), cloth);
        setItemSlot(slot, stack);
        setDropChance(slot, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (techniqueCooldown > 0) {
            techniqueCooldown--;
        }
        if (target == null || !target.isAlive()) {
            return;
        }
        Object[] style = STYLES[style()];
        int color = (int) style[3];
        ServerLevel level = (ServerLevel) level();
        if (casting > 0) {
            casting--;
            getLookControl().setLookAt(target, 60, 60);
            int elapsed = 24 - casting;
            if (elapsed == 12) {
                MobCombat.object(this, (String) style[2], color, 24);
            }
            if (elapsed >= 12 && elapsed % 3 == 0) {
                swing(elapsed % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                MobCombat.shoot(this, target, (int) style[1], color, 0.5f, 1.6, 2.0f, 0.12);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.METEOR_SHOT.get(), SoundSource.HOSTILE, 0.6f, 1.1f);
            }
            return;
        }
        if (techniqueCooldown <= 0 && distanceTo(target) < 14 && hasLineOfSight(target)) {
            casting = 24;
            techniqueCooldown = 110 + random.nextInt(50);
            getNavigation().stop();
            VfxSender.of(VfxType.CHARGE).entity(this).color(color).duration(12).scale(1.0f).text(cloth()).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
        }
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            com.cosmocraft.world.act1.Act1.onFighterDeath(this);
        }
    }

    /** Spawn position helper: faces the player. */
    public void faceToward(Vec3 pos) {
        double dx = pos.x - getX(), dz = pos.z - getZ();
        float yaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Style", style());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStyle(tag.getInt("Style"));
    }
}
