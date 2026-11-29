package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Gemini T2 — Labirinto de Gêmeos: an illusion that blinds and loses every enemy around. */
public class GeminiLabyrinth extends Technique {
    private static final double RADIUS = 9;

    public GeminiLabyrinth() {
        super("gemini_labyrinth", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.vortex(ctx, ctx.player().position(), (float) RADIUS, 60, "labyrinth");
        Fx.sound(ctx, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.4f, 0.8f);
        for (LivingEntity target : Combat.inRadius(ctx, ctx.player().position(), RADIUS)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.4, 0.1, 0.6f);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
            if (target instanceof Mob mob) {
                mob.setTarget(null);
            }
        }
    }
}
