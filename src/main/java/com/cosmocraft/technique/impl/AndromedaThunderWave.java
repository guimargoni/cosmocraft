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

/**
 * Andromeda T3 — Onda Relâmpago: the chain runs zigzagging like lightning and finds the enemy by itself, even off
 * to the side (the nearest one in front, far away), and stuns it with the shock.
 */
public class AndromedaThunderWave extends Technique {
    private static final double RANGE = 24;

    public AndromedaThunderWave() {
        super("andromeda_thunder_wave", 6, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 from = ctx.handPos();
        // the chain finds its prey: the nearest enemy in a wide cone ahead
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : Combat.inCone(ctx, RANGE, 70)) {
            double d = e.distanceToSqr(ctx.player());
            if (d < best) {
                best = d;
                target = e;
            }
        }
        Vec3 to = target != null ? target.position().add(0, target.getBbHeight() * 0.6, 0) : Combat.lookPoint(ctx, 14);
        Fx.object(ctx, "chain_zigzag", ctx.player(), to, to.subtract(from), 20, (float) from.distanceTo(to));
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHAIN.get(), 1.2f, 0.8f);
        if (target == null) {
            return;
        }
        LivingEntity hit = target;
        int arrive = Math.max(3, Math.min(8, (int) (from.distanceTo(to) / 2.2)));
        ServerScheduler.later(arrive, () -> {
            if (!hit.isAlive()) {
                return;
            }
            Combat.hit(ctx, hit, ctx.damage(), hit.position().subtract(to.subtract(from).normalize()), 0.6, 0.3, 1.6f);
            hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
            Fx.impact(ctx, hit.position().add(0, 1, 0), 1.2f);
            Fx.sound(ctx, hit.position(), com.cosmocraft.core.ModSounds.THUNDER_ZAP.get(), 0.9f, 1.2f);
        });
    }
}
