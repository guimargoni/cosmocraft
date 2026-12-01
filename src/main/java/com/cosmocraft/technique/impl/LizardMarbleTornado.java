package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lizard T5 (ultimate) — Tornado de Mármore: a great tornado lifts everything around Misty and throws it down at the end. */
public class LizardMarbleTornado extends Technique {
    private static final int DURATION = 60;
    private static final double RADIUS = 8;

    public LizardMarbleTornado() {
        super("lizard_marble_tornado", 16, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = ctx.player().position();
        Fx.vortex(ctx, center, (float) RADIUS, DURATION, "wind");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.WIND.get(), 1.4f, 0.7f);
        ServerScheduler.repeat(0, 5, DURATION / 5, i -> {
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Vec3 pull = center.subtract(target.position());
                Vec3 tangent = new Vec3(-pull.z, 0, pull.x).normalize().scale(0.45);
                Combat.applyVelocity(target, pull.normalize().scale(0.25).add(tangent).add(0, 0.22, 0));
                if (i % 2 == 0) {
                    Combat.hit(ctx, target, ctx.damage(0.35), center, 0, 0.05, 0.5f);
                }
            }
        });
        ServerScheduler.later(DURATION + 2, () -> {
            Fx.explosion(ctx, center, (float) RADIUS);
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS + 2)) {
                Combat.applyVelocity(target, new Vec3(0, -2.0, 0));
                Combat.hit(ctx, target, ctx.damage(), center, 1.2, 0, 2.0f);
            }
        });
    }
}
