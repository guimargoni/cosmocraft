package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Cancer T1 — Fogo-Fátuo (Onikibi): pale green will-o'-wisps of the dead that chase the enemies. */
public class CancerSoulFire extends VolleyTechnique {
    public CancerSoulFire() {
        super("cancer_soul_fire", 8, false);
        count = 7;
        interval = 2;
        spreadDegrees = 16;
        speed = 1.1;
        size = 0.6f;
        style = CosmoProjectile.FIRE_BIRD;
        life = 40;
        impactStrength = 0.9f;
        knockback = 0.2;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.SOUL_ESCAPE.value(), 0.7f, 0.8f + index * 0.06f);
    }
}
