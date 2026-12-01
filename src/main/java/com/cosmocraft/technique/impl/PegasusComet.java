package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.world.phys.Vec3;

/** Pegasus T3 — Cometa de Pégaso: the streaks merge into a sphere that flies slowly and explodes in rings of light. */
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

    @Override
    protected void explode(TechniqueContext ctx, Vec3 pos) {
        super.explode(ctx, pos);
        Fx.object(ctx, "comet_burst", null, pos, Vec3.ZERO, 20, explosionRadius);
    }
}
