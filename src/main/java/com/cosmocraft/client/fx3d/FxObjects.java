package com.cosmocraft.client.fx3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ClientConfig;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Keeps, moves and draws every animated 3D effect object. */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class FxObjects {
    private static final List<FxObject> OBJECTS = new ArrayList<>();
    private static final List<FxObject> PENDING = new ArrayList<>();
    /** Safety cap so a huge fight never stalls the client. */
    private static final int MAX = 600;

    private FxObjects() {}

    public static FxObject add(FxObject object) {
        int cap = ClientConfig.PARTICLE_QUALITY.get() == ClientConfig.ParticleQuality.LOW ? MAX / 3 : MAX;
        if (OBJECTS.size() + PENDING.size() < cap) {
            PENDING.add(object);
        }
        return object;
    }

    /** How many objects are alive or waiting (for the autotest). */
    public static int count() {
        return OBJECTS.size() + PENDING.size();
    }


    public static FxObject glow(Mesh mesh, Vec3 pos) {
        return add(new FxObject(mesh, true, pos));
    }

    public static FxObject solid(Mesh mesh, Vec3 pos) {
        return add(new FxObject(mesh, false, pos));
    }

    /** Opaque matter with depth (metal chains). */
    public static FxObject metal(Mesh mesh, Vec3 pos) {
        FxObject o = new FxObject(mesh, false, pos);
        o.opaque = true;
        return add(o);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        OBJECTS.addAll(PENDING);
        PENDING.clear();
        Iterator<FxObject> it = OBJECTS.iterator();
        while (it.hasNext()) {
            FxObject o = it.next();
            if (o.delay > 0) {
                o.delay--;
                continue;
            }
            o.prevPos = o.pos;
            o.prevRot.set(o.rot);
            o.prevScale = o.scale;
            o.prevStretchY = o.stretchY;
            o.age++;
            if (o.follow >= 0) {
                Entity e = mc.level.getEntity(o.follow);
                if (e == null) {
                    it.remove();
                    continue;
                }
                o.offset = o.offset.add(o.vel);
                o.pos = e.position().add(o.offset);
            } else {
                o.vel = o.vel.scale(o.drag).add(0, -o.gravity, 0);
                o.pos = o.pos.add(o.vel);
            }
            if (o.spinX != 0 || o.spinY != 0 || o.spinZ != 0) {
                o.rot.rotateXYZ((float) Math.toRadians(o.spinX), (float) Math.toRadians(o.spinY), (float) Math.toRadians(o.spinZ));
            }
            if (o.grow > 0) {
                o.scale += (o.scaleTarget - o.scale) * o.grow;
            }
            if (o.onTick != null) {
                o.onTick.accept(o);
            }
            if (o.age >= o.life) {
                if (o.onDeath != null) {
                    o.onDeath.accept(o);
                }
                it.remove();
            }
        }
        OBJECTS.addAll(PENDING);
        PENDING.clear();
    }

    public static void clear() {
        OBJECTS.clear();
        PENDING.clear();
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || OBJECTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        draw(buffers.getBuffer(FxRenderTypes.OPAQUE), false, true, cam, partial, mc);
        buffers.endBatch(FxRenderTypes.OPAQUE);
        draw(buffers.getBuffer(FxRenderTypes.SOLID), false, false, cam, partial, mc);
        buffers.endBatch(FxRenderTypes.SOLID);
        draw(buffers.getBuffer(FxRenderTypes.GLOW), true, false, cam, partial, mc);
        drawEdges(buffers.getBuffer(FxRenderTypes.GLOW), cam, partial);
        buffers.endBatch(FxRenderTypes.GLOW);
        if (com.cosmocraft.core.ClientConfig.COSMO_BLOOM.get()) {
            bloom(buffers.getBuffer(FxRenderTypes.GLOW), cam, partial, event.getCamera());
            buffers.endBatch(FxRenderTypes.GLOW);
        }
    }

    /**
     * The built-in bloom: around every glowing object, soft discs facing the camera, brighter in the middle and
     * fading out, in the color of the Cosmo. Additive, so it only adds light, like the bloom of a shader.
     */
    private static void bloom(VertexConsumer vc, Vec3 cam, float partial, net.minecraft.client.Camera camera) {
        org.joml.Vector3f left = camera.getLeftVector(), up = camera.getUpVector();
        int rings = 4, sides = 12;
        for (FxObject o : OBJECTS) {
            if (!o.glow || !o.bloom || o.delay > 0) {
                continue;
            }
            float alpha = o.currentAlpha(partial);
            float scale = Mth.lerp(partial, o.prevScale, o.scale);
            if (alpha <= 0.02f || scale <= 0.05f) {
                continue;
            }
            float x = (float) (Mth.lerp(partial, o.prevPos.x, o.pos.x) - cam.x);
            float y = (float) (Mth.lerp(partial, o.prevPos.y, o.pos.y) - cam.y);
            float z = (float) (Mth.lerp(partial, o.prevPos.z, o.pos.z) - cam.z);
            float dist = (float) Math.sqrt(x * x + y * y + z * z);
            if (dist < 1.0f) {
                continue;
            }
            int r = (o.tint >> 16) & 0xFF, g = (o.tint >> 8) & 0xFF, b = o.tint & 0xFF;
            float radius = scale * 1.1f + 0.4f;
            // a glow close to the eyes would wash the whole screen white: it fades while the camera is inside the halo
            if (dist < radius * 1.5f) {
                alpha *= Math.max(0, (dist - radius * 0.5f) / radius);
                if (alpha <= 0.02f) {
                    continue;
                }
            }
            for (int k = 0; k < rings; k++) {
                float r0 = radius * k / rings, r1 = radius * (k + 1) / rings;
                int a0 = (int) (255 * alpha * 0.22f * (1 - k / (float) rings)), a1 = (int) (255 * alpha * 0.22f * (1 - (k + 1) / (float) rings));
                for (int i = 0; i < sides; i++) {
                    double t0 = i * Math.PI * 2 / sides, t1 = (i + 1) * Math.PI * 2 / sides;
                    float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
                    vc.addVertex(x + (left.x() * c0 + up.x() * s0) * r0, y + (left.y() * c0 + up.y() * s0) * r0, z + (left.z() * c0 + up.z() * s0) * r0).setColor(r, g, b, a0);
                    vc.addVertex(x + (left.x() * c0 + up.x() * s0) * r1, y + (left.y() * c0 + up.y() * s0) * r1, z + (left.z() * c0 + up.z() * s0) * r1).setColor(r, g, b, a1);
                    vc.addVertex(x + (left.x() * c1 + up.x() * s1) * r1, y + (left.y() * c1 + up.y() * s1) * r1, z + (left.z() * c1 + up.z() * s1) * r1).setColor(r, g, b, a1);
                    vc.addVertex(x + (left.x() * c1 + up.x() * s1) * r0, y + (left.y() * c1 + up.y() * s1) * r0, z + (left.z() * c1 + up.z() * s1) * r0).setColor(r, g, b, a0);
                }
            }
        }
    }

    /** The emissive outlines of the objects that have one, additive, over their bodies. */
    private static void drawEdges(VertexConsumer vc, Vec3 cam, float partial) {
        Matrix4f m = new Matrix4f();
        Quaternionf q = new Quaternionf();
        for (FxObject o : OBJECTS) {
            if (o.edge == null || o.delay > 0) {
                continue;
            }
            float alpha = o.currentAlpha(partial) * o.edgeAlpha * (o.edge == o.mesh ? 0.28f : 1f);
            double x = Mth.lerp(partial, o.prevPos.x, o.pos.x) - cam.x;
            double y = Mth.lerp(partial, o.prevPos.y, o.pos.y) - cam.y;
            double z = Mth.lerp(partial, o.prevPos.z, o.pos.z) - cam.z;
            double d2 = x * x + y * y + z * z;
            float scale = Mth.lerp(partial, o.prevScale, o.scale);
            if (d2 < Math.pow(0.6 + scale * 0.6, 2)) {
                alpha *= (float) Math.max(0, (Math.sqrt(d2) - 0.4) / (scale * 0.6 + 0.2));
            }
            if (alpha <= 0.02f) {
                continue;
            }
            o.prevRot.slerp(o.rot, partial, q);
            m.identity().translate((float) x, (float) y, (float) z).rotate(q).scale(scale, scale * Mth.lerp(partial, o.prevStretchY, o.stretchY), scale);
            o.edge.draw(vc, m, o.edgeTint, alpha);
        }
    }

    private static void draw(VertexConsumer vc, boolean glow, boolean opaque, Vec3 cam, float partial, Minecraft mc) {
        Matrix4f m = new Matrix4f();
        Quaternionf q = new Quaternionf();
        for (FxObject o : OBJECTS) {
            if (o.glow != glow || o.opaque != opaque || o.delay > 0) {
                continue;
            }
            float alpha = opaque ? 1 : o.currentAlpha(partial);
            if (alpha <= 0.01f) {
                continue;
            }
            double x = Mth.lerp(partial, o.prevPos.x, o.pos.x) - cam.x;
            double y = Mth.lerp(partial, o.prevPos.y, o.pos.y) - cam.y;
            double z = Mth.lerp(partial, o.prevPos.z, o.pos.z) - cam.z;
            // objects right in front of the camera would fill the screen
            double d2 = x * x + y * y + z * z;
            float scale = Mth.lerp(partial, o.prevScale, o.scale);
            if (d2 < Math.pow(0.6 + scale * 0.6, 2)) {
                alpha *= (float) Math.max(0, (Math.sqrt(d2) - 0.4) / (scale * 0.6 + 0.2));
                if (alpha <= 0.02f) {
                    continue;
                }
            }
            o.prevRot.slerp(o.rot, partial, q);
            m.identity().translate((float) x, (float) y, (float) z).rotate(q).scale(scale, scale * Mth.lerp(partial, o.prevStretchY, o.stretchY), scale);
            o.mesh.draw(vc, m, o.tint, alpha);
        }
    }
}
