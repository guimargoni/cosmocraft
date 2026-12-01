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

/** Aquarius T1 — Pó de Diamante: the teacher of Hyoga freezes everything in front; the enemies slow down. */
public class AquariusDiamondDust extends Technique {
    public AquariusDiamondDust() {
        super("aquarius_diamond_dust", 7, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.beam(ctx, ctx.handPos(), ctx.look(), 10, 1.6f, 8, "frost");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 1.2f, 1.2f);
        for (LivingEntity target : Combat.inCone(ctx, 10, 32)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.8, 0.2, 1.6f);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 160));
        }
    }
}
