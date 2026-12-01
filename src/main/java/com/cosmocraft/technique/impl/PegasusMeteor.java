package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * Pegasus T1 — Meteoro de Pégaso: dozens of punches of light. They all leave from a standing circle in front of the body
 * (feet to head) and fly straight ahead, parallel, like through an invisible tube (same circle as the client script).
 */
public class PegasusMeteor extends VolleyTechnique {
    public PegasusMeteor() {
        super("pegasus_meteor", 8, false);
        // a barrage of punches: dozens of fat meteors of light
        count = 15;
        interval = 1;
        perShot = 2;
        spreadDegrees = 11;
        speed = 2.2;
        size = 0.55f;
        style = CosmoProjectile.METEOR;
        impactStrength = 0.7f;
        knockback = 0.12;
    }

    /** radius of the circle the punches leave from, in blocks (the client script draws the same circle) */
    private static final double TUBE_RADIUS = 0.9;

    @Override
    protected Vec3[] aim(TechniqueContext ctx, int index) {
        var random = ctx.player().getRandom();
        Vec3 look = ctx.look();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look).normalize();
        if (up.y < 0) {
            up = up.scale(-1);
        }
        Vec3 mouth = ctx.player().getEyePosition().add(0, -0.65, 0).add(look.scale(1.3));
        double a = random.nextDouble() * Math.PI * 2, r = TUBE_RADIUS * Math.sqrt(random.nextDouble());
        Vec3 start = mouth.add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
        return new Vec3[] {start, look};
    }

    @Override
    protected void onShot(TechniqueContext ctx, int index) {
        if (index % 2 == 0) {
            Fx.sound(ctx, com.cosmocraft.core.ModSounds.METEOR_SHOT.get(), 0.5f, 1.6f + ctx.player().getRandom().nextFloat() * 0.3f);
        }
    }
}
