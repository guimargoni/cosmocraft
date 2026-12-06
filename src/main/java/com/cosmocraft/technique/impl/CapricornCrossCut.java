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

/** Capricorn T4 — Corte em Cruz: two strokes of Excalibur cross in front, every enemy in the X is cut. */
public class CapricornCrossCut extends Technique {
    private static final double RANGE = 11;

    public CapricornCrossCut() {
        super("capricorn_cross_cut", 9, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 look = ctx.look().multiply(1, 0, 1).normalize();
        for (int k = -1; k <= 1; k += 2) {
            double a = Math.toRadians(k * 22);
            Vec3 dir = new Vec3(look.x * Math.cos(a) - look.z * Math.sin(a), 0, look.x * Math.sin(a) + look.z * Math.cos(a));
            Fx.beam(ctx, ctx.handPos(), dir, RANGE, 0.5f, 6, "blade");
            for (LivingEntity target : Combat.alongLine(ctx, ctx.handPos(), dir, RANGE, 1.2)) {
                Combat.hit(ctx, target, ctx.damage(0.6), ctx.player().position(), 0.6, 0.2, 1.6f);
            }
        }
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.7f);
    }
}
