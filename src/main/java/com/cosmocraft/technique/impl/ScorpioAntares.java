package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;

/** Scorpio T5 — Antares: the fifteenth sting, on the heart of the Scorpion; the more marks, the deadlier. */
public class ScorpioAntares extends Technique {
    public ScorpioAntares() {
        super("scorpio_antares", 18, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 18, 1.5);
        Fx.beam(ctx, ctx.handPos(), ctx.look(), 18, 0.8f, 8, "horn");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.4f, 1.6f);
        if (target == null) {
            return;
        }
        int marks = ScarletMarks.take(target);
        Fx.object(ctx, "antares_hit", target, target.position(), ctx.look(), 30, 1 + marks * 0.1f);
        Fx.explosion(ctx, target.position().add(0, 1, 0), 1.5f + marks * 0.15f);
        Combat.hit(ctx, target, ctx.damage(1 + marks * 0.12), ctx.player().position(), 1.8, 0.5, 4.0f);
    }
}
