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
            case CosmoProjectile.METEOR, CosmoProjectile.STAR -> 6;
            case CosmoProjectile.COMET, CosmoProjectile.GALAXY -> 14;
            case CosmoProjectile.DRAGON, CosmoProjectile.FIRE_BIRD -> 10;
            case CosmoProjectile.LIGHTNING -> 9;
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
                }
                points.add(rel);
                i++;
            }
            Vec3 cam = entityRenderDispatcher.camera.getPosition().subtract(origin);
            float width = switch (style) {
                case CosmoProjectile.METEOR -> 0.10f;
                case CosmoProjectile.COMET -> 0.55f * size;
                case CosmoProjectile.GALAXY -> 0.8f * size;
                case CosmoProjectile.DRAGON -> 0.45f;
                case CosmoProjectile.FIRE_BIRD -> 0.4f;
                case CosmoProjectile.LIGHTNING -> 0.12f;
                default -> 0.12f;
            };
            VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
            FxDraw.ribbon(pose.last().pose(), vc, points, cam, width, color, 0.9f * fade);
            FxDraw.ribbon(pose.last().pose(), vc, points, cam, width * 0.35f, 0xFFFFFF, 0.9f * fade);
        }

        // ---- core ----
        pose.pushPose();
        pose.translate(0, p.getBbHeight() * 0.5, 0);
        VertexConsumer glow = buffers.getBuffer(FxDraw.glowType(FxDraw.GLOW));
        float pulse = 1 + 0.12f * (float) Math.sin(time * 0.9f);
        float core = switch (style) {
            case CosmoProjectile.METEOR -> 0.45f;
            case CosmoProjectile.ICE_SHARD, CosmoProjectile.STAR -> 0.6f;
            case CosmoProjectile.LIGHTNING -> 0.55f;
            default -> 1.6f * size;
        };
        FxDraw.billboard(pose, glow, camera, core * 2.2f * pulse, 0, color, 0.8f * fade);
        FxDraw.billboard(pose, glow, camera, core * pulse, 0, 0xFFFFFF, 1.0f * fade);
        if (style == CosmoProjectile.COMET || style == CosmoProjectile.GALAXY || style == CosmoProjectile.STAR
                || style == CosmoProjectile.FIRE_BIRD || style == CosmoProjectile.DRAGON) {
            VertexConsumer flare = buffers.getBuffer(FxDraw.glowType(FxDraw.FLARE));
            float spin = time * (style == CosmoProjectile.GALAXY ? 0.12f : 0.06f);
            FxDraw.billboard(pose, flare, camera, core * 3.2f, spin, color, 0.75f * fade);
            FxDraw.billboard(pose, flare, camera, core * 2.0f, -spin * 1.3f, 0xFFFFFF, 0.5f * fade);
        }
        pose.popPose();
        super.render(p, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CosmoProjectile entity) {
        return TextureAtlas.LOCATION_PARTICLES;
    }
}
