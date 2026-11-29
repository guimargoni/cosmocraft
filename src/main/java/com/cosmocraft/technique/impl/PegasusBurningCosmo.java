package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Pegasus T5 — Cosmo Ardente: the whole constellation in the sky, damage and attack speed up for a while. */
public class PegasusBurningCosmo extends BuffTechnique {
    public PegasusBurningCosmo() {
        super("pegasus_burning_cosmo", 14, true, Buff.BURNING_COSMO, 200);
        auraStyle = "burning";
    }

    @Override
    protected void onStart(TechniqueContext ctx) {
        ctx.player().addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, duration, 2, false, false, true));
        ctx.player().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1, false, false, true));
    }
}
