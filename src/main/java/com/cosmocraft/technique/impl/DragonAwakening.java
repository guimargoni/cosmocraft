package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Dragon T4 — Despertar do Dragão: the dragon tattoo shines; stronger and tougher, even more with low health. */
public class DragonAwakening extends BuffTechnique {
    public DragonAwakening() {
        super("dragon_awakening", 10, false, Buff.DRAGON_AWAKENING, 240);
        auraStyle = "pulse";
    }

    @Override
    protected void onStart(TechniqueContext ctx) {
        com.cosmocraft.technique.Fx.sound(ctx, com.cosmocraft.core.ModSounds.HEARTBEAT.get(), 1.4f, 1.0f);
        boolean low = ctx.player().getHealth() < ctx.player().getMaxHealth() * 0.5f;
        ctx.player().addEffect(new MobEffectInstance(MobEffects.REGENERATION, low ? 120 : 60, low ? 1 : 0, false, false, true));
    }
}
