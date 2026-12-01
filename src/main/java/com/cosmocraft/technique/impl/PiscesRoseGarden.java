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

/** Pisces T4 — Jardim de Rosas: a carpet of poisonous roses blooms where the Saint aims. */
public class PiscesRoseGarden extends Technique {
    private static final double RADIUS = 4.5;

    public PiscesRoseGarden() {
        super("pisces_rose_garden", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 c = Combat.lookPoint(ctx, 12);
        Fx.object(ctx, "rose_garden", null, c, ctx.look(), 100, (float) RADIUS);
        Fx.sound(ctx, c, net.minecraft.sounds.SoundEvents.AZALEA_LEAVES_PLACE, 1.4f, 0.8f);
        ServerScheduler.repeat(5, 10, 10, i -> {
            for (LivingEntity target : Combat.inRadius(ctx, c, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.2), c, 0, 0, 0.4f);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 1));
            }
        });
    }
}
