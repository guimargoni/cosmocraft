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

/** Capricorn T5 — Excalibur Sagrada: the sword given by Athena at full Cosmo splits the field in two. */
public class CapricornHolyExcalibur extends Technique {
    private static final double RANGE = 28;

    public CapricornHolyExcalibur() {
        super("capricorn_holy_excalibur", 20, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        // the giant stroke and the crack across the field are drawn by the technique script (capricorn_holy_excalibur)
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.DEEPSLATE_BREAK, 2.0f, 0.4f);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.6f, 1.2f);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 0.5f);
        for (LivingEntity target : Combat.alongLine(ctx, ctx.handPos(), ctx.look(), RANGE, 2.2)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 2.0, 0.6, 4.0f);
        }
    }
}
