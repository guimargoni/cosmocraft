package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Pegasus T2 — Investida de Pégaso: dash with a trail of light feathers and a shockwave at the end. */
public class PegasusRush extends DashTechnique {
    public PegasusRush() {
        super("pegasus_rush", 5, false);
        ticks = 6;
        speed = 1.7;
        trailStyle = "feather";
        endShockwave = 3.5f;
    }

    @Override
    protected void onEnd(TechniqueContext ctx, Vec3 pos) {
        Fx.sound(ctx, pos, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0f, 0.8f);
    }
}
