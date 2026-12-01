package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Aquarius T3 — Tornado Frio (Kholodnyi Smerch): an icy whirlwind lifts the enemies around and freezes them. */
public class AquariusColdTornado extends Technique {
    private static final double RADIUS = 5.5;

    public AquariusColdTornado() {
        super("aquarius_cold_tornado", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 c = ctx.player().position();
        Fx.vortex(ctx, c, (float) RADIUS, 30, "frost");
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 1.2f, 0.9f);
        ServerScheduler.repeat(0, 6, 5, i -> {
            for (LivingEntity target : Combat.inRadius(ctx, c, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.22), c, 0.2, i == 0 ? 0.9 : 0.1, 0.8f);
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), 120));
            }
        });
    }
}
