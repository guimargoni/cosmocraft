package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Sagittarius T4 — Chuva de Flechas: arrows of light fall from the sky on the point aimed. */
public class SagittariusArrowRain extends Technique {
    private static final double RADIUS = 4.5;

    public SagittariusArrowRain() {
        super("sagittarius_arrow_rain", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = Combat.lookPoint(ctx, 16);
        Fx.object(ctx, "arrow_rain", null, center, ctx.look(), 40, (float) RADIUS);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 1.4f, 0.6f);
        ServerScheduler.repeat(8, 4, 8, i -> {
            Fx.sound(ctx, center, net.minecraft.sounds.SoundEvents.ARROW_HIT, 0.8f, 1.2f);
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.15), center, 0, 0, 0.6f);
            }
        });
    }
}
