package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.ProjectileTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Phoenix T1 — Ave Fênix: fire wings open behind the player and a bird of fire flies to the target. */
public class PhoenixPhoenixWing extends ProjectileTechnique {
    public PhoenixPhoenixWing() {
        super("phoenix_phoenix_wing", 10, false);
        speed = 1.5;
        size = 1.0f;
        style = CosmoProjectile.FIRE_BIRD;
        life = 40;
        explosionRadius = 2.6f;
        impactStrength = 2.0f;
        knockback = 1.0;
    }

    @Override
    protected void onHit(TechniqueContext ctx, LivingEntity target) {
        target.igniteForSeconds(5);
    }

    @Override
    protected void onEndAt(TechniqueContext ctx, Vec3 pos) {
        Fx.linger(ctx, pos, 2.0f, 80, "fire");
    }

    @Override
    protected void onLaunch(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.FIRE.get(), 1.2f, 1.0f);
        Fx.sound(ctx, SoundEvents.BLAZE_SHOOT, 0.5f, 0.6f);
    }
}
