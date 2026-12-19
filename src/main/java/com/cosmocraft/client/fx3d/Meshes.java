package com.cosmocraft.client.fx3d;

import java.util.Random;

/**
 * Library of the effect models, Minecraft style (boxes and simple solids). Units are blocks; models face +Z
 * and stand on y = 0 unless noted. Energy models are white and get the Cosmo color as tint.
 */
public final class Meshes {
    private static final int W = 0xFFFFFF;
    private static final int LIGHT = 0xE8EEFF;

    private Meshes() {}

    // ------------------------------------------------------------------ fist of Cosmo

    /** Closed fist punching towards +Z, centered on the knuckles. */
    public static final Mesh FIST = CosmoForms.fist(false);

    // ------------------------------------------------------------------ dragon

    /** Chinese dragon head facing +Z: snout, jaw, horns, mane, eyes. */
    public static final Mesh DRAGON_HEAD = CosmoForms.beast(false);

    /** The round shield of the Dragon cloth, facing +Z: green metal with a golden rim and a raised boss (white tint). */
    public static final Mesh ROUND_SHIELD = Mesh.builder()
            .push().rotateX(90).crystal(16, 0.85f, 0.1f, 0.0f, false, 0x2E9A5E).pop()
            .push().translate(0, 0, 0.05f).ring(0.85f, 0.85f, 0.12f, 24, 0xE8C860).pop()
            .push().translate(0, 0, 0.05f).ring(0.5f, 0.5f, 0.05f, 20, 0x9BE8B8).pop()
            .push().rotateX(90).translate(0, 0.1f, 0).crystal(8, 0.2f, 0.06f, 0.08f, false, 0xD8F0E0).pop()
            .build();

    /** One body segment with a spike on the back. */
    public static final Mesh DRAGON_SEGMENT = CosmoForms.dragonScale();

    // ------------------------------------------------------------------ bull

    /** Charging bull of light facing +Z, about 2 blocks long. */
    public static final Mesh BULL = CosmoForms.charge(true);

    // ------------------------------------------------------------------ ice and crystal

    /** Ice crystal shard along +Y. */
    public static final Mesh CRYSTAL = Mesh.builder().crystal(6, 0.22f, 0.9f, 0.35f, true, 0xCFF4FF).build();

    /** Small sharp shard. */
    public static final Mesh SHARD = Mesh.builder().crystal(4, 0.08f, 0.22f, 0.14f, true, 0xE6FAFF).build();

    /** Ice coffin: a big hexagonal crystal with smaller ones grown on its sides (about 1.4 x 2.6 blocks). */
    public static final Mesh ICE_COFFIN = buildCoffin();

    private static Mesh buildCoffin() {
        Mesh.Builder b = Mesh.builder().crystal(6, 0.75f, 2.1f, 0.6f, false, 0xBFEFFF);
        float[][] side = {{0.75f, 0.2f, 0.1f, 35}, {-0.7f, 0.5f, -0.2f, -30}, {0.1f, 0.1f, 0.75f, 0}, {-0.2f, 1.2f, -0.7f, 20}, {0.6f, 1.4f, -0.4f, -25}};
        for (float[] s : side) {
            b.push().translate(s[0], s[1], s[2]).rotateZ(s[3]).rotateX(s[3] * 0.5f).crystal(5, 0.2f, 0.6f, 0.3f, false, 0xE0F8FF).pop();
        }
        return b.build();
    }


    /** Frost on the ground: a flat hexagon of ice with small spikes standing on it (lying in the XZ plane). */
    public static final Mesh FROST_PATCH = Mesh.builder().crystal(6, 1.0f, 0.04f, 0.0f, false, 0xE6FAFF)
            .push().translate(0.35f, 0, 0.1f).rotateZ(-15).crystal(5, 0.07f, 0.22f, 0.12f, false, 0xFFFFFF).pop()
            .push().translate(-0.3f, 0, -0.25f).rotateX(18).crystal(5, 0.06f, 0.18f, 0.1f, false, 0xFFFFFF).pop()
            .push().translate(-0.1f, 0, 0.45f).rotateZ(20).crystal(5, 0.05f, 0.14f, 0.08f, false, 0xFFFFFF).pop()
            .push().translate(0.5f, 0, -0.4f).rotateX(-12).crystal(5, 0.05f, 0.16f, 0.08f, false, 0xFFFFFF).pop()
            .build();

