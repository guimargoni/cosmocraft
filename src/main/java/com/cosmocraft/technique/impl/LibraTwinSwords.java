package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

/** Libra T1 — Espadas Gêmeas: the two swords of the Libra cloth cut through everything on the way. */
public class LibraTwinSwords extends DashTechnique {
    public LibraTwinSwords() {
        super("libra_twin_swords", 5, false);
        ticks = 7;
        speed = 1.7;
        hitRadius = 2.0;
        knockback = 1.0;
        lift = 0.3;
        impactStrength = 1.8f;
        trailStyle = "dash";
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.8f);
        super.execute(ctx);
    }
}
