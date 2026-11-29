package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Gemini T5 — Explosão Galáctica (Galaxian Explosion): hands above the head gather the planets into a galaxy that explodes. */
public class GeminiGalaxianExplosion extends ProjectileTechnique {
    public GeminiGalaxianExplosion() {
        super("gemini_galaxian_explosion", 24, true);
        speed = 0.8;
        size = 2.0f;
        style = CosmoProjectile.GALAXY;
        life = 60;
        explosionRadius = 8.0f;
        impactStrength = 4.0f;
        knockback = 2.2;
        lift = 1.0;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, SoundEvents.WARDEN_SONIC_CHARGE, 1.4f, 0.6f);
    }

    @Override
    protected void onEndAt(TechniqueContext ctx, Vec3 pos) {
        Fx.vortex(ctx, pos, 8.0f, 30, "galaxy");
        Fx.sound(ctx, pos, SoundEvents.WARDEN_SONIC_BOOM, 2.0f, 0.5f);
        Fx.linger(ctx, pos, 6.0f, 120, "gold");
    }
}
