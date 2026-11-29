package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Cygnus T5 — Execução Aurora: hands joined above the head, a giant beam of absolute zero; everything in line freezes and shatters. */
public class CygnusAuroraExecution extends Technique {
    private static final double RANGE = 32;

    public CygnusAuroraExecution() {
        super("cygnus_aurora_execution", 20, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        double length = Combat.clearDistance(ctx, RANGE);
        Vec3 start = ctx.eye().add(0, -0.2, 0);
        Vec3 look = ctx.look();
        Fx.beam(ctx, start, look, length, 1.8f, 30, "execution");
        Fx.sound(ctx, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.4f);
        Fx.sound(ctx, SoundEvents.GLASS_BREAK, 1.5f, 0.5f);
        for (LivingEntity target : Combat.alongLine(ctx, start, look, length, 1.8)) {
            Combat.lock(target, 20);
            target.setTicksFrozen(target.getTicksRequiredToFreeze() + 140);
            Fx.icePrison(ctx, target, 20);
            ServerScheduler.later(20, () -> {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(), start, 1.2, 0.4, 3.5f);
                    Fx.explosion(ctx, target.position().add(0, 1, 0), 2.0f);
                    Fx.sound(ctx, target.position(), SoundEvents.GLASS_BREAK, 1.4f, 0.8f);
                }
            });
        }
        Fx.linger(ctx, start.add(look.scale(length)), 3.0f, 100, "ice");
    }
}
