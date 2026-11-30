package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Virgo T3 — Seis Caminhos da Reencarnação (Rikudo Rinne): the enemies are thrown through the six worlds. */
public class VirgoSixPaths extends Technique {
    private static final double RADIUS = 5;

    public VirgoSixPaths() {
        super("virgo_six_paths", 12, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = Combat.lookPoint(ctx, 10);
        Fx.vortex(ctx, center, (float) RADIUS, 36, "nebula");
        Fx.object(ctx, "six_paths", null, center, ctx.look(), 36, (float) RADIUS);
        Fx.sound(ctx, center, com.cosmocraft.core.ModSounds.CHARGE_ULTIMATE.get(), 1.0f, 1.3f);
        var targets = Combat.inRadius(ctx, center, RADIUS);
        for (LivingEntity target : targets) {
            Combat.lock(target, 36);
            Combat.applyVelocity(target, new Vec3(0, 0.6, 0));
        }
        ServerScheduler.repeat(6, 6, 6, i -> {
            for (LivingEntity target : targets) {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(0.2), center, 0, 0.05, i == 5 ? 2.5f : 0.6f);
                }
            }
        });
    }
}
