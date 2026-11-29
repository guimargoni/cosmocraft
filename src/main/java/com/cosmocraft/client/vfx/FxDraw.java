package com.cosmocraft.client.vfx;

import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.cosmocraft.Cosmocraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Drawing primitives for the rendered effects: glowing billboards and light ribbons, all additive. */
public final class FxDraw {
    public static final ResourceLocation GLOW = Cosmocraft.id("textures/effect/glow.png");
    public static final ResourceLocation FLARE = Cosmocraft.id("textures/effect/flare.png");
    public static final ResourceLocation STREAK = Cosmocraft.id("textures/effect/streak.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    private FxDraw() {}

    public static RenderType glowType(ResourceLocation texture) {
        return RenderType.eyes(texture);
    }

    /**
     * Camera-facing textured quad centered on the current pose origin.
     *
     * @param rotation roll in radians (for rotating flares)
     */
    public static void billboard(PoseStack pose, VertexConsumer vc, Quaternionf camera, float size, float rotation, int color, float alpha) {
        pose.pushPose();
        pose.mulPose(camera);
        pose.mulPose(com.mojang.math.Axis.ZP.rotation(rotation));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF, a = (int) (255 * Math.max(0, Math.min(1, alpha)));
        float s = size / 2;
        vertex(vc, last, m, -s, -s, r, g, b, a, 0, 1);
        vertex(vc, last, m, -s, s, r, g, b, a, 0, 0);
        vertex(vc, last, m, s, s, r, g, b, a, 1, 0);
        vertex(vc, last, m, s, -s, r, g, b, a, 1, 1);
        pose.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose last, Matrix4f m, float x, float y, int r, int g, int b, int a, float u, float v) {
        vc.addVertex(m, x, y, 0).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(last, 0, 0, 1);
    }

    /**
     * Ribbon through points (relative to the pose origin), facing the camera, width fading to the tail.
     * Uses the lightning render type (position + color, additive).
     *
     * @param camera camera position relative to the pose origin
     */
    public static void ribbon(Matrix4f m, VertexConsumer vc, List<Vec3> points, Vec3 camera, float headWidth, int color, float alpha) {
        int n = points.size();
        if (n < 2) {
            return;
        }
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        for (int i = 0; i < n - 1; i++) {
            Vec3 p0 = points.get(i), p1 = points.get(i + 1);
            Vec3 dir = p1.subtract(p0);
            if (dir.lengthSqr() < 1.0E-6) {
                continue;
            }
            Vec3 toCam = camera.subtract(p0.add(p1).scale(0.5));
            Vec3 side = dir.cross(toCam);
            if (side.lengthSqr() < 1.0E-8) {
                continue;
            }
            side = side.normalize();
            // i = 0 is the head
            float t0 = i / (float) (n - 1), t1 = (i + 1) / (float) (n - 1);
            float w0 = headWidth * (1 - t0 * 0.85f), w1 = headWidth * (1 - t1 * 0.85f);
            int a0 = (int) (255 * alpha * (1 - t0)), a1 = (int) (255 * alpha * (1 - t1));
            for (int s = -1; s <= 1; s += 2) {
                Vec3 e0 = p0.add(side.scale(w0 * s)), e1 = p1.add(side.scale(w1 * s));
                v(vc, m, p0, r, g, b, a0);
                v(vc, m, p1, r, g, b, a1);
                v(vc, m, e1, r, g, b, 0);
                v(vc, m, e0, r, g, b, 0);
                v(vc, m, p0, r, g, b, a0);
                v(vc, m, e0, r, g, b, 0);
                v(vc, m, e1, r, g, b, 0);
                v(vc, m, p1, r, g, b, a1);
            }
        }
    }

    /** Flat ring on the XZ plane (shockwaves), color fading to the inner and outer edges. */
    public static void ring(Matrix4f m, VertexConsumer vc, Vec3 c, float radius, float width, int color, float alpha, float y) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        int a = (int) (255 * Math.max(0, Math.min(1, alpha)));
        int segments = 48;
        float inner = Math.max(0, radius - width), outer = radius + width;
        for (int i = 0; i < segments; i++) {
            double a0 = i * Math.PI * 2 / segments, a1 = (i + 1) * Math.PI * 2 / segments;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            // inner half (transparent -> color) and outer half (color -> transparent), both faces
            for (int face = 0; face < 2; face++) {
                quadRing(vc, m, c, y, inner, radius, c0, s0, c1, s1, r, g, b, 0, a, face == 1);
                quadRing(vc, m, c, y, radius, outer, c0, s0, c1, s1, r, g, b, a, 0, face == 1);
            }
        }
    }

