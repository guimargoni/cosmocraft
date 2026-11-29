package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Cygnus T2 — Trovão Aurora: continuous beam with northern-light colors that freezes little by little. */
public class CygnusAuroraThunder extends Technique {
    private static final int DURATION = 40;
    private static final int INTERVAL = 4;
    private static final double RANGE = 18;

    public CygnusAuroraThunder() {
        super("cygnus_aurora_thunder", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURATION, 2, false, false, false));
        ServerScheduler.repeat(0, INTERVAL, DURATION / INTERVAL, i -> {
            var player = ctx.player();
            if (!player.isAlive()) {
                return;
            }
            double length = Combat.clearDistance(ctx, RANGE);
            Fx.beam(ctx, ctx.handPos(), ctx.look(), length, 0.5f, INTERVAL + 1, "aurora");
            for (LivingEntity target : Combat.alongLine(ctx, ctx.eye(), ctx.look(), length, 0.8)) {
                if (Combat.hit(ctx, target, ctx.damage(), player.position(), 0.05, 0, 0.5f)) {
                    target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 60, target.getTicksFrozen() + 30));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, Math.min(4, i / 2)));
                }
            }
            if (i % 2 == 0) {
                Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 0.6f, 0.8f + i * 0.05f);
            }
        });
    }
}
