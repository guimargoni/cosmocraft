package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.sounds.SoundEvents;

/** Aries T1 — Revolução da Poeira Estelar (Stardust Revolution): a storm of golden stars thrown forward. */
public class AriesStardustRevolution extends VolleyTechnique {
    public AriesStardustRevolution() {
        super("aries_stardust_revolution", 10, false);
        count = 8;
        interval = 1;
        perShot = 2;
        spreadDegrees = 16;
        speed = 2.2;
        size = 0.45f;
        style = CosmoProjectile.STAR;
        impactStrength = 0.9f;
        knockback = 0.25;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 3 == 0) {
            Fx.sound(ctx, com.cosmocraft.core.ModSounds.STAR_TWINKLE.get(), 0.8f, 0.9f + index * 0.05f);
        }
    }
}
