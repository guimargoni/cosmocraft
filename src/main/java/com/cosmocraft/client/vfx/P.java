package com.cosmocraft.client.vfx;

import org.joml.Vector3f;

import com.cosmocraft.core.ClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Particle helpers. Every amount goes through {@link #n} so the quality option is always respected. */
public final class P {
    public static final RandomSource R = RandomSource.create();

    private P() {}

    public static ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    /** Scaled particle count (at least 1 if base > 0). */
    public static int n(float base, boolean own) {
        if (base <= 0) {
            return 0;
        }
        return Math.max(1, Math.round(base * ClientConfig.particles(own)));
    }

    public static Vector3f rgb(int color) {
        return new Vector3f(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f);
    }

    /** Big dust particles turn into blocky squares, so the size is capped: volume comes from the amount. */
    private static final float MAX_DUST = 1.5f;
    /** Particles closer than this to the camera are skipped (they would cover the screen). */
    private static final double MIN_CAMERA_DISTANCE_SQR = 3.0 * 3.0;
    private static int flashesThisTick = 0;

    public static DustParticleOptions dust(int color, float scale) {
        return new DustParticleOptions(rgb(color), Math.max(0.05f, Math.min(MAX_DUST, scale * 0.8f)));
    }

    public static DustColorTransitionOptions transition(int from, int to, float scale) {
        return new DustColorTransitionOptions(rgb(from), rgb(to), Math.max(0.05f, Math.min(MAX_DUST, scale * 0.8f)));
    }

    // ---- Cosmocraft particles (additive glow) ----

    private static com.cosmocraft.core.ModParticles.Options of(java.util.function.Supplier<com.cosmocraft.core.ModParticles.Type> type, int color, float scale) {
        return new com.cosmocraft.core.ModParticles.Options(type.get(), color, scale, 0, 0);
    }

    /** Soft glowing orb: the base of every Cosmo effect. */
    public static com.cosmocraft.core.ModParticles.Options glow(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.GLOW, color, scale * 1.6f);
    }

    public static com.cosmocraft.core.ModParticles.Options spark(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.SPARK, color, scale * 1.5f);
    }

    public static com.cosmocraft.core.ModParticles.Options feather(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.FEATHER, color, scale * 1.8f);
    }

    public static com.cosmocraft.core.ModParticles.Options crystal(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.CRYSTAL, color, scale * 1.5f);
    }

    public static com.cosmocraft.core.ModParticles.Options link(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.LINK, color, scale * 1.4f);
    }

    public static com.cosmocraft.core.ModParticles.Options wisp(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.COSMO_WISP, color, scale);
    }

    public static com.cosmocraft.core.ModParticles.Options smoke(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.COSMO_SMOKE, color, scale);
    }

    public static com.cosmocraft.core.ModParticles.Options flame(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.FLAME, color, scale * 1.8f);
    }

    public static com.cosmocraft.core.ModParticles.Options star(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.STAR, color, scale * 1.5f);
    }

    public static com.cosmocraft.core.ModParticles.Options ring(int color, float scale) {
        return of(com.cosmocraft.core.ModParticles.RING, color, scale * 2.0f);
    }

    /** At most one flash per tick: many flashes at once become white blobs. */
    public static void flash(Vec3 pos) {
        if (flashesThisTick++ == 0) {
            add(net.minecraft.core.particles.ParticleTypes.FLASH, pos);
        }
    }

    public static void tick() {
        flashesThisTick = 0;
    }

    /** Lighter version of a color, for cores of beams. */
    /** The color made darker (amount 0..1 of the way to black), keeping it rich. */
    public static int darken(int color, float amount) {
        float k = 1 - amount;
        int r = (int) (((color >> 16) & 0xFF) * k), g = (int) (((color >> 8) & 0xFF) * k), b = (int) ((color & 0xFF) * k);
        return (r << 16) | (g << 8) | b;
    }

    public static int lighten(int color, float amount) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        r = (int) (r + (255 - r) * amount);
        g = (int) (g + (255 - g) * amount);
        b = (int) (b + (255 - b) * amount);
        return (r << 16) | (g << 8) | b;
    }

    public static void add(ParticleOptions options, Vec3 pos) {
        add(options, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    public static void add(ParticleOptions options, Vec3 pos, Vec3 velocity) {
        add(options, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    public static void add(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz) {
        ClientLevel level = level();
        if (level != null && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z) >= MIN_CAMERA_DISTANCE_SQR) {
            level.addParticle(options, true, x, y, z, vx, vy, vz);
        }
    }

    /** Like add, but kept even close to the camera (the aura flames around the own body), only not inside the eye. */
    public static void addNear(ParticleOptions options, Vec3 pos, Vec3 velocity) {
        ClientLevel level = level();
        if (level != null && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(pos) >= 0.5 * 0.5) {
            level.addParticle(options, true, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
        }
    }

    public static double r(double amplitude) {
        return (R.nextDouble() - 0.5) * 2 * amplitude;
    }

    public static Vec3 jitter(Vec3 pos, double amplitude) {
        return pos.add(r(amplitude), r(amplitude), r(amplitude));
    }

    /** Random point on a sphere of the given radius. */
    public static Vec3 onSphere(double radius) {
        double u = R.nextDouble() * 2 - 1;
        double theta = R.nextDouble() * Math.PI * 2;
        double s = Math.sqrt(1 - u * u);
        return new Vec3(s * Math.cos(theta) * radius, u * radius, s * Math.sin(theta) * radius);
    }
}
