package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;

/** Scorpio T2 — Restrição: the gaze of the Scorpion paralyses the enemies in front. */
public class ScorpioRestriction extends Technique {
    public ScorpioRestriction() {
        super("scorpio_restriction", 6, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHARGE.get(), 1.0f, 1.6f);
        for (LivingEntity target : Combat.inCone(ctx, 10, 40)) {
            Combat.lock(target, 60);
            Fx.object(ctx, "restriction", target, target.position(), ctx.look(), 60, 1);
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0, 0, 0.6f);
        }
    }
}
