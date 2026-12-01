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

/** Aquarius T5 — Execução Aurora: the joined hands over the head pour the absolute zero in a great beam. */
public class AquariusAuroraExecution extends Technique {
    private static final double RANGE = 22;

    public AquariusAuroraExecution() {
        super("aquarius_aurora_execution", 22, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.beam(ctx, ctx.handPos().add(0, 0.8, 0), ctx.look(), RANGE, 2.6f, 14, "execution");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.6f, 0.9f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 1.6f, 0.6f);
        for (LivingEntity target : Combat.alongLine(ctx, ctx.handPos(), ctx.look(), RANGE, 2.4)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 1.8, 0.3, 4.0f);
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 240));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
        }
    }
}
