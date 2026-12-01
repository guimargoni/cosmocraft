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

/** Capricorn T2 — Pedra Saltitante (Jumping Stone): the enemy that attacks is thrown high into the air. */
public class CapricornJumpingStone extends Technique {
    public CapricornJumpingStone() {
        super("capricorn_jumping_stone", 4, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.IMPACT_HEAVY.get(), 1.0f, 1.1f);
        for (LivingEntity target : Combat.inCone(ctx, 4.5, 50)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.3, 1.6, 2.0f);
            Fx.object(ctx, "jumping_stone", target, target.position(), ctx.look(), 20, 1);
        }
    }
}
