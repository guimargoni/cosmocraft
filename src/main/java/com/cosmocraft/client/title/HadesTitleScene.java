package com.cosmocraft.client.title;

import java.util.ArrayDeque;

import org.joml.Vector3f;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.cosmocraft.core.ClientConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The title screen scene of the Lancamento 1 (docs/LANCAMENTO_1_SPEC.md, section 7): the night of the Underworld,
 * a monumental eclipse and Hades levitating in front of it, with his Cosmo. Client only, no entity and no level: the
 * GeckoLib files are read by {@link GeoMenuModel}. Render state (blend, depth, lighting, shader colour) is restored.
 */
public final class HadesTitleScene {
    private static final ResourceLocation GEO = Cosmocraft.id("geo/hades/hades.geo.json");
    private static final ResourceLocation ANIM = Cosmocraft.id("animations/hades/hades.animation.json");
    private static final ResourceLocation TEX = Cosmocraft.id("textures/hades/hades.png");
    private static final ResourceLocation GLOW = Cosmocraft.id("textures/hades/hades_glowmask.png");
    private static final ResourceLocation SKY = Cosmocraft.id("textures/gui/hades_sky.png");
    private static final ResourceLocation CORONA = Cosmocraft.id("textures/gui/hades_corona.png");
    private static final ResourceLocation DISC = Cosmocraft.id("textures/gui/hades_disc.png");
    private static final int SKY_W = 1280, SKY_H = 720;
    /** Cosmo pulse: three per 8 s loop (about 2.5 s each), so the loop stays seamless. */
    private static final float PULSE = 8f / 3f;
    /** Turned a little toward the menu on the left. */
    private static final float YAW = -16;

    private static GeoMenuModel model;
    private static boolean failed;
    private static final ArrayDeque<float[]> TRAIL_R = new ArrayDeque<>(), TRAIL_L = new ArrayDeque<>();

    /** Where the scene put things this frame, for the texts of the screen. */
    public static int feetY, centerX, scale;

    private HadesTitleScene() {}

    /** Forget the model (resources reloaded or screen closed); it is read again when drawn. */
    public static void invalidate() {
        model = null;
        failed = false;
        TRAIL_R.clear();
        TRAIL_L.clear();
    }

    private static GeoMenuModel model() {
        if (model == null && !failed) {
            model = GeoMenuModel.load(GEO, ANIM);
            failed = model == null;
        }
        return model;
    }

    /**
     * @param areaX left of the area of Hades (the menu takes the left of the screen)
     * @param textTop top of the "HADES / COMING SOON" title under him: his feet stay above it
     */
    public static void render(GuiGraphics g, int width, int height, int areaX, int textTop, float seconds) {
        ClientConfig.TitleAnimation mode = ClientConfig.TITLE_ANIMATION.get();
        boolean animate = mode != ClientConfig.TitleAnimation.OFF;
        float t = animate ? seconds : 0;
        int areaW = width - areaX;
        centerX = areaX + areaW / 2;

        // the sky covers the whole screen; the citadel of the Underworld sits under Hades
        float cover = Math.max(width / (float) SKY_W, height / (float) SKY_H);
        int sw = Math.round(SKY_W * cover), sh = Math.round(SKY_H * cover);
        int sx = Mth.clamp(centerX - Math.round(sw * 0.66f), width - sw, 0);
        g.blit(SKY, sx, height - sh, sw, sh, 0, 0, SKY_W, SKY_H, SKY_W, SKY_H);

        // Hades' size: his wings (about 4.6 blocks) inside the area, his body (and wing tips) above the title
        float s = Math.min(height * 0.2f, areaW / 4.7f);
        scale = Math.round(s);
        feetY = textTop - Math.round(s * 0.42f);
        int eclipseY = feetY - Math.round(s * 1.62f);
        float r = s * 1.25f;

        // eclipse: corona (additive, a slow breathing of light) then the black disc
        float corona = 0.88f + 0.12f * Mth.sin((float) (t * Math.PI * 2 / 8));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        int cs = Math.round(r / 0.36f);
        g.setColor(corona, corona, corona, 1);
        g.blit(CORONA, centerX - cs, eclipseY - cs, 2 * cs, 2 * cs, 0, 0, 512, 512, 512, 512);
        // a wider, fainter copy: the light of the corona spreading in the sky
        int cw = Math.round(cs * 1.55f);
        g.setColor(0.35f * corona, 0.3f * corona, 0.42f * corona, 1);
        g.blit(CORONA, centerX - cw, eclipseY - cw, 2 * cw, 2 * cw, 0, 0, 512, 512, 512, 512);
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        int dr = Math.round(r);
        g.blit(DISC, centerX - dr, eclipseY - dr, 2 * dr, 2 * dr, 0, 0, 256, 256, 256, 256);
        RenderSystem.disableBlend();

        GeoMenuModel m = model();
        if (m == null) {
            return;
        }
        m.pose(t, animate);
        float pulse = 0.5f + 0.5f * Mth.sin((float) (t * Math.PI * 2 / PULSE));

        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(centerX, feetY, 1000);
        ps.scale(s, -s, s);
        ps.mulPose(Axis.YP.rotationDegrees(180 + YAW));
        g.flush();
        Lighting.setupForEntityInInventory();
        var buffers = g.bufferSource();
        m.draw(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), 0xFFFFFFFF, LightTexture.FULL_BRIGHT);
        buffers.endBatch();
        int k = Math.round(150 + 105 * pulse);
        m.draw(ps, buffers.getBuffer(RenderType.eyes(GLOW)), 0xFF000000 | (k << 16) | (k << 8) | k, LightTexture.FULL_BRIGHT);
        buffers.endBatch();
        aura(ps, buffers.getBuffer(FxRenderTypes.GLOW), m, t, pulse, mode);
        buffers.endBatch();
        Lighting.setupFor3DItems();
        ps.popPose();
        // the menu drawn after this must not be hidden behind the depth of the model
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    // ------------------------------------------------------------------ the Cosmo of Hades

