package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Libra T5 — Cem Dragões de Rozan: the waterfall of Rozan becomes a hundred golden-green dragons. */
public class LibraRozanHundredDragons extends VolleyTechnique {
    public LibraRozanHundredDragons() {
        super("libra_rozan_hundred_dragons", 22, true);
        count = 14;
        interval = 2;
        perShot = 2;
        spreadDegrees = 24;
        speed = 1.6;
        size = 1.1f;
        style = CosmoProjectile.DRAGON;
        life = 30;
        impactStrength = 1.6f;
        knockback = 0.6;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 3 == 0) {
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ENDER_DRAGON_FLAP, 0.8f, 1.3f);
        }
    }
}