    /** The jar of Aquarius: round body on a small foot, narrow neck, lip and two handles (about 1.4 blocks tall). */
    public static final Mesh VASE = Mesh.builder()
            .crystal(10, 0.2f, 0.12f, 0.0f, false, 0xFFFFFF)
            .push().translate(0, 0.58f, 0).sphere(0.46f, 3, 0xFFFFFF).pop()
            .push().translate(0, 0.95f, 0).crystal(10, 0.15f, 0.36f, 0.0f, false, 0xFFFFFF).pop()
            .push().translate(0, 1.32f, 0).rotateX(90).ring(0.24f, 0.24f, 0.07f, 16, 0xFFFFFF).pop()
            .push().translate(0.36f, 1.0f, 0).ring(0.14f, 0.24f, 0.06f, 12, 0xFFFFFF).pop()
            .push().translate(-0.36f, 1.0f, 0).ring(0.14f, 0.24f, 0.06f, 12, 0xFFFFFF).pop()
            .build();
    /** Hexagonal crystal wall panel (Crystal Wall), facing +Z, centered. */
    public static final Mesh CRYSTAL_PANEL = Mesh.builder()
            .push().rotateX(90).crystal(6, 0.55f, 0.08f, 0.0f, false, 0xEDE2FF).pop()
            .build();

    // ------------------------------------------------------------------ rock, sphere, star

    /** Rough rock / meteor (seeded cluster of boxes), radius about 0.5. */
    public static Mesh rock(long seed, int color) {
        Random r = new Random(seed);
        Mesh.Builder b = Mesh.builder();
        b.cube(0, 0, 0, 0.32f, 0.3f, 0.34f, color);
        for (int i = 0; i < 7; i++) {
            float x = (r.nextFloat() - 0.5f) * 0.5f, y = (r.nextFloat() - 0.5f) * 0.5f, z = (r.nextFloat() - 0.5f) * 0.5f;
            float s = 0.12f + r.nextFloat() * 0.14f;
            b.cube(x, y, z, s, s * (0.7f + r.nextFloat() * 0.6f), s, Mesh.lighten(color, r.nextFloat() * 0.2f));
        }
        return b.build();
    }

    public static final Mesh METEOR_ROCK = rock(42, 0x6A4A3A);
    public static final Mesh STONE_CHUNK = rock(7, 0x7A7066);

    public static final Mesh SPHERE = Mesh.builder().sphere(0.5f, 4, W).build();
    public static final Mesh SPHERE_LOW = Mesh.builder().sphere(0.5f, 2, W).build();

    public static final Mesh STAR = CosmoForms.star();
    public static final Mesh SNOW = CosmoForms.snow();

    // ------------------------------------------------------------------ chains

    /** One chain link (stretched ring in the XY plane). */
    public static final Mesh CHAIN_LINK = Mesh.builder().ring(0.16f, 0.28f, 0.07f, 10, W).build();

    /** Triangle tip of the Andromeda chain, pointing +Z. */
    public static final Mesh CHAIN_TIP = Mesh.builder()
            .push().rotateX(90).cone(3, 0.28f, 0.55f, W).pop()
            .build();

    // ------------------------------------------------------------------ birds and wings

    /** Body of the phoenix (head, beak, tail), facing +Z; wings are separate to flap. */
    public static final Mesh BIRD_BODY = CosmoForms.bird();

    /** Wing extending along +X from the origin (mirror with scale -1 on X for the other side). */
    public static final Mesh WING = CosmoForms.wing(false);
    public static final Mesh WING_BACK = CosmoForms.wing(true);

