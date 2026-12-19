package com.cosmocraft.client.fx3d;

import org.joml.Vector3f;

/** Curved, folded surfaces baked once in local space. Each section is x, y, z, half-width, ridge depth. */
final class CosmoForms {
    private static final int WHITE = 0xFFFFFF;
    private CosmoForms() {}

    private static Vector3f point(float[] p, float side) {
        return new Vector3f(p[0] + side * p[3], p[1], p[2] + (1 - Math.abs(side)) * p[4]);
    }

    private static void fold(Mesh.Builder b, int left, int right, float[]... path) {
        for (int i = 1; i < path.length; i++) {
            float[] a = path[i - 1], c = path[i];
            b.quad(point(a, -1), point(a, 0), point(c, 0), point(c, -1), left);
            b.quad(point(a, 0), point(a, 1), point(c, 1), point(c, 0), right);
        }
    }

    private static float[] p(float x, float y, float z, float radius, float ridge) {
        return new float[]{x, y, z, radius, ridge};
    }

    // Broad strokes with a split highlight. Use the same spine for the two luminous margins.
    private static void silk(Mesh.Builder b, boolean rim, float[]... path) {
        silk(b, rim, 0xFFBA68, 0xFFF0AD, path);
    }

    private static void silk(Mesh.Builder b, boolean rim, int shade, int light, float[]... path) {
        if (!rim) {
            fold(b, shade, light, path);
            return;
        }
        for (int i = 1; i < path.length; i++) {
            for (int side : new int[]{-1, 1}) {
                Vector3f a = point(path[i - 1], side), c = point(path[i], side);
                Vector3f n = new Vector3f(c.y-a.y, a.x-c.x, 0).normalize(0.010f);
                b.quad(new Vector3f(a).sub(n), new Vector3f(a).add(n), new Vector3f(c).add(n), new Vector3f(c).sub(n), WHITE);
            }
        }
    }

    static Mesh palm(boolean rim) {
        Mesh.Builder b = Mesh.builder();
        silk(b, rim, p(0, -.84f, 0, .20f, .04f), p(.02f, -.51f, 0, .29f, .08f), p(.01f, -.34f, 0, .37f, .09f),
                p(0, -.08f, 0, .42f, .12f), p(0, .23f, 0, .43f, .09f), p(-.01f, .38f, 0, .394f, .05f));
        float[] heights = {.69f, .78f, .705f, .54f, .60f};
        for (int i = 0; i < 5; i++) {
            boolean thumb = i == 4;
            float h = heights[i], w = thumb ? .107f : i == 3 ? .081f : .094f;
            b.push().translate(thumb ? -.32f : -.315f+i * .207f, thumb ? -.26f : .352f, 0)
                    .rotateZ(thumb ? 49 : 9-i * 6);
            silk(b, rim, p(0, 0, 0, w * 1.15f, .05f), p(0, h * .35f, .015f, w, .075f), p(.012f, h * .68f, .04f, w * .85f, .06f),
                    p(.025f, h-.055f, .075f, w * .72f, .044f), p(.027f, h-.012f, .09f, w * .45f, .02f), p(.028f, h, .1f, 0, 0));
            b.pop();
        }
        if (rim) {
            b.push().translate(0, -.045f, -.02f).ring(.166f, .166f, .012f, 32, WHITE);
            for (int i = 0; i < 8; i++) {
                b.rotateZ(45);
                fold(b, WHITE, 0xFFC975, p(0, .03f, 0, 0, 0), p(0, .096f, 0, .026f, .01f), p(0, .137f, 0, 0, 0));
            }
            b.pop();
        }
        return b.build();
    }

    // A double corolla. Empty centre preserves the target silhouette.
    static Mesh halo() {
        Mesh.Builder b = Mesh.builder().ring(.77f, .77f, .009f, 64, WHITE).ring(.82f, .82f, .016f, 64, 0xFFC070);
        for (int i = 0; i < 16; i++) {
            b.rotateZ(22.5f);
            float tip = i % 2 == 0 ? 1.29f : 1.105f;
            for (int s : new int[]{-1, 1}) {
                fold(b, 0xFFA34A, WHITE, p(0, .81f, 0, 0, 0), p(s * .104f, .91f, 0, .012f, .01f),
                        p(s * .085f, 1.01f, .018f, .016f, .012f), p(0, tip, .06f, 0, 0));
            }
            fold(b, WHITE, 0xFFD270, p(0, .86f, 0, 0, 0), p(0, .941f, 0, .029f, .018f), p(0, tip-.05f, 0, 0, 0));
        }
        return b.build();
    }

