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
        // a freezing gust: many small crystals in a cone
        count = 6;
        interval = 2;
        perShot = 3;
        spreadDegrees = 12;
        speed = 1.8;
        size = 0.35f;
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
        if (index == 0) {
            Fx.beam(ctx, ctx.handPos(), ctx.look(), 11, 2.4f, 12, "frost");
            Fx.sound(ctx, com.cosmocraft.core.ModSounds.FROST_WIND.get(), 1.2f, 1.0f);
        }
    }
}