    public static final Mesh RING_THIN = Mesh.builder().ring(1.0f, 1.0f, 0.045f, 32, W).build();

    /** Streak of a meteor of light, along +Z (tail at -Z, point at +Z), about 1.8 long. */
    public static final Mesh STREAK = Mesh.builder().push().rotateX(90).translate(0, -1.3f, 0).crystal(5, 0.035f, 1.3f, 0.5f, false, W).pop()
            .push().rotateX(90).translate(0, 0.0f, 0).crystal(5, 0.08f, 0.0f, 0.3f, true, W).pop().build();

    /** One feather of light along +Z (quill at -Z), lying in the XZ plane. */
    public static final Mesh FEATHER = CosmoForms.feather();

    /** Winged horse of light (Pegasus spirit), facing +Z, about 2 blocks long; wings separate. */
    public static final Mesh HORSE = CosmoForms.charge(false);

    // ------------------------------------------------------------------ shapes

    /** Golden triangle frame in the XY plane, side about 2. */
    public static final Mesh TRIANGLE = buildTriangle();

    private static Mesh buildTriangle() {
        Mesh.Builder b = Mesh.builder();
        for (int i = 0; i < 3; i++) {
            b.push().rotateZ(i * 120).translate(0, -0.58f, 0).box(-1.0f, -0.07f, -0.07f, 1.0f, 0.07f, 0.07f, W).pop();
        }
        return b.build();
    }

    /** Portal ring (Another Dimension), radius 1 in the XY plane. */
    public static final Mesh PORTAL_RING = Mesh.builder().ring(1.0f, 1.0f, 0.12f, 24, W).build();

    /** Flat mirror panel (Gemini labyrinth), 1 x 2.2, facing +Z. */
    public static final Mesh MIRROR = Mesh.builder().box(-0.5f, 0, -0.03f, 0.5f, 2.2f, 0.03f, 0xEAE0FF).build();

    /** Small flame tongue along +Y. */
    public static final Mesh FLAME = Mesh.builder().crystal(4, 0.14f, 0.2f, 0.45f, false, W).build();

    public static final Mesh FIRE = CosmoForms.fire();

    /** Big golden fist seen from above, punching down (-Y): Titan's Nova. */
    public static final Mesh GIANT_FIST = CosmoForms.fist(true);
// ------------------------------------------------------------------ Cancer, Leo, Virgo

    /** A face of the dead (Cancer): pale head with empty eyes and an open mouth, a wisp tail below. Faces +Z. */
    public static final Mesh SOUL_FACE = CosmoForms.spirit(true);

    /** A thin hand of the dead reaching up (+Y). */
    public static final Mesh DEAD_HAND = Mesh.builder()
            .box(-0.05f, 0f, -0.05f, 0.05f, 0.7f, 0.05f, W)
            .box(-0.13f, 0.7f, -0.05f, 0.13f, 0.95f, 0.05f, W)
            .box(-0.13f, 0.95f, -0.03f, -0.09f, 1.25f, 0.03f, LIGHT)
            .box(-0.06f, 0.95f, -0.03f, -0.02f, 1.32f, 0.03f, LIGHT)
            .box(0.02f, 0.95f, -0.03f, 0.06f, 1.30f, 0.03f, LIGHT)
            .box(0.09f, 0.95f, -0.03f, 0.13f, 1.22f, 0.03f, LIGHT)
            .push().translate(0.13f, 0.75f, 0).rotateZ(-40).box(0, 0, -0.03f, 0.04f, 0.25f, 0.03f, LIGHT).pop()
            .build();

    /** The golden lion of Leo: head with a mane, facing +Z. */
    public static final Mesh LION_HEAD = CosmoForms.beast(true);

    /** The lotus of Shaka: eight petals opening around +Y. */
    public static final Mesh LOTUS = CosmoForms.lotus();

