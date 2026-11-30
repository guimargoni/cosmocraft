package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

/** Leo T5 — Explosão de Fótons (Photon Burst): a sphere of light compressed in the fist, then a sun bursts. */
public class LeoPhotonBurst extends ProjectileTechnique {
    public LeoPhotonBurst() {
        super("leo_photon_burst", 22, true);
        speed = 1.4;
        size = 2.4f;
        style = CosmoProjectile.STAR;
        life = 40;
        explosionRadius = 6.5f;
        impactStrength = 4.0f;
        knockback = 2.4;
        lift = 0.8;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.4f, 1.2f);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.4f);
    }
}
