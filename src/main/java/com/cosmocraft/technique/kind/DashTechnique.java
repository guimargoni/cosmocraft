package com.cosmocraft.technique.kind;

import java.util.HashSet;
import java.util.Set;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The player rushes forward and damages whoever is in the way (Pegasus Rush, Flying Dragon, Bull Charge...). */
public abstract class DashTechnique extends Technique {
    protected int ticks = 6;
    protected double speed = 1.6;
    /** Fixed vertical component of the direction; NaN = follow where the player looks. */
    protected double pitchY = 0.0;
    protected double hitRadius = 1.6;
    protected double knockback = 1.2;
    protected double lift = 0.35;
    protected float impactStrength = 1.6f;
    protected String trailStyle = "dash";
    protected float endShockwave = 0;

    protected DashTechnique(String id, int windup, boolean ultimate) {
        super(id, windup, ultimate);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 look = ctx.look();
        Vec3 dir = Double.isNaN(pitchY) ? look.normalize() : new Vec3(look.x, 0, look.z).normalize().add(0, pitchY, 0).normalize();
        Set<Integer> hit = new HashSet<>();
        Fx.dash(ctx, ticks + 4, trailStyle);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.DASH.get(), 1.2f, 0.8f);
        ctx.player().invulnerableTime = Math.max(ctx.player().invulnerableTime, ticks + 2);
        ServerScheduler.repeat(0, 1, ticks, i -> {
            var player = ctx.player();
            if (!player.isAlive()) {
                return;
            }
            player.setDeltaMovement(dir.scale(speed));
            player.hurtMarked = true;
            player.fallDistance = 0;
            Vec3 center = player.position().add(0, 0.9, 0);
            for (LivingEntity target : Combat.inRadius(ctx, center, hitRadius)) {
                if (hit.add(target.getId()) && Combat.hit(ctx, target, ctx.damage(), player.position(), knockback, lift, impactStrength)) {
                    onHit(ctx, target);
                }
            }
            onDashTick(ctx, i, player.position());
            if (i == ticks - 1) {
                ServerScheduler.later(1, () -> {
                    player.setDeltaMovement(player.getDeltaMovement().scale(0.3));
                    player.hurtMarked = true;
                    if (endShockwave > 0) {
                        Fx.shockwave(ctx, player.position(), endShockwave);
                    }
                    onEnd(ctx, player.position());
                });
            }
        });
    }

    protected void onHit(TechniqueContext ctx, LivingEntity target) {}

    protected void onDashTick(TechniqueContext ctx, int index, Vec3 pos) {}

    protected void onEnd(TechniqueContext ctx, Vec3 pos) {}
}
