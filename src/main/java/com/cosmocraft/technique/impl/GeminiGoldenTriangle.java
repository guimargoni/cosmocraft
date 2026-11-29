package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Gemini T4 — Triângulo Dourado (Golden Triangle): a golden triangle opens where the player looks and sucks enemies in. */
public class GeminiGoldenTriangle extends Technique {
    private static final double RADIUS = 6;
    private static final int DURATION = 60;

    public GeminiGoldenTriangle() {
        super("gemini_golden_triangle", 12, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = Combat.lookPoint(ctx, 20).add(0, 0.5, 0);
        Fx.vortex(ctx, center, (float) RADIUS, DURATION, "triangle");
        Fx.object(ctx, "golden_triangle", null, center, ctx.look(), DURATION, (float) RADIUS * 0.9f);
        Fx.sound(ctx, center, com.cosmocraft.core.ModSounds.CHARGE.get(), 1.4f, 0.7f);
        ServerScheduler.repeat(0, 5, DURATION / 5, i -> {
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS + 2)) {
                Vec3 pull = center.subtract(target.position()).normalize().scale(0.45);
                Combat.applyVelocity(target, pull.add(0, 0.08, 0));
                if (i % 3 == 0) {
                    Combat.hit(ctx, target, ctx.damage(), center, 0, 0, 0.8f);
                }
            }
        });
        ServerScheduler.later(DURATION, () -> {
            Fx.explosion(ctx, center, (float) RADIUS * 0.7f);
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(2.0), center, 1.6, 0.8, 2.6f);
            }
        });
    }
}
