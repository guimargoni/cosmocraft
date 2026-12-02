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

/** Capricorn T1 — Excalibur: the arm of Shura is a sword; one stroke cuts everything in a long line. */
public class CapricornExcalibur extends Technique {
    private static final double RANGE = 14;

    public CapricornExcalibur() {
        super("capricorn_excalibur", 7, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        // the stroke and the crack in the ground are drawn by the technique script (capricorn_excalibur)
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.DEEPSLATE_BREAK, 1.6f, 0.5f);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
        for (LivingEntity target : Combat.alongLine(ctx, ctx.handPos(), ctx.look(), RANGE, 1.2)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.8, 0.2, 2.2f);
        }
    }
}
