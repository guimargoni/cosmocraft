package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;

/** Libra T3 — Tridente de Libra: the trident is thrown and pierces every enemy in a line. */
public class LibraTrident extends Technique {
    private static final double RANGE = 14;

    public LibraTrident() {
        super("libra_trident", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        Fx.beam(ctx, ctx.handPos(), ctx.look(), RANGE, 0.6f, 6, "horn");
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.TRIDENT_THROW.value(), 1.2f, 0.9f);
        for (LivingEntity target : Combat.alongLine(ctx, ctx.handPos(), ctx.look(), RANGE, 1.3)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 1.0, 0.2, 1.8f);
        }
    }
}
