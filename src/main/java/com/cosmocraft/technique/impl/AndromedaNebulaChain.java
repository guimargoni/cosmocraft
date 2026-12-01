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
        // a real chain flies from the hand to the target (client), the blow lands when its tip arrives
        Fx.object(ctx, "chain_strike", ctx.player(), to, to.subtract(from), 18, (float) from.distanceTo(to));
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHAIN.get(), 1.2f, 1.0f);
        if (target != null) {
            int arrive = Math.max(2, Math.min(7, (int) (from.distanceTo(to) / 2.2)));
            com.cosmocraft.core.ServerScheduler.later(arrive, () -> {
                if (!target.isAlive()) {
                    return;
                }
                // strike and pull a little towards the player; the chain coils around the target for a moment
                Combat.hit(ctx, target, ctx.damage(), to.add(to.subtract(from).normalize()), -0.6, 0.15, 1.2f);
                Fx.object(ctx, "chain_bind", target, target.position(), ctx.look(), 12, 1.0f);
                Fx.sound(ctx, to, SoundEvents.ANVIL_LAND, 0.4f, 1.8f);
            });
        }
    }
}
