package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Cygnus T1 — Pó de Diamante: gust of shining ice crystals that slows the target. */
public class CygnusDiamondDust extends VolleyTechnique {
    public CygnusDiamondDust() {
        super("cygnus_diamond_dust", 8, false);
        count = 4;
        interval = 2;
        perShot = 2;
        spreadDegrees = 6;
        speed = 1.8;
        size = 0.5f;
        style = CosmoProjectile.ICE_SHARD;
        impactStrength = 0.9f;
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 60));
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 0.8f, 1.1f);
    }
}
