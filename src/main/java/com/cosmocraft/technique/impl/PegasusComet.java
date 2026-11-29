package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.sounds.SoundEvents;

/** Pegasus T3 — Cometa de Pégaso: the streaks merge into a sphere that flies slowly and explodes. */
public class PegasusComet extends ProjectileTechnique {
    public PegasusComet() {
        super("pegasus_comet", 14, false);
        speed = 0.9;
        size = 1.2f;
        style = CosmoProjectile.COMET;
        life = 70;
        explosionRadius = 4.0f;
        impactStrength = 2.4f;
        knockback = 1.4;
        lift = 0.45;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.COSMO_BURST.get(), 1.0f, 1.0f);
    }
}
