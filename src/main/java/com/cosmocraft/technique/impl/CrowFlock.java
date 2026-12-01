package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Crow T2 — Bando de Corvos: the crows of Jamian hunt the enemy, peck at its eyes and leave it blind for a moment. */
public class CrowFlock extends ProjectileTechnique {
    public CrowFlock() {
        super("crow_flock", 6, false);
        speed = 1.1;
        size = 0.9f;
        style = CosmoProjectile.FIRE_BIRD;
        homing = true;
        homingRange = 26;
        knockback = 0.3;
        impactStrength = 1.0f;
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, 1.2f, 1.4f);
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
    }
}
