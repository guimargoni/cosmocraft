package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.DashTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Dragon T3 — Dragão Voador: the player becomes a green streak with a dragon head, straight where he looks. */
public class DragonFlyingDragon extends DashTechnique {
    public DragonFlyingDragon() {
        super("dragon_flying_dragon", 7, false);
        ticks = 8;
        speed = 1.9;
        pitchY = Double.NaN;
        trailStyle = "dragon";
        endShockwave = 3.0f;
        lift = 0.6;
    }

    @Override
    protected void onEnd(TechniqueContext ctx, Vec3 pos) {
        Fx.sound(ctx, pos, SoundEvents.GENERIC_SPLASH, 1.0f, 0.8f);
    }
}
