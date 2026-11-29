package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Cygnus T3 — Esquife de Gelo: a giant crystal rises from the ground and holds the target; it shatters at the end. */
public class CygnusIceCoffin extends Technique {
    private static final int DURATION = 80;

    public CygnusIceCoffin() {
        super("cygnus_ice_coffin", 10, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 20, 1.5);
        if (target == null) {
            Fx.sound(ctx, SoundEvents.GLASS_BREAK, 0.5f, 1.8f);
            return;
        }
        Fx.icePrison(ctx, target, DURATION);
        Fx.sound(ctx, target.position(), SoundEvents.GLASS_PLACE, 1.2f, 0.5f);
        Combat.lock(target, DURATION);
        target.setTicksFrozen(target.getTicksRequiredToFreeze() + DURATION);
        ServerScheduler.later(DURATION, () -> {
            if (!target.isAlive()) {
                return;
            }
            Fx.explosion(ctx, target.position().add(0, 1, 0), 1.6f);
            Fx.sound(ctx, target.position(), SoundEvents.GLASS_BREAK, 1.4f, 0.6f);
            Combat.hit(ctx, target, ctx.damage(), target.position(), 0.2, 0.2, 2.0f);
        });
    }
}
