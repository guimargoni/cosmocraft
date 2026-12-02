package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Andromeda T4 — Rede de Corrente: chains spread on the ground and hold every enemy around in place. */
public class AndromedaChainNet extends Technique {
    private static final int DURATION = 70;
    private static final double RADIUS = 8;

    public AndromedaChainNet() {
        super("andromeda_chain_net", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.shockwave(ctx, ctx.player().position(), (float) RADIUS);
        Fx.object(ctx, "chain_net_ground", ctx.player(), ctx.player().position(), ctx.look(), DURATION, (float) RADIUS);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHAIN.get(), 1.4f, 0.7f);
        for (LivingEntity target : Combat.inRadius(ctx, ctx.player().position(), RADIUS)) {
            Fx.root(ctx, target, DURATION, "chains");
            Fx.object(ctx, "chain_bind", target, target.position(), ctx.look(), DURATION, 1.0f);
            Vec3 from = ctx.handPos(), to = target.position().add(0, target.getBbHeight() * 0.5, 0);
            Fx.object(ctx, "chain_strike", ctx.player(), to, to.subtract(from), 24, (float) from.distanceTo(to));
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0, 0, 0.8f);
            Combat.lock(target, DURATION);
        }
    }
}
