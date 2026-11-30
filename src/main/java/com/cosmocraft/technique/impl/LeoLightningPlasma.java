package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Leo T4 — Relâmpago de Plasma (Lightning Plasma): a hundred million punches, a net of lightning in a fan. */
public class LeoLightningPlasma extends VolleyTechnique {
    public LeoLightningPlasma() {
        super("leo_lightning_plasma", 10, false);
        count = 12;
        interval = 1;
        perShot = 3;
        spreadDegrees = 32;
        speed = 2.8;
        size = 0.5f;
        style = CosmoProjectile.LIGHTNING;
        life = 9;
        impactStrength = 0.6f;
        knockback = 0.2;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 3 == 0) {
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 1.8f + index * 0.02f);
        }
    }
}
