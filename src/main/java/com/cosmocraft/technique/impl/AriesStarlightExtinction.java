package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Aries T5 — Extinção Estelar (Starlight Extinction): a sea of starlight where the player looks; enemies are blown away. */
public class AriesStarlightExtinction extends Technique {
    private static final double RADIUS = 7;

    public AriesStarlightExtinction() {
        super("aries_starlight_extinction", 20, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 point = Combat.lookPoint(ctx, 28);
        Fx.beam(ctx, ctx.handPos(), point.subtract(ctx.handPos()), point.distanceTo(ctx.handPos()), 1.2f, 16, "gold");
        Fx.vortex(ctx, point, (float) RADIUS, 30, "stars");
        Fx.object(ctx, "starlight", null, point, ctx.look(), 30, (float) RADIUS);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHARGE.get(), 1.5f, 0.6f);
        ServerScheduler.later(14, () -> {
            Fx.explosion(ctx, point, (float) RADIUS);
            Fx.shockwave(ctx, point, (float) RADIUS * 1.4f);
            Fx.sound(ctx, point, com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), 2.0f, 0.8f);
            Fx.sound(ctx, point, com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), 2.0f, 1.0f);
            for (LivingEntity target : Combat.inRadius(ctx, point, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(), point, 2.4, 1.2, 4.0f);
            }
        });
    }
}