    /** The wheel of heaven (Tenbu Horin): a ring with eight spokes, lying on XZ... built facing +Z. */
    public static final Mesh WHEEL = CosmoForms.wheel();

    // ------------------------------------------------------------------ Libra, Scorpio, Sagittarius

    /** Straight sword of Libra along +Z (guard at 0). */
    public static final Mesh SWORD = CosmoForms.sword();

/** A crescent of a slash in the YZ plane (forward +Z, up +Y), thick in the middle and sharp at the ends, radius 1. */
    public static final Mesh CRESCENT = buildCrescent();

    private static Mesh buildCrescent() {
        Mesh.Builder b = Mesh.builder();
        int n = 18;
        double from = Math.toRadians(95), to = Math.toRadians(-70);
        for (int i = 0; i < n; i++) {
            double a0 = from + (to - from) * i / n, a1 = from + (to - from) * (i + 1) / n;
            float w0 = (float) (Math.sin(Math.PI * i / n) * 0.22), w1 = (float) (Math.sin(Math.PI * (i + 1) / n) * 0.22);
            org.joml.Vector3f o0 = new org.joml.Vector3f(0, (float) Math.sin(a0), (float) Math.cos(a0));
            org.joml.Vector3f o1 = new org.joml.Vector3f(0, (float) Math.sin(a1), (float) Math.cos(a1));
            org.joml.Vector3f i0 = new org.joml.Vector3f(o0).mul(1 - w0), i1 = new org.joml.Vector3f(o1).mul(1 - w1);
            b.quad(o0, o1, i1, i0, W);
            b.quad(i0, i1, o1, o0, W);
        }
        return b.build();
    }

    /** A crack in the ground along +Z: a dark gap 1 long, lying flat. */
    public static final Mesh CRACK = Mesh.builder()
            .box(-0.13f, -0.01f, -0.5f, 0.13f, 0.02f, 0.5f, 0x1A120C)
            .box(-0.2f, -0.01f, -0.3f, -0.12f, 0.015f, 0.25f, 0x3A2E24)
            .box(0.12f, -0.01f, -0.25f, 0.2f, 0.015f, 0.3f, 0x3A2E24)
            .build();

    /** Trident of Libra along +Z. */
    public static final Mesh TRIDENT = CosmoForms.trident();

    /** One section of the three-section staff (+Y). */
    public static final Mesh STAFF = CosmoForms.staff();

    /** Golden arrow of Sagittarius along +Z. */
    public static final Mesh ARROW = CosmoForms.arrow();

    /** Scarlet needle of Scorpio: a thin red sting along +Z. */
    public static final Mesh NEEDLE = CosmoForms.needle();

    // ------------------------------------------------------------------ Capricorn, Aquarius, Pisces

    /** A rose along +Z: the bloom in front, the stem behind (tinted: red, black or white). */
    public static final Mesh ROSE = buildRose();

