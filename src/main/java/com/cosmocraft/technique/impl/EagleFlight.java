package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Eagle T3 — Voo da Águia: light as a bird, Marin jumps higher, runs faster and lands softly. */
public class EagleFlight extends BuffTechnique {
    public EagleFlight() {
        super("eagle_flight", 3, false, Buff.SAGITTARIUS_WINGS, 160);
        auraStyle = "pulse";
    }

    @Override
    protected void onStart(TechniqueContext ctx) {
        ctx.player().addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 2, false, false));
        ctx.player().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1, false, false));
        ctx.player().addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration, 0, false, false));
    }
}
