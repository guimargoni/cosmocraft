package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.world.entity.LivingEntity;

/** Scorpio T4 — Catorze Agulhas: the fourteen stars of the Scorpion, one sting after the other. */
public class ScorpioFourteenNeedles extends VolleyTechnique {
    public ScorpioFourteenNeedles() {
        super("scorpio_fourteen_needles", 8, false);
        count = 14;
        interval = 2;
        spreadDegrees = 6;
        speed = 3.0;
        size = 0.35f;
        style = CosmoProjectile.STAR;
        life = 10;
        impactStrength = 0.7f;
        knockback = 0.05;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 0.4f, 1.7f + index * 0.03f);
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        int marks = ScarletMarks.add(target);
        Fx.object(ctx, "scarlet_mark", target, target.position(), ctx.look(), 20, marks);
    }
}
