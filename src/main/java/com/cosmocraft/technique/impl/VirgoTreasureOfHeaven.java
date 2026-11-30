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

/**
 * Virgo T5 — Tesouro do Céu (Tenbu Horin): Shaka sits in the lotus, the wheel of heaven turns and takes away the
 * senses of every enemy around: they can neither move nor see, and then the wheel strikes.
 */
public class VirgoTreasureOfHeaven extends Technique {
    private static final double RADIUS = 11;

    public VirgoTreasureOfHeaven() {
        super("virgo_treasure_of_heaven", 24, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = ctx.player().position();
        Fx.object(ctx, "treasure_of_heaven", ctx.player(), center, ctx.look(), 70, (float) RADIUS);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHARGE_ULTIMATE.get(), 1.4f, 0.9f);
        var targets = Combat.inRadius(ctx, center, RADIUS);
        for (LivingEntity target : targets) {
            Combat.lock(target, 60);
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
        }
        ServerScheduler.repeat(10, 10, 5, i -> {
            for (LivingEntity target : targets) {
                if (target.isAlive()) {
                    Combat.hit(ctx, target, ctx.damage(i == 4 ? 0.6 : 0.1), center, i == 4 ? 2.0 : 0, 0.3, i == 4 ? 4.0f : 0.5f);
                }
            }
            if (i == 4) {
                Fx.explosion(ctx, center, (float) RADIUS * 0.6f);
                Fx.sound(ctx, com.cosmocraft.core.ModSounds.EXPLOSION_COSMIC.get(), 1.6f, 0.9f);
            }
        });
    }
}
