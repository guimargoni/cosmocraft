package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Andromeda T1 — Corrente Nebulosa: the chain stretches in a straight line and strikes at medium range. */
public class AndromedaNebulaChain extends Technique {
    private static final double RANGE = 11;

    public AndromedaNebulaChain() {
        super("andromeda_nebula_chain", 4, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(InteractionHand.MAIN_HAND, true);
        LivingEntity target = Combat.firstInSight(ctx, RANGE, 1.0);
        Vec3 from = ctx.handPos();
        Vec3 to = target != null ? target.position().add(0, target.getBbHeight() * 0.6, 0) : Combat.lookPoint(ctx, RANGE);
        Fx.chain(ctx, from, to);
        Fx.object(ctx, "chain_line", null, from, to.subtract(from), 12, (float) from.distanceTo(to));
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHAIN.get(), 1.2f, 1.0f);
        if (target != null) {
            // strike and pull a little towards the player
            Combat.hit(ctx, target, ctx.damage(), to.add(to.subtract(from).normalize()), -0.6, 0.15, 1.2f);
            Fx.sound(ctx, to, SoundEvents.ANVIL_LAND, 0.4f, 1.8f);
        }
    }
}
