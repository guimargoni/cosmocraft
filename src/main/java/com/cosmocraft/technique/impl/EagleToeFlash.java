package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.world.phys.Vec3;

/** Eagle T2 — Eagle Toe Flash: the flying kick of Marin, a streak of light that throws the enemy far. */
public class EagleToeFlash extends DashTechnique {
    public EagleToeFlash() {
        super("eagle_toe_flash", 5, false);
        ticks = 7;
        speed = 2.1;
        pitchY = 0.15;
        hitRadius = 1.6;
        knockback = 1.8;
        lift = 0.6;
        trailStyle = "feather";
        endShockwave = 3.0f;
    }

    @Override
    protected void onEnd(TechniqueContext ctx, Vec3 pos) {
        Fx.sound(ctx, pos, com.cosmocraft.core.ModSounds.IMPACT_HEAVY.get(), 1.0f, 1.2f);
    }
}
