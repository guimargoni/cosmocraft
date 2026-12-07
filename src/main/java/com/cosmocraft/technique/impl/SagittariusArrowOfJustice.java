package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;

/** Sagittarius T5 — Flecha da Justiça: the golden arrow of Sagittarius at full Cosmo crosses the whole field. */
public class SagittariusArrowOfJustice extends Technique {
    private static final double RANGE = 26;

    public SagittariusArrowOfJustice() {
        super("sagittarius_arrow_of_justice", 22, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.beam(ctx, ctx.handPos(), ctx.look(), RANGE, 2.4f, 12, "blade"); // visual only: the bow and the great arrow (ObjectScripts), not the horn beam
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.6f, 0.8f);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 1.6f, 0.5f);
        for (LivingEntity target : Combat.alongLine(ctx, ctx.handPos(), ctx.look(), RANGE, 2.0)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 2.6, 0.6, 4.0f);
        }
    }
}
