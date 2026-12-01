package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Pisces T5 — Rosa Sangrenta: a white rose flies to the heart and turns red drinking the blood of the target. */
public class PiscesBloodyRose extends Technique {
    public PiscesBloodyRose() {
        super("pisces_bloody_rose", 18, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 20, 1.5);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 1.2f, 1.6f);
        if (target == null) {
            return;
        }
        Fx.object(ctx, "bloody_rose", target, target.position(), ctx.look(), 60, 1);
        Combat.hit(ctx, target, ctx.damage(0.4), ctx.player().position(), 0.3, 0.1, 2.0f);
        ServerScheduler.repeat(10, 10, 6, i -> {
            if (target.isAlive()) {
                Combat.hit(ctx, target, ctx.damage(0.1), target.position(), 0, 0, 0.6f);
            }
        });
    }
}
