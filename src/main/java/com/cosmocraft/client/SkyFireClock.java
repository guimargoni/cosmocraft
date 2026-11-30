package com.cosmocraft.client;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The Fire Clock of the 12 Houses in the sky, ahead of the climb (toward -Z) and high up, always at the same
 * distance from the player so it can be seen from every House: a golden dial with twelve big flames; the flames
 * of the Houses whose time is over are dark embers, the flame of the House being climbed burns brighter.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class SkyFireClock {
    private static final double DISTANCE = 170, HEIGHT = 75, RADIUS = 34;

    private SkyFireClock() {}

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || FireClockHud.start == FireClockHud.HIDDEN) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = mc.level.getGameTime() + partial;
        long elapsed = Math.max(0, mc.level.getGameTime() - FireClockHud.start);
        int out = (int) Math.min(12, elapsed / (FireClockHud.flameSeconds * 20L));
        int current = Math.max(out, FireClockHud.housesCleared);
        // center of the dial, relative to the camera: it moves with the player, like the moon
        Vec3 c = new Vec3(0, HEIGHT, -DISTANCE);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.GLOW);
        // dial: a thin golden ring and the twelve marks
        int segments = 60;
        for (int i = 0; i < segments; i++) {
            double a0 = i * Math.PI * 2 / segments, a1 = (i + 1) * Math.PI * 2 / segments;
            ringQuad(vc, c, a0, a1, RADIUS - 0.8, RADIUS + 0.8, 0x806020, 0.55f);
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 - i * Math.PI * 2 / 12;
            double x = Math.cos(a) * RADIUS, y = Math.sin(a) * RADIUS;
            Vec3 p = c.add(x, y, 0);
            boolean lit = i >= out;
            if (lit) {
                float flick = 0.85f + 0.15f * Mth.sin(time * 0.35f + i * 1.7f);
                float size = (i == current ? 7.5f : 5.0f) * flick;
                flame(vc, p, size * 0.75f, size * 1.6f, 0xFF5A10, 0.85f);
                flame(vc, p.add(0, size * 0.1, 0.1), size * 0.5f, size * 1.15f, 0xFFA030, 0.9f);
                flame(vc, p.add(0, size * 0.05, 0.2), size * 0.25f, size * 0.6f, 0xFFF0B0, 0.95f);
                if (i == current) {
                    quad(vc, p.add(0, size * 0.4, -0.2), size * 1.6f, size * 1.6f, 0xFFD54A, 0.18f);
                }
            } else {
                // a dark ember with a thin rising smoke
                quad(vc, p, 1.6f, 1.0f, 0x3A2A20, 0.6f);
                float rise = (time * 0.05f + i) % 4f;
                quad(vc, p.add(0, 2 + rise * 2, 0), 1.0f, 1.6f, 0x606060, 0.25f * (1 - rise / 4f));
            }
        }
        buffers.endBatch(FxRenderTypes.GLOW);
    }

    private static void ringQuad(VertexConsumer vc, Vec3 c, double a0, double a1, double r0, double r1, int color, float alpha) {
        if (r1 <= r0) {
            return;
        }
        vertex(vc, c.add(Math.cos(a0) * r0, Math.sin(a0) * r0, 0), color, alpha);
        vertex(vc, c.add(Math.cos(a0) * r1, Math.sin(a0) * r1, 0), color, alpha);
        vertex(vc, c.add(Math.cos(a1) * r1, Math.sin(a1) * r1, 0), color, alpha);
        vertex(vc, c.add(Math.cos(a1) * r0, Math.sin(a1) * r0, 0), color, alpha);
    }

    /** A flame: a diamond wider at the bottom, pointed at the top. */
    private static void flame(VertexConsumer vc, Vec3 base, float halfWidth, float height, int color, float alpha) {
        vertex(vc, base.add(0, -height * 0.15, 0), color, alpha);
        vertex(vc, base.add(halfWidth, height * 0.25, 0), color, alpha);
        vertex(vc, base.add(0, height, 0), color, alpha);
        vertex(vc, base.add(-halfWidth, height * 0.25, 0), color, alpha);
    }

    private static void quad(VertexConsumer vc, Vec3 center, float w, float h, int color, float alpha) {
        vertex(vc, center.add(-w / 2, -h / 2, 0), color, alpha);
        vertex(vc, center.add(w / 2, -h / 2, 0), color, alpha);
        vertex(vc, center.add(w / 2, h / 2, 0), color, alpha);
        vertex(vc, center.add(-w / 2, h / 2, 0), color, alpha);
    }

    private static void vertex(VertexConsumer vc, Vec3 p, int color, float alpha) {
        vc.addVertex((float) p.x, (float) p.y, (float) p.z).setColor((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, (int) (alpha * 255));
    }
}