    private static void aura(PoseStack ps, VertexConsumer vc, GeoMenuModel m, float t, float pulse, ClientConfig.TitleAnimation mode) {
        var pose = ps.last().pose();
        boolean full = mode == ClientConfig.TitleAnimation.FULL;
        // the screen directions in model space (the view only turns around Y)
        float yaw = (float) Math.toRadians(180 + YAW);
        Vector3f right = new Vector3f((float) Math.cos(yaw), 0, (float) Math.sin(yaw)), up = new Vector3f(0, 1, 0);
        Vector3f base = m.point("root", 0, 0, 0);

        // 1. veils of dark violet Cosmo rising around the body
        int veils = full ? 7 : 4;
        for (int i = 0; i < veils; i++) {
            float a = (float) (i * Math.PI * 2 / veils + 0.4f);
            float rad = 0.55f + 0.12f * (i % 3);
            float w = 0.32f;
            int segs = 12;
            float top = 2.5f;
            for (int j = 0; j < segs; j++) {
                float y0 = j * top / segs, y1 = (j + 1) * top / segs;
                float[] c0 = veil(a, rad, y0, t, i), c1 = veil(a, rad, y1, t, i);
                float al0 = veilAlpha(y0, top, t, i) * (0.75f + 0.25f * pulse), al1 = veilAlpha(y1, top, t, i) * (0.75f + 0.25f * pulse);
                float tx = -(float) Math.sin(a) * w / 2, tz = (float) Math.cos(a) * w / 2;
                quad(vc, pose,
                        base.x + c0[0] - tx, base.y + y0, base.z + c0[1] - tz, al0,
                        base.x + c0[0] + tx, base.y + y0, base.z + c0[1] + tz, al0,
                        base.x + c1[0] + tx, base.y + y1, base.z + c1[1] + tz, al1,
                        base.x + c1[0] - tx, base.y + y1, base.z + c1[1] - tz, al1, 0x6A3AB8);
            }
        }

        // 2. thin bright filaments along the edges of the wings
        String[][] spars = {{"wing_r", "-2.5", "-17"}, {"wing_r_mid", "-17", "-31"}, {"wing_r_tip", "-31", "-40"}};
        for (int side = 0; side < 2; side++) {
            for (String[] sp : spars) {
                String bone = side == 0 ? sp[0] : sp[0].replace("_r", "_l");
                float xa = Float.parseFloat(sp[1]) * (side == 0 ? 1 : -1), xb = Float.parseFloat(sp[2]) * (side == 0 ? 1 : -1);
                Vector3f pa = m.point(bone, xa, 22.6f, 3.0f), pb = m.point(bone, xb, 22.6f, 3.0f);
                ribbon(vc, pose, pa, pb, up, 0.022f, 0.45f + 0.35f * pulse, 0xD2B3FF);
            }
        }

        // 3. glow along the blade of the sword
        Vector3f h0 = m.point("sword", -6.0f, 8.6f, 0), h1 = m.point("sword", -6.0f, -18.4f, 0);
        Vector3f side = new Vector3f(h1).sub(h0).cross(new Vector3f(right).cross(up)).normalize();
        ribbon(vc, pose, h0, h1, side, 0.14f, 0.16f + 0.14f * pulse, 0x9E57E8);
        ribbon(vc, pose, h0, h1, side, 0.035f, 0.35f + 0.3f * pulse, 0xE5D2FF);

        // 4. light trails behind the wing tips
        trail(vc, pose, TRAIL_R, m.point("wing_r_tip", -43.5f, 21.5f, 3.4f), t, up);
        trail(vc, pose, TRAIL_L, m.point("wing_l_tip", 43.5f, 21.5f, 3.4f), t, up);

        // 5. small motes orbiting at different heights
        int motes = full ? 40 : 14;
        for (int i = 0; i < motes; i++) {
            float seed = i * 12.9898f;
            float rr = 0.95f + 0.9f * frac(Mth.sin(seed) * 43758.55f);
            float h = 0.1f + 2.6f * frac(Mth.sin(seed * 1.7f) * 24634.63f);
            float speed = (0.18f + 0.3f * frac(Mth.sin(seed * 2.3f) * 9631.7f)) * (i % 2 == 0 ? 1 : -1);
            float ang = speed * t + i * 2.39996f;
            float px = base.x + Mth.cos(ang) * rr, pz = base.z + Mth.sin(ang) * rr * 0.6f;
            float py = base.y + h + 0.08f * Mth.sin(t * 0.9f + i);
            float size = 0.01f + 0.014f * frac(Mth.sin(seed * 3.1f) * 1234.5f);
            float tw = 0.45f + 0.55f * (0.5f + 0.5f * Mth.sin(t * 2.1f + i * 1.3f));
            int col = i % 3 == 0 ? 0xE5D2FF : 0xB07CF0;
            billboard(vc, pose, px, py, pz, size, right, up, tw * (0.6f + 0.4f * pulse), col);
        }
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    private static float[] veil(float a, float rad, float y, float t, int i) {
        float wave = 0.09f * Mth.sin(y * 2.6f - t * 1.7f + i * 1.9f);
        float rr = rad + wave + y * 0.06f;
        return new float[] {Mth.cos(a + 0.12f * Mth.sin(t * 0.4f + i)) * rr, Mth.sin(a) * rr * 0.75f};
    }

    private static float veilAlpha(float y, float top, float t, int i) {
        float env = Mth.sin((float) Math.PI * Mth.clamp(y / top, 0, 1));
        float rise = 0.5f + 0.5f * Mth.sin(y * 3.4f - t * 2.4f + i * 2.2f); // bands climbing up the veil
        return 0.2f * env * (0.35f + 0.65f * rise);
    }

    private static void trail(VertexConsumer vc, org.joml.Matrix4f pose, ArrayDeque<float[]> hist, Vector3f now, float t, Vector3f up) {
        float[] last = hist.peekLast();
        if (last == null || t - last[3] > 0.03f || t < last[3]) {
            if (last != null && t < last[3]) {
                hist.clear();
            }
            hist.addLast(new float[] {now.x, now.y, now.z, t});
        }
        while (!hist.isEmpty() && t - hist.peekFirst()[3] > 0.9f) {
            hist.removeFirst();
        }
        float[] prev = null;
        for (float[] p : hist) {
            if (prev != null) {
                float age = (t - p[3]) / 0.9f;
                Vector3f a = new Vector3f(prev[0], prev[1], prev[2]), b = new Vector3f(p[0], p[1], p[2]);
                ribbon(vc, pose, a, b, up, 0.05f * (1 - age), 0.4f * (1 - age), 0xB07CF0);
            }
            prev = p;
        }
    }

    private static void ribbon(VertexConsumer vc, org.joml.Matrix4f pose, Vector3f a, Vector3f b, Vector3f across, float halfWidth, float alpha, int rgb) {
        float ax = across.x * halfWidth, ay = across.y * halfWidth, az = across.z * halfWidth;
        quad(vc, pose, a.x - ax, a.y - ay, a.z - az, alpha, a.x + ax, a.y + ay, a.z + az, alpha,
                b.x + ax, b.y + ay, b.z + az, alpha, b.x - ax, b.y - ay, b.z - az, alpha, rgb);
    }

    private static void billboard(VertexConsumer vc, org.joml.Matrix4f pose, float x, float y, float z, float size, Vector3f right, Vector3f up, float alpha,
            int rgb) {
        // a small four-pointed star: two thin crossed diamonds
        float rx = right.x * size, rz = right.z * size, uy = up.y * size;
        quad(vc, pose, x - rx * 2.2f, y, z - rz * 2.2f, alpha, x, y - uy * 0.5f, z, alpha, x + rx * 2.2f, y, z + rz * 2.2f, alpha, x, y + uy * 0.5f, z, alpha, rgb);
        quad(vc, pose, x - rx * 0.5f, y, z - rz * 0.5f, alpha, x, y - uy * 2.2f, z, alpha, x + rx * 0.5f, y, z + rz * 0.5f, alpha, x, y + uy * 2.2f, z, alpha, rgb);
    }

    private static void quad(VertexConsumer vc, org.joml.Matrix4f pose, float x0, float y0, float z0, float a0, float x1, float y1, float z1, float a1,
            float x2, float y2, float z2, float a2, float x3, float y3, float z3, float a3, int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        vc.addVertex(pose, x0, y0, z0).setColor(r, g, b, alpha(a0));
        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, alpha(a1));
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, alpha(a2));
        vc.addVertex(pose, x3, y3, z3).setColor(r, g, b, alpha(a3));
    }

    private static int alpha(float a) {
        return Mth.clamp(Math.round(a * 255), 0, 255);
    }
}
