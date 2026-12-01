package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Pisces T3 — Rosas Piranhas: black roses that bite through armor, one after the other. */
public class PiscesPiranhaRose extends VolleyTechnique {
    public PiscesPiranhaRose() {
        super("pisces_piranha_rose", 8, false);
        count = 12;
        interval = 1;
        spreadDegrees = 8;
        speed = 2.4;
        size = 0.5f;
        style = CosmoProjectile.STAR;
        life = 16;
        impactStrength = 0.7f;
        knockback = 0.1;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 3 == 0) {
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT, 0.6f, 1.4f);
        }
    }
}
