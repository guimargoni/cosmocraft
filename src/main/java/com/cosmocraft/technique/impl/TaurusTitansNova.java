package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Taurus T4 — Nova Titânica (Titan's Nova): a punch into the ground that throws every enemy around into the air. */
public class TaurusTitansNova extends Technique {
    private static final double RADIUS = 7;

    public TaurusTitansNova() {
        super("taurus_titans_nova", 12, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = ctx.player().position();
        Fx.shockwave(ctx, center, (float) RADIUS);
        Fx.explosion(ctx, center, 2.5f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), 1.6f, 0.8f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.LANDING.get(), 1.6f, 0.7f);
        for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
            Combat.hit(ctx, target, ctx.damage(), center, 0.6, 1.5, 2.8f);
        }
    }
}
