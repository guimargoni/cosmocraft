package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Dragon T1 — Cólera do Dragão: rising punch that launches the target up, with the dragon rising along. */
public class DragonRisingDragon extends Technique {
    public DragonRisingDragon() {
        super("dragon_rising_dragon", 8, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ctx.player().swing(InteractionHand.MAIN_HAND, true);
        Vec3 front = ctx.player().position().add(ctx.look().multiply(1, 0, 1).normalize().scale(1.5));
        Fx.dragonRise(ctx, front);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.DRAGON_ROAR.get(), 0.8f, 1.2f);
        Fx.sound(ctx, SoundEvents.GENERIC_SPLASH, 0.8f, 1.2f);
        for (LivingEntity target : Combat.inCone(ctx, 4.5, 50)) {
            Combat.hit(ctx, target, ctx.damage(), ctx.player().position(), 0.3, 1.25, 1.8f);
        }
    }
}
