package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

/** Leo T1 — Cápsula do Poder / Relâmpago de Leão (Lightning Bolt): one punch, one bolt of golden lightning. */
public class LeoLightningBolt extends ProjectileTechnique {
    public LeoLightningBolt() {
        super("leo_lightning_bolt", 6, false);
        speed = 2.6;
        size = 1.0f;
        style = CosmoProjectile.LIGHTNING;
        life = 14;
        explosionRadius = 1.5f;
        impactStrength = 2.2f;
        knockback = 1.6;
        lift = 0.4;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8f, 1.6f);
    }
}
