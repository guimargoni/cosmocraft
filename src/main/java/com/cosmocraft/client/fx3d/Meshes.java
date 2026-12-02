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
    public static final Mesh FIST = Mesh.builder()
            .box(-0.28f, -0.22f, -0.30f, 0.28f, 0.22f, 0.10f, W)            // back of the hand
            .box(-0.30f, -0.16f, 0.10f, 0.30f, 0.20f, 0.30f, LIGHT)         // knuckle row
            .box(-0.30f, 0.06f, 0.10f, -0.15f, 0.22f, 0.32f, W)             // fingers
            .box(-0.14f, 0.06f, 0.10f, 0.00f, 0.22f, 0.34f, W)
            .box(0.01f, 0.06f, 0.10f, 0.15f, 0.22f, 0.34f, W)
            .box(0.16f, 0.06f, 0.10f, 0.30f, 0.22f, 0.31f, W)
            .box(-0.36f, -0.20f, -0.05f, -0.24f, 0.02f, 0.24f, LIGHT)       // thumb
            .box(-0.20f, -0.18f, -0.70f, 0.20f, 0.16f, -0.30f, 0xC8D2FF)    // wrist
            .build();

    // ------------------------------------------------------------------ dragon

    /** Chinese dragon head facing +Z: snout, jaw, horns, mane, eyes. */
    public static final Mesh DRAGON_HEAD = Mesh.builder()
            .box(-0.35f, -0.25f, -0.40f, 0.35f, 0.30f, 0.20f, W)            // skull
            .box(-0.25f, -0.15f, 0.20f, 0.25f, 0.15f, 0.75f, W)             // snout
            .box(-0.22f, -0.35f, 0.10f, 0.22f, -0.20f, 0.65f, LIGHT)        // jaw
            .box(-0.27f, 0.10f, 0.55f, -0.12f, 0.20f, 0.75f, LIGHT)         // nostrils
            .box(0.12f, 0.10f, 0.55f, 0.27f, 0.20f, 0.75f, LIGHT)
            .box(-0.30f, 0.12f, 0.05f, -0.16f, 0.24f, 0.18f, 0xFFF6B0)      // eyes
            .box(0.16f, 0.12f, 0.05f, 0.30f, 0.24f, 0.18f, 0xFFF6B0)
            .push().translate(-0.22f, 0.28f, -0.25f).rotateX(-55).rotateZ(15).cone(4, 0.08f, 0.6f, LIGHT).pop()   // horns
            .push().translate(0.22f, 0.28f, -0.25f).rotateX(-55).rotateZ(-15).cone(4, 0.08f, 0.6f, LIGHT).pop()
            .box(-0.30f, 0.25f, -0.45f, 0.30f, 0.40f, -0.10f, 0xD8FFE8)    // mane
            .push().translate(-0.33f, -0.05f, 0.60f).rotateY(-60).rotateZ(20).box(0, -0.03f, 0, 0.5f, 0.03f, 0.06f, W).pop() // whiskers
            .push().translate(0.33f, -0.05f, 0.60f).rotateY(240).rotateZ(-20).box(0, -0.03f, 0, 0.5f, 0.03f, 0.06f, W).pop()
            .build();

    /** The round shield of the Dragon cloth, facing +Z: green metal with a golden rim and a raised boss (white tint). */
    public static final Mesh ROUND_SHIELD = Mesh.builder()
            .push().rotateX(90).crystal(16, 0.85f, 0.1f, 0.0f, false, 0x2E9A5E).pop()
            .push().translate(0, 0, 0.05f).ring(0.85f, 0.85f, 0.12f, 24, 0xE8C860).pop()
            .push().translate(0, 0, 0.05f).ring(0.5f, 0.5f, 0.05f, 20, 0x9BE8B8).pop()
            .push().rotateX(90).translate(0, 0.1f, 0).crystal(8, 0.2f, 0.06f, 0.08f, false, 0xD8F0E0).pop()
            .build();

    /** One body segment with a spike on the back. */
    public static final Mesh DRAGON_SEGMENT = Mesh.builder()
            .box(-0.26f, -0.22f, -0.22f, 0.26f, 0.22f, 0.22f, W)
            .push().translate(0, 0.2f, 0).cone(4, 0.1f, 0.25f, LIGHT).pop()
            .build();

    // ------------------------------------------------------------------ bull

    /** Charging bull of light facing +Z, about 2 blocks long. */
    public static final Mesh BULL = Mesh.builder()
            .box(-0.50f, 0.65f, -0.90f, 0.50f, 1.45f, 0.70f, W)             // body
            .box(-0.55f, 0.80f, 0.30f, 0.55f, 1.55f, 0.80f, LIGHT)          // shoulders hump
            .box(-0.30f, 0.80f, 0.75f, 0.30f, 1.35f, 1.30f, W)              // head
            .box(-0.22f, 0.80f, 1.25f, 0.22f, 1.10f, 1.45f, LIGHT)          // muzzle
            .push().translate(-0.30f, 1.30f, 1.0f).rotateZ(70).rotateX(20).cone(5, 0.09f, 0.5f, 0xFFF2C0).pop()   // horns
            .push().translate(-0.62f, 1.45f, 1.05f).rotateZ(10).rotateX(30).cone(5, 0.06f, 0.35f, 0xFFF2C0).pop()
            .push().translate(0.30f, 1.30f, 1.0f).rotateZ(-70).rotateX(20).cone(5, 0.09f, 0.5f, 0xFFF2C0).pop()
            .push().translate(0.62f, 1.45f, 1.05f).rotateZ(-10).rotateX(30).cone(5, 0.06f, 0.35f, 0xFFF2C0).pop()
            .box(-0.45f, 0.0f, 0.35f, -0.22f, 0.70f, 0.58f, W)              // legs
            .box(0.22f, 0.0f, 0.35f, 0.45f, 0.70f, 0.58f, W)
            .box(-0.45f, 0.0f, -0.80f, -0.22f, 0.70f, -0.57f, W)
            .box(0.22f, 0.0f, -0.80f, 0.45f, 0.70f, -0.57f, W)
            .push().translate(0, 1.25f, -0.9f).rotateX(-140).box(-0.04f, 0, -0.04f, 0.04f, 0.6f, 0.04f, W).pop() // tail
            .build();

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

    public static final Mesh STAR = Mesh.builder().star(0.5f, 0.22f, 0.12f, W).build();

    // ------------------------------------------------------------------ chains

    /** One chain link (stretched ring in the XY plane). */
    public static final Mesh CHAIN_LINK = Mesh.builder().ring(0.16f, 0.28f, 0.07f, 10, W).build();

    /** Triangle tip of the Andromeda chain, pointing +Z. */
    public static final Mesh CHAIN_TIP = Mesh.builder()
            .push().rotateX(90).cone(3, 0.28f, 0.55f, W).pop()
            .build();

    // ------------------------------------------------------------------ birds and wings

    /** Body of the phoenix (head, beak, tail), facing +Z; wings are separate to flap. */
    public static final Mesh BIRD_BODY = Mesh.builder()
            .box(-0.25f, -0.22f, -0.55f, 0.25f, 0.22f, 0.40f, W)
            .box(-0.17f, 0.0f, 0.35f, 0.17f, 0.32f, 0.70f, LIGHT)                    // head
            .push().translate(0, 0.12f, 0.70f).rotateX(90).cone(4, 0.08f, 0.3f, 0xFFF0A0).pop() // beak
            .push().translate(0, 0.32f, 0.5f).rotateX(-35).cone(4, 0.07f, 0.45f, LIGHT).pop()  // crest
            .push().translate(0, 0, -0.5f).rotateX(-100).cone(5, 0.25f, 1.3f, W).pop()        // tail
            .push().translate(-0.15f, 0.05f, -0.55f).rotateX(-115).rotateZ(15).cone(4, 0.1f, 1.1f, LIGHT).pop()
            .push().translate(0.15f, 0.05f, -0.55f).rotateX(-115).rotateZ(-15).cone(4, 0.1f, 1.1f, LIGHT).pop()
            .build();

    /** Wing extending along +X from the origin (mirror with scale -1 on X for the other side). */
    public static final Mesh WING = buildWing(0xFFFFFF);

    private static Mesh buildWing(int color) {
        Mesh.Builder b = Mesh.builder();
        b.box(0, -0.05f, -0.25f, 0.6f, 0.05f, 0.25f, color);
        for (int i = 0; i < 6; i++) {
            float x = 0.45f + i * 0.22f;
            float len = 0.55f + i * 0.08f - Math.max(0, i - 3) * 0.12f;
            b.push().translate(x, 0, 0.15f).rotateY(-8 - i * 6).box(-0.09f, -0.03f, -len, 0.09f, 0.03f, 0.05f, Mesh.lighten(color, 0.1f)).pop();
        }
        return b.build();
    }

    /**
     * Feathered wing seen from behind (Pegasus, Phoenix opening their wings on the back): in the XY plane, the arm
     * rises from the origin outwards along +X and the long feathers hang down, the outer ones the longest.
     */
    public static final Mesh WING_BACK = buildBackWing();

    private static Mesh buildBackWing() {
        Mesh.Builder b = Mesh.builder();
        // the arm: three bones curving up and out
        float[][] bones = {{0, 0, 0.55f, 0.35f}, {0.55f, 0.35f, 1.25f, 0.6f}, {1.25f, 0.6f, 1.95f, 0.5f}};
        for (float[] bone : bones) {
            float dx = bone[2] - bone[0], dy = bone[3] - bone[1];
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float ang = (float) Math.toDegrees(Math.atan2(dy, dx));
            b.push().translate(bone[0], bone[1], 0).rotateZ(ang).box(0, -0.09f, -0.05f, len, 0.09f, 0.05f, W).pop();
        }
        // covert feathers (short, two rows) and primaries (long, outer)
        for (int i = 0; i < 9; i++) {
            float t = i / 8f;
            float x = 0.15f + t * 1.75f;
            float y = 0.3f + (float) Math.sin(t * Math.PI * 0.85) * 0.3f;
            float len = 0.55f + t * 1.15f;
            float tilt = -8 - t * 26;
            b.push().translate(x, y, 0.01f).rotateZ(tilt).box(-0.09f, -len, -0.025f, 0.09f, 0, 0.025f, W).pop();
            b.push().translate(x, y, 0.01f).rotateZ(tilt).translate(0, -len, 0).rotateZ(180).cone(4, 0.09f, 0.22f, LIGHT).pop();
            if (i < 7) {
                b.push().translate(x + 0.08f, y + 0.02f, -0.02f).rotateZ(tilt + 4).box(-0.08f, -len * 0.45f, -0.02f, 0.08f, 0, 0.02f, LIGHT).pop();
            }
        }
        return b.build();
    }

    /** Thin ring of light, radius 1 in the XY plane (shockwaves, craters, bursts). */
    public static final Mesh RING_THIN = Mesh.builder().ring(1.0f, 1.0f, 0.045f, 32, W).build();

    /** Streak of a meteor of light, along +Z (tail at -Z, point at +Z), about 1.8 long. */
    public static final Mesh STREAK = Mesh.builder().push().rotateX(90).translate(0, -1.3f, 0).crystal(5, 0.035f, 1.3f, 0.5f, false, W).pop()
            .push().rotateX(90).translate(0, 0.0f, 0).crystal(5, 0.08f, 0.0f, 0.3f, true, W).pop().build();

    /** One feather of light along +Z (quill at -Z), lying in the XZ plane. */
    public static final Mesh FEATHER = Mesh.builder()
            .box(-0.015f, -0.015f, -0.42f, 0.015f, 0.015f, 0.34f, LIGHT)
            .box(-0.13f, -0.01f, -0.18f, 0.13f, 0.01f, 0.26f, W)
            .box(-0.08f, -0.01f, 0.26f, 0.08f, 0.01f, 0.38f, W)
            .box(-0.09f, -0.01f, -0.3f, 0.09f, 0.01f, -0.18f, W)
            .build();

    /** Winged horse of light (Pegasus spirit), facing +Z, about 2 blocks long; wings separate. */
    public static final Mesh HORSE = Mesh.builder()
            .box(-0.35f, 0.9f, -0.8f, 0.35f, 1.45f, 0.6f, W)                           // body
            .push().translate(0, 1.35f, 0.55f).rotateX(-35).box(-0.18f, 0, -0.18f, 0.18f, 0.75f, 0.18f, W).pop() // neck
            .push().translate(0, 1.95f, 0.95f).rotateX(55).box(-0.16f, -0.15f, -0.2f, 0.16f, 0.15f, 0.45f, LIGHT).pop() // head
            .box(-0.06f, 1.95f, 0.75f, 0.06f, 2.2f, 1.0f, LIGHT)                       // mane
            .box(-0.32f, 0, 0.3f, -0.14f, 0.95f, 0.48f, W)                             // legs
            .box(0.14f, 0, 0.3f, 0.32f, 0.95f, 0.48f, W)
            .box(-0.32f, 0, -0.7f, -0.14f, 0.95f, -0.52f, W)
            .box(0.14f, 0, -0.7f, 0.32f, 0.95f, -0.52f, W)
            .push().translate(0, 1.35f, -0.8f).rotateX(-150).box(-0.08f, 0, -0.08f, 0.08f, 0.8f, 0.08f, LIGHT).pop() // tail
            .build();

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

    /**
     * A blocky tongue of fire along +Y, like Minecraft fire in 3D: a wide dark-red base, orange in the middle, yellow
     * licks at the top, a little off-center so it does not look like a pyramid (draw with a white tint).
     */
    public static final Mesh FIRE = buildFire();

    private static Mesh buildFire() {
        Mesh.Builder b = Mesh.builder();
        float c = 0.09f; // half size of one block of flame
        int[] colors = {0xD8200A, 0xFF4A10, 0xFF7A1A, 0xFFA22A, 0xFFD040, 0xFFF0A0};
        // {x, z, level} of each block; levels go up by 1.6 c
        float[][] cells = {
                {0, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {1, 1, 0}, {-1, -1, 0},
                {0, 0, 1}, {1, 0, 1}, {-1, 0, 1}, {0, 1, 1}, {0, -1, 1}, {-1, 1, 1},
                {0, 0, 2}, {0.5f, 0, 2}, {-0.5f, 0.5f, 2}, {0, -0.6f, 2},
                {0.2f, 0, 3}, {-0.5f, 0.3f, 3},
                {0.3f, 0.1f, 4}, {-0.6f, 0.4f, 4.3f},
                {0.4f, 0.1f, 5},
        };
        for (float[] cell : cells) {
            float x = cell[0] * c * 1.6f, z = cell[1] * c * 1.6f, y = cell[2] * c * 1.6f;
            float shrink = 1 - cell[2] * 0.11f;
            int color = colors[Math.min(colors.length - 1, Math.round(cell[2]))];
            b.cube(x, y + c, z, c * shrink, c * 1.1f, c * shrink, color);
        }
        return b.build();
    }

    /** Big golden fist seen from above, punching down (-Y): Titan's Nova. */
    public static final Mesh GIANT_FIST = Mesh.builder().rotateX(90).box(-0.28f, -0.22f, -0.30f, 0.28f, 0.22f, 0.10f, W)
            .box(-0.30f, -0.16f, 0.10f, 0.30f, 0.20f, 0.30f, LIGHT)
            .box(-0.30f, 0.06f, 0.10f, 0.30f, 0.22f, 0.34f, W)
            .box(-0.36f, -0.20f, -0.05f, -0.24f, 0.02f, 0.24f, LIGHT)
            .box(-0.20f, -0.18f, -0.70f, 0.20f, 0.16f, -0.30f, 0xFFF2C0)
            .build();
// ------------------------------------------------------------------ Cancer, Leo, Virgo

    /** A face of the dead (Cancer): pale head with empty eyes and an open mouth, a wisp tail below. Faces +Z. */
    public static final Mesh SOUL_FACE = Mesh.builder()
            .box(-0.25f, -0.28f, -0.2f, 0.25f, 0.26f, 0.2f, W)
            .box(-0.18f, -0.02f, 0.2f, -0.05f, 0.11f, 0.23f, 0x0A1412)
            .box(0.05f, -0.02f, 0.2f, 0.18f, 0.11f, 0.23f, 0x0A1412)
            .box(-0.08f, -0.22f, 0.2f, 0.08f, -0.08f, 0.23f, 0x0A1412)
            .push().translate(0, -0.28f, 0).rotateX(180).cone(6, 0.2f, 0.55f, LIGHT).pop()
            .build();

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
    public static final Mesh LION_HEAD = Mesh.builder()
            .ring(0.55f, 0.55f, 0.22f, 14, LIGHT)
            .box(-0.3f, -0.3f, -0.15f, 0.3f, 0.3f, 0.35f, W)
            .box(-0.17f, -0.25f, 0.35f, 0.17f, -0.02f, 0.58f, LIGHT)
            .box(-0.2f, 0.12f, 0.35f, -0.08f, 0.2f, 0.37f, 0x402000)
            .box(0.08f, 0.12f, 0.35f, 0.2f, 0.2f, 0.37f, 0x402000)
            .box(-0.32f, 0.3f, -0.05f, -0.18f, 0.45f, 0.1f, W)
            .box(0.18f, 0.3f, -0.05f, 0.32f, 0.45f, 0.1f, W)
            .push().translate(0, -0.25f, 0.5f).rotateX(-70).cone(5, 0.03f, 0.12f, 0xFFFFFF).pop()
            .build();

    /** The lotus of Shaka: eight petals opening around +Y. */
    public static final Mesh LOTUS = buildLotus();

    /** The wheel of heaven (Tenbu Horin): a ring with eight spokes, lying on XZ... built facing +Z. */
    public static final Mesh WHEEL = buildWheel();

    private static Mesh buildLotus() {
        Mesh.Builder b = Mesh.builder();
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < 8; i++) {
                b.push().rotateY(i * 45 + layer * 22.5f).rotateX(layer == 0 ? 62 : 38)
                        .crystal(4, 0.16f, 0.15f, 0.6f, false, layer == 0 ? LIGHT : W).pop();
            }
        }
        return b.sphere(0.14f, 2, 0xFFF2C0).build();
    }

    private static Mesh buildWheel() {
        Mesh.Builder b = Mesh.builder().ring(1.0f, 1.0f, 0.08f, 24, W).ring(0.2f, 0.2f, 0.08f, 10, LIGHT);
        for (int i = 0; i < 8; i++) {
            b.push().rotateZ(i * 45).box(-0.03f, 0.2f, -0.03f, 0.03f, 1.0f, 0.03f, LIGHT).pop();
        }
        return b.build();
    }

    // ------------------------------------------------------------------ Libra, Scorpio, Sagittarius

    /** Straight sword of Libra along +Z (guard at 0). */
    public static final Mesh SWORD = Mesh.builder()
            .box(-0.05f, -0.02f, 0.05f, 0.05f, 0.02f, 1.5f, W)
            .push().translate(0, 0, 1.5f).rotateX(90).cone(4, 0.05f, 0.2f, W).pop()
            .box(-0.22f, -0.04f, -0.02f, 0.22f, 0.04f, 0.06f, LIGHT)
            .box(-0.04f, -0.04f, -0.4f, 0.04f, 0.04f, -0.02f, 0x806020)
            .build();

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
    public static final Mesh TRIDENT = Mesh.builder()
            .box(-0.03f, -0.03f, -1.0f, 0.03f, 0.03f, 1.0f, LIGHT)
            .box(-0.25f, -0.03f, 0.95f, 0.25f, 0.03f, 1.02f, W)
            .push().translate(0, 0, 1.0f).rotateX(90).cone(4, 0.05f, 0.45f, W).pop()
            .push().translate(-0.24f, 0, 1.0f).rotateX(90).cone(4, 0.04f, 0.3f, W).pop()
            .push().translate(0.24f, 0, 1.0f).rotateX(90).cone(4, 0.04f, 0.3f, W).pop()
            .build();

    /** One section of the three-section staff (+Y). */
    public static final Mesh STAFF = Mesh.builder().box(-0.04f, -0.7f, -0.04f, 0.04f, 0.7f, 0.04f, W)
            .box(-0.06f, 0.6f, -0.06f, 0.06f, 0.7f, 0.06f, LIGHT).box(-0.06f, -0.7f, -0.06f, 0.06f, -0.6f, 0.06f, LIGHT).build();

    /** Golden arrow of Sagittarius along +Z. */
    public static final Mesh ARROW = Mesh.builder()
            .box(-0.03f, -0.03f, -0.9f, 0.03f, 0.03f, 0.8f, W)
            .push().translate(0, 0, 0.8f).rotateX(90).cone(4, 0.09f, 0.35f, LIGHT).pop()
            .box(-0.12f, -0.01f, -0.95f, 0.12f, 0.01f, -0.6f, LIGHT)
            .box(-0.01f, -0.12f, -0.95f, 0.01f, 0.12f, -0.6f, LIGHT)
            .build();

    /** Scarlet needle of Scorpio: a thin red sting along +Z. */
    public static final Mesh NEEDLE = Mesh.builder().push().rotateX(90).cone(5, 0.05f, 0.7f, W).pop().build();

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
}
