package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Virgo T4 — Rendição dos Espíritos (Tenkuu Haja Chimimouryou): the spirits of heaven strike all around. */
public class VirgoSpiritAssault extends Technique {
    private static final double RADIUS = 7;

    public VirgoSpiritAssault() {
        super("virgo_spirit_assault", 12, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Vec3 center = ctx.player().position();
        Fx.object(ctx, "spirits", ctx.player(), center, ctx.look(), 30, (float) RADIUS);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.CHARGE.get(), 1.0f, 1.5f);
        ServerScheduler.repeat(4, 5, 5, i -> {
            Fx.shockwave(ctx, center, (float) (RADIUS * (0.5 + i * 0.12)));
            for (LivingEntity target : Combat.inRadius(ctx, center, RADIUS)) {
                Combat.hit(ctx, target, ctx.damage(0.25), center, i == 4 ? 1.6 : 0.2, 0.2, i == 4 ? 2.4f : 0.6f);
            }
        });
    }
}
