package com.cosmocraft.client.screen;

import org.joml.Matrix4f;

import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.cosmocraft.client.fx3d.Mesh;
import com.cosmocraft.client.fx3d.Meshes;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/**
 * Opening of the Knight menu (DESIGN: "Interface: menu"): the golden cloth box (Pandora box) flies in turning,
 * shakes with light escaping from the lid, then the lid swings open and beams of Cosmo burst out before the
 * menu unfolds. Real 3D: blocky meshes drawn in the screen with depth.
 */
public final class UrnAnimation {
    /** Total time in milliseconds. */
    public static final long DURATION = 1100;

    private static final int GOLD = 0xE8B83A, GOLD_DARK = 0x9C6E18, GOLD_LIGHT = 0xFFE08A, INSIDE = 0x2A1A40;

    /** Body of the box: gold with darker bands and corner reinforcements. */
    private static final Mesh BODY = Mesh.builder()
            .box(-0.7f, -0.6f, -0.5f, 0.7f, 0.6f, 0.5f, GOLD)
            .box(-0.72f, -0.62f, -0.52f, 0.72f, -0.48f, 0.52f, GOLD_DARK)
            .box(-0.72f, 0.42f, -0.52f, 0.72f, 0.56f, 0.52f, GOLD_DARK)
            .box(-0.74f, -0.62f, -0.54f, -0.6f, 0.58f, -0.4f, GOLD_LIGHT)
            .box(0.6f, -0.62f, -0.54f, 0.74f, 0.58f, -0.4f, GOLD_LIGHT)
            .box(-0.74f, -0.62f, 0.4f, -0.6f, 0.58f, 0.54f, GOLD_LIGHT)
            .box(0.6f, -0.62f, 0.4f, 0.74f, 0.58f, 0.54f, GOLD_LIGHT)
            // straps on the sides, like the box carried on the back
            .box(-0.78f, -0.4f, -0.12f, -0.72f, 0.4f, 0.12f, 0x6A4A20)
            .box(0.72f, -0.4f, -0.12f, 0.78f, 0.4f, 0.12f, 0x6A4A20)
            // dark inside, seen when the lid opens
            .box(-0.62f, 0.5f, -0.42f, 0.62f, 0.61f, 0.42f, INSIDE)
            .build();

    /** Lid, built with its hinge on the back edge (z = 0): it opens by turning around X. */
    private static final Mesh LID = Mesh.builder()
            .box(-0.76f, 0f, 0f, 0.76f, 0.16f, 1.08f, GOLD)
            .box(-0.78f, 0f, 0f, 0.78f, 0.05f, 1.1f, GOLD_DARK)
            .box(-0.5f, 0.16f, 0.24f, 0.5f, 0.26f, 0.84f, GOLD_LIGHT)
            .box(-0.25f, 0.26f, 0.4f, 0.25f, 0.34f, 0.68f, GOLD)
            .build();

    /** A long thin bar of light. */
    private static final Mesh BEAM = Mesh.builder().box(-0.04f, 0f, -0.04f, 0.04f, 1f, 0.04f, 0xFFFFFF).build();

    private UrnAnimation() {}

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    /** @param t 0..1 of the animation, color = Cosmo color of the armor */
    public static void render(GuiGraphics g, int width, int height, float t, int color, long gameTime) {
        // darken the world behind
        g.fill(0, 0, width, height, (int) (0xB0 * Math.min(1, t * 3)) << 24);

        float enter = ease(t / 0.3f);
        float shake = t > 0.3f && t < 0.58f ? (float) Math.sin(t * 160) * 0.06f * (t - 0.3f) * 4 : 0;
        float open = ease((t - 0.55f) / 0.3f);
        float size = Math.min(width, height) * 0.22f * (0.4f + 0.6f * enter) * (1 + open * 0.08f);

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(width / 2f, height / 2f + 10, 400);
        pose.scale(size, -size, size);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(18));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-120 * (1 - enter) + 20 + shake * 60));
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(shake * 40));
        MultiBufferSource.BufferSource buffers = g.bufferSource();
        Matrix4f m = pose.last().pose();

        BODY.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(m), 0xFFFFFF, 1f);
        // the lid opens backwards around its hinge
        Matrix4f lid = new Matrix4f(m).translate(0, 0.6f, -0.5f).rotateX((float) Math.toRadians(-110 * open));
        LID.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), lid, 0xFFFFFF, 1f);
        // constellation star on the front
        Matrix4f star = new Matrix4f(m).translate(0, 0, 0.53f).scale(0.42f);
        Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), star, color, 1f);
        Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(star).scale(1.25f), color, 0.25f + 0.5f * Math.max(open, (t > 0.3f ? 0.4f : 0)));
        buffers.endBatch();

        // light: a seam glow while it shakes, then beams bursting out of the open box
        float seam = t > 0.3f ? Math.min(1, (t - 0.3f) * 4) * (1 - open * 0.5f) : 0;
        if (seam > 0) {
            Matrix4f glow = new Matrix4f(m).translate(0, 0.6f, 0).scale(1.5f, 0.05f + open * 0.6f, 1.1f).translate(0, -0.5f, 0);
            Meshes.SPHERE.draw(buffers.getBuffer(FxRenderTypes.GLOW), glow, color, 0.5f * seam);
        }
        if (open > 0) {
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2 / 12 + gameTime * 0.02;
                float tilt = (float) (Math.sin(i * 2.3) * 0.5);
                Matrix4f beam = new Matrix4f(m).translate(0, 0.55f, 0)
                        .rotateY((float) a).rotateX(tilt * 0.6f + (i % 2 == 0 ? -0.25f : 0.25f))
                        .scale(1f + open, 3.5f * open, 1f + open);
                BEAM.draw(buffers.getBuffer(FxRenderTypes.GLOW), beam, i % 3 == 0 ? 0xFFFFFF : color, 0.55f * open);
            }
            Matrix4f core = new Matrix4f(m).translate(0, 0.7f, 0).scale(0.9f + open * 1.4f);
            Meshes.SPHERE.draw(buffers.getBuffer(FxRenderTypes.GLOW), core, color, 0.6f * open);
        }
        buffers.endBatch();
        pose.popPose();

        // a white flash right before the menu unfolds
        if (t > 0.82f) {
            float f = 1 - Math.abs(t - 0.91f) / 0.09f;
            g.fill(0, 0, width, height, ((int) (Mth.clamp(f, 0, 1) * 170) << 24) | 0xFFFFFF);
        }
    }
}
