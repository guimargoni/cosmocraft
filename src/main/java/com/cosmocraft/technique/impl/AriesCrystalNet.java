package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Aries T4 — Rede de Cristal (Crystal Net): threads of crystal hold the enemies around and cut them. */
public class AriesCrystalNet extends Technique {
    private static final int DURATION = 60;
    private static final double RADIUS = 9;

    public AriesCrystalNet() {
        super("aries_crystal_net", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.shockwave(ctx, ctx.player().position(), (float) RADIUS);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 1.2f, 0.7f);
        for (LivingEntity target : Combat.inRadius(ctx, ctx.player().position(), RADIUS)) {
            Fx.root(ctx, target, DURATION, "crystal");
            Fx.object(ctx, "crystal_bind", target, target.position(), ctx.look(), DURATION, 1.0f);
            Combat.lock(target, DURATION);
            ServerScheduler.repeat(0, 20, 3, i -> {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(), target.position(), 0, 0, 0.7f);
                    Fx.sound(ctx, target.position(), SoundEvents.AMETHYST_BLOCK_BREAK, 0.8f, 1.4f);
                }
            });
        }
    }
}
