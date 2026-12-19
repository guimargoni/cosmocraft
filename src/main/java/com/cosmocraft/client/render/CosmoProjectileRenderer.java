package com.cosmocraft.client.render;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Quaternionf;

import com.cosmocraft.client.vfx.FxDraw;
import com.cosmocraft.entity.CosmoProjectile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws Cosmo projectiles as light: a glowing core, a rotating flare for big ones and a ribbon trail
 * along the last positions. Particles (ProjectileVisuals) add sparkle around them.
 */
public class CosmoProjectileRenderer extends EntityRenderer<CosmoProjectile> {
    /** Last positions of each projectile, newest first. Weak keys: entries vanish with the entity. */
    private static final Map<CosmoProjectile, ArrayDeque<Vec3>> TRAILS = new WeakHashMap<>();

    public CosmoProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Called every client tick by the projectile. */
    public static void recordTrail(CosmoProjectile p) {
        ArrayDeque<Vec3> trail = TRAILS.computeIfAbsent(p, k -> new ArrayDeque<>());
        trail.addFirst(p.position().add(0, p.getBbHeight() * 0.5, 0));
        while (trail.size() > trailLength(p.style())) {
            trail.removeLast();
        }
    }

    private static int trailLength(int style) {
        return switch (style) {
            case CosmoProjectile.METEOR -> 6;
            case CosmoProjectile.STAR -> 6;
            case CosmoProjectile.COMET -> 22;
            case CosmoProjectile.GALAXY -> 14;
            case CosmoProjectile.DRAGON -> 18;
            case CosmoProjectile.FIRE_BIRD -> 8;
            case CosmoProjectile.LIGHTNING -> 9;
            case CosmoProjectile.ICE_SHARD -> 2;
            default -> 7;
        };
    }

