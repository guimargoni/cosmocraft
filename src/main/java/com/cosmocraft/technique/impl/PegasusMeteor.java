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
        count = 16;
        interval = 1;
        perShot = 1;
        spreadDegrees = 9;
        speed = 2.6;
        size = 0.4f;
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
