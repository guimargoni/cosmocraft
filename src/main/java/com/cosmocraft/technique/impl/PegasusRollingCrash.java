package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Pegasus T4 — Rolling Crash: grabs the target, both rise spinning and the target is slammed into the ground. */
public class PegasusRollingCrash extends Technique {
    private static final int RISE_TICKS = 12;

    public PegasusRollingCrash() {
        super("pegasus_rolling_crash", 4, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        LivingEntity target = Combat.firstInSight(ctx, 5.0, 1.2);
        if (target == null) {
            Fx.sound(ctx, SoundEvents.PLAYER_ATTACK_NODAMAGE, 1.0f, 1.0f);
            return;
        }
        var player = ctx.player();
        Fx.spiral(ctx, player, RISE_TICKS + 4);
        Fx.sound(ctx, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.6f);
        ServerScheduler.repeat(0, 1, RISE_TICKS, i -> {
            if (!target.isAlive() || !player.isAlive()) {
                return;
            }
            double angle = i * 0.9;
            Vec3 base = player.position().add(Math.cos(angle) * 0.8, 0.8, Math.sin(angle) * 0.8);
            player.setDeltaMovement(0, 0.55, 0);
            player.hurtMarked = true;
            player.fallDistance = 0;
            target.teleportTo(base.x, base.y, base.z);
            target.setDeltaMovement(Vec3.ZERO);
        });
        ServerScheduler.later(RISE_TICKS, () -> {
            if (!target.isAlive()) {
                return;
            }
            target.setDeltaMovement(0, -3.0, 0);
            target.hurtMarked = true;
            player.setDeltaMovement(0, 0.1, 0);
            player.hurtMarked = true;
        });
        ServerScheduler.later(RISE_TICKS + 5, () -> {
            player.fallDistance = 0;
            if (!target.isAlive()) {
                return;
            }
            Vec3 pos = target.position();
            target.fallDistance = 0;
            Combat.hit(ctx, target, ctx.damage(), pos.add(0, 1, 0), 0.2, 0.2, 2.6f);
            Fx.shockwave(ctx, pos, 4.0f);
            Fx.explosion(ctx, pos, 1.5f);
            Fx.object(ctx, "pegasus_crash_land", null, pos, Vec3.ZERO, 20, 4f);
            Fx.sound(ctx, pos, com.cosmocraft.core.ModSounds.IMPACT_HEAVY.get(), 1.4f, 0.8f);
        });
        ServerScheduler.repeat(RISE_TICKS, 1, 30, i -> player.fallDistance = 0);
    }
}
