package com.cosmocraft.client.vfx;

import com.cosmocraft.entity.CosmoProjectile;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Particle drawing of {@link CosmoProjectile} by style (they have no model). */
public final class ProjectileVisuals {
    private ProjectileVisuals() {}

    /** Bird-shaped projectiles that already got their 3D bird. */
    private static final java.util.Set<Integer> BIRDS = new java.util.HashSet<>();

    public static void tick(CosmoProjectile p) {
        com.cosmocraft.client.render.CosmoProjectileRenderer.recordTrail(p);
        var player = Minecraft.getInstance().player;
        boolean own = player != null && p.getOwner() == player;
        Vec3 pos = p.position().add(0, p.getBbHeight() * 0.5, 0);
        Vec3 vel = p.getDeltaMovement();
        Vec3 back = vel.lengthSqr() < 1.0E-4 ? Vec3.ZERO : vel.normalize();
        int color = p.color();
        float size = p.size();
        int t = p.tickCount;

        switch (p.style()) {
            case CosmoProjectile.METEOR -> {
                // streak of light: several points between last and current position
                for (int i = 0; i < P.n(4, own); i++) {
                    Vec3 q = pos.subtract(vel.scale(i / 4.0));
                    P.add(P.glow(i == 0 ? P.lighten(color, 0.45f) : color, i == 0 ? 1.1f : 0.9f), q);
                }
                P.add(P.spark(0xFFFFFF, 0.6f), pos, back.scale(-0.02));
            }
            case CosmoProjectile.COMET -> {
                for (int i = 0; i < P.n(8, own); i++) {
                    P.add(P.glow(i % 3 == 0 ? 0xFFFFFF : color, 2.2f), pos.add(P.onSphere(size * 0.5)));
                }
                for (int i = 0; i < P.n(6, own); i++) {
                    Vec3 tail = pos.subtract(back.scale(0.5 + P.R.nextDouble() * 2.5)).add(P.onSphere(0.3));
                    P.add(P.spark(0xFFFFFF, 0.6f), tail, back.scale(-0.05));
                    P.add(P.glow(color, 1.4f), tail);
                }
                if (t % 2 == 0) {
                    P.add(ParticleTypes.FIREWORK, pos, P.onSphere(0.05));
                }
            }
            case CosmoProjectile.DRAGON -> {
                for (int i = 0; i < P.n(7, own); i++) {
                    P.add(P.glow(i % 2 == 0 ? color : P.lighten(color, 0.4f), 2.0f), pos.add(P.onSphere(size * 0.55)));
                }
                double wave = Math.sin(t * 0.8) * 0.4;
                Vec3 side = new Vec3(-back.z, 0, back.x).normalize();
                for (int i = 1; i < P.n(5, own) + 1; i++) {
                    Vec3 body = pos.subtract(back.scale(i * 0.5)).add(side.scale(Math.sin(t * 0.8 - i) * 0.4 + wave * 0.2));
                    P.add(P.glow(color, 1.6f - i * 0.15f), body);
                }
                if (t % 3 == 0) {
                    P.add(ParticleTypes.SPLASH, pos);
                }
            }
            case CosmoProjectile.ICE_SHARD -> {
                P.add(P.crystal(0xE8FBFF, 1.0f), pos);
                P.add(P.glow(0x9FE8FF, 0.8f), pos.subtract(vel.scale(0.4)));
                if (P.R.nextFloat() < 0.7f) {
                    P.add(ParticleTypes.SNOWFLAKE, pos, P.onSphere(0.03));
                }
                if (t % 3 == 0) {
                    P.add(ParticleTypes.ITEM_SNOWBALL, pos);
                }
            }
            case CosmoProjectile.LIGHTNING -> {
                for (int i = 0; i < P.n(5, own); i++) {
                    Vec3 q = pos.subtract(vel.scale(i / 5.0)).add(P.onSphere(0.25));
                    P.add(P.glow(i % 2 == 0 ? color : 0xFFFFFF, 0.9f), q);
                }
                P.add(P.spark(0xFFFFFF, 0.8f), pos, P.onSphere(0.2));
            }
            case CosmoProjectile.FIRE_BIRD -> {
                // the bird itself is a 3D object riding the projectile (wings beating, tail of fire)
                if (BIRDS.add(p.getId())) {
                    if (BIRDS.size() > 256) {
                        BIRDS.clear();
                        BIRDS.add(p.getId());
                    }
                    // through one's own eyes it shows a moment later, once it is away from the camera
                    boolean ownEyes = own && Minecraft.getInstance().options.getCameraType().isFirstPerson();
                    com.cosmocraft.client.fx3d.ObjectScripts.firebird(p.getId(), pos, vel, color, 200, Math.max(0.6f, size), Vec3.ZERO, ownEyes ? 4 : 0);
                }
                P.add(P.glow(color, 1.2f), pos);
                P.add(P.glow(0xFFE070, 1.6f), pos.add(back.scale(0.4)));
                for (int i = 0; i < P.n(3, own); i++) {
                    P.add(ParticleTypes.SMALL_FLAME, pos.subtract(back.scale(0.5 + i * 0.5)).add(P.onSphere(0.2)));
                }
            }
            case CosmoProjectile.WIND_BLADE, CosmoProjectile.FEATHER, CosmoProjectile.CROW, CosmoProjectile.EAGLE -> {
                // the 3D shape rides the projectile: a crescent of wind, a black feather, a crow, the eagle of light
                if (BIRDS.add(p.getId())) {
                    if (BIRDS.size() > 256) {
                        BIRDS.clear();
                        BIRDS.add(p.getId());
                    }
                    boolean ownEyes = own && Minecraft.getInstance().options.getCameraType().isFirstPerson();
                    com.cosmocraft.client.fx3d.ObjectScripts.silverShape(p.style(), p.getId(), pos, vel, color, Math.max(0.6f, size), ownEyes ? 3 : 0);
                }
                if (p.style() == CosmoProjectile.WIND_BLADE && t % 2 == 0) {
                    P.add(ParticleTypes.CLOUD, pos.subtract(back.scale(0.4)), P.onSphere(0.02));
                } else if (p.style() == CosmoProjectile.EAGLE) {
                    P.add(P.glow(0xFFF0C0, 1.4f), pos.subtract(back.scale(0.5)));
                    P.add(P.spark(0xFFFFFF, 0.6f), pos, back.scale(-0.03));
                }
            }
            case CosmoProjectile.STAR -> {
                P.add(P.star(color, 1.3f), pos);
                P.add(P.glow(0xFFFFFF, 0.7f), pos.subtract(vel.scale(0.5)));
                if (P.R.nextFloat() < 0.5f) {
                    P.add(P.spark(0xFFFFFF, 0.6f), pos, back.scale(-0.02));
                }
            }
            case CosmoProjectile.GALAXY -> {
                for (int i = 0; i < P.n(24, own); i++) {
                    double rr = P.R.nextDouble() * size * 1.3;
                    double a = rr * 2.5 - t * 0.35 + (i % 2) * Math.PI;
                    Vec3 right = new Vec3(-back.z, 0, back.x).normalize();
                    Vec3 up = back.cross(right).normalize();
                    Vec3 q = pos.add(right.scale(Math.cos(a) * rr)).add(up.scale(Math.sin(a) * rr));
                    int c = i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xB58CFF : color;
                    P.add(P.glow(c, 1.6f), q);
                }
                P.add(P.spark(0xFFFFFF, 0.6f), pos, P.onSphere(0.05));
                if (t % 2 == 0) {
                    P.add(ParticleTypes.REVERSE_PORTAL, pos.add(P.onSphere(size)));
                }
            }
            default -> P.add(P.glow(color, 1.0f), pos);
        }
    }
}
