package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.sounds.SoundEvents;

/** Pegasus T1 — Meteoro de Pégaso: dozens of fast blue streaks of light in a fan. */
public class PegasusMeteor extends VolleyTechnique {
    public PegasusMeteor() {
        super("pegasus_meteor", 8, false);
        // a barrage of punches: dozens of fat meteors of light
        count = 15;
        interval = 1;
        perShot = 2;
        spreadDegrees = 11;
        speed = 2.2;
        size = 0.55f;
        style = CosmoProjectile.METEOR;
        impactStrength = 0.7f;
        knockback = 0.12;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 2 == 0) {
            Fx.sound(ctx, com.cosmocraft.core.ModSounds.METEOR_SHOT.get(), 0.5f, 1.6f + ctx.player().getRandom().nextFloat() * 0.3f);
        }
    }
}
