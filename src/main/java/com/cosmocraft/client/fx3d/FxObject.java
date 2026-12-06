package com.cosmocraft.client.fx3d;

import java.util.function.Consumer;

import org.joml.Quaternionf;

import net.minecraft.world.phys.Vec3;

/**
 * One animated 3D effect object: a mesh with position, velocity, rotation, spin, scale and fade.
 * Scripts set the fields and may add an {@link #onTick} for custom motion. Units: blocks and ticks.
 */
public class FxObject {
    public final Mesh mesh;
    public final boolean glow;
    /** Drawn opaque with depth (metal: the chains), instead of translucent. */
    public boolean opaque = false;
    public int tint = 0xFFFFFF;

    public Vec3 pos;
    public Vec3 prevPos;
    public Vec3 vel = Vec3.ZERO;
    /** Multiplied into the velocity every tick (1 = no drag). */
    public double drag = 1;
    public double gravity = 0;

    public final Quaternionf rot = new Quaternionf();
    public final Quaternionf prevRot = new Quaternionf();
    /** Rotation added every tick (local axes, degrees). */
    public float spinX, spinY, spinZ;

    public float scale = 1, prevScale = 1;
    /** Extra stretch along the local Y axis (1 = none): blocks of ice that grow upwards. */
    public float stretchY = 1, prevStretchY = 1;
    /** Scale goes towards this value: scale += (target - scale) * grow. */
    public float scaleTarget = 1;
    public float grow = 0;

    public float alpha = 1;
    public int life = 20;
    public int age = 0;
    public int fadeIn = 2;
    public int fadeOut = 6;
    public int delay = 0;

    /** Entity followed (its position is added to {@link #offset}); -1 = free object. */
    public int follow = -1;
    public Vec3 offset = Vec3.ZERO;

    /** Optional emissive outline drawn over the object with the same transform (translucent matter with glowing edges). */
    /** False for wide shapes (veils, rings) whose centre is not where their light is: no bloom halo around the centre. */
    public boolean bloom = true;

    public Mesh edge;
    public int edgeTint = 0xFFFFFF;
    public float edgeAlpha = 1f;

    public Consumer<FxObject> onTick;
    /** Called once when the object dies (shatter, spawn shards...). */
    public Consumer<FxObject> onDeath;

    public FxObject(Mesh mesh, boolean glow, Vec3 pos) {
        this.mesh = mesh;
        this.glow = glow;
        this.pos = pos;
        this.prevPos = pos;
    }

    // ---- fluent setup ----

    public FxObject tint(int color) {
        this.tint = color;
        return this;
    }

    public FxObject life(int ticks) {
        this.life = ticks;
        return this;
    }

    public FxObject fade(int in, int out) {
        this.fadeIn = in;
        this.fadeOut = out;
        return this;
    }

    public FxObject vel(Vec3 v) {
        this.vel = v;
        return this;
    }

    public FxObject drag(double d) {
        this.drag = d;
        return this;
    }

    public FxObject gravity(double g) {
        this.gravity = g;
        return this;
    }

    public FxObject scale(float s) {
        this.scale = s;
        this.prevScale = s;
        this.scaleTarget = s;
        return this;
    }

    public FxObject growTo(float target, float speed) {
        this.scaleTarget = target;
        this.grow = speed;
        return this;
    }

    public FxObject spin(float x, float y, float z) {
        this.spinX = x;
        this.spinY = y;
        this.spinZ = z;
        return this;
    }

    /** Points the local +Z axis along a direction (objects are modeled facing +Z). */
    public FxObject face(Vec3 dir) {
        if (dir.lengthSqr() > 1.0E-6) {
            Vec3 d = dir.normalize();
            float yaw = (float) Math.atan2(d.x, d.z);
            float pitch = (float) -Math.asin(Math.max(-1, Math.min(1, d.y)));
            rot.identity().rotateY(yaw).rotateX(pitch);
            prevRot.set(rot);
        }
        return this;
    }

    public FxObject rotate(float xDeg, float yDeg, float zDeg) {
        rot.rotateXYZ((float) Math.toRadians(xDeg), (float) Math.toRadians(yDeg), (float) Math.toRadians(zDeg));
        prevRot.set(rot);
        return this;
    }

    public FxObject follow(int entityId, Vec3 offset) {
        this.follow = entityId;
        this.offset = offset;
        return this;
    }

    /** Glowing outline (see {@link #edge}). */
    public FxObject edge(Mesh mesh, int tint, float alpha) {
        this.edge = mesh;
        this.edgeTint = tint;
        this.edgeAlpha = alpha;
        return this;
    }

    public FxObject delay(int ticks) {
        this.delay = ticks;
        return this;
    }

    public FxObject onTick(Consumer<FxObject> c) {
        this.onTick = c;
        return this;
    }

    public FxObject onDeath(Consumer<FxObject> c) {
        this.onDeath = c;
        return this;
    }

    /** 0..1 progress of the life. */
    public float progress() {
        return Math.min(1, age / (float) Math.max(1, life));
    }

    float currentAlpha(float partial) {
        float t = age + partial;
        float in = fadeIn <= 0 ? 1 : Math.min(1, t / fadeIn);
        float out = fadeOut <= 0 ? 1 : Math.min(1, (life - t) / fadeOut);
        return alpha * Math.max(0, Math.min(in, out));
    }
}
