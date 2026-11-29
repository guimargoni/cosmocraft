package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/** Taurus T1 — Grande Chifre (Great Horn): arms crossed, then a punch that sends a wall of pressure forward. */
public class TaurusGreatHorn extends Technique {
    public TaurusGreatHorn() {
        super("taurus_great_horn", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(InteractionHand.MAIN_HAND, true);
        Fx.beam(ctx, ctx.handPos(), ctx.look(), 9, 1.4f, 8, "horn");
        Fx.sound(ctx, SoundEvents.RAVAGER_ROAR, 0.9f, 1.3f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.IMPACT_HEAVY.get(), 1.2f, 0.9f);
        for (LivingEntity target : Combat.inCone(ctx, 9, 30)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 2.2, 0.5, 2.2f);
        }
    }
}
