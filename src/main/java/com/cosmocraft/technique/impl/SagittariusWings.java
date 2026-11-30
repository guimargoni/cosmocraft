package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Sagittarius T2 — Asas de Sagitário: the golden wings open; higher jumps, faster run, soft landings. */
public class SagittariusWings extends BuffTechnique {
    public SagittariusWings() {
        super("sagittarius_wings", 4, false, Buff.SAGITTARIUS_WINGS, 200);
        auraStyle = "gold";
    }

    @Override
    protected void onStart(TechniqueContext ctx) {
        ctx.player().addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 2, false, false));
        ctx.player().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1, false, false));
        ctx.player().addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration, 0, false, false));
    }
}
