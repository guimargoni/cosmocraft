package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Pisces T1 — Rosas Diabólicas Reais: red roses fly; their perfume poisons whoever is hit. */
public class PiscesRoyalDemonRose extends VolleyTechnique {
    public PiscesRoyalDemonRose() {
        super("pisces_royal_demon_rose", 7, false);
        count = 8;
        interval = 2;
        spreadDegrees = 14;
        speed = 1.6;
        size = 0.6f;
        style = CosmoProjectile.STAR;
        life = 25;
        impactStrength = 0.8f;
        knockback = 0.1;
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 2 == 0) {
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.AZALEA_LEAVES_BREAK, 1.0f, 1.4f);
        }
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
    }
}
