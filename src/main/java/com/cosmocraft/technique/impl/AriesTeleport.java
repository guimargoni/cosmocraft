package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Aries T3 — Teletransporte: Mu vanishes and appears some blocks ahead. */
public class AriesTeleport extends Technique {
    private static final double RANGE = 12;

    public AriesTeleport() {
        super("aries_teleport", 2, false);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        var player = ctx.player();
        Vec3 look = ctx.look();
        double distance = Math.max(0, Combat.clearDistance(ctx, RANGE) - 1.0);
        Vec3 target = player.position().add(look.scale(distance));
        // find a free spot (feet and head) going back along the line
        for (double d = distance; d > 0.5; d -= 0.5) {
            Vec3 candidate = player.position().add(look.scale(d));
            BlockPos feet = BlockPos.containing(candidate);
            if (ctx.level().getBlockState(feet).getCollisionShape(ctx.level(), feet).isEmpty()
                    && ctx.level().getBlockState(feet.above()).getCollisionShape(ctx.level(), feet.above()).isEmpty()) {
                target = candidate;
                break;
            }
            target = player.position();
        }
        Fx.teleport(ctx, player.position().add(0, 1, 0));
        // the server takes the new position at once (a FakePlayer of the tests ignores the teleport packet)
        player.moveTo(target.x, target.y, target.z, player.getYRot(), player.getXRot());
        player.teleportTo(target.x, target.y, target.z);
        player.fallDistance = 0;
        Fx.teleport(ctx, target.add(0, 1, 0));
        Fx.sound(ctx, target, com.cosmocraft.core.ModSounds.TELEPORT.get(), 1.0f, 1.2f);
    }
}
