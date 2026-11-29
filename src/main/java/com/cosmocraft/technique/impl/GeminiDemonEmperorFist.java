package com.cosmocraft.technique.impl;

import java.util.List;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Gemini T1 — Satã Imperial (Genrō Maō Ken): a ray into the brain; the target turns against its own allies. */
public class GeminiDemonEmperorFist extends Technique {
    public GeminiDemonEmperorFist() {
        super("gemini_demon_emperor_fist", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 22, 1.2);
        double length = target != null ? target.distanceTo(ctx.player()) : Combat.clearDistance(ctx, 22);
        Fx.beam(ctx, ctx.handPos(), ctx.look(), length, 0.2f, 8, "phantom");
        Fx.sound(ctx, SoundEvents.EVOKER_CAST_SPELL, 1.0f, 0.7f);
        if (target == null || !Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0, 0, 1.0f)) {
            return;
        }
        Fx.root(ctx, target, 200, "phantom");
        Fx.object(ctx, "phantom_mark", target, target.position(), ctx.look(), 200, 1.0f);
        if (target instanceof Mob mob) {
            // under control: attacks the nearest other creature
            List<LivingEntity> others = Combat.inRadius(ctx, mob.position(), 16).stream().filter(e -> e != mob).toList();
            if (!others.isEmpty()) {
                mob.setTarget(others.get(0));
                mob.setLastHurtByMob(others.get(0));
            } else {
                mob.setTarget(null);
            }
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
        }
    }
}
