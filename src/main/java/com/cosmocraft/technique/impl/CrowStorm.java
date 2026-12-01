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

/** Crow T5 (ultimate) — Tempestade de Corvos: a black storm of crows swirls around Jamian, blinding and cutting everyone near. */
public class CrowStorm extends Technique {
    private static final int DURATION = 70;
    private static final double RADIUS = 9;

    public CrowStorm() {
        super("crow_storm", 14, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = ctx.player().position();
        Fx.vortex(ctx, center, (float) RADIUS, DURATION, "phantom");
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PHANTOM_SWOOP, 1.5f, 0.8f);
        ServerScheduler.repeat(0, 7, DURATION / 7, i -> {
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, 1.0f, 1.2f + (i % 3) * 0.1f);
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.45), center, 0.1, 0.05, 0.6f);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            }
        });
        ServerScheduler.later(DURATION, () -> {
            Fx.explosion(ctx, center, (float) RADIUS);
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(), center, 1.4, 0.4, 2.0f);
            }
        });
    }
}
