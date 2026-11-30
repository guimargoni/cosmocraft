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

/** Cancer T4 — Portão do Yomotsu: a hole to the land of the dead opens; whoever stands on it is slowly consumed. */
public class CancerYomotsuGate extends Technique {
    private static final double RADIUS = 4;

    public CancerYomotsuGate() {
        super("cancer_yomotsu_gate", 12, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = Combat.lookPoint(ctx, 10);
        Fx.linger(ctx, center, (float) RADIUS, 90, "phantom");
        Fx.object(ctx, "yomotsu_hole", null, center, ctx.look(), 90, (float) RADIUS);
        Fx.sound(ctx, center, net.minecraft.sounds.SoundEvents.WITHER_AMBIENT, 0.8f, 0.5f);
        ServerScheduler.repeat(5, 10, 9, i -> {
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.3), center, 0, 0, 0.6f);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
            }
        });
    }
}
