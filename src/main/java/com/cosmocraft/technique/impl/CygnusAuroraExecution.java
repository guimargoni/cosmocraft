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

    /** Preparation: on top of the usual charge, the hands join above the head and the jar of Aquarius appears. */
    @Override
    public void prepare(TechniqueContext ctx) {
        super.prepare(ctx);
        Fx.object(ctx, "cygnus_execution_charge", ctx.player(), ctx.player().getEyePosition(), ctx.player().getLookAngle(), windup(), 1);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        double length = Combat.clearDistance(ctx, RANGE);
        Vec3 start = ctx.eye().add(0, -0.2, 0);
        Vec3 look = ctx.look();
        Fx.beam(ctx, start, look, length, 1.8f, 30, "execution");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.4f, 1.1f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.FREEZE.get(), 1.2f, 0.7f);
        for (LivingEntity target : Combat.alongLine(ctx, start, look, length, 1.8)) {
            Combat.lock(target, 20);
            target.setTicksFrozen(target.getTicksRequiredToFreeze() + 140);
            Fx.icePrison(ctx, target, 20);
            Fx.object(ctx, "ice_coffin", target, target.position(), look, 20, 1.0f);
            ServerScheduler.later(20, () -> {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(), start, 1.2, 0.4, 3.5f);
                    Fx.explosion(ctx, target.position().add(0, 1, 0), 2.0f);
                    Fx.sound(ctx, target.position(), com.cosmocraft.core.ModSounds.SHATTER.get(), 1.2f, 1.0f);
                }
            });
        }
        Fx.linger(ctx, start.add(look.scale(length)), 3.0f, 100, "ice");
    }
}
