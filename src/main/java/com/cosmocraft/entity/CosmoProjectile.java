package com.cosmocraft.entity;

import java.util.function.Consumer;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.technique.Combat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Projectile used by every projectile technique. It has no model: the client draws it with particles
 * according to its {@link #style()}. What happens on hit is decided on the server by a {@link Behavior}.
 */
public class CosmoProjectile extends Projectile {
    /** Visual styles (client particles). */
    public static final int METEOR = 0, COMET = 1, DRAGON = 2, ICE_SHARD = 3, LIGHTNING = 4, FIRE_BIRD = 5, STAR = 6, GALAXY = 7,
            /** Silver Saints: a crescent of wind, a black feather, a crow, the eagle of light. */
            WIND_BLADE = 8, FEATHER = 9, CROW = 10, EAGLE = 11;

    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(CosmoProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CosmoProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(CosmoProjectile.class, EntityDataSerializers.FLOAT);

    /** Client particle hook, set by the client setup (keeps client classes out of this common class). */
    public static Consumer<CosmoProjectile> clientTick = p -> {};

    /** Server-side hit logic. */
    public interface Behavior {
        /** @return true to keep flying (piercing). */
        boolean onHitEntity(CosmoProjectile projectile, LivingEntity target);

        void onEnd(CosmoProjectile projectile, Vec3 pos);
    }

    private Behavior behavior;
    private int life = 40;
    private LivingEntity homingTarget;
    private double speed;
    private final java.util.Set<Integer> alreadyHit = new java.util.HashSet<>();

    /** This one will not hit that entity again (it was already hit point-blank by the same punch). */
    public void skip(Entity entity) {
        alreadyHit.add(entity.getId());
    }

    public CosmoProjectile(EntityType<? extends CosmoProjectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static CosmoProjectile create(Level level, Entity owner, Vec3 pos, Vec3 velocity, int style, int color, float size, int life, Behavior behavior) {
        CosmoProjectile p = new CosmoProjectile(ModRegistries.COSMO_PROJECTILE.get(), level);
        p.setOwner(owner);
        p.setPos(pos);
        p.setDeltaMovement(velocity);
        p.speed = velocity.length();
        p.entityData.set(STYLE, style);
        p.entityData.set(COLOR, color);
        p.entityData.set(SIZE, size);
        p.refreshDimensions();
        p.life = life;
        p.behavior = behavior;
        return p;
    }

    public CosmoProjectile homing(LivingEntity target) {
        this.homingTarget = target;
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STYLE, METEOR);
        builder.define(COLOR, 0xFFFFFF);
        builder.define(SIZE, 0.5f);
    }

    public int style() {
        return entityData.get(STYLE);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = size();
        return EntityDimensions.scalable(s, s);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick.accept(this);
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (behavior == null || --life <= 0) {
            end(position());
            return;
        }
        if (homingTarget != null && homingTarget.isAlive()) {
            Vec3 to = homingTarget.position().add(0, homingTarget.getBbHeight() * 0.5, 0).subtract(position());
            Vec3 dir = getDeltaMovement().normalize().lerp(to.normalize(), 0.3).normalize();
            setDeltaMovement(dir.scale(speed));
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
            if (isRemoved()) {
                return;
            }
        }
        setPos(position().add(getDeltaMovement()));
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !alreadyHit.contains(target.getId()) && Combat.canHit(getOwner(), target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (result.getEntity() instanceof LivingEntity living) {
            alreadyHit.add(living.getId());
            if (!behavior.onHitEntity(this, living)) {
                end(result.getLocation());
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        end(result.getLocation());
    }

    private void end(Vec3 pos) {
        if (behavior != null) {
            Behavior b = behavior;
            behavior = null;
            b.onEnd(this, pos);
        }
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
