package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Andromeda T2 — Defesa Circular: the chain spins around the player, blocking projectiles and shocking whoever comes close. */
public class AndromedaRollingDefense extends BuffTechnique {
    public AndromedaRollingDefense() {
        super("andromeda_rolling_defense", 4, false, Buff.ROLLING_DEFENSE, 120);
        auraStyle = "chains";
        tickInterval = 10;
    }

    @Override
    protected void onBuffTick(TechniqueContext ctx, int index) {
        for (LivingEntity target : Combat.inRadius(ctx, ctx.player().position().add(0, 1, 0), 2.8)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.9, 0.2, 0.8f);
            Fx.sound(ctx, target.position(), SoundEvents.CHAIN_HIT, 0.8f, 1.5f);
            net.minecraft.world.phys.Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0);
            Fx.object(ctx, "chain_spark", target, at, at.subtract(ctx.player().position().add(0, 1, 0)), 8, 1f);
        }
    }
}
