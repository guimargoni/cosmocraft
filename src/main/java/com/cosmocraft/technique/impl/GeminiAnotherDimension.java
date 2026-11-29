package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Gemini T3 — Outra Dimensão (Another Dimension): space opens and swallows the target, which falls back from the sky. */
public class GeminiAnotherDimension extends Technique {
    private static final double HEIGHT = 28;

    public GeminiAnotherDimension() {
        super("gemini_another_dimension", 12, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 18, 1.5);
        if (target == null) {
            Fx.sound(ctx, SoundEvents.PORTAL_TRIGGER, 0.4f, 1.8f);
            return;
        }
        Vec3 pos = target.position();
        Fx.vortex(ctx, pos.add(0, 1, 0), 2.5f, 25, "dimension");
        Fx.sound(ctx, pos, com.cosmocraft.core.ModSounds.TELEPORT.get(), 1.0f, 0.6f);
        Combat.lock(target, 20);
        Fx.object(ctx, "dimension_portal", target, pos, ctx.look(), 26, 1.0f);
        ServerScheduler.later(20, () -> {
            if (!target.isAlive()) {
                return;
            }
            Combat.hit(ctx, target, ctx.damage(), pos, 0, 0, 1.5f);
            Fx.teleport(ctx, pos.add(0, 1, 0));
            double top = Math.min(pos.y + HEIGHT, ctx.level().getMaxBuildHeight() - 2);
            target.teleportTo(pos.x, top, pos.z);
            target.setDeltaMovement(0, -0.5, 0);
            target.hurtMarked = true;
            Fx.teleport(ctx, new Vec3(pos.x, top + 1, pos.z));
            Fx.sound(ctx, pos, com.cosmocraft.core.ModSounds.TELEPORT.get(), 1.2f, 0.8f);
        });
    }
}
