package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Eagle T4 — Mergulho da Águia: Marin leaps high and dives like an eagle on its prey; the ground shakes where she lands. */
public class EagleDive extends Technique {
    public EagleDive() {
        super("eagle_dive", 6, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 forward = ctx.look().multiply(1, 0, 1).normalize();
        Combat.applyVelocity(ctx.player(), forward.scale(0.6).add(0, 1.3, 0));
        Fx.dash(ctx, 12, "feather");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.JUMP.get(), 1.0f, 1.1f);
        ServerScheduler.later(10, () -> {
            Combat.applyVelocity(ctx.player(), forward.scale(0.9).add(0, -2.4, 0));
            ctx.player().fallDistance = 0;
        });
        ServerScheduler.later(18, () -> {
            Vec3 at = ctx.player().position();
            ctx.player().fallDistance = 0;
            Fx.shockwave(ctx, at, 4.5f);
            Fx.impact(ctx, at, 1.6f);
            for (LivingEntity target : Combat.inRadius(ctx, at, 4.5)) {
                Combat.hit(ctx, target, ctx.damage(), at, 1.0, 0.5, 1.4f);
            }
        });
    }
}
