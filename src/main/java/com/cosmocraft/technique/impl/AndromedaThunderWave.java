package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Andromeda T3 — Onda Relâmpago: homing chain that zigzags like lightning and chases the target. */
public class AndromedaThunderWave extends ProjectileTechnique {
    public AndromedaThunderWave() {
        super("andromeda_thunder_wave", 6, false);
        speed = 1.4;
        size = 0.6f;
        style = CosmoProjectile.LIGHTNING;
        life = 60;
        homing = true;
        homingRange = 30;
        impactStrength = 1.6f;
        knockback = 0.6;
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
        Fx.sound(ctx, target.position(), com.cosmocraft.core.ModSounds.THUNDER_ZAP.get(), 0.9f, 1.2f);
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHAIN.get(), 1.2f, 0.8f);
    }
}
