package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

/** Capricorn T3 — Espada Sagrada: a dash with the arm-sword forward, cutting through the line of enemies. */
public class CapricornSacredSword extends DashTechnique {
    public CapricornSacredSword() {
        super("capricorn_sacred_sword", 4, false);
        ticks = 6;
        speed = 1.9;
        hitRadius = 1.8;
        knockback = 1.0;
        lift = 0.3;
        impactStrength = 2.0f;
        trailStyle = "dash";
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.9f);
        super.execute(ctx);
    }
}
