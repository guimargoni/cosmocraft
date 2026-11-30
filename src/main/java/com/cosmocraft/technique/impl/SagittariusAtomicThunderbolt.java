package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Sagittarius T3 — Trovão Atômico: the punches of Aiolos, a storm of golden light in a narrow fan. */
public class SagittariusAtomicThunderbolt extends VolleyTechnique {
    public SagittariusAtomicThunderbolt() {
        super("sagittarius_atomic_thunderbolt", 8, false);
        count = 10;
        interval = 1;
        perShot = 2;
        spreadDegrees = 14;
        speed = 2.6;
        size = 0.5f;
        style = CosmoProjectile.LIGHTNING;
        life = 12;
        impactStrength = 0.7f;
        knockback = 0.2;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 3 == 0) {
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 1.9f);
        }
    }
}
