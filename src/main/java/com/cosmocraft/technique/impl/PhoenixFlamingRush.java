package com.cosmocraft.technique.impl;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Phoenix T2 — Investida Flamejante: the body catches fire and dashes, leaving a line of fire on the ground. */
public class PhoenixFlamingRush extends DashTechnique {
    private final java.util.Map<java.util.UUID, List<Vec3>> trails = new java.util.HashMap<>();

    public PhoenixFlamingRush() {
        super("phoenix_flaming_rush", 5, false);
        ticks = 6;
        speed = 1.6;
        trailStyle = "fire";
    }

    @Override
    public void execute(TechniqueContext ctx) {
        trails.put(ctx.player().getUUID(), new ArrayList<>());
        super.execute(ctx);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.FIRE.get(), 1.0f, 1.1f);
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        target.igniteForSeconds(4);
    }

    @Override
    protected void onDashTick(TechniqueContext ctx, int index, Vec3 pos) {
        trails.computeIfAbsent(ctx.player().getUUID(), k -> new ArrayList<>()).add(pos);
        Fx.linger(ctx, pos, 1.0f, 60, "fire");
    }

    @Override
    protected void onEnd(TechniqueContext ctx, Vec3 pos) {
        List<Vec3> points = trails.getOrDefault(ctx.player().getUUID(), List.of());
        trails.remove(ctx.player().getUUID());
        ServerScheduler.repeat(0, 10, 6, i -> {
            for (Vec3 point : points) {
                for (LivingEntity target : Combat.inRadius(ctx, point.add(0, 0.5, 0), 1.3)) {
                    target.igniteForSeconds(3);
                    Combat.hit(ctx, target, ctx.damage(0.3), point, 0, 0.1, 0.3f);
                }
            }
        });
    }
}
