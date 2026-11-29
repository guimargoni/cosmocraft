package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Cygnus T4 — Furacão de Gelo: white tornado that pulls and freezes nearby enemies; the ground freezes. */
public class CygnusIceHurricane extends Technique {
    private static final int DURATION = 60;
    private static final double RADIUS = 7;

    public CygnusIceHurricane() {
        super("cygnus_ice_hurricane", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.vortex(ctx, ctx.player().position(), (float) RADIUS, DURATION, "ice");
        Fx.linger(ctx, ctx.player().position(), (float) RADIUS, DURATION + 60, "ice");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.WIND.get(), 1.0f, 1.2f);
        ServerScheduler.repeat(0, 5, DURATION / 5, i -> {
            Vec3 center = ctx.player().position();
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Vec3 pull = center.subtract(target.position());
                Vec3 tangent = new Vec3(-pull.z, 0, pull.x).normalize().scale(0.35);
                Vec3 velocity = pull.normalize().scale(0.35).add(tangent).add(0, 0.12, 0);
                Combat.applyVelocity(target, velocity);
                if (i % 2 == 0) {
                    Combat.hit(ctx, target, ctx.damage(), center, 0, 0.05, 0.6f);
                }
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 80, target.getTicksFrozen() + 20));
            }
        });
    }
}
