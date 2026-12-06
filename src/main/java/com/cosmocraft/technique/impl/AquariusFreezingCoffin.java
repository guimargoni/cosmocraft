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

/** Aquarius T2 — Esquife de Gelo: the enemy in front is closed in eternal ice for a moment. */
public class AquariusFreezingCoffin extends Technique {
    public AquariusFreezingCoffin() {
        super("aquarius_freezing_coffin", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 14, 1.4);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.ICE.get(), 1.4f, 0.7f);
        if (target == null) {
            return;
        }
        Combat.lock(target, 70);
        Fx.icePrison(ctx, target, 70);
        Fx.object(ctx, "ice_coffin_refined", target, target.position(), ctx.look(), 70, 1.0f); // visual: the block of ice
        Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0, 0, 1.6f);
    }
}
