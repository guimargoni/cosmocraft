package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Taurus T5 — Grande Chifre Supremo: the Great Horn at full Cosmo, three huge waves that cross the field. */
public class TaurusSupremeGreatHorn extends Technique {
    private static final double RANGE = 18;

    public TaurusSupremeGreatHorn() {
        super("taurus_supreme_great_horn", 20, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        ServerScheduler.repeat(0, 5, 3, wave -> {
            var player = ctx.player();
            if (!player.isAlive()) {
                return;
            }
            player.swing(wave % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            Vec3 look = ctx.look();
            Fx.beam(ctx, ctx.handPos(), look, RANGE, 2.6f, 10, "horn");
            Fx.sound(ctx, com.cosmocraft.core.ModSounds.BEAM_BIG.get(), 1.3f, 0.8f + wave * 0.1f);
            for (LivingEntity target : Combat.inCone(ctx, RANGE, 28)) {
                Combat.hit(ctx, target, ctx.damage(wave == 2 ? 0.6 : 0.2), player.position(), 2.6, 0.6, wave == 2 ? 4.0f : 2.0f);
            }
        });
    }
}
