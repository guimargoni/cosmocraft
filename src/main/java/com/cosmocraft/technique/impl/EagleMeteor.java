package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Eagle T5 (ultimate) — Meteoro da Águia: the storm of light Marin taught Seiya, closing with a great eagle of fire. */
public class EagleMeteor extends VolleyTechnique {
    public EagleMeteor() {
        super("eagle_meteor", 14, true);
        count = 18;
        interval = 1;
        perShot = 2;
        spreadDegrees = 12;
        speed = 2.6;
        size = 0.45f;
        style = CosmoProjectile.METEOR;
        impactStrength = 0.9f;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index == count - 1) {
            style = CosmoProjectile.EAGLE; // the last shot is the eagle of light
            size = 1.6f;
        } else if (index == 0) {
            style = CosmoProjectile.METEOR;
            size = 0.45f;
            Fx.beam(ctx, ctx.handPos(), ctx.look(), 10, 2.0f, 16, "execution");
        }
    }
}
