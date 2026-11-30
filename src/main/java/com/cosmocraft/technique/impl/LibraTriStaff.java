package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Libra T4 — Bastão Triplo: the three-section staff spins around the Saint and strikes everyone close. */
public class LibraTriStaff extends Technique {
    private static final double RADIUS = 5;

    public LibraTriStaff() {
        super("libra_tri_staff", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 1.2f);
        ServerScheduler.repeat(0, 5, 4, i -> {
            Vec3 c = ctx.player().position();
            Fx.shockwave(ctx, c, (float) RADIUS);
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.0f + i * 0.15f);
            for (LivingEntity target : Combat.inRadius(ctx, c, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.3), c, i == 3 ? 1.6 : 0.3, 0.3, i == 3 ? 2.2f : 0.8f);
            }
        });
    }
}
