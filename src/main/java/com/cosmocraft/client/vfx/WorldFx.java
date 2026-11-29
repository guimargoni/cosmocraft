package com.cosmocraft.client.vfx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.joml.Quaternionf;

import com.cosmocraft.Cosmocraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Rendered (not particle) world effects: shockwave rings on the ground, explosion flares and aura pillars
 * around bodies. Everything is additive light.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class WorldFx {
    private enum Kind { RING, BURST, AURA, DRAGON, DISC, ARC }

    private static final class Fx {
        final Kind kind;
        final Vec3 pos;
        final int entityId;
        final int color;
        final float size;
        final float extra;
        final int life;
        Vec3 dir = Vec3.ZERO;
        int delay;
        int age;

        Fx(Kind kind, Vec3 pos, int entityId, int color, float size, float extra, int life, int delay) {
            this.kind = kind;
            this.pos = pos;
            this.entityId = entityId;
            this.color = color;
            this.size = size;
            this.extra = extra;
            this.life = Math.max(2, life);
            this.delay = delay;
        }
    }

    private static final List<Fx> EFFECTS = new ArrayList<>();

    private WorldFx() {}

    /** Ring growing on the ground to {@code radius}. */
    public static void ring(Vec3 pos, int color, float radius, int life) {
        EFFECTS.add(new Fx(Kind.RING, pos, -1, color, radius, 0, life, 0));
    }

    /** Bright flare that pops and fades (explosions, impacts, teleports). */
    public static void burst(Vec3 pos, int color, float size, int life, int delay) {
        EFFECTS.add(new Fx(Kind.BURST, pos, -1, color, size, 0, life, delay));
    }

    /**
     * Aura pillar around an entity (or at a position if entityId &lt; 0).
     *
     * @param height    pillar height
     * @param intensity 0..1
     */
    public static void aura(int entityId, Vec3 pos, int color, float height, float intensity, int life) {
        EFFECTS.add(new Fx(Kind.AURA, pos, entityId, color, height, intensity, life, 0));
    }

    /** Chinese dragon of light rising in a spiral (Rising Dragon). */
    public static void dragon(Vec3 pos, int color, int life) {
        EFFECTS.add(new Fx(Kind.DRAGON, pos, -1, color, 7f, 0, life, 0));
    }

    /** Shield in front of an entity, following where it looks: round (Dragon Shield) or a hexagonal crystal wall. */
    public static void disc(int entityId, int color, float radius, boolean hexagon, int life) {
        EFFECTS.add(new Fx(Kind.DISC, Vec3.ZERO, entityId, color, radius, hexagon ? 1 : 0, life, 0));
    }

    /** Wall of pressure opening in a fan from pos along dir (Great Horn). */
    public static void arc(Vec3 pos, Vec3 dir, float range, int color, int life) {
        Fx fx = new Fx(Kind.ARC, pos, -1, color, range, 0, life, 0);
        fx.dir = new Vec3(dir.x, 0, dir.z).normalize();
        EFFECTS.add(fx);
    }

    public static void tick() {
        Iterator<Fx> it = EFFECTS.iterator();
        while (it.hasNext()) {
            Fx fx = it.next();
            if (fx.delay > 0) {
                fx.delay--;
                continue;
            }
            if (++fx.age >= fx.life) {
                it.remove();
            }
        }
    }

    public static void clear() {
        EFFECTS.clear();
    }

    /**
     * Ultimates darken the world: a dark veil in front of the camera drawn after the blocks and entities but
     * before particles and the rendered effects, so the attack keeps glowing over a dim scene.
     */
    private static void renderDarkness(RenderLevelStageEvent event) {
        float dark = ScreenFx.darkness(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (dark <= 0.01f) {
            return;
        }
        var camera = event.getCamera();
        org.joml.Vector3f look = camera.getLookVector(), up = camera.getUpVector(), left = camera.getLeftVector();
        float d = 0.3f, s = 3.0f;
        int a = (int) (150 * dark);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        var builder = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        float cx = look.x() * d, cy = look.y() * d, cz = look.z() * d;
        float[][] corners = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        for (float[] c : corners) {
            builder.addVertex(cx + (left.x() * c[0] + up.x() * c[1]) * s, cy + (left.y() * c[0] + up.y() * c[1]) * s,
                    cz + (left.z() * c[0] + up.z() * c[1]) * s).setColor(4, 6, 18, a);
        }
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(builder.buildOrThrow());
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            renderDarkness(event);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || EFFECTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        Quaternionf camRot = event.getCamera().rotation();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        float time = mc.level.getGameTime() + partial;

        // geometry (rings and auras)
        VertexConsumer lines = buffers.getBuffer(RenderType.lightning());
        for (Fx fx : EFFECTS) {
            if (fx.delay > 0) {
                continue;
            }
            float t = Mth.clamp((fx.age + partial) / fx.life, 0, 1);
            if (fx.kind == Kind.RING) {
                float eased = 1 - (1 - t) * (1 - t);
                FxDraw.ring(pose.last().pose(), lines, fx.pos.subtract(cam), fx.size * eased, 0.25f + fx.size * 0.08f, fx.color, (1 - t) * 0.9f, 0.08f);
                FxDraw.ring(pose.last().pose(), lines, fx.pos.subtract(cam), fx.size * eased * 0.92f, 0.08f, 0xFFFFFF, (1 - t) * 0.7f, 0.09f);
            } else if (fx.kind == Kind.DRAGON) {
                renderDragon(pose, lines, fx, t, cam, time);
            } else if (fx.kind == Kind.ARC) {
                renderArc(pose, lines, fx, t, cam);
            } else if (fx.kind == Kind.DISC) {
                Entity e = mc.level.getEntity(fx.entityId);
                // in first person the shield would cover the whole screen: only others see it
                if (e != null && !(e == mc.player && mc.options.getCameraType().isFirstPerson())) {
                    renderDisc(pose, lines, fx, e, partial, cam, time);
                }
            } else if (fx.kind == Kind.AURA) {
                Vec3 base = fx.pos;
                float radius = 0.55f;
                if (fx.entityId >= 0) {
                    Entity e = mc.level.getEntity(fx.entityId);
                    if (e == null) {
                        continue;
                    }
                    base = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
                    radius = e.getBbWidth() * 0.9f + 0.1f;
                    // the user's own aura would fill the screen in first person
                    if (e == mc.player && mc.options.getCameraType().isFirstPerson()) {
                        continue;
                    }
                }
                float fadeIn = Mth.clamp((fx.age + partial) / 4f, 0, 1);
                float fadeOut = Mth.clamp((fx.life - fx.age - partial) / 8f, 0, 1);
                float intensity = fx.extra * fadeIn * fadeOut;
                Vec3 rel = base.subtract(cam);
                FxDraw.aura(pose.last().pose(), lines, rel, radius, fx.size, fx.color, intensity, time);
                FxDraw.aura(pose.last().pose(), lines, rel, radius * 0.7f, fx.size * 0.8f, 0xFFFFFF, intensity * 0.5f, time + 40);
            }
        }
        buffers.endBatch(RenderType.lightning());

        // flares
        VertexConsumer flare = buffers.getBuffer(FxDraw.glowType(FxDraw.FLARE));
        for (Fx fx : EFFECTS) {
            if (fx.kind != Kind.BURST || fx.delay > 0) {
                continue;
            }
            float t = Mth.clamp((fx.age + partial) / fx.life, 0, 1);
            float size = fx.size * (0.4f + 1.2f * (float) Math.sqrt(t));
            float alpha = t < 0.15f ? t / 0.15f : (1 - t) / 0.85f;
            Vec3 rel = fx.pos.subtract(cam);
            pose.pushPose();
            pose.translate(rel.x, rel.y, rel.z);
            FxDraw.billboard(pose, flare, camRot, size, t * 0.8f, fx.color, alpha);
            FxDraw.billboard(pose, flare, camRot, size * 0.55f, -t * 1.2f, 0xFFFFFF, alpha);
            pose.popPose();
        }
        buffers.endBatch(FxDraw.glowType(FxDraw.FLARE));
    }

    private static void renderDragon(PoseStack pose, VertexConsumer vc, Fx fx, float t, Vec3 cam, float time) {
        // the body grows upward during the first half, then fades
        float grow = Math.min(1, t * 2.2f);
        float alpha = t < 0.6f ? 1 : (1 - t) / 0.4f;
        int segments = 26;
        List<Vec3> body = new ArrayList<>();
        for (int k = segments; k >= 0; k--) {
            float s = k / (float) segments * grow;
            double h = s * fx.size;
            double a = s * 9.0 + time * 0.15;
            double radius = 0.5 + 0.6 * Math.sin(s * Math.PI);
            body.add(fx.pos.add(Math.cos(a) * radius, h, Math.sin(a) * radius).subtract(cam));
        }
        FxDraw.ribbon(pose.last().pose(), vc, body, Vec3.ZERO, 0.55f, fx.color, alpha);
        FxDraw.ribbon(pose.last().pose(), vc, body, Vec3.ZERO, 0.2f, 0xFFFFFF, alpha * 0.8f);
        Vec3 head = body.get(0);
        for (int side = -1; side <= 1; side += 2) {
            List<Vec3> whisker = new ArrayList<>();
            for (int k = 0; k < 6; k++) {
                whisker.add(head.add(side * k * 0.18, -k * 0.12 + Math.sin(time * 0.4 + k) * 0.08, k * 0.05));
            }
            FxDraw.ribbon(pose.last().pose(), vc, whisker, Vec3.ZERO, 0.08f, fx.color, alpha);
        }
    }

    private static void renderArc(PoseStack pose, VertexConsumer vc, Fx fx, float t, Vec3 cam) {
        float eased = 1 - (1 - t) * (1 - t);
        float radius = 1 + fx.size * eased;
        float alpha = (1 - t) * 0.95f;
        int r = (fx.color >> 16) & 0xFF, g = (fx.color >> 8) & 0xFF, b = fx.color & 0xFF;
        int a = (int) (255 * alpha);
        double yaw = Math.atan2(fx.dir.z, fx.dir.x);
        double half = Math.toRadians(32);
        int steps = 16;
        float height = 2.4f * (1 - t * 0.4f);
        org.joml.Matrix4f m = pose.last().pose();
        for (int i = 0; i < steps; i++) {
            double a0 = yaw - half + 2 * half * i / steps, a1 = yaw - half + 2 * half * (i + 1) / steps;
            Vec3 p0 = fx.pos.add(Math.cos(a0) * radius, 0.1, Math.sin(a0) * radius).subtract(cam);
            Vec3 p1 = fx.pos.add(Math.cos(a1) * radius, 0.1, Math.sin(a1) * radius).subtract(cam);
            float edge = (float) Math.sin(Math.PI * (i + 0.5) / steps);
            int aa = (int) (a * edge);
            for (int face = 0; face < 2; face++) {
                Vec3 q0 = face == 0 ? p0 : p1, q1 = face == 0 ? p1 : p0;
                vc.addVertex(m, (float) q0.x, (float) q0.y, (float) q0.z).setColor(r, g, b, aa);
                vc.addVertex(m, (float) q0.x, (float) q0.y + height, (float) q0.z).setColor(r, g, b, 0);
                vc.addVertex(m, (float) q1.x, (float) q1.y + height, (float) q1.z).setColor(r, g, b, 0);
                vc.addVertex(m, (float) q1.x, (float) q1.y, (float) q1.z).setColor(r, g, b, aa);
            }
        }
    }

    private static void renderDisc(PoseStack pose, VertexConsumer vc, Fx fx, Entity e, float partial, Vec3 cam, float time) {
        float fadeIn = Mth.clamp((fx.age + partial) / 3f, 0, 1);
        float fadeOut = Mth.clamp((fx.life - fx.age - partial) / 6f, 0, 1);
        float alpha = Math.min(fadeIn, fadeOut);
        boolean hex = fx.extra > 0.5f;
        Vec3 look = e.getViewVector(partial);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 base = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
        Vec3 center = base.add(flat.scale(hex ? 1.4 : 0.85)).add(0, hex ? 1.2 : 1.15, 0).subtract(cam);
        int sides = hex ? 6 : 32;
        float radius = fx.size * (1 + 0.04f * (float) Math.sin(time * 0.5));
        int r = (fx.color >> 16) & 0xFF, g = (fx.color >> 8) & 0xFF, b = fx.color & 0xFF;
        org.joml.Matrix4f m = pose.last().pose();
        double rot = hex ? Math.PI / 6 : time * 0.05;
        int inner = (int) (60 * alpha), rim = (int) (230 * alpha);
        List<Vec3> rimLine = new ArrayList<>();
        for (int i = 0; i < sides; i++) {
            double a0 = rot + i * Math.PI * 2 / sides, a1 = rot + (i + 1) * Math.PI * 2 / sides;
            Vec3 o0 = center.add(right.scale(Math.cos(a0) * radius)).add(up.scale(Math.sin(a0) * radius));
            Vec3 o1 = center.add(right.scale(Math.cos(a1) * radius)).add(up.scale(Math.sin(a1) * radius));
            rimLine.add(o0);
            for (int face = 0; face < 2; face++) {
                Vec3 q0 = face == 0 ? o0 : o1, q1 = face == 0 ? o1 : o0;
                vc.addVertex(m, (float) center.x, (float) center.y, (float) center.z).setColor(r, g, b, inner);
                vc.addVertex(m, (float) q0.x, (float) q0.y, (float) q0.z).setColor(r, g, b, rim);
                vc.addVertex(m, (float) q1.x, (float) q1.y, (float) q1.z).setColor(r, g, b, rim);
                vc.addVertex(m, (float) center.x, (float) center.y, (float) center.z).setColor(r, g, b, inner);
            }
        }
        rimLine.add(rimLine.get(0));
        for (int i = 0; i < rimLine.size() - 1; i++) {
            FxDraw.ribbon(m, vc, List.of(rimLine.get(i), rimLine.get(i + 1)), Vec3.ZERO, 0.06f, 0xFFFFFF, alpha);
        }
    }
}
