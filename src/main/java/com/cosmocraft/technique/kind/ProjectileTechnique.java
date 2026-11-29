package com.cosmocraft.technique.kind;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** One big projectile, optionally exploding (Pegasus Comet, Phoenix Wing, Galaxian Explosion...). */
public abstract class ProjectileTechnique extends Technique {
    protected double speed = 1.2;
    protected float size = 1.0f;
    protected int style = CosmoProjectile.COMET;
    protected int life = 60;
    /** 0 = no explosion. */
    protected float explosionRadius = 0;
    protected float impactStrength = 2.0f;
    protected double knockback = 1.0;
    protected double lift = 0.3;
    protected boolean homing = false;
    protected double homingRange = 24;

    protected ProjectileTechnique(String id, int windup, boolean ultimate) {
        super(id, windup, ultimate);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(InteractionHand.MAIN_HAND, true);
        CosmoProjectile p = CosmoProjectile.create(ctx.level(), ctx.player(), ctx.handPos(), ctx.look().scale(speed), style, ctx.color(), size, life,
                new CosmoProjectile.Behavior() {
                    @Override
                    public boolean onHitEntity(CosmoProjectile projectile, LivingEntity target) {
                        if (explosionRadius <= 0) {
                            if (Combat.hit(ctx, target, ctx.damage(), projectile.position().subtract(projectile.getDeltaMovement()), knockback, lift, impactStrength)) {
                                onHit(ctx, target);
                            }
                        }
                        return false;
                    }

                    @Override
                    public void onEnd(CosmoProjectile projectile, Vec3 pos) {
                        if (explosionRadius > 0) {
                            explode(ctx, pos);
                        }
                        onEndAt(ctx, pos);
                    }
                });
        if (homing) {
            LivingEntity target = Combat.firstInSight(ctx, homingRange, 2.5);
            if (target == null) {
                var near = Combat.inCone(ctx, homingRange, 35);
                target = near.isEmpty() ? null : near.get(0);
            }
            if (target != null) {
                p.homing(target);
            }
        }
        ctx.level().addFreshEntity(p);
        onLaunch(ctx);
    }

    protected void explode(TechniqueContext ctx, Vec3 pos) {
        Fx.explosion(ctx, pos, explosionRadius);
        Fx.shockwave(ctx, pos, explosionRadius * 1.2f);
        Fx.sound(ctx, pos, com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), 1.4f, 1.1f);
        for (LivingEntity target : Combat.inRadius(ctx, pos, explosionRadius)) {
            double dist = target.position().distanceTo(pos);
            float falloff = (float) Math.max(0.4, 1 - dist / (explosionRadius + 1));
            if (Combat.hit(ctx, target, ctx.damage(falloff), pos, knockback, lift, impactStrength)) {
                onHit(ctx, target);
            }
        }
    }

    protected void onHit(TechniqueContext ctx, LivingEntity target) {}

    protected void onEndAt(TechniqueContext ctx, Vec3 pos) {}

    protected void onLaunch(TechniqueContext ctx) {}
}
