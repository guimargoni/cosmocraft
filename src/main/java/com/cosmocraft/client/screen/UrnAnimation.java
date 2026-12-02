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
 * Opening of the Knight menu (DESIGN: "Interface: menu"), the Pandora box of the anime: the golden box falls turning
 * and lands with a shock, light leaks through its seams while it trembles, the lid bursts open with beams and sparks,
 * the constellation of the cloth rises out of it in a cloud of Cosmo, and a flash opens the menu. Real 3D: blocky
 * meshes drawn in the screen with depth, polished gold (bevels lit on top, shaded below, a glint running over it).
 */
public final class UrnAnimation {
    /** Total time in milliseconds. */
    public static final long DURATION = 1500;

    private static final int INSIDE = 0x2A1A40;
    /** Palettes of the metal: main, dark, light, deep. Gold for the Gold Saints, silver for the others (as in the anime). */
    private static final int[] GOLD = {0xE8B83A, 0x8E6214, 0xFFE7A0, 0xC08A22}, SILVER = {0xBAC4CE, 0x5E6873, 0xF0F5FA, 0x939FAB};
    /** Tint of the embossed panels for each metal. */
    private static final int GOLD_TINT = 0xF5C94E, SILVER_TINT = 0xDCE4EC;

    // phases (0..1 of the animation)
    private static final float LAND = 0.22f, OPEN = 0.55f, OPEN_END = 0.66f;

    /** The Pandora box of the anime: a little taller than wide, on a plinth, lit edges; the panels are embossed textures. */
    private static final Mesh BODY_GOLD = buildBody(GOLD), BODY_SILVER = buildBody(SILVER);
    private static final Mesh LID_GOLD = buildLid(GOLD), LID_SILVER = buildLid(SILVER);

