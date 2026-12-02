package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.world.entity.LivingEntity;

/** Scorpio T3 — Ferrão Veloz: a scarlet dash, every enemy crossed gets a mark. */
public class ScorpioStingerDash extends DashTechnique {
    public ScorpioStingerDash() {
        super("scorpio_stinger_dash", 4, false);
        ticks = 6;
        speed = 1.8;
        hitRadius = 1.7;
        knockback = 0.8;
        lift = 0.2;
        impactStrength = 1.4f;
        trailStyle = "dash";
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        int marks = ScarletMarks.add(target);
        com.cosmocraft.technique.Fx.object(ctx, "scarlet_mark", target, target.position(), ctx.look(), 20, marks);
    }
}
