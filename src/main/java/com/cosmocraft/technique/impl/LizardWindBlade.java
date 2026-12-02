package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Lizard T1 — Lâmina de Vento: Misty cuts the air with his hand and sends sharp blades of wind. */
public class LizardWindBlade extends VolleyTechnique {
    public LizardWindBlade() {
        super("lizard_wind_blade", 6, false);
        count = 3;
        interval = 3;
        perShot = 1;
        spreadDegrees = 4;
        speed = 2.3;
        size = 0.55f;
        style = CosmoProjectile.WIND_BLADE;
        impactStrength = 0.8f;
        knockback = 0.35;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.WIND.get(), 0.8f, 1.5f + index * 0.1f);
    }
}