    private static Mesh buildBody(int[] p) {
        Mesh.Builder b = Mesh.builder()
                // plinth with a lit bevel
                .box(-0.66f, -0.78f, -0.61f, 0.66f, -0.68f, 0.61f, p[1])
                .box(-0.64f, -0.69f, -0.59f, 0.64f, -0.66f, 0.59f, p[2])
                // walls
                .box(-0.6f, -0.68f, -0.55f, 0.6f, 0.56f, 0.55f, p[0])
                // top rim
                .box(-0.63f, 0.52f, -0.58f, 0.63f, 0.62f, 0.58f, p[2])
                .box(-0.625f, 0.5f, -0.575f, 0.625f, 0.53f, 0.575f, p[1])
                // dark inside, seen when the lid opens
                .box(-0.54f, 0.55f, -0.49f, 0.54f, 0.63f, 0.49f, INSIDE);
        // the four vertical edges, lit like polished bevels
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                b.box(Math.min(0.57f * sx, 0.63f * sx), -0.68f, Math.min(0.52f * sz, 0.58f * sz), Math.max(0.57f * sx, 0.63f * sx), 0.52f,
                        Math.max(0.52f * sz, 0.58f * sz), sx > 0 ? p[3] : p[2]);
            }
        }
        return b.build();
    }

    /** Lid, built with its hinge on the back edge (z = 0): a flat slab with a lit bevel, the sun embossed on top. */
    private static Mesh buildLid(int[] p) {
        return Mesh.builder()
                .box(-0.64f, 0f, 0f, 0.64f, 0.07f, 1.16f, p[1])
                .box(-0.63f, 0.07f, 0.01f, 0.63f, 0.14f, 1.15f, p[0])
                .box(-0.64f, 0.13f, 0f, 0.64f, 0.16f, 1.16f, p[2])
                .build();
    }

    /** A long thin bar of light. */
    private static final Mesh BEAM = Mesh.builder().box(-0.04f, 0f, -0.04f, 0.04f, 1f, 0.04f, 0xFFFFFF).build();
    /** A thin flat bar: the light leaking through a seam. */
    private static final Mesh SEAM = Mesh.builder().box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0xFFFFFF).build();

    private UrnAnimation() {}

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    /** Ease out with a small overshoot (the lid flung open bounces back a little). */
    private static float back(float t) {
        t = Mth.clamp(t, 0, 1);
        float c = 1.7f;
        float u = t - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    /** @param t 0..1 of the animation, color = Cosmo color of the armor, constellation of the cloth (may be null) */
    public static void render(GuiGraphics g, int width, int height, float t, int color, long gameTime) {
        render(g, width, height, t, color, gameTime, (com.cosmocraft.armor.CosmoArmor) null);
    }

    public static void render(GuiGraphics g, int width, int height, float t, int color, long gameTime, com.cosmocraft.armor.CosmoArmor armor) {
        com.cosmocraft.armor.Constellation constellation = armor != null ? armor.constellation() : null;
        boolean gold = armor == null || armor.tier() == com.cosmocraft.armor.ArmorTier.GOLD;
        Mesh body = gold ? BODY_GOLD : BODY_SILVER, lidMesh = gold ? LID_GOLD : LID_SILVER;
        int tint = gold ? GOLD_TINT : SILVER_TINT;
        net.minecraft.resources.ResourceLocation front = com.cosmocraft.Cosmocraft.id("textures/misc/relief/" + (armor != null ? armor.id() : "sun") + ".png");
        color &= 0xFFFFFF;
        // darken the world behind
        g.fill(0, 0, width, height, (int) (0xC8 * Math.min(1, t * 4)) << 24 | 0x04030C);

        // the box falls turning, faster and faster, and lands
        float fall = Mth.clamp(t / LAND, 0, 1);
        float drop = (1 - fall * fall); // 1 high .. 0 landed
        float landed = t - LAND;
        // the shock of the landing: a short jolt of the whole picture
        float jolt = landed > 0 && landed < 0.08f ? (1 - landed / 0.08f) : 0;
        float jx = (float) Math.sin(t * 400) * 6 * jolt, jy = (float) Math.cos(t * 330) * 5 * jolt;
        // trembling with the Cosmo inside, stronger until it opens
        float tremble = t > LAND + 0.06f && t < OPEN ? (t - LAND - 0.06f) / (OPEN - LAND - 0.06f) : 0;
        float shake = (float) Math.sin(t * 190) * 0.05f * tremble;
        float open = back((t - OPEN) / (OPEN_END - OPEN));
        float size = Math.min(width, height) * 0.2f * (1 + Mth.clamp((t - OPEN) * 0.4f, 0, 0.08f));
        float cx = width / 2f + jx, cy = height / 2f + 28 + jy - drop * height * 0.75f;

        // the cloud of Cosmo rising behind the box: wakes while it trembles, bursts when it opens
        float wake = t > LAND ? Math.min(1, (t - LAND) * 2.5f) * (0.35f + 0.65f * Mth.clamp(open, 0, 1)) : 0;
        float fadeOut = t > 0.86f ? Math.max(0, 1 - (t - 0.86f) / 0.14f) : 1;
        GuiAura.draw(g, cx, cy + size * 0.7f, size * (2.4f + open * 1.4f), size * (2.6f + open * 2.2f), color, wake * fadeOut, gameTime + t * 40);

        // the shock ring on the ground where it lands
        if (landed > 0 && landed < 0.16f) {
            float k = landed / 0.16f;
            ellipse(g, cx, cy + size * 0.66f, size * (0.8f + 2.4f * k), size * (0.2f + 0.6f * k), (int) (220 * (1 - k)), 0xFFE7A0);
            ellipse(g, cx, cy + size * 0.66f, size * (0.6f + 1.6f * k), size * (0.15f + 0.4f * k), (int) (160 * (1 - k)), color);
        }

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 400);
        pose.scale(size, -size, size);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(16));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-300 * drop * drop + 22 + shake * 60));
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(shake * 40 + drop * 12));
        MultiBufferSource.BufferSource buffers = g.bufferSource();
        Matrix4f m = pose.last().pose();

        body.drawMetal(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(m), -0.78f, 0.62f);
        // the lid opens backwards around its hinge
        Matrix4f lid = new Matrix4f(m).translate(0, 0.62f, -0.58f).rotateX((float) Math.toRadians(-112 * open));
        lidMesh.drawMetal(buffers.getBuffer(FxRenderTypes.OPAQUE), lid, 0f, 0.16f);
        buffers.endBatch();
        // the embossed panels: the creature of the constellation in front and behind, a diamond on the sides, the sun on top
        net.minecraft.resources.ResourceLocation sideTex = com.cosmocraft.Cosmocraft.id("textures/misc/relief/side.png");
        net.minecraft.resources.ResourceLocation sunTex = com.cosmocraft.Cosmocraft.id("textures/misc/relief/sun.png");
        panel(buffers, front, m, tint, -0.56f, -0.64f, 0.556f, 0.56f, -0.64f, 0.556f, 0.56f, 0.5f, 0.556f, -0.56f, 0.5f, 0.556f);
        panel(buffers, front, m, tint, 0.56f, -0.64f, -0.556f, -0.56f, -0.64f, -0.556f, -0.56f, 0.5f, -0.556f, 0.56f, 0.5f, -0.556f);
        panel(buffers, sideTex, m, tint, 0.606f, -0.64f, 0.51f, 0.606f, -0.64f, -0.51f, 0.606f, 0.5f, -0.51f, 0.606f, 0.5f, 0.51f);
        panel(buffers, sideTex, m, tint, -0.606f, -0.64f, -0.51f, -0.606f, -0.64f, 0.51f, -0.606f, 0.5f, 0.51f, -0.606f, 0.5f, -0.51f);
        panel(buffers, sunTex, lid, tint, -0.56f, 0.162f, 1.1f, 0.56f, 0.162f, 1.1f, 0.56f, 0.162f, 0.06f, -0.56f, 0.162f, 0.06f);
        buffers.endBatch();

        // polished gold: a glint running over the box as it turns towards the eye, and again when it lands
        float glint = Math.max(bump(t, 0.1f, 0.2f), bump(t, LAND, 0.12f) * 0.8f);
        if (glint > 0) {
            body.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(m), gold ? 0xFFF0C0 : 0xF0F6FF, 0.3f * glint);
            lidMesh.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(lid), gold ? 0xFFF0C0 : 0xF0F6FF, 0.4f * glint);
        }

        // light leaking through the seam under the lid and around the front panel while it trembles
        float leak = t > LAND + 0.04f ? Math.min(1, (t - LAND - 0.04f) * 5) * (1 - Mth.clamp(open, 0, 1) * 0.7f) : 0;
        if (leak > 0) {
            float flick = 0.75f + 0.25f * (float) Math.sin(t * 90);
            float gap = 0.035f + 0.03f * tremble;
            seam(buffers, m, 0, 0.625f, 0.585f, 1.3f, gap, 0.02f, color, leak * flick);
            seam(buffers, m, 0, 0.625f, -0.585f, 1.3f, gap, 0.02f, color, leak * flick * 0.7f);
            seam(buffers, m, 0.635f, 0.625f, 0, 0.02f, gap, 1.18f, color, leak * flick * 0.8f);
            seam(buffers, m, -0.635f, 0.625f, 0, 0.02f, gap, 1.18f, color, leak * flick * 0.8f);
        }
        // beams bursting out of the open box, and sparks flung up
        if (open > 0) {
            float o = Mth.clamp(open, 0, 1);
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI * 2 / 14 + gameTime * 0.02 + t * 2;
                float tilt = (float) (Math.sin(i * 2.3) * 0.5);
                float len = (2.6f + (float) Math.sin(i * 1.7 + t * 20) * 0.6f) * o;
                Matrix4f beam = new Matrix4f(m).translate(0, 0.6f, 0)
                        .rotateY((float) a).rotateX(tilt * 0.5f + (i % 2 == 0 ? -0.22f : 0.22f))
                        .scale(0.7f + o * 0.6f, len, 0.7f + o * 0.6f);
                BEAM.draw(buffers.getBuffer(FxRenderTypes.GLOW), beam, i % 3 == 0 ? 0xFFFFFF : color, 0.45f * o * fadeOut);
            }
            Matrix4f core = new Matrix4f(m).translate(0, 0.62f, 0).scale(1.2f, 0.35f + o * 0.25f, 0.9f);
            Meshes.SPHERE.draw(buffers.getBuffer(FxRenderTypes.GLOW), core, 0xFFFFFF, 0.55f * o * fadeOut);
            float since = (t - OPEN) / (1 - OPEN);
            for (int i = 0; i < 18; i++) {
                double a = i * 2.39996;
                float sp = 0.6f + (i * 37 % 10) / 10f;
                float k = since * sp * 3.2f;
                float sx = (float) Math.cos(a) * k * 0.9f, sz = (float) Math.sin(a) * k * 0.6f, sy = 0.6f + k * 1.6f - k * k * 0.5f;
                float alpha = Math.max(0, 1 - since * 1.3f) * fadeOut;
                Matrix4f spark = new Matrix4f(m).translate(sx, sy, sz).rotateZ(t * 12 + i).scale(0.12f + (i % 3) * 0.04f);
                Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.GLOW), spark, i % 2 == 0 ? 0xFFFFFF : color, alpha);
            }
        }
        buffers.endBatch();
        pose.popPose();

        // the constellation of the cloth rising out of the open box, its stars lighting up one by one
        if (constellation != null && t > OPEN) {
            float rise = ease((t - OPEN) / 0.3f);
            int cs = (int) (size * (1.4f + 1.4f * rise));
            int ccy = (int) (cy - size * (0.4f + 1.5f * rise));
            float alpha = Mth.clamp((t - OPEN) / 0.08f, 0, 1) * fadeOut;
            if (alpha > 0.02f) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 450);
                g.setColor(1, 1, 1, alpha);
                GuiDraw.constellation(g, constellation, (int) cx - cs / 2, ccy - cs / 2, cs, cs, color, Mth.clamp((t - OPEN) / 0.25f, 0, 1), gameTime);
                g.setColor(1, 1, 1, 1);
                g.pose().popPose();
            }
        }

        // a white flash right before the menu unfolds
        if (t > 0.84f) {
            float f = 1 - Math.abs(t - 0.92f) / 0.08f;
            g.fill(0, 0, width, height, ((int) (Mth.clamp(f, 0, 1) * 170) << 24) | 0xFFFFFF);
        }
        // and a short one when it lands
        if (jolt > 0) {
            g.fill(0, 0, width, height, ((int) (jolt * 70) << 24) | 0xFFF4D0);
        }
    }

    /** An embossed panel (texture tinted by the metal), corners counter-clockwise from the bottom left; both faces. */
    private static void panel(MultiBufferSource.BufferSource buffers, net.minecraft.resources.ResourceLocation tex, Matrix4f m, int tint, float x0, float y0,
            float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.text(tex));
        int c = 0xFF000000 | tint;
        float[][] v = {{x0, y0, z0, 0, 1}, {x1, y1, z1, 1, 1}, {x2, y2, z2, 1, 0}, {x3, y3, z3, 0, 0}};
        for (int i = 0; i < 4; i++) {
            vc.addVertex(m, v[i][0], v[i][1], v[i][2]).setColor(c).setUv(v[i][3], v[i][4]).setLight(0xF000F0);
        }
        for (int i = 3; i >= 0; i--) {
            vc.addVertex(m, v[i][0], v[i][1], v[i][2]).setColor(c).setUv(v[i][3], v[i][4]).setLight(0xF000F0);
        }
    }

    /** 0..1..0 over [start, start + len]. */
    private static float bump(float t, float start, float len) {
        float k = (t - start) / len;
        return k <= 0 || k >= 1 ? 0 : (float) Math.sin(k * Math.PI);
    }

    private static void seam(MultiBufferSource.BufferSource buffers, Matrix4f m, float x, float y, float z, float sx, float sy, float sz, int color, float alpha) {
        if (alpha <= 0.01f) {
            return;
        }
        Matrix4f s = new Matrix4f(m).translate(x, y, z).scale(sx, sy, sz);
        SEAM.draw(buffers.getBuffer(FxRenderTypes.GLOW), s, 0xFFFFFF, alpha);
        SEAM.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(m).translate(x, y, z).scale(sx * 1.04f + 0.04f, sy * 3.5f, sz * 1.04f + 0.04f), color,
                alpha * 0.45f);
    }

    /** A ring of light seen flat on the ground (an ellipse of dots). */
    private static void ellipse(GuiGraphics g, float x, float y, float rx, float ry, int alpha, int color) {
        if (alpha <= 2) {
            return;
        }
        int n = 48;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int px = Math.round(x + (float) Math.cos(a) * rx), py = Math.round(y + (float) Math.sin(a) * ry);
            g.fill(px - 2, py - 1, px + 2, py + 1, (alpha << 24) | color);
        }
    }
}
