package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Andromeda T5 — Tempestade Nebulosa: pink nebula spins in the sky and a gale throws every enemy around. */
public class AndromedaNebulaStorm extends Technique {
    private static final int PULSES = 8;
    private static final double RADIUS = 11;

    public AndromedaNebulaStorm() {
        super("andromeda_nebula_storm", 18, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.vortex(ctx, ctx.player().position(), (float) RADIUS, PULSES * 6, "nebula");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.WIND.get(), 1.4f, 0.8f);
        ServerScheduler.repeat(0, 6, PULSES, i -> {
            Vec3 center = ctx.player().position();
            Fx.shockwave(ctx, center, (float) (RADIUS * (0.5 + 0.06 * i)));
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(), center, 1.1, 0.35, i == PULSES - 1 ? 3.0f : 1.0f);
            }
            if (i % 2 == 0) {
                Fx.sound(ctx, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.0f, 0.8f);
            }
        });
    }
}