    private static void quadRing(VertexConsumer vc, Matrix4f m, Vec3 c, float y, float r0, float r1, float c0, float s0, float c1, float s1,
                                 int r, int g, int b, int alpha0, int alpha1, boolean flip) {
        float x00 = (float) c.x + c0 * r0, z00 = (float) c.z + s0 * r0;
        float x01 = (float) c.x + c1 * r0, z01 = (float) c.z + s1 * r0;
        float x10 = (float) c.x + c0 * r1, z10 = (float) c.z + s0 * r1;
        float x11 = (float) c.x + c1 * r1, z11 = (float) c.z + s1 * r1;
        float yy = (float) c.y + y;
        if (!flip) {
            vc.addVertex(m, x00, yy, z00).setColor(r, g, b, alpha0);
            vc.addVertex(m, x10, yy, z10).setColor(r, g, b, alpha1);
            vc.addVertex(m, x11, yy, z11).setColor(r, g, b, alpha1);
            vc.addVertex(m, x01, yy, z01).setColor(r, g, b, alpha0);
        } else {
            vc.addVertex(m, x00, yy, z00).setColor(r, g, b, alpha0);
            vc.addVertex(m, x01, yy, z01).setColor(r, g, b, alpha0);
            vc.addVertex(m, x11, yy, z11).setColor(r, g, b, alpha1);
            vc.addVertex(m, x10, yy, z10).setColor(r, g, b, alpha1);
        }
    }

    /**
     * Aura pillar: vertical strips around a center (relative coords) with wavy flame-like tops.
     *
     * @param intensity 0..1
     */
    public static void aura(Matrix4f m, VertexConsumer vc, Vec3 c, float radius, float height, int color, float intensity, float time) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        int strips = 20;
        for (int i = 0; i < strips; i++) {
            double a0 = i * Math.PI * 2 / strips + time * 0.05, a1 = (i + 1) * Math.PI * 2 / strips + time * 0.05;
            float h0 = height * (0.75f + 0.25f * (float) Math.sin(time * 0.35 + i * 1.7));
            float h1 = height * (0.75f + 0.25f * (float) Math.sin(time * 0.35 + (i + 1) * 1.7));
            float x0 = (float) (c.x + Math.cos(a0) * radius), z0 = (float) (c.z + Math.sin(a0) * radius);
            float x1 = (float) (c.x + Math.cos(a1) * radius), z1 = (float) (c.z + Math.sin(a1) * radius);
            float yb = (float) c.y;
            int a = (int) (215 * intensity);
            for (int face = 0; face < 2; face++) {
                if (face == 0) {
                    vc.addVertex(m, x0, yb, z0).setColor(r, g, b, a);
                    vc.addVertex(m, x0, yb + h0, z0).setColor(r, g, b, 0);
                    vc.addVertex(m, x1, yb + h1, z1).setColor(r, g, b, 0);
                    vc.addVertex(m, x1, yb, z1).setColor(r, g, b, a);
                } else {
                    vc.addVertex(m, x1, yb, z1).setColor(r, g, b, a);
                    vc.addVertex(m, x1, yb + h1, z1).setColor(r, g, b, 0);
                    vc.addVertex(m, x0, yb + h0, z0).setColor(r, g, b, 0);
                    vc.addVertex(m, x0, yb, z0).setColor(r, g, b, a);
                }
            }
        }
    }

    private static void v(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }
}
