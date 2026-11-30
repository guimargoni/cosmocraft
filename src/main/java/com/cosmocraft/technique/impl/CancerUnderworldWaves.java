package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Cancer T5 — Ondas do Inferno (Sekishiki Meikai Ha): the finger points and the souls of the enemies are torn out
 * and sent to the hill of Yomotsu; their bodies float, empty, and then fall.
 */
public class CancerUnderworldWaves extends Technique {
    private static final double RANGE = 16;

    public CancerUnderworldWaves() {
        super("cancer_underworld_waves", 20, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        var targets = Combat.inCone(ctx, RANGE, 40);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.SOUL_ESCAPE.value(), 1.6f, 0.5f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), 1.0f, 0.6f);
        for (LivingEntity target : targets) {
            Combat.lock(target, 50);
            Combat.applyVelocity(target, new Vec3(0, 0.35, 0));
            Fx.object(ctx, "soul_torn", target, target.position(), ctx.look(), 50, 1);
            Combat.hit(ctx, target, ctx.damage(0.3), ctx.player().position(), 0, 0.2, 2.0f);
        }
        ServerScheduler.later(45, () -> {
            for (LivingEntity target : targets) {
                if (target.isAlive()) {
                    Fx.explosion(ctx, target.position().add(0, 1, 0), 1.5f);
                    Combat.hit(ctx, target, ctx.damage(0.8), target.position().add(0, 3, 0), 0, -0.8, 3.0f);
                }
            }
        });
    }
}
