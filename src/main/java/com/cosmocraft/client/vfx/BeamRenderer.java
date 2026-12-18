package com.cosmocraft.client.vfx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.joml.Matrix4f;

import com.cosmocraft.Cosmocraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Beams drawn as glowing geometry (camera-facing ribbons with a white core and colored edges that fade out),
 * using the additive "lightning" render type. Much cleaner than lines of particles.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class BeamRenderer {
    private static final List<Beam> BEAMS = new ArrayList<>();

    private BeamRenderer() {}

    private static final class Beam {
        final Vec3 start;
        final Vec3 end;
        final float width;
        final int color;
        final int life;
        int age;
        final boolean grows;

        Beam(Vec3 start, Vec3 end, float width, int color, int life, boolean grows) {
            this.start = start;
            this.end = end;
            this.width = width;
            this.color = color;
            this.life = Math.max(2, life);
            this.grows = grows;
        }
    }

    public static void add(Vec3 start, Vec3 end, float width, int color, int life, boolean grows) {
        BEAMS.add(new Beam(start, end, width, color, life, grows));
    }

    public static void tick() {
        Iterator<Beam> it = BEAMS.iterator();
        while (it.hasNext()) {
            Beam beam = it.next();
            if (++beam.age >= beam.life) {
                it.remove();
            }
        }
    }

    public static void clear() {
        BEAMS.clear();
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || BEAMS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        PoseStack pose = new PoseStack();
        Matrix4f m = pose.last().pose();

        for (Beam beam : BEAMS) {
            float t = (beam.age + partial) / beam.life;
            float fade = t < 0.15f ? t / 0.15f : t > 0.6f ? (1 - t) / 0.4f : 1;
            fade = Math.max(0, Math.min(1, fade));
            float reach = beam.grows ? Math.min(1, (beam.age + partial + 1) / 3f) : 1;
            Vec3 a = beam.start.subtract(cam);
            Vec3 b = beam.start.lerp(beam.end, reach).subtract(cam);
            Vec3 dir = b.subtract(a);
            if (dir.lengthSqr() < 1.0E-4) {
                continue;
            }
            Vec3 mid = a.add(b).scale(0.5);
            Vec3 side = dir.cross(mid).normalize();
            if (side.lengthSqr() < 1.0E-6) {
                side = dir.cross(Math.abs(dir.normalize().y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            }
            // a gentle pulse makes the beam feel alive
            float pulse = 1 + 0.12f * (float) Math.sin((beam.age + partial) * 1.7f);
            float w = beam.width * 0.5f * pulse * (0.6f + 0.4f * fade);
            int r = (beam.color >> 16) & 0xFF, g = (beam.color >> 8) & 0xFF, bl = beam.color & 0xFF;
            int outerAlpha = (int) (200 * fade);
            int coreAlpha = (int) (255 * fade);
            ribbon(vc, m, a, b, side.scale(w), r, g, bl, outerAlpha);
            ribbon(vc, m, a, b, side.scale(w * 0.21), 255, 255, 255, coreAlpha);
            // Counterposed filaments reveal depth even for a caster looking straight down the axis.
            if (w > 0.04f && dir.lengthSqr() > 1) {
                Vec3 up = dir.cross(side).normalize();
                int steps = Math.min(28, 10 + (int) dir.length());
                double phase = (beam.age + partial) * -0.54;
                for (int sign = -1; sign <= 1; sign += 2) {
                    Vec3 prev = a;
                    for (int i = 1; i <= steps; i++) {
                        double u = i / (double) steps;
                        double angle = phase + u * Math.PI * 3;
                        double envelope = Math.sin(Math.PI * u);
                        double radius = sign * w * (0.46 + 0.53 * envelope) * Math.min(1, envelope * 4);
                        Vec3 next = a.lerp(b, u).add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                        Vec3 normal = next.subtract(prev).cross(prev).normalize();
                        ribbon(vc, m, prev, next, normal.scale(w * (0.05 + 0.13 * envelope)),
                                r, g, bl, (int) (outerAlpha * envelope * 0.78));
                        prev = next;
                    }
                }
            }
        }
        buffers.endBatch(RenderType.lightning());
    }

    /** Two quads from the axis to each edge: full color on the axis, transparent at the edges; drawn on both faces. */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 side, int r, int g, int bl, int alpha) {
        for (int s = -1; s <= 1; s += 2) {
            Vec3 ea = a.add(side.scale(s));
            Vec3 eb = b.add(side.scale(s));
            // front face and back face (the render type culls back faces)
            vertex(vc, m, a, r, g, bl, alpha);
            vertex(vc, m, b, r, g, bl, alpha);
            vertex(vc, m, eb, r, g, bl, 0);
            vertex(vc, m, ea, r, g, bl, 0);

            vertex(vc, m, a, r, g, bl, alpha);
            vertex(vc, m, ea, r, g, bl, 0);
            vertex(vc, m, eb, r, g, bl, 0);
            vertex(vc, m, b, r, g, bl, alpha);
        }
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vc.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }
}
