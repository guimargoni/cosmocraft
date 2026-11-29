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
    private enum Kind { RING, BURST, AURA }

    private static final class Fx {
        final Kind kind;
        final Vec3 pos;
        final int entityId;
        final int color;
        final float size;
        final float extra;
        final int life;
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
}
