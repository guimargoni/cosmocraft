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

    public static FxObject glow(Mesh mesh, Vec3 pos) {
        return add(new FxObject(mesh, true, pos));
    }

    public static FxObject solid(Mesh mesh, Vec3 pos) {
        return add(new FxObject(mesh, false, pos));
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
        draw(buffers.getBuffer(FxRenderTypes.SOLID), false, cam, partial, mc);
        buffers.endBatch(FxRenderTypes.SOLID);
        draw(buffers.getBuffer(FxRenderTypes.GLOW), true, cam, partial, mc);
        buffers.endBatch(FxRenderTypes.GLOW);
    }

    private static void draw(VertexConsumer vc, boolean glow, Vec3 cam, float partial, Minecraft mc) {
        Matrix4f m = new Matrix4f();
        Quaternionf q = new Quaternionf();
        for (FxObject o : OBJECTS) {
            if (o.glow != glow || o.delay > 0) {
                continue;
            }
            float alpha = o.currentAlpha(partial);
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
            m.identity().translate((float) x, (float) y, (float) z).rotate(q).scale(scale);
            o.mesh.draw(vc, m, o.tint, alpha);
        }
    }
}
