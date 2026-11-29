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

/** Phoenix T3 — Golpe Fantasma (Hōō Gen Ma Ken): a thin fast beam; the target goes blind and confused by the illusion. */
public class PhoenixPhantomFist extends Technique {
    public PhoenixPhantomFist() {
        super("phoenix_phantom_fist", 6, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 22, 1.2);
        double length = target != null ? target.distanceTo(ctx.player()) : Combat.clearDistance(ctx, 22);
        Fx.beam(ctx, ctx.handPos(), ctx.look(), length, 0.15f, 6, "phantom");
        Fx.sound(ctx, SoundEvents.ILLUSIONER_CAST_SPELL, 1.0f, 1.0f);
        if (target != null && Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.2, 0, 1.0f)) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
            if (target instanceof Mob mob) {
                mob.setTarget(null); // lost in the illusion
            }
            Fx.root(ctx, target, 100, "phantom");
            Fx.object(ctx, "phantom_mark", target, target.position(), ctx.look(), 100, 1.0f);
        }
    }
}
