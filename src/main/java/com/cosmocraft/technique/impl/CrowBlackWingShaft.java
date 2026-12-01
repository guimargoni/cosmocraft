package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Crow T4 — Black Wing Shaft: a dark shaft of Cosmo shaped like a wing pierces everything in a line. */
public class CrowBlackWingShaft extends Technique {
    private static final double LENGTH = 14;

    public CrowBlackWingShaft() {
        super("crow_black_wing_shaft", 9, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 from = ctx.handPos(), dir = ctx.look();
        double length = Math.min(LENGTH, Combat.clearDistance(ctx, LENGTH));
        Fx.beam(ctx, from, dir, length, 1.8f, 14, "phantom");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM.get(), 1.0f, 0.8f);
        for (LivingEntity target : Combat.alongLine(ctx, from, dir, length, 1.3)) {
            Combat.hit(ctx, target, ctx.damage(), from, 1.2, 0.3, 1.5f);
        }
        Fx.impact(ctx, from.add(dir.scale(length)), 1.0f);
    }
}
