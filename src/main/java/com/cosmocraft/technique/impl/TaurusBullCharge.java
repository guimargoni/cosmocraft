package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Taurus T3 — Investida do Touro: unstoppable charge that throws everything aside. */
public class TaurusBullCharge extends DashTechnique {
    public TaurusBullCharge() {
        super("taurus_bull_charge", 6, false);
        ticks = 9;
        speed = 1.3;
        hitRadius = 2.0;
        knockback = 2.4;
        lift = 0.7;
        impactStrength = 2.0f;
        trailStyle = "bull";
        endShockwave = 3.0f;
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, SoundEvents.RAVAGER_ROAR, 1.0f, 0.9f);
        super.execute(ctx);
    }

    @Override
    protected void onEnd(TechniqueContext ctx, Vec3 pos) {
        Fx.sound(ctx, pos, SoundEvents.RAVAGER_STEP, 1.2f, 0.6f);
    }
}
