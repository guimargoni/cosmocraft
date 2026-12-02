package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.world.entity.LivingEntity;

/** Scorpio T1 — Agulha Escarlate: the red nail of the index finger stings; each sting is a mark for Antares. */
public class ScorpioScarletNeedle extends ProjectileTechnique {
    public ScorpioScarletNeedle() {
        super("scorpio_scarlet_needle", 4, false);
        speed = 3.0;
        size = 0.4f;
        style = CosmoProjectile.STAR;
        life = 10;
        impactStrength = 1.2f;
        knockback = 0.2;
        lift = 0.1;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 0.8f, 2.0f);
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        int marks = ScarletMarks.add(target);
        Fx.object(ctx, "scarlet_mark", target, target.position(), ctx.look(), 20, marks);
    }
}
