package com.cosmocraft.technique.kind;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Burst of many small projectiles (Pegasus Meteor, Diamond Dust, Stardust Revolution...). */
public abstract class VolleyTechnique extends Technique {
    protected int count = 12;
    protected int interval = 1;
    protected double spreadDegrees = 10;
    protected double speed = 2.0;
    protected float size = 0.35f;
    protected int style = CosmoProjectile.METEOR;
    protected int life = 25;
    protected float impactStrength = 0.6f;
    protected double knockback = 0.15;
    protected int perShot = 1;

    protected VolleyTechnique(String id, int windup, boolean ultimate) {
        super(id, windup, ultimate);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ServerScheduler.repeat(0, interval, count, i -> {
            if (!ctx.player().isAlive()) {
                return;
            }
            ctx.player().swing(i % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            for (int s = 0; s < perShot; s++) {
                fire(ctx, i);
            }
            onShot(ctx, i);
        });
    }

    protected void fire(TechniqueContext ctx, int index) {
        Vec3[] aim = aim(ctx, index);
        Vec3 start = aim[0], dir = aim[1];
        CosmoProjectile p = CosmoProjectile.create(ctx.level(), ctx.player(), start, dir.scale(speed), style, ctx.color(), size, life,
                new CosmoProjectile.Behavior() {
                    @Override
                    public boolean onHitEntity(CosmoProjectile projectile, LivingEntity target) {
                        if (Combat.hit(ctx, target, ctx.damage(), projectile.position().subtract(projectile.getDeltaMovement()), knockback, 0.05, impactStrength)) {
                            onHit(ctx, target);
                        }
                        return false;
                    }

                    @Override
                    public void onEnd(CosmoProjectile projectile, Vec3 pos) {
                        onEndAt(ctx, pos);
                    }
                });
        for (LivingEntity hit : hitPointBlank(ctx, start)) {
            p.skip(hit);
        }
        ctx.level().addFreshEntity(p);
    }

    /**
     * The punches leave from a little in front of the body: an enemy standing closer than that (pressed against the
     * player) would be behind where they appear and never be hit. Whoever stands in that gap takes the punch at once.
     */
    private java.util.List<LivingEntity> hitPointBlank(TechniqueContext ctx, Vec3 start) {
        java.util.List<LivingEntity> hits = new java.util.ArrayList<>();
        var player = ctx.player();
        Vec3 from = player.position().add(0, player.getBbHeight() * 0.55, 0);
        var box = new net.minecraft.world.phys.AABB(from, start).inflate(0.6);
        for (LivingEntity target : ctx.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && Combat.canHit(player, e))) {
            var body = target.getBoundingBox().inflate(Math.max(0.3, size));
            if (body.contains(start) || body.clip(from, start).isPresent()) {
                hits.add(target);
                if (Combat.hit(ctx, target, ctx.damage(), from, knockback, 0.05, impactStrength)) {
                    onHit(ctx, target);
                }
            }
        }
        return hits;
    }

    /** Where one projectile leaves from and where it goes: by default from the hand, in a fan of spreadDegrees. */
    protected Vec3[] aim(TechniqueContext ctx, int index) {
        var random = ctx.player().getRandom();
        Vec3 look = ctx.look();
        double yaw = Math.toRadians((random.nextDouble() - 0.5) * 2 * spreadDegrees);
        double pitch = Math.toRadians((random.nextDouble() - 0.5) * 2 * spreadDegrees * 0.6);
        Vec3 dir = look.yRot((float) yaw).xRot((float) pitch).normalize();
        Vec3 start = ctx.handPos().add((random.nextDouble() - 0.5) * 0.6, (random.nextDouble() - 0.5) * 0.4, (random.nextDouble() - 0.5) * 0.6);
        return new Vec3[] {start, dir};
    }

    /** Extra effect on each target hit. */
    protected void onHit(TechniqueContext ctx, LivingEntity target) {}

    /** Called where each projectile ends. */
    protected void onEndAt(TechniqueContext ctx, Vec3 pos) {}

    /** Called after each shot (sounds). */
    protected void onShot(TechniqueContext ctx, int index) {}
}
