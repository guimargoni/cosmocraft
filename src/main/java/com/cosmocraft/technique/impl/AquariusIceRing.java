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

/** Aquarius T4 — Anel de Gelo: a ring of ice closes on the ground and holds every enemy around. */
public class AquariusIceRing extends Technique {
    private static final double RADIUS = 7;

    public AquariusIceRing() {
        super("aquarius_ice_ring", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 c = ctx.player().position();
        Fx.shockwave(ctx, c, (float) RADIUS);
        Fx.object(ctx, "ice_ring", ctx.player(), c, ctx.look(), 50, (float) RADIUS);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 1.4f, 1.1f);
        for (LivingEntity target : Combat.inRadius(ctx, c, RADIUS)) {
            Combat.lock(target, 50);
            Fx.root(ctx, target, 50, "ice");
            Combat.hit(ctx, target, ctx.damage(), c, 0, 0, 1.2f);
        }
    }
}
