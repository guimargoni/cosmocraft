package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;

/** Virgo T1 — Rendição Demoníaca (Tenma Kofuku): the open hand releases a wall of light that bends the demons. */
public class VirgoDemonSubjugation extends Technique {
    public VirgoDemonSubjugation() {
        super("virgo_demon_subjugation", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        Fx.beam(ctx, ctx.handPos(), ctx.look(), 10, 1.8f, 8, "horn");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.0f, 1.4f);
        for (LivingEntity target : Combat.inCone(ctx, 10, 32)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 1.8, 0.3, 2.0f);
        }
    }
}
