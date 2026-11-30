package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

/** Sagittarius T1 — Flecha Dourada: the golden bow of Sagittarius shoots an arrow of light. */
public class SagittariusGoldenArrow extends ProjectileTechnique {
    public SagittariusGoldenArrow() {
        super("sagittarius_golden_arrow", 8, false);
        speed = 3.2;
        size = 0.7f;
        style = CosmoProjectile.STAR;
        life = 16;
        explosionRadius = 1.2f;
        impactStrength = 2.0f;
        knockback = 1.4;
        lift = 0.3;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 1.2f, 0.7f);
    }
}
