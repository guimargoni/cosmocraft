package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Phoenix T4 — Chamas da Fênix: fire rises from the feet; whoever comes close catches fire. */
public class PhoenixPhoenixFlames extends BuffTechnique {
    public PhoenixPhoenixFlames() {
        super("phoenix_phoenix_flames", 8, false, Buff.PHOENIX_FLAMES, 160);
        auraStyle = "fire";
        tickInterval = 10;
    }

    @Override
    protected void onStart(TechniqueContext ctx) {
        ctx.player().addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duration + 40, 0, false, false, true));
    }

    @Override
    protected void onBuffTick(TechniqueContext ctx, int index) {
        for (LivingEntity target : Combat.inRadius(ctx, ctx.player().position().add(0, 1, 0), 3.5)) {
            target.igniteForSeconds(4);
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.3, 0.05, 0.4f);
        }
    }
}