    private static void plume(Mesh.Builder b, float length, float w, float bend, int shade) {
        fold(b, shade, WHITE, p(0, 0, 0, .28f * w, 0), p(.05f * bend, .22f * length, .035f, w, .052f),
                p(.26f * bend, .54f * length, .022f, .88f * w, .048f), p(.59f * bend, .8f * length, -.018f, .46f * w, .024f),
                p(bend, length, -.095f, 0, 0));
    }

    static Mesh wing(boolean back) {
        Mesh.Builder b = Mesh.builder();
        if (!back) b.rotateX(90);
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < 10; i++) {
                float t = i / 9f, arch = (float)Math.sin(t * 2.55);
                float length = (back ? .56f+.97f * arch : .48f+.48f * arch)*(layer == 0 ? 1 : .54f);
                b.push().translate(.05f+t * (back ? 1.64f : 1.31f), arch * (back ? .67f : .22f)+layer * .065f, layer * .079f)
                        .rotateZ(182 + 26 * t+layer * 9);
                plume(b, length, .16f, -.18f * t, layer == 0 ? 0xA4B3E5 : 0xE5F7FF);
                b.pop();
            }
        }
        b.push().rotateZ(-63);
        plume(b, back ? 1.97f : 1.46f, .174f, -.15f, 0xCBD8FA);
        return b.pop().build();
    }

    static Mesh feather() {
        Mesh.Builder b = Mesh.builder().translate(0, 0, -.4f).rotateX(90);
        plume(b, .83f, .124f, .103f, 0xBFCBE5);
        return b.build();
    }

    static Mesh lotus() {
        Mesh.Builder b = Mesh.builder();
        for (int i = 0; i < 16; i++) {
            b.push().rotateY(i * 45+(i >= 8 ? 22.5f : 0)).rotateX(i < 8 ? 71 : 39);
            fold(b, 0xFFBB73, 0xFFF8D5, p(0, 0, 0, .046f, 0), p(0, .24f, .056f, .14f, .05f),
                    p(0, .48f, .035f, .165f, .061f), p(0, .63f, -.04f, .088f, .042f), p(0, .78f, -.19f, 0, 0));
            b.pop();
        }
        return b.sphere(.115f, 2, 0xFFF8C4).build();
    }

    static Mesh fire() {
        Mesh.Builder b = Mesh.builder();
        for (int i = 0; i < 7; i++) {
            float h = i == 0 ? .94f : .46f+.19f * (i % 3);
            b.push().rotateY(i * 137.5f).translate(0, 0, i == 0 ? 0 : .126f).rotateX(i == 0 ? 0 : 10);
            fold(b, 0xED3711, 0xFF8725, p(0, 0, 0, .038f, 0), p(-.034f, h * .21f, 0, .146f, .09f),
                    p(.036f, h * .49f, 0, .092f, .068f), p(.08f, h * .67f, -.03f, .062f, .04f), p(-.036f, h, -.113f, 0, 0));
            fold(b, 0xFFB52A, 0xFFF4AB, p(0, 0, .03f, 0, 0), p(-.024f, h * .22f, .085f, .079f, .03f),
                    p(.048f, h * .44f, .064f, .031f, .016f), p(.063f, h * .63f, .028f, 0, 0));
            b.pop();
        }
        return b.build();
    }

    // Foreshortened gauntlet seen down the flight axis. A scalloped ridge separates
    // the four curled fingers even when the caster looks straight along the trail.
    static Mesh meteorFist(boolean rim) {
        Mesh.Builder b = Mesh.builder();
        silk(b, rim, 0x438BEE, 0xD6F9FF, p(0, -.33f, -.32f, .185f, .04f), p(0, -.21f, -.19f, .235f, .083f),
                p(0, -.11f, -.09f, .297f, .12f), p(0, .108f, .02f, .306f, .15f));
        for (int i = 0; i < 4; i++) {
            float height = .29f - .031f * (i - 1) * (i - 1);
            float x = (i - 1.5f) * .154f;
            silk(b, rim, 0x438BEE, 0xD6F9FF, p(x, -.046f, -.105f, .049f, .024f), p(x, .018f, -.144f, .071f, .04f),
                    p(x, height - .062f, .021f, .075f, .071f), p(x, height, .123f, .043f, .036f),
                    p(x, height - .022f, .24f, .045f, .023f), p(x, .012f, .304f, .065f, .02f));
        }
        b.push().translate(-.295f, -.115f, -.126f).rotateZ(-55);
        silk(b, rim, 0x438BEE, 0xD6F9FF, p(0, -.073f, 0, .052f, .021f), p(0, .037f, -.025f, .107f, .039f),
                p(.017f, .229f, -.083f, .07f, .04f), p(.022f, .271f, -.059f, .028f, .03f));
        return b.pop().build();
    }

    // A folded band with needle tips. The comet streams along -Z, the throw climbs around Y.
    static Mesh stream(boolean comet) {
        Mesh.Builder b = Mesh.builder();
        Vector3f[] previous = null;
        for (int i = 0; i <= 36; i++) {
            float t = i / 36f;
            float envelope = (float) Math.sin(t * Math.PI);
            double angle = t * Math.PI * (comet ? 1.18 : 2.35);
            float x = (float) Math.cos(angle), y = (float) Math.sin(angle);
            float r = comet ? .16f + .39f * (float) Math.sin(Math.sqrt(t) * Math.PI) : 1 + .09f * envelope;
            float width = (comet ? .095f : .13f) * envelope;
            Vector3f[] row = new Vector3f[3];
            for (int side = -1; side <= 1; side++) {
                float radius = r + (side == 0 ? width * .55f : 0);
                row[side + 1] = comet
                        ? new Vector3f(x * radius - side * y * width, y * radius + side * x * width, .43f - 4.86f * t)
                        : new Vector3f(x * radius, 3.12f * t + width * side, y * radius);
            }
            if (previous != null) {
                b.quad(previous[0], previous[1], row[1], row[0], 0x319AFF);
                b.quad(previous[1], previous[2], row[2], row[1], 0xC7FAFF);
            }
            previous = row;
        }
        return b.build();
    }

    static Mesh meteor() {
        Mesh.Builder b = Mesh.builder().rotateX(90);
        for (int i = 0; i < 3; i++) {
            b.rotateY(120);
            fold(b, 0x73B4FF, WHITE, p(.19f, -1.94f, .055f, 0, 0), p(.052f, -1.08f, .062f, .034f, .017f),
                    p(-.045f, -.39f, .075f, .056f, .039f), p(0, -.074f, .086f, .097f, .05f), p(0, .175f, 0, 0, 0));
        }
        return b.build();
    }

    // Join elliptical sections along +Z. Local axes follow the flight direction of each effect.
    private static void loft(Mesh.Builder b, int sides, int tint, float[]... sections) {
        Vector3f[] prev = null;
        for (float[] s : sections) {
            Vector3f[] ring = new Vector3f[sides];
            for (int i = 0; i < sides; i++) {
                double angle = 2 * Math.PI * i / sides;
                ring[i] = new Vector3f(s[0]+s[3] * (float)Math.cos(angle), s[1]+s[4] * (float)Math.sin(angle), s[2]);
            }
            if (prev != null) {
                for (int i = 0; i < sides; i++) {
                    int next = (i + 1)%sides;
                    b.quad(prev[i], prev[next], ring[next], ring[i], tint);
                }
            }
            prev = ring;
        }
    }

    static Mesh bird() {
        Mesh.Builder b = Mesh.builder();
        loft(b, 8, WHITE, p(0, -.04f, -.74f, .05f, .03f), p(0, 0, -.27f, .22f, .16f), p(0, 0, .13f, .27f, .24f),
                p(0, .08f, .35f, .15f, .18f), p(0, .22f, .49f, .156f, .159f), p(0, .21f, .68f, .115f, .105f), p(0, .18f, .72f, 0, 0));
        loft(b, 6, 0xFFF193, p(0, .21f, .61f, .11f, .075f), p(0, .18f, .79f, .075f, .054f), p(0, .076f, .93f, 0, 0));
        for (int s : new int[]{-1, 1}) {
            b.push().translate(s * .114f, .234f, .59f).rotateY(s * 60).rotateZ(s * 40);
            fold(b, 0x461539, 0xFFF1B3, p(0, -.07f, 0, 0, 0), p(0, 0, .02f, .032f, .01f), p(0, .113f, 0, 0, 0));
            b.pop();
        }
        for (int i = -2; i <= 2; i++) {
            b.push().translate(0, .292f, .52f).rotateZ(i * 13).rotateX(-56);
            plume(b, .62f-Math.abs(i)*.115f, .059f, .03f * i, 0xFFD174);
            b.pop().push().translate(0, -.01f, -.42f).rotateY(i * 9).rotateX(-98+i * i * 3);
            plume(b, 1.61f-Math.abs(i)*.32f, .127f, .057f * i, 0xFFC36B);
            b.pop();
        }
        return b.build();
    }

    static Mesh dragonScale() {
        Mesh.Builder b = Mesh.builder();
        loft(b, 8, WHITE, p(0, 0, -.38f, .135f, .12f), p(0, 0, .033f, .267f, .229f), p(0, 0, .36f, .19f, .17f));
        b.push().translate(0, .167f, .148f).rotateX(-55);
        plume(b, .56f, .085f, 0, 0x98EADB);
        return b.pop().build();
    }

    static Mesh beast(boolean lion) {
        Mesh.Builder b = Mesh.builder();
        loft(b, 10, WHITE, p(0, 0, -.42f, .06f, .05f), p(0, .06f, -.155f, .37f, .35f),
                p(0, .04f, .182f, .33f, .316f), p(0, -.09f, .39f, .208f, .145f), p(0, -.115f, .455f, 0, 0));
        float nose = lion ? .55f : .82f;
        loft(b, 8, 0xFFF2CB, p(0, -.018f, .25f, .209f, .155f), p(0, -.05f, nose-.094f, .22f, .128f), p(0, -.041f, nose, .108f, .069f));
        loft(b, 6, 0x623541, p(0, .008f, nose-.051f, .135f, .074f), p(0, -.029f, nose+.035f, 0, 0));
        loft(b, 7, 0xFFE5CB, p(0, -.144f, .15f, .2f, .12f), p(0, -.305f, nose-.136f, .164f, .064f), p(0, -.29f, nose-.048f, 0, 0));
        for (int s:new int[]{-1, 1}) {
            b.push().translate(.149f * s, .124f, .351f).rotateY(s * 32).rotateZ(-s * 58);
            fold(b, 0x47202C, 0x703130, p(0, -.098f, 0, 0, 0), p(0, 0, .033f, .061f, 0), p(0, .179f, 0, 0, 0));
            fold(b, WHITE, 0xFFF59B, p(0, -.061f, .03f, 0, 0), p(0, 0, .039f, .023f, 0), p(0, .109f, .03f, 0, 0));
            b.pop().push().translate(s * .143f, -.109f, nose-.108f).rotateZ(s * 174);
            b.cone(5, .048f, .174f, WHITE).pop();
            if (!lion) {
                b.push().translate(.192f * s, .257f, -.076f).rotateZ(-s * 26).rotateX(-53);
                plume(b, .902f, .088f, -.126f * s, 0xFFF9BA);
                b.translate(0, .32f, 0).rotateZ(s * 42).cone(5, .052f, .39f, WHITE).pop();
                b.push().translate(.153f * s, -.061f, .69f).rotateZ(-s * 79);
                fold(b, WHITE, 0xAFFFE8, p(0, 0, 0, .034f, 0), p(-s * .12f, .29f, .033f, .026f, .008f),
                        p(s * .065f, .604f, -.19f, .016f, 0), p(s * .14f, .82f, -.475f, 0, 0));
                b.pop();
            }
        }
        int count = lion ? 19 : 11;
        for (int i = 0; i < count; i++) {
            float angle = lion ? 360f * i / count : (i - 5)*24;
            b.push().rotateZ(angle).translate(0, .212f, .066f).rotateX(lion ? -29 : -52);
            plume(b, (lion ? .69f : .62f)-.137f * (i % 2), .148f, lion ? .168f : .032f, lion ? 0xF99439 : 0x80DBC9);
            b.pop();
        }
        return b.build();
    }

    static Mesh fist(boolean giant) {
        Mesh.Builder b = Mesh.builder();
        if (giant) b.rotateX(90);
        loft(b, 8, 0xCDD9FF, p(0, 0, -.70f, .169f, .127f), p(0, 0, -.33f, .221f, .173f),
                p(0, 0, -.073f, .321f, .245f), p(0, .046f, .173f, .30f, .185f), p(0, .04f, .249f, 0, 0));
        for (int i = 0; i < 4; i++) {
            float x = (i - 1.5f)*.146f, z = .36f-.028f * (i - 1)*(i - 1);
            loft(b, 6, WHITE, p(x, .12f, -.066f, .072f, .081f), p(x, .069f, z-.101f, .081f, .151f),
                    p(x, .02f, z, .061f, .096f), p(x, .012f, z+.012f, 0, 0));
        }
        loft(b, 7, 0xEAF4FF, p(-.194f, -.106f, -.181f, .061f, .052f), p(-.269f, -.092f, .105f, .09f, .119f),
                p(-.127f, -.123f, .233f, .136f, .083f), p(-.081f, -.118f, .274f, 0, 0));
        return b.build();
    }

    static Mesh arrow() {
        Mesh.Builder b = Mesh.builder();
        loft(b, 6, WHITE, p(0, 0, -.88f, .021f, .021f), p(0, 0, .75f, .035f, .035f), p(0, 0, 1.14f, 0, 0));
        for (int i = 0; i < 4; i++) {
            b.rotateZ(90).push().rotateX(90);
            fold(b, 0xFFB63F, WHITE, p(-.185f, .531f, 0, 0, 0), p(-.069f, .778f, 0, .083f, .029f), p(0, 1.14f, 0, 0, 0));
            fold(b, 0xFFBA41, WHITE, p(-.168f, -.98f, 0, 0, 0), p(-.066f, -.815f, 0, .075f, .018f), p(0, -.49f, 0, 0, 0));
            b.pop();
        }
        return b.build();
    }

    static Mesh star() {
        Mesh.Builder b = Mesh.builder();
        for (int i = 0; i < 3; i++) {
            b.push().rotateX(i == 1 ? 90 : 0).rotateY(i == 2 ? 90 : 0);
            for (int j = 0; j < 4; j++) {
                b.rotateZ(90);
                b.quad(new Vector3f(), new Vector3f(.5f, 0, 0), new Vector3f(.067f, .067f, 0), new Vector3f(0, .5f, 0), WHITE);
            }
            b.pop();
        }
        return b.build();
    }

    static Mesh snow() {
        Mesh.Builder b = Mesh.builder().ring(.225f, .225f, .031f, 6, WHITE);
        for (int i = 0; i < 6; i++) {
            b.rotateZ(60);
            fold(b, 0x9ADCFF, WHITE, p(0, 0, 0, 0, 0), p(0, .38f, 0, .052f, .03f), p(0, .91f, 0, 0, 0));
            for (int side : new int[]{-1, 1}) {
                fold(b, WHITE, 0x8AB9FF, p(0, .364f, 0, .049f, 0), p(.213f * side, .632f, 0, .017f, .023f), p(.218f * side, .706f, 0, 0, 0));
                fold(b, WHITE, 0x9ADCFF, p(0, .546f, 0, .039f, 0), p(.13f * side, .747f, .01f, 0, 0));
            }
        }
        return b.build();
    }

    static Mesh sword() {
        Mesh.Builder b = Mesh.builder().rotateX(90);
        fold(b, 0xFFB464, WHITE, p(0, 0, 0, .066f, .025f), p(0, .179f, 0, .085f, .038f),
                p(0, 1.383f, 0, .052f, .028f), p(0, 1.73f, 0, 0, 0));
        fold(b, WHITE, 0xFFF59A, p(0, .107f, 0, .025f, .041f), p(0, .231f, 0, .037f, .049f), p(0, 1.45f, 0, 0, 0));
        for (int s : new int[]{-1, 1}) {
            b.push().rotateZ(69 * s);
            fold(b, 0xFFAC44, WHITE, p(0, 0, 0, .073f, .046f), p(.034f * s, .17f, 0, .047f, .057f), p(-.068f * s, .307f, 0, 0, 0));
            b.pop();
        }
        b.push().rotateX(-90);
        loft(b, 8, 0x946234, p(0, 0, -.428f, 0, 0), p(0, 0, -.355f, .058f, .058f), p(0, 0, -.296f, .035f, .035f), p(0, 0, 0, .042f, .042f));
        return b.pop().build();
    }

    static Mesh wheel() {
        Mesh.Builder b = Mesh.builder().ring(1, 1, .038f, 64, WHITE).ring(.93f, .93f, .012f, 64, 0xFFD367).ring(.21f, .21f, .028f, 32, WHITE);
        for (int i = 0; i < 8; i++) {
            b.rotateZ(45);
            fold(b, WHITE, 0xFFB542, p(0, .13f, 0, 0, 0), p(0, .354f, 0, .075f, .03f), p(0, .585f, 0, .015f, .01f),
                    p(0, .87f, 0, .053f, .014f), p(0, 1.09f, 0, 0, 0));
            for (int s:new int[]{-1, 1}) {
                fold(b, 0xFFBA54, WHITE, p(0, .338f, 0, 0, 0), p(s * .13f, .537f, 0, .019f, .015f),
                        p(s * .131f, .646f, 0, .016f, .017f), p(0, .901f, 0, 0, 0));
            }
        }
        return b.build();
    }

    static Mesh spirit(boolean mask) {
        Mesh.Builder b = Mesh.builder();
        if (!mask) b.translate(0, 1.566f, 0);
        loft(b, 8, WHITE, p(0, .031f, -.219f, 0, 0), p(0, .046f, -.043f, .226f, .265f),
                p(0, 0, .138f, .188f, .232f), p(0, -.073f, .231f, .085f, .13f), p(0, -.085f, .25f, 0, 0));
        for (int s:new int[]{-1, 1}) {
            b.push().translate(s * .091f, .018f, .209f).rotateY(s * 29).rotateZ(-s * 58);
            fold(b, 0x110D28, 0x170F38, p(0, -.065f, .01f, 0, 0), p(0, .011f, .014f, .048f, .027f), p(0, .109f, 0, 0, 0));
            b.pop();
        }
        if (mask) {
            loft(b, 6, 0x181630, p(0, -.127f, .23f, .06f, .09f), p(0, -.14f, .254f, .043f, .076f));
            b.rotateZ(180);
            plume(b, .92f, .154f, .184f, 0x91CBEE);
        } else {
            b.translate(0, -.16f, 0).rotateZ(180);
            fold(b, 0xCCA7FB, WHITE, p(0, 0, 0, .11f, .13f), p(0, .122f, 0, .326f, .204f),
                    p(0, .54f, 0, .169f, .154f), p(.077f, .91f, -.055f, .219f, .086f), p(-.009f, 1.18f, -.164f, .104f, .04f), p(-.157f, 1.42f, -.39f, 0, 0));
            for (int s:new int[]{-1, 1}) {
                b.push().translate(s * .205f, .091f, 0).rotateZ(-s * 28).rotateX(-25);
                plume(b, .914f, .122f, -s * .182f, 0xDBB5EF);
                b.pop();
            }
        }
        return b.build();
    }

    // Equine pose in local space: +Z is forward, Y is height. Sections run down
    // from the shoulder or hip. The whole spirit pitches up as a single unit.
    private static void horseLeg(Mesh.Builder b, int side, boolean front) {
        boolean leading = side > 0;
        b.push().translate(side * .219f, 1.22f, front ? .49f : -.53f).rotateX(90);
        float ankle, drop;
        if (front) {
            // Elbow behind the chest, carpus lifted forward, cannon folded under it.
            float knee = leading ? .63f : .39f;
            float bend = leading ? .43f : .59f;
            ankle = leading ? .41f : .09f;
            drop = leading ? .81f : .95f;
            loft(b, 9, WHITE, p(0, .02f, -.16f, .085f, .13f), p(0, .035f, .06f, .173f, .217f),
                    p(0, -.025f, .29f, .125f, .166f), p(0, knee * .5f, bend - .055f, .103f, .134f),
                    p(0, knee, bend, .094f, .115f), p(0, knee - .025f, bend + .094f, .073f, .081f),
                    p(0, ankle, drop - .043f, .049f, .058f), p(0, ankle, drop, .067f, .078f));
        } else {
            // Broad thigh, forward stifle, projecting hock and a long rear cannon.
            float hock = leading ? -.51f : -.28f;
            ankle = leading ? -.78f : -.32f;
            drop = leading ? 1.18f : 1.31f;
            loft(b, 10, WHITE, p(0, -.04f, -.29f, .069f, .094f), p(0, -.06f, -.103f, .164f, .241f),
                    p(0, -.04f, .126f, .197f, .302f), p(0, .092f, .37f, .149f, .211f),
                    p(0, hock * .37f, .566f, .103f, .158f), p(0, hock, .742f, .089f, .115f),
                    p(0, hock - .009f, .835f, .061f, .07f), p(0, ankle, drop - .061f, .05f, .059f),
                    p(0, ankle, drop, .069f, .076f));
        }
        float toe = ankle + (front ? .045f : .09f);
        loft(b, 8, 0xBCE9FF, p(0, ankle, drop, .068f, .078f), p(0, toe, drop + .104f, .056f, .061f));
        loft(b, 8, 0x609BE3, p(0, toe, drop + .092f, .065f, .079f),
                p(0, toe + .025f, drop + .193f, .086f, .115f), p(0, toe + .025f, drop + .194f, 0, 0));
        b.pop();
    }

    // Each feather has a curved shaft and two tapered vanes, swept behind the shoulder.
    private static void horseWing(Mesh.Builder b, int side) {
        Vector3f root = new Vector3f(side * .234f, 1.33f, .304f);
        Vector3f elbow = new Vector3f(side * .52f, 1.78f, .066f);
        Vector3f wrist = new Vector3f(side * .87f, 2.25f, -.135f);
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < 10; i++) {
                float t = i / 9f;
                Vector3f base = t < .5f ? new Vector3f(root).lerp(elbow, t * 2)
                        : new Vector3f(elbow).lerp(wrist, 2 * t - 1);
                Vector3f tip = new Vector3f(side * (.58f + 1.15f * t),
                        1.82f + t * (side > 0 ? 1.48f : 1.85f), -.82f - 1.01f * t);
                if (layer == 1) {
                    tip.lerp(base, .52f);
                    base.x += side * .054f;
                    tip.x += side * .085f;
                }
                Vector3f[] prev = null;
                for (int k = 0; k <= 7; k++) {
                    float u = k / 7f;
                    float curve = (float) Math.sin(u * Math.PI);
                    Vector3f spine = new Vector3f(base).lerp(tip, u);
                    spine.y -= (.11f + .096f * t) * curve;
                    float width = (.064f * (1 - u) + .098f * curve) * (layer == 0 ? 1 : .79f);
                    Vector3f[] row = {new Vector3f(spine).add(0, -width, -.35f * width),
                            new Vector3f(spine).add(side * width * .45f, 0, 0),
                            new Vector3f(spine).add(0, width, width * .35f)};
                    if (prev != null) {
                        b.quad(prev[0], prev[1], row[1], row[0], layer == 0 ? 0x498AD9 : 0x83C7FA);
                        b.quad(prev[1], prev[2], row[2], row[1], layer == 0 ? 0xBBE6FF : WHITE);
                    }
                    prev = row;
                }
            }
        }
    }

    static Mesh charge(boolean bull) {
        Mesh.Builder b = Mesh.builder();
        float girth = bull ? .519f : .346f;
        loft(b, 10, WHITE, p(0, 1.17f, -.903f, .069f, .127f), p(0, 1.166f, -.581f, girth, .366f),
                p(0, 1.135f, -.124f, girth * .865f, girth), p(0, 1.14f, .413f, girth * 1.116f, girth * 1.115f), p(0, 1.16f, .776f, .194f, .236f));
        if (bull) {
            loft(b, 9, 0xFFE4B5, p(0, 1.208f, .562f, .227f, .236f), p(0, 1.105f, .986f, .382f, .341f),
                    p(0, .944f, 1.31f, .201f, .179f), p(0, .902f, 1.425f, .161f, .116f), p(0, .89f, 1.452f, 0, 0));
        } else {
            loft(b, 8, WHITE, p(0, 1.297f, .193f, .256f, .178f), p(0, 1.495f, .512f, .219f, .372f),
                    p(0, 1.816f, .753f, .173f, .235f), p(0, 1.843f, .963f, .164f, .174f), p(0, 1.593f, 1.33f, .107f, .104f), p(0, 1.574f, 1.409f, 0, 0));
            for (int i = 0; i < 5; i++) {
                b.push().translate(0, 1.96f-i * .093f, .785f-i * .093f).rotateX(-78-i * 5);
                plume(b, .661f, .097f, .068f, 0xABCFFF);
                b.pop();
            }
        }
        for (int s:new int[]{-1, 1}) {
            if (bull) {
                b.push().translate(s * .222f, 1.272f, 1.04f).rotateZ(-s * 66);
                fold(b, WHITE, 0xFFBE69, p(0, 0, 0, .119f, .116f), p(0, .281f, .086f, .084f, .101f),
                        p(-s * .095f, .496f, .175f, .064f, .07f), p(-s * .386f, .515f, .382f, 0, 0));
                b.pop();
            } else {
                b.push().translate(s * .092f, 1.959f, .881f).rotateZ(-s * 16).cone(5, .062f, .237f, WHITE).pop();
            }
            b.push().translate(s * (bull ? .226f : .137f), bull ? 1.16f : 1.856f, bull ? 1.21f : 1.002f).rotateY(52 * s).rotateZ(-61 * s);
            fold(b, 0x33152D, 0x441D21, p(0, -.062f, 0, 0, 0), p(0, 0, .019f, .035f, 0), p(0, .105f, .02f, 0, 0));
            b.pop();
            if (!bull) {
                horseLeg(b, s, true);
                horseLeg(b, s, false);
                horseWing(b, s);
            } else for (int end:new int[]{-1, 1}) {
                // Uneven strides: the near knee folds up while the far leg reaches.
                float stride = end * s * .23f;
                b.push().translate(s * girth * .674f, 1.162f, end * .518f).rotateX(90);
                loft(b, 6, WHITE, p(0, 0, 0, .172f, .216f), p(0, end * .106f, .319f, .138f, .16f),
                        p(0, end * .27f+stride, .648f, .082f, .102f), p(0, end * .16f+stride, .926f, .061f, .061f),
                        p(0, end * .228f+stride, 1.068f+stride * .357f, .093f, .118f), p(0, end * .228f+stride, 1.09f+stride * .357f, 0, 0));
                b.pop();
            }
            b.push().translate(0, 1.319f, -.684f).rotateX(-122 + 8 * s);
            plume(b, bull ? .744f : 1.168f, bull ? .061f : .145f, .162f * s, 0xC7DAFF);
            b.pop();
        }
        return b.build();
    }

    static Mesh trident() {
        Mesh.Builder b = Mesh.builder();
        loft(b, 8, 0xFFDE91, p(0, 0, -1, .049f, .049f), p(0, 0, -.82f, .026f, .026f),
                p(0, 0, .68f, .031f, .031f), p(0, 0, .79f, .078f, .078f), p(0, 0, 1.41f, 0, 0));
        b.rotateX(90);
        for (int s : new int[]{-1, 1}) {
            fold(b, 0xFFB23E, WHITE, p(0, .702f, 0, .041f, 0), p(s * .188f, .822f, 0, .064f, .039f),
                    p(s * .24f, .937f, 0, .031f, .026f), p(s * .258f, 1.104f, 0, .055f, .032f), p(s * .224f, 1.338f, 0, 0, 0));
        }
        fold(b, WHITE, 0xFFAB34, p(0, .887f, 0, 0, 0), p(0, 1.125f, 0, .077f, .046f), p(0, 1.47f, 0, 0, 0));
        return b.build();
    }

    static Mesh staff() {
        Mesh.Builder b = Mesh.builder().rotateX(-90);
        loft(b, 8, WHITE, p(0, 0, -.641f, .041f, .041f), p(0, 0, .641f, .041f, .041f));
        for (int s : new int[]{-1, 1}) {
            loft(b, 8, 0xFFBC53, p(0, 0, s * .538f, .043f, .043f), p(0, 0, s * .574f, .066f, .066f),
                    p(0, 0, s * .615f, .053f, .053f), p(0, 0, s * .672f, .071f, .071f), p(0, 0, s * .712f, 0, 0));
        }
        return b.build();
    }

    static Mesh needle() {
        Mesh.Builder b = Mesh.builder();
        loft(b, 6, WHITE, p(0, 0, -.06f, 0, 0), p(0, 0, .071f, .055f, .055f), p(0, 0, .711f, 0, 0));
        b.rotateX(90);
        for (int i = 0; i < 3; i++) {
            b.rotateY(120);
            fold(b, 0xFF6677, WHITE, p(-.125f, -.107f, 0, 0, 0), p(-.068f, .039f, 0, .029f, .018f),
                    p(-.054f, .104f, 0, .024f, .018f), p(0, .223f, 0, 0, 0));
        }
        return b.build();
    }
}
