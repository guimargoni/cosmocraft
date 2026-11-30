package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.world.phys.Vec3;

/** Leo T3 — Presa Relâmpago: a dash at the speed of light, the lion's claws open the way. */
public class LeoLightningFang extends DashTechnique {
    public LeoLightningFang() {
        super("leo_lightning_fang", 4, false);
        ticks = 6;
        speed = 2.0;
        hitRadius = 1.8;
        knockback = 1.4;
        lift = 0.4;
        impactStrength = 1.8f;
        trailStyle = "dash";
        endShockwave = 2.5f;
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f, 1.8f);
        super.execute(ctx);
    }

    @Override
    protected void onEnd(TechniqueContext ctx, Vec3 pos) {
        Fx.sound(ctx, pos, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8f, 1.4f);
    }
}
