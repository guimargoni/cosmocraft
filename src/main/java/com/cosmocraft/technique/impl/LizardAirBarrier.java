package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Lizard T2 — Barreira de Ar: a wall of spinning air around Misty; blows are softened and shots turned back. */
public class LizardAirBarrier extends BuffTechnique {
    public LizardAirBarrier() {
        super("lizard_air_barrier", 3, false, Buff.REFLECT_SHIELD, 100);
        auraStyle = "shield";
    }

    @Override
    protected void onStart(TechniqueContext ctx) {
        Fx.vortex(ctx, ctx.player().position(), 1.8f, duration, "wind");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.WIND.get(), 1.0f, 1.3f);
    }
}