    @Override
    public void render(CosmoProjectile p, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int color = p.color();
        float size = p.size();
        int style = p.style();
        float time = p.tickCount + partial;
        Quaternionf camera = entityRenderDispatcher.cameraOrientation();
        double ix = Mth.lerp(partial, p.xo, p.getX());
        double iy = Mth.lerp(partial, p.yo, p.getY()) + p.getBbHeight() * 0.5;
        double iz = Mth.lerp(partial, p.zo, p.getZ());
        Vec3 origin = new Vec3(ix, iy - p.getBbHeight() * 0.5, iz);
        // fade near the camera: the user's own projectiles must not cover the screen when they are fired
        double camDist = entityRenderDispatcher.camera.getPosition().distanceTo(origin);
        float fade = (float) Mth.clamp((camDist - 1.5) / 2.5, 0, 1);
        if (fade <= 0.01f) {
            return;
        }

        // ---- trail ribbon ----
        ArrayDeque<Vec3> history = TRAILS.get(p);
        if (history != null && !history.isEmpty()) {
            List<Vec3> points = new ArrayList<>();
            points.add(new Vec3(0, p.getBbHeight() * 0.5, 0));
            int i = 0;
            for (Vec3 h : history) {
                Vec3 rel = h.subtract(origin);
                if (style == CosmoProjectile.LIGHTNING && i > 0) {
                    // zigzag like a bolt
                    rel = rel.add(Math.sin(time * 3 + i * 2.3) * 0.25, Math.cos(time * 2.7 + i * 1.9) * 0.25, 0);
                } else if (style == CosmoProjectile.DRAGON && i > 0) {
                    // the body of the dragon undulates like a snake
                    double wave = Math.sin(time * 0.6 - i * 0.7) * 0.45 * Math.min(1, i / 3.0);
                    rel = rel.add(0, wave, Math.cos(time * 0.5 - i * 0.7) * 0.3 * Math.min(1, i / 3.0));
                }
                points.add(rel);
                i++;
            }
            Vec3 cam = entityRenderDispatcher.camera.getPosition().subtract(origin);
            float width = switch (style) {
                case CosmoProjectile.METEOR -> 0.6f * size;
                case CosmoProjectile.COMET -> 0.8f * size;
                case CosmoProjectile.GALAXY -> 0.8f * size;
                case CosmoProjectile.DRAGON -> 0.6f;
                case CosmoProjectile.FIRE_BIRD -> 0.12f; // the 3D bird has its own tail of fire
                case CosmoProjectile.LIGHTNING -> 0.12f;
                case CosmoProjectile.ICE_SHARD -> 0.05f;
                case CosmoProjectile.FEATHER, CosmoProjectile.CROW -> 0.02f;
                case CosmoProjectile.WIND_BLADE -> 0.08f;
                default -> 0.12f;
            };
            VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
            FxDraw.ribbon(pose.last().pose(), vc, points, cam, width, color, 0.9f * fade);
            // a thinner white thread for the meteors (audit Q14): dozens of them side by side must not merge into one white sheet
            FxDraw.ribbon(pose.last().pose(), vc, points, cam, width * (style == CosmoProjectile.METEOR ? 0.22f : 0.35f), 0xFFFFFF, 0.9f * fade);
        }

        // ---- core ----
        pose.pushPose();
        pose.translate(0, p.getBbHeight() * 0.5, 0);
        VertexConsumer glow = buffers.getBuffer(FxDraw.glowType(FxDraw.GLOW));
        float pulse = 1 + 0.12f * (float) Math.sin(time * 0.9f);
        float core = switch (style) {
            case CosmoProjectile.METEOR -> 1.5f * size;
            case CosmoProjectile.COMET -> .68f * size;
            case CosmoProjectile.ICE_SHARD, CosmoProjectile.STAR -> 0.6f;
            case CosmoProjectile.LIGHTNING -> 0.55f;
            case CosmoProjectile.FIRE_BIRD, CosmoProjectile.DRAGON, CosmoProjectile.EAGLE -> 0.45f * size;
            case CosmoProjectile.WIND_BLADE -> 0.3f;
            case CosmoProjectile.FEATHER, CosmoProjectile.CROW -> 0.12f;
            default -> 1.6f * size;
        };
        FxDraw.billboard(pose, glow, camera, core * 2.2f * pulse, 0, color, 0.8f * fade);
        if (style == CosmoProjectile.METEOR) {
            // a small white heart inside the colored glow (audit Q14): the volley reads as many fists, not as one white blot
            FxDraw.billboard(pose, glow, camera, core * 0.55f * pulse, 0, 0xFFFFFF, 0.85f * fade);
        } else {
            FxDraw.billboard(pose, glow, camera, core * pulse, 0, 0xFFFFFF, 1.0f * fade);
        }
        if (style == CosmoProjectile.COMET || style == CosmoProjectile.GALAXY || style == CosmoProjectile.STAR
                ) {
            VertexConsumer flare = buffers.getBuffer(FxDraw.glowType(FxDraw.FLARE));
            float spin = time * (style == CosmoProjectile.GALAXY ? 0.12f : 0.06f);
            FxDraw.billboard(pose, flare, camera, core * 3.2f, spin, color, 0.75f * fade);
            FxDraw.billboard(pose, flare, camera, core * 2.0f, -spin * 1.3f, 0xFFFFFF, 0.5f * fade);
        }
        if (false) { // the bird is a 3D object now (ObjectScripts.firebird)
            Vec3 vel = p.getDeltaMovement();
            Vec3 fwd = vel.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : vel.normalize();
            Vec3 side = fwd.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
            float flap = (float) Math.sin(time * 0.9f);
            VertexConsumer wing = buffers.getBuffer(FxDraw.glowType(FxDraw.FLARE));
            for (int s = -1; s <= 1; s += 2) {
                for (int k = 1; k <= 3; k++) {
                    pose.pushPose();
                    Vec3 off = side.scale(s * k * 0.7 * size).add(0, flap * k * 0.28 * size, 0).subtract(fwd.scale(k * k * 0.12 * size));
                    pose.translate(off.x, off.y, off.z);
                    FxDraw.billboard(pose, wing, camera, (1.9f - k * 0.35f) * size, time * 0.05f * s, k == 1 ? 0xFFD040 : color, 0.85f * fade);
                    pose.popPose();
                }
            }
        }
        pose.popPose();
        renderModel(p, partial, pose, buffers, origin, time, fade, history);
        super.render(p, yaw, partial, pose, buffers, light);
    }