    private static Mesh buildRose() {
        Mesh.Builder b = Mesh.builder();
        int green = 0x2E7A38, dark = 0xC8C8C8;
        // the bud in the middle, tightly closed
        b.push().translate(0, 0, 0.47f).rotateX(90).crystal(6, 0.055f, 0.1f, 0.06f, false, dark).pop();
        // three rings of cupped petals, each petal two curved quads, opening wider outwards
        float[][] rings = {{5, 0.04f, 0.13f, 0.08f, 0.47f, 0.17f, 0}, {6, 0.06f, 0.2f, 0.11f, 0.44f, 0.15f, 30}, {7, 0.08f, 0.27f, 0.13f, 0.42f, 0.1f, 12}};
        for (float[] ring : rings) {
            int n = (int) ring[0];
            float r0 = ring[1], r1 = ring[2], half = ring[3] / 2, z0 = ring[4], rise = ring[5];
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(ring[6] + i * 360.0 / n);
                org.joml.Vector3f radial = new org.joml.Vector3f((float) Math.cos(a), (float) Math.sin(a), 0);
                org.joml.Vector3f tangent = new org.joml.Vector3f((float) -Math.sin(a), (float) Math.cos(a), 0);
                float rm = (r0 + r1) / 2;
                // base, middle (widest) and the rim curling a little outwards
                org.joml.Vector3f base = new org.joml.Vector3f(radial).mul(r0).add(0, 0, z0);
                org.joml.Vector3f mid = new org.joml.Vector3f(radial).mul(rm).add(0, 0, z0 + rise * 0.75f);
                org.joml.Vector3f rim = new org.joml.Vector3f(radial).mul(r1).add(0, 0, z0 + rise);
                org.joml.Vector3f bl = new org.joml.Vector3f(tangent).mul(-half * 0.4f).add(base), br = new org.joml.Vector3f(tangent).mul(half * 0.4f).add(base);
                org.joml.Vector3f ml = new org.joml.Vector3f(tangent).mul(-half).add(mid), mr = new org.joml.Vector3f(tangent).mul(half).add(mid);
                org.joml.Vector3f tl = new org.joml.Vector3f(tangent).mul(-half * 0.8f).add(rim), tr = new org.joml.Vector3f(tangent).mul(half * 0.8f).add(rim);
                b.quad(bl, br, mr, ml, W);
                b.quad(ml, mr, tr, tl, W);
            }
        }
        // green sepals under the bloom
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(36 + i * 72);
            org.joml.Vector3f radial = new org.joml.Vector3f((float) Math.cos(a), (float) Math.sin(a), 0);
            org.joml.Vector3f tangent = new org.joml.Vector3f((float) -Math.sin(a), (float) Math.cos(a), 0);
            org.joml.Vector3f base = new org.joml.Vector3f(radial).mul(0.03f).add(0, 0, 0.41f);
            org.joml.Vector3f tip = new org.joml.Vector3f(radial).mul(0.14f).add(0, 0, 0.36f);
            b.quad(new org.joml.Vector3f(tangent).mul(-0.025f).add(base), new org.joml.Vector3f(tangent).mul(0.025f).add(base), tip, new org.joml.Vector3f(tip), green);
        }
        // the stem with thorns and one leaf
        b.box(-0.018f, -0.018f, -0.5f, 0.018f, 0.018f, 0.42f, green);
        for (int i = 0; i < 3; i++) {
            float z = -0.35f + i * 0.25f;
            b.push().translate(0, 0, z).rotateZ(i * 130).translate(0.018f, 0, 0).rotateY(70).cone(3, 0.012f, 0.05f, 0x5A3A22).pop();
        }
        b.push().translate(0, 0, -0.05f).rotateZ(40).quad(new org.joml.Vector3f(0.015f, 0, 0), new org.joml.Vector3f(0.09f, 0.0f, 0.07f),
                new org.joml.Vector3f(0.16f, 0, 0.02f), new org.joml.Vector3f(0.09f, 0.0f, -0.04f), green).pop();
        return b.build();
    }

    /** A single rose petal, slightly cupped, lying in the XZ plane. */
    public static final Mesh PETAL = Mesh.builder()
            .quad(new org.joml.Vector3f(-0.03f, 0, -0.06f), new org.joml.Vector3f(0.03f, 0, -0.06f), new org.joml.Vector3f(0.07f, 0.015f, 0.02f), new org.joml.Vector3f(-0.07f, 0.015f, 0.02f), W)
            .quad(new org.joml.Vector3f(-0.07f, 0.015f, 0.02f), new org.joml.Vector3f(0.07f, 0.015f, 0.02f), new org.joml.Vector3f(0.04f, 0.03f, 0.08f), new org.joml.Vector3f(-0.04f, 0.03f, 0.08f), W)
            .build();

    // ------------------------------------------------------------------ Virgo: the open palm (Tenma Kofuku)

    public static final Mesh PALM = CosmoForms.palm(false);
    public static final Mesh PALM_LINES = CosmoForms.palm(true);
    public static final Mesh HALO = CosmoForms.halo();
    public static final Mesh COMET_STREAM = CosmoForms.stream(true);
    public static final Mesh CRASH_SPIRAL = CosmoForms.stream(false);
    public static final Mesh METEOR_FIST = CosmoForms.meteorFist(false);
    public static final Mesh METEOR_RIM = CosmoForms.meteorFist(true);
    public static final Mesh METEOR = CosmoForms.meteor();

    // ------------------------------------------------------------------ Andromeda: translucent chains with glowing edges

    /** Glowing outline of {@link #CHAIN_LINK}: the outer and inner rims of the oval link. */
    public static final Mesh CHAIN_LINK_EDGE = Mesh.builder()
            .ring(0.20f, 0.32f, 0.028f, 12, W)
            .ring(0.12f, 0.24f, 0.022f, 12, LIGHT)
            .build();

    /** Glowing outline of {@link #CHAIN_TIP}: the three edges to the point and the triangle of the base. */
    public static final Mesh CHAIN_TIP_EDGE = buildTipEdge();

    private static Mesh buildTipEdge() {
        Mesh.Builder b = Mesh.builder();
        org.joml.Vector3f apex = new org.joml.Vector3f(0, 0, 0.58f);
        org.joml.Vector3f[] base = new org.joml.Vector3f[3];
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI * 2 / 3;
            // the cone of CHAIN_TIP is rotated 90 degrees around X: its base lies in the XY plane at z = 0
            base[i] = new org.joml.Vector3f((float) Math.cos(a) * 0.30f, (float) -Math.sin(a) * 0.30f, 0);
        }
        for (int i = 0; i < 3; i++) {
            segment(b, base[i], apex, 0.026f, W);
            segment(b, base[i], base[(i + 1) % 3], 0.022f, LIGHT);
        }
        return b.build();
    }

    /** A thin square bar from a to c (w = half width), for outlines. */
    static void segment(Mesh.Builder b, org.joml.Vector3f a, org.joml.Vector3f c, float w, int color) {
        org.joml.Vector3f d = new org.joml.Vector3f(c).sub(a);
        if (d.lengthSquared() < 1.0E-8f) {
            return;
        }
        d.normalize();
        org.joml.Vector3f helper = Math.abs(d.y) < 0.9f ? new org.joml.Vector3f(0, 1, 0) : new org.joml.Vector3f(1, 0, 0);
        org.joml.Vector3f u = new org.joml.Vector3f(d).cross(helper).normalize().mul(w);
        org.joml.Vector3f v = new org.joml.Vector3f(d).cross(u).normalize().mul(w);
        org.joml.Vector3f[] p = new org.joml.Vector3f[8];
        for (int i = 0; i < 8; i++) {
            org.joml.Vector3f base = i < 4 ? a : c;
            float su = (i & 1) == 0 ? -1 : 1, sv = (i & 2) == 0 ? -1 : 1;
            p[i] = new org.joml.Vector3f(base).add(new org.joml.Vector3f(u).mul(su)).add(new org.joml.Vector3f(v).mul(sv));
        }
        b.quad(p[0], p[1], p[5], p[4], color);
        b.quad(p[2], p[6], p[7], p[3], color);
        b.quad(p[0], p[4], p[6], p[2], color);
        b.quad(p[1], p[3], p[7], p[5], color);
        b.quad(p[0], p[2], p[3], p[1], color);
        b.quad(p[4], p[5], p[7], p[6], color);
    }

    /**
     * A veil of energy: a thin curved ribbon on a circle of radius 1 around the origin (centered on +Z, 80 degrees of
     * arc), taller in the middle, with a gentle wave. Scaled by the radius it turns around a centre (nebulae, auras).
     */
    public static final Mesh VEIL = buildVeil();

    private static Mesh buildVeil() {
        Mesh.Builder b = Mesh.builder();
        int n = 14;
        double arc = Math.toRadians(80);
        for (int i = 0; i < n; i++) {
            double t0 = i / (double) n, t1 = (i + 1) / (double) n;
            double a0 = -arc / 2 + arc * t0, a1 = -arc / 2 + arc * t1;
            float h0 = (float) (0.05 + 0.32 * Math.sin(Math.PI * t0)), h1 = (float) (0.05 + 0.32 * Math.sin(Math.PI * t1));
            float w0 = (float) (0.06 * Math.sin(a0 * 5)), w1 = (float) (0.06 * Math.sin(a1 * 5));
            org.joml.Vector3f lo0 = new org.joml.Vector3f((float) Math.sin(a0), w0 - h0, (float) Math.cos(a0));
            org.joml.Vector3f hi0 = new org.joml.Vector3f((float) Math.sin(a0), w0 + h0, (float) Math.cos(a0));
            org.joml.Vector3f lo1 = new org.joml.Vector3f((float) Math.sin(a1), w1 - h1, (float) Math.cos(a1));
            org.joml.Vector3f hi1 = new org.joml.Vector3f((float) Math.sin(a1), w1 + h1, (float) Math.cos(a1));
            int c = i % 2 == 0 ? W : LIGHT;
            b.quad(lo0, hi0, hi1, lo1, c);
            b.quad(lo1, hi1, hi0, lo0, c);
        }
        return b.build();
    }

    // ------------------------------------------------------------------ Capricorn: the half-moon of Excalibur

    /**
     * The half-moon of Excalibur: a curved blade standing across the flight (+Z), shaped like ")" on a circle of radius 1,
     * its middle bent a little forward; sharp at both ends, thicker in the middle, with a ridge (a diamond cross-section),
     * so it reads as a solid edge of light. Centered on the arc, so two of them rolled +-45 degrees cross in an X.
     */
    public static final Mesh BLADE_CRESCENT = buildBladeCrescent(0);
    /** Light golden rim of {@link #BLADE_CRESCENT} (outer cutting edge and inner edge). */
    public static final Mesh BLADE_CRESCENT_EDGE = buildBladeCrescent(1);
    /** Thin warm-white core along the ridge of {@link #BLADE_CRESCENT}. */
    public static final Mesh BLADE_CRESCENT_CORE = buildBladeCrescent(2);

    private static Mesh buildBladeCrescent(int part) {
        Mesh.Builder b = Mesh.builder();
        int n = 22;
        double from = Math.toRadians(100), to = Math.toRadians(-75);
        org.joml.Vector3f[] outer = new org.joml.Vector3f[n + 1], inner = new org.joml.Vector3f[n + 1], front = new org.joml.Vector3f[n + 1],
                back = new org.joml.Vector3f[n + 1], mid = new org.joml.Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, a = from + (to - from) * t;
            float w = (float) (Math.pow(Math.sin(Math.PI * t), 0.8) * 0.26), th = (float) (Math.sin(Math.PI * t) * 0.07);
            float y = (float) Math.sin(a), x = (float) Math.cos(a), bulge = (float) (Math.sin(Math.PI * t) * 0.3), shift = 0.72f;
            outer[i] = new org.joml.Vector3f(x - shift, y, bulge);
            inner[i] = new org.joml.Vector3f(x * (1 - w) - shift, y * (1 - w), bulge);
            mid[i] = new org.joml.Vector3f(x * (1 - w * 0.45f) - shift, y * (1 - w * 0.45f), bulge);
            front[i] = new org.joml.Vector3f(mid[i]).add(0, 0, th);
            back[i] = new org.joml.Vector3f(mid[i]).add(0, 0, -th);
        }
        for (int i = 0; i < n; i++) {
            switch (part) {
                case 0 -> {
                    b.quad(outer[i], front[i], front[i + 1], outer[i + 1], W);
                    b.quad(front[i], inner[i], inner[i + 1], front[i + 1], LIGHT);
                    b.quad(inner[i], back[i], back[i + 1], inner[i + 1], LIGHT);
                    b.quad(back[i], outer[i], outer[i + 1], back[i + 1], W);
                }
                case 1 -> {
                    segment(b, outer[i], outer[i + 1], 0.03f * (float) Math.sin(Math.PI * (i + 0.5) / n) + 0.008f, W);
                    segment(b, inner[i], inner[i + 1], 0.018f, LIGHT);
                }
                default -> segment(b, mid[i], mid[i + 1], 0.02f * (float) Math.sin(Math.PI * (i + 0.5) / n) + 0.004f, W);
            }
        }
        return b.build();
    }

    // ------------------------------------------------------------------ Ice coffin (Cygnus T3, Aquarius T2)

    /** A thin bar one block long along +Y, for threads and nets (orient with face(dir).rotate(90, 0, 0), length with stretchY). */
    public static final Mesh THREAD = Mesh.builder().box(-0.03f, 0, -0.03f, 0.03f, 1, 0.03f, W).build();

    /** The block of the ice coffin: a box 1 wide and 1 tall standing on y = 0 (stretched to the body it holds). */
    public static final Mesh ICE_BLOCK = Mesh.builder().box(-0.5f, 0, -0.5f, 0.5f, 1, 0.5f, 0xD8F4FF).build();

    /** The frosted edges of {@link #ICE_BLOCK}: twelve thicker, whiter bars (more opaque than the faces). */
    public static final Mesh ICE_BLOCK_FRAME = buildIceFrame(0.045f);

    /** Fine cracks and inner lines on the faces of {@link #ICE_BLOCK} (drawn as a faint glow). */
    public static final Mesh ICE_BLOCK_CRACKS = buildIceCracks(new Random(7), 3);

    /** More cracks, for the finer coffin of Aquarius. */
    public static final Mesh ICE_BLOCK_CRACKS_FINE = buildIceCracks(new Random(11), 5);

    private static Mesh buildIceFrame(float w) {
        Mesh.Builder b = Mesh.builder();
        float h = 0.5f;
        float[] xs = {-h, h};
        for (float x : xs) {
            for (float z : xs) {
                b.box(x - w, 0, z - w, x + w, 1, z + w, W);                          // vertical edges
            }
        }
        for (float y : new float[] {0, 1}) {
            for (float z : xs) {
                b.box(-h - w, y - w, z - w, h + w, y + w, z + w, LIGHT);            // edges along X
            }
            for (float x : xs) {
                b.box(x - w, y - w, -h - w, x + w, y + w, h + w, LIGHT);            // edges along Z
            }
        }
        return b.build();
    }

    private static Mesh buildIceCracks(Random rnd, int perFace) {
        Mesh.Builder b = Mesh.builder();
        float out = 0.505f;
        for (int face = 0; face < 4; face++) {
            for (int k = 0; k < perFace; k++) {
                // a crack: a few short strokes wandering across the face
                float u = (rnd.nextFloat() - 0.5f) * 0.8f, v = 0.1f + rnd.nextFloat() * 0.8f;
                for (int s = 0; s < 3; s++) {
                    float du = (rnd.nextFloat() - 0.5f) * 0.3f, dv = (rnd.nextFloat() - 0.5f) * 0.3f;
                    float u2 = Math.max(-0.48f, Math.min(0.48f, u + du)), v2 = Math.max(0.02f, Math.min(0.98f, v + dv));
                    org.joml.Vector3f a = facePoint(face, u, v, out), c = facePoint(face, u2, v2, out);
                    segment(b, a, c, 0.008f, s == 0 ? W : LIGHT);
                    u = u2;
                    v = v2;
                }
            }
        }
        return b.build();
    }

    private static org.joml.Vector3f facePoint(int face, float u, float v, float out) {
        return switch (face) {
            case 0 -> new org.joml.Vector3f(u, v, out);
            case 1 -> new org.joml.Vector3f(u, v, -out);
            case 2 -> new org.joml.Vector3f(out, v, u);
            default -> new org.joml.Vector3f(-out, v, u);
        };
    }
}
