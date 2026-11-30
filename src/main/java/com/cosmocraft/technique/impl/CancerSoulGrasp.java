package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Cancer T3 — Mãos do Yomotsu: hands of the dead rise from the ground and drag every enemy to one point. */
public class CancerSoulGrasp extends Technique {
    private static final double RADIUS = 7;

    public CancerSoulGrasp() {
        super("cancer_soul_grasp", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = Combat.lookPoint(ctx, 12);
        Fx.vortex(ctx, center, (float) RADIUS, 30, "phantom");
        Fx.object(ctx, "soul_hands", null, center, ctx.look(), 30, (float) RADIUS);
        Fx.sound(ctx, center, net.minecraft.sounds.SoundEvents.SOUL_ESCAPE.value(), 1.2f, 0.5f);
        ServerScheduler.repeat(0, 3, 10, i -> {
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Vec3 pull = center.subtract(target.position()).multiply(1, 0, 1);
                if (pull.length() > 0.8) {
                    Combat.applyVelocity(target, pull.normalize().scale(0.45).add(0, 0.05, 0));
                }
            }
        });
        ServerScheduler.later(30, () -> {
            Fx.explosion(ctx, center, 2.5f);
            for (LivingEntity target : Combat.inRadius(ctx, center, 3.5)) {
                Combat.hit(ctx, target, ctx.damage(), center, 0.4, 0.6, 2.0f);
            }
        });
    }
}