    /** 3D model of the projectile (dragon, phoenix, star, crystal, sphere, chain). */
    private void renderModel(CosmoProjectile p, float partial, PoseStack pose, MultiBufferSource buffers, Vec3 origin, float time, float fade,
                             ArrayDeque<Vec3> history) {
        int style = p.style();
        float size = p.size();
        Vec3 vel = p.getDeltaMovement();
        Vec3 fwd = vel.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : vel.normalize();
        float yaw = (float) Math.atan2(fwd.x, fwd.z);
        float pitch = (float) -Math.asin(Mth.clamp(fwd.y, -1, 1));
        Vec3 center = new Vec3(0, p.getBbHeight() * 0.5, 0);
        org.joml.Matrix4f base = pose.last().pose();
        java.util.function.BiFunction<Vec3, Float, org.joml.Matrix4f> at = (pos, scale) ->
                new org.joml.Matrix4f(base).translate((float) pos.x, (float) pos.y, (float) pos.z).rotateY(yaw).rotateX(pitch).scale(scale);
        switch (style) {
            case CosmoProjectile.DRAGON -> {
                // close to the camera the dragons are drawn smaller, or a volley fills the whole view
                double camDist = entityRenderDispatcher.camera.getPosition().distanceTo(origin);
                float near = (float) Mth.clamp(camDist / 9.0, 0.4, 1.0);
                size *= near;
                fade *= (float) Mth.clamp((camDist - 3.0) / 4.0, 0, 1);
                com.cosmocraft.client.fx3d.Meshes.DRAGON_HEAD.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.SOLID), at.apply(center, 1.3f * size + 0.4f * near), com.cosmocraft.client.fx3d.Mesh.lighten(p.color(), 0.15f), 0.9f * fade);
                if (history != null) {
                    int i = 0;
                    for (Vec3 h : history) {
                        if (i++ == 0 || i % 2 == 1) {
                            continue;
                        }
                        Vec3 rel = h.subtract(origin).add(0, Math.sin(time * 0.6 - i * 0.7) * 0.45 * Math.min(1, i / 3.0), 0);
                        float s = (1.1f - i * 0.05f) * size + 0.2f;
                        com.cosmocraft.client.fx3d.Meshes.DRAGON_SEGMENT.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.SOLID), at.apply(rel, Math.max(0.2f, s)), com.cosmocraft.client.fx3d.Mesh.lighten(p.color(), 0.15f), 0.8f * fade);
                    }
                }
            }
            case CosmoProjectile.FIRE_BIRD -> {
                // drawn as a 3D object riding the projectile (ObjectScripts.firebird, started in ProjectileVisuals)
            }
            case CosmoProjectile.STAR -> {
                org.joml.Matrix4f m = at.apply(center, 0.7f).rotateZ(time * 0.5f);
                com.cosmocraft.client.fx3d.Meshes.STAR.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.GLOW), m, p.color(), 0.95f * fade);
            }
            case CosmoProjectile.ICE_SHARD -> {
                org.joml.Matrix4f m = at.apply(center, 1.4f).rotateX((float) Math.PI / 2).rotateY(time * 0.4f);
                com.cosmocraft.client.fx3d.Meshes.SHARD.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.SOLID), m, 0xE6FAFF, 0.85f * fade);
            }
            case CosmoProjectile.COMET -> {
                var core = at.apply(center, size).scale(.76f, .76f, 1.54f);
                var light = buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.GLOW);
                com.cosmocraft.client.fx3d.Meshes.SPHERE.draw(light, core, 0xA0DCFF, .51f * fade);
                // Clip the tail to the distance travelled, including close-range shots.
                double available = Math.max(0, entityRenderDispatcher.camera.getPosition().distanceTo(origin) - 2);
                float length = (float) Math.min(1, Math.min(available, time * .9) / (4.86 * size));
                for (int k = 0; k < 5; k++) {
                    var stream = at.apply(center, size).rotateZ(time * .32f + k * 1.256637f).scale(1, 1, length);
                    com.cosmocraft.client.fx3d.Meshes.COMET_STREAM.draw(light, stream, k % 2 == 0 ? 0x77DAFF : 0xFFFFFF, .87f * fade);
                }
            }
            case CosmoProjectile.GALAXY -> {
                org.joml.Matrix4f m = at.apply(center, size * 1.0f).rotateY(time * 0.3f);
                com.cosmocraft.client.fx3d.Meshes.SPHERE.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.GLOW), m, 0xB58CFF, 0.6f * fade);
                int[] colors = {0xFFD54A, 0x6FCBFF, 0xFF7A5A, 0x9BFFB0};
                for (int i = 0; i < 4; i++) {
                    double a = time * 0.25 + i * Math.PI / 2;
                    Vec3 orbit = center.add(Math.cos(a) * size * 1.4, Math.sin(a * 1.3) * size * 0.4, Math.sin(a) * size * 1.4);
                    com.cosmocraft.client.fx3d.Meshes.SPHERE.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.SOLID), at.apply(orbit, size * 0.35f), colors[i], 0.95f * fade);
                }
            }
            case CosmoProjectile.LIGHTNING -> {
                // a spinning star of light at the head; the zigzag ribbon behind it is the bolt (no chain links: those
                // belonged to the old Thunder Wave of Andromeda and filled the view with white rings)
                org.joml.Matrix4f m = at.apply(center, 0.35f).rotateZ(time * 0.6f);
                com.cosmocraft.client.fx3d.Meshes.STAR.draw(buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.GLOW), m, 0xFFFFFF, 0.9f * fade);
            }
            default -> {}
        }
    }

    @Override
    public ResourceLocation getTextureLocation(CosmoProjectile entity) {
        return TextureAtlas.LOCATION_PARTICLES;
    }
}
