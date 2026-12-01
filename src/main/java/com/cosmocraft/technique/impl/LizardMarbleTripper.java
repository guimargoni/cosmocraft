package com.cosmocraft.technique.impl;

import java.util.List;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Lizard T4 — Marble Tripper: the wind rises under the enemies in front of Misty, throws them high into the air
 * and lets them fall hard on the ground.
 */
public class LizardMarbleTripper extends Technique {
    private static final double RADIUS = 5;

    public LizardMarbleTripper() {
        super("lizard_marble_tripper", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = ctx.player().position().add(ctx.look().multiply(1, 0, 1).normalize().scale(4));
        Fx.vortex(ctx, center, (float) RADIUS, 30, "wind");
        Fx.sound(ctx, center, com.cosmocraft.core.ModSounds.WIND.get(), 1.2f, 0.9f);
        List<LivingEntity> caught = Combat.inRadius(ctx, center, RADIUS);
        ServerScheduler.later(6, () -> {
            for (LivingEntity target : caught) {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(0.4), center, 0, 0, 0.6f);
                    Combat.applyVelocity(target, new Vec3(0, 1.25, 0));
                }
            }
        });
        ServerScheduler.later(20, () -> {
            for (LivingEntity target : caught) {
                if (target.isAlive()) {
                    Combat.applyVelocity(target, new Vec3(0, -2.2, 0));
                }
            }
        });
        ServerScheduler.later(27, () -> {
            for (LivingEntity target : caught) {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(), target.position().add(0, 1, 0), 0.2, 0, 1.4f);
                    Fx.impact(ctx, target.position(), 1.2f);
                }
            }
        });
    }
}
