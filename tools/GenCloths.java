import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * Generates the per-armor GeckoLib models of the Gold cloths (geo/armor/<id>.geo.json) with their detailed textures
 * (textures/armor/<id>_hd.png, 4x the pixels of a normal model, with bevels, engravings and the zodiac sign in
 * relief) and the long hair textures of the Gold Saints. Run after GenAssets: java tools/GenCloths.java
 */
public class GenCloths {
    static final Path ASSETS = Path.of("src/main/resources/assets/cosmocraft");
    /** Texture size in model units and pixels per unit. */
    static final int TEX = 128, S = 4;
    /** Sign of the X rotations in the geo files as GeckoLib draws them. */
    static final double ROT_X_SIGN = 1, ROT_Z_SIGN = -1;

    record Cube(String bone, double ox, double oy, double oz, int sx, int sy, int sz, double inflate, String part,
                double px, double py, double pz, double rx, double ry, double rz) {}

    record Palette(int metal, int trim, int gem, int spike) {}

    static final class Model {
        final String id;
        final Palette palette;
        final String[] symbol;
        final List<Cube> cubes = new ArrayList<>();

        Model(String id, Palette palette, String[] symbol) {
            this.id = id;
            this.palette = palette;
            this.symbol = symbol;
        }

        Model box(String bone, double ox, double oy, double oz, int sx, int sy, int sz, double inflate, String part) {
            cubes.add(new Cube(bone, ox, oy, oz, sx, sy, sz, inflate, part, 0, 0, 0, 0, 0, 0));
            return this;
        }

        /** A cube rotated around its own center. */
        Model rot(String bone, double ox, double oy, double oz, int sx, int sy, int sz, double inflate, String part, double rx, double ry, double rz) {
            cubes.add(new Cube(bone, ox, oy, oz, sx, sy, sz, inflate, part, ox + sx / 2.0, oy + sy / 2.0, oz + sz / 2.0, rx, ry, rz));
            return this;
        }

        /** A box mirrored on the other side (x -> -x), for the left/right pieces. */
        Model pair(String rightBone, String leftBone, double ox, double oy, double oz, int sx, int sy, int sz, double inflate, String part) {
            box(rightBone, ox, oy, oz, sx, sy, sz, inflate, part);
            box(leftBone, -ox - sx, oy, oz, sx, sy, sz, inflate, part);
            return this;
        }

        Model pairRot(String rightBone, String leftBone, double ox, double oy, double oz, int sx, int sy, int sz, double inflate, String part,
                double rx, double ry, double rz) {
            rot(rightBone, ox, oy, oz, sx, sy, sz, inflate, part, rx, ry, rz);
            rot(leftBone, -ox - sx, oy, oz, sx, sy, sz, inflate, part, rx, -ry, -rz);
            return this;
        }

        /**
         * A curved horn made of segments joined end to end. plane XY: seen from the front (angle 0 = +X, 90 = up);
         * plane YZ: seen from the side (angle 0 = +Z, 90 = up). Each step: turn (degrees), length, thickness.
         */
        Model chain(String bone, boolean side, double x, double y, double z, double angle, double[][] steps, String part) {
            for (double[] st : steps) {
                angle += st[0];
                int len = (int) st[1], th = (int) st[2];
                double a = Math.toRadians(angle);
                double dx = side ? 0 : Math.cos(a), dy = Math.sin(a), dz = side ? Math.cos(a) : 0;
                double mx = x + dx * len / 2.0, my = y + dy * len / 2.0, mz = z + dz * len / 2.0;
                if (side) {
                    cubes.add(new Cube(bone, mx - th / 2.0, my - th / 2.0, mz - len / 2.0, th, th, len, 0.05, part, mx, my, mz, ROT_X_SIGN * angle, 0, 0));
                } else {
                    cubes.add(new Cube(bone, mx - len / 2.0, my - th / 2.0, mz - th / 2.0, len, th, th, 0.05, part, mx, my, mz, 0, 0, ROT_Z_SIGN * angle));
                }
                x += dx * len * 0.8;
                y += dy * len * 0.8;
                z += dz * len * 0.8;
            }
            return this;
        }

        /**
         * A spiral of small cubes in the YZ plane (seen from the side), like the horn of a ram: starts at angle a0
         * (degrees, 0 = toward +Z, 90 = up) with radius r0 and turns to a1 while the radius shrinks to r1.
         */
        Model spiral(String bone, double x, double cy, double cz, double r0, double r1, double a0, double a1, int segments, int size, int width, String part) {
            for (int k = 0; k <= segments; k++) {
                double t = k / (double) segments;
                double a = Math.toRadians(a0 + (a1 - a0) * t);
                double r = r0 + (r1 - r0) * t;
                double y = cy + Math.sin(a) * r, z = cz + Math.cos(a) * r;
                int s = Math.max(1, (int) Math.round(size * (1 - 0.45 * t)));
                rot(bone, x, y - s / 2.0, z - s / 2.0, width, s, s, 0.05, part, -Math.toDegrees(a), 0, 0);
            }
            return this;
        }
    }

    // ------------------------------------------------------------------ the zodiac signs (9x9)

    static final String[] ARIES_SIGN = {
            ".##...##.",
            "#..#.#..#",
            "#...#...#",
            "....#....",
            "....#....",
            "....#....",
            "....#....",
            "....#....",
            "........."};
    static final String[] TAURUS_SIGN = {
            "#.......#",
            ".##...##.",
            "...###...",
            "..#...#..",
            ".#.....#.",
            ".#.....#.",
            "..#...#..",
            "...###...",
            "........."};

    // ------------------------------------------------------------------ the cloths

    static final String HEAD = "armorHead", BODY = "armorBody", RARM = "armorRightArm", LARM = "armorLeftArm",
            RLEG = "armorRightLeg", LLEG = "armorLeftLeg", RBOOT = "armorRightBoot", LBOOT = "armorLeftBoot";

    /** Parts shared by every Gold cloth: breastplate, belt with the sign, faulds, gauntlets, greaves, boots, cape. */
    /** Every Gold cloth has the white cape, except Libra (the weapons) and Sagittarius (the wings). */
    static boolean hasCape(String id) {
        return !id.equals("libra") && !id.equals("sagittarius");
    }

    static void goldBase(Model m, double bulk) {
        double b = bulk;
        // breastplate in layers
        m.box(BODY, -4, 14, -2, 8, 10, 4, 0.55 + b, "metal");
        m.pairRot(BODY, BODY, -4.2, 19, -3.0, 4, 4, 1, 0.1 + b * 0.5, "metal", 0, 12, 0);
        m.box(BODY, -2.5, 15, -2.9, 5, 3, 1, 0.05, "trim");
        m.box(BODY, -3.5, 23.4, -2.6, 7, 1, 5, 0.25, "trim"); // collar
        // belt and the sign of the House
        m.box(BODY, -4, 12, -2, 8, 2, 4, 0.75 + b, "trim");
        m.box(BODY, -2, 11, -3.4, 4, 4, 1, 0.1, "emblem");
        // faulds: front, sides, back
        m.pairRot(BODY, BODY, -4.3, 7, -2.9, 4, 5, 1, 0.1, "metal", 8, 0, 4);
        m.pairRot(BODY, BODY, -5.2, 7.5, -2, 1, 5, 4, 0.1, "metal", 0, 0, 8);
        m.box(BODY, -4, 7, 2.3, 8, 5, 1, 0.1, "metal");
        // cape from the shoulders
        if (hasCape(m.id)) {
            m.rot(BODY, -7, 1, 3.3, 14, 23, 1, 0.0, "cape", 7, 0, 0);
            m.pair(BODY, BODY, -6.2, 22.5, 2.6, 2, 2, 2, 0.1, "gem");
        }
        // gauntlets
        m.pair(RARM, LARM, -8.2, 12, -2.2, 4, 6, 4, 0.45 + b * 0.5, "metal");
        m.pair(RARM, LARM, -8.4, 17.3, -2.4, 4, 1, 4, 0.5 + b * 0.5, "trim");
        m.pair(RARM, LARM, -8.2, 19, -2.2, 4, 2, 4, 0.35, "trim"); // upper arm band
        // greaves, knee guards, boots
        m.pair(RLEG, LLEG, -3.9, 5, -2, 4, 6, 4, 0.4 + b * 0.5, "metal");
        m.pairRot(RLEG, LLEG, -3.4, 4.6, -3.1, 3, 3, 1, 0.15, "trim", -10, 0, 0);
        m.pair(RBOOT, LBOOT, -3.9, 0, -2, 4, 5, 4, 0.5 + b * 0.5, "metal");
        m.pair(RBOOT, LBOOT, -3.9, 0, -3.6, 4, 2, 2, 0.4, "trim");
        m.pair(RBOOT, LBOOT, -3.9, 4.6, -2, 4, 1, 4, 0.6 + b * 0.5, "trim");
    }

    static Model aries() {
        Model m = new Model("aries", new Palette(0xF2C94C, 0xB88A1E, 0xC9A3FF, 0xF6E7B0), ARIES_SIGN);
        goldBase(m, 0);
        // helmet: open face, tiara with a gem, side plates and the curled horns of the ram
        m.box(HEAD, -4, 30, -4, 8, 2, 8, 0.6, "metal");
        m.box(HEAD, -4, 26, 2.5, 8, 5, 2, 0.6, "metal");
        m.pair(HEAD, HEAD, -4.8, 25.5, -3.5, 1, 6, 7, 0.3, "metal");
        m.box(HEAD, -4, 29.4, -4.8, 8, 1, 1, 0.3, "trim");
        m.box(HEAD, -1, 29, -5.4, 2, 2, 1, 0.1, "gem");
        double[][] ram = {{-10, 3, 2}, {-50, 3, 2}, {-50, 3, 2}, {-45, 2, 2}, {-45, 2, 1}, {-45, 2, 1}, {-40, 1, 1}};
        m.chain(HEAD, true, -5.6, 31, -1.5, 0, ram, "horn");
        m.chain(HEAD, true, 5.6, 31, -1.5, 0, ram, "horn");
        // shoulder pads: big rounded plates with the spiral of the ram on the outside
        m.box(RARM, -9.4, 21.5, -3.4, 6, 3, 7, 0.3, "metal");
        m.rot(RARM, -9.9, 20.0, -3.0, 2, 3, 6, 0.2, "trim", 0, 0, 25);
        m.box(LARM, 3.4, 21.5, -3.4, 6, 3, 7, 0.3, "metal");
        m.rot(LARM, 7.9, 20.0, -3.0, 2, 3, 6, 0.2, "trim", 0, 0, -25);
        double[][] curl = {{0, 3, 2}, {-60, 2, 2}, {-60, 2, 2}, {-60, 2, 1}, {-60, 2, 1}, {-50, 1, 1}};
        m.chain(RARM, true, -10.2, 24.2, -2.0, 0, curl, "horn");
        m.chain(LARM, true, 10.2, 24.2, -2.0, 0, curl, "horn");
        return m;
    }

    static Model taurus() {
        Model m = new Model("taurus", new Palette(0xF0C445, 0xA8781A, 0xD04A2A, 0xEDEDF2), TAURUS_SIGN);
        goldBase(m, 0.25);
        // helmet: heavy, open face, two great horns rising to the sides
        m.box(HEAD, -4, 30, -4, 8, 2, 8, 0.7, "metal");
        m.box(HEAD, -4, 25, 2.4, 8, 6, 2, 0.7, "metal");
        m.pair(HEAD, HEAD, -4.9, 25, -3.8, 1, 7, 7, 0.4, "metal");
        m.box(HEAD, -4, 29.2, -4.9, 8, 2, 1, 0.35, "trim");
        m.box(HEAD, -1, 30.0, -5.4, 2, 2, 1, 0.0, "gem");
        m.box(HEAD, -0.5, 32.4, -3, 1, 2, 6, 0.2, "trim"); // crest
        // the great horns: out to the sides, then curving up, thinner at the tip
        m.chain(HEAD, false, 4.4, 29.5, -1, 0, new double[][] {{5, 3, 3}, {30, 3, 2}, {35, 3, 2}, {25, 2, 1}}, "horn");
        m.chain(HEAD, false, -4.4, 29.5, -1, 180, new double[][] {{-5, 3, 3}, {-30, 3, 2}, {-35, 3, 2}, {-25, 2, 1}}, "horn");
        // massive shoulder pads with spikes
        m.box(RARM, -10.2, 20.5, -3.8, 7, 4, 8, 0.4, "metal");
        m.rot(RARM, -10.8, 18.6, -3.4, 2, 3, 7, 0.2, "trim", 0, 0, 22);
        m.box(LARM, 3.2, 20.5, -3.8, 7, 4, 8, 0.4, "metal");
        m.rot(LARM, 8.8, 18.6, -3.4, 2, 3, 7, 0.2, "trim", 0, 0, -22);
        for (int k = 0; k < 3; k++) {
            double z = -2.6 + k * 2.4;
            m.rot(RARM, -9.6, 24.6, z, 1, 3, 1, 0.1, "spike", 0, 0, 35);
            m.rot(LARM, 8.6, 24.6, z, 1, 3, 1, 0.1, "spike", 0, 0, -35);
        }
        // spiked knuckles of the gauntlets
        m.pair(RARM, LARM, -8.6, 13, -2.8, 1, 1, 1, 0.1, "spike");
        return m;
    }


    static final String[] GEMINI_SIGN = {"#########", "..#...#..", "..#...#..", "..#...#..", "..#...#..", "..#...#..", "..#...#..", "#########", "........."};
    static final String[] CANCER_SIGN = {"..####...", ".#....#..", ".##...##.", ".##......", ".........", "......##.", ".##...##.", "..#....#.", "...####.."};
    static final String[] LEO_SIGN = {"..###....", ".#...#...", ".#...#...", "..#.#....", "...#.....", "...#..#..", "...#..#..", "....##...", "........."};
    static final String[] VIRGO_SIGN = {"##.#.#...", ".#.#.#...", ".#.#.#.#.", ".#.#.##.#", ".#.#.#..#", ".#.#.#.#.", ".#.#.##..", ".......#.", "......#.."};
    static final String[] LIBRA_SIGN = {".........", "...###...", "..#...#..", "..#...#..", "###...###", ".........", "#########", ".........", "........."};
    static final String[] SCORPIO_SIGN = {"##.#.#...", ".#.#.#...", ".#.#.#...", ".#.#.#...", ".#.#.#...", ".#.#.#...", ".#.#..#.#", ".......##", "......###"};
    static final String[] SAGITTARIUS_SIGN = {"....#####", ".......##", "......#.#", ".....#..#", "#...#....", ".#.#.....", "..#......", ".#.#.....", "#...#...."};

    /** The open helmet shared by the Gold cloths: crown, back, side plates, brow band and the gem. */
    static void helm(Model m) {
        m.box(HEAD, -4, 30, -4, 8, 2, 8, 0.6, "metal");
        m.box(HEAD, -4, 26, 2.5, 8, 5, 2, 0.6, "metal");
        m.pair(HEAD, HEAD, -4.8, 25.5, -3.5, 1, 6, 7, 0.3, "metal");
        m.box(HEAD, -4, 29.4, -4.8, 8, 1, 1, 0.3, "trim");
        m.box(HEAD, -1, 29.6, -5.3, 2, 2, 1, 0.0, "gem");
    }

    /** Rounded shoulder pads with a lower trim. */
    static void shoulders(Model m, int w, int h, int d, double tilt) {
        m.box(RARM, -4 - w + 0.6, 21.5, -d / 2.0, w, h, d, 0.3, "metal");
        m.rot(RARM, -4 - w, 19.8, -d / 2.0 + 0.4, 2, 3, d - 1, 0.2, "trim", 0, 0, tilt);
        m.box(LARM, 3.4, 21.5, -d / 2.0, w, h, d, 0.3, "metal");
        m.rot(LARM, 2 + w, 19.8, -d / 2.0 + 0.4, 2, 3, d - 1, 0.2, "trim", 0, 0, -tilt);
    }

    static Model gemini() {
        Model m = new Model("gemini", new Palette(0xF4CF55, 0xB0861E, 0x8F6BFF, 0xF6E7B0), GEMINI_SIGN);
        goldBase(m, 0);
        helm(m);
        // the two-faced helmet: twin wings rising back from the temples, a second face behind
        double[][] wing = {{0, 3, 2}, {15, 3, 2}, {20, 3, 1}, {15, 2, 1}};
        m.chain(HEAD, true, -5.2, 30, -2, 60, wing, "horn");
        m.chain(HEAD, true, 5.2, 30, -2, 60, wing, "horn");
        m.box(HEAD, -2, 27, 4.3, 4, 3, 1, 0.1, "trim");
        shoulders(m, 6, 3, 7, 25);
        m.pair(RARM, LARM, -9.6, 24.2, -2.5, 4, 1, 5, 0.2, "trim");
        return m;
    }

    static Model cancer() {
        Model m = new Model("cancer", new Palette(0xEFC650, 0xA87A1A, 0x4A6ACF, 0xF6E7B0), CANCER_SIGN);
        goldBase(m, 0);
        helm(m);
        // the pincers of the crab over the helmet, closing forward
        double[][] claw = {{0, 3, 2}, {45, 3, 2}, {50, 2, 1}, {40, 2, 1}};
        m.chain(HEAD, true, -3, 32, 1, 95, claw, "horn");
        m.chain(HEAD, true, 3, 32, 1, 95, claw, "horn");
        // shoulder pads with claws curving forward
        shoulders(m, 6, 3, 7, 25);
        double[][] spike = {{0, 3, 2}, {35, 2, 1}, {35, 2, 1}};
        m.chain(RARM, true, -8, 25, 2, 120, spike, "spike");
        m.chain(LARM, true, 8, 25, 2, 120, spike, "spike");
        return m;
    }

    static Model leo() {
        Model m = new Model("leo", new Palette(0xF5CC4E, 0xB8841A, 0xE06A2A, 0xF6E7B0), LEO_SIGN);
        goldBase(m, 0.1);
        helm(m);
        // the mane of the lion: ridges sweeping back from the crown, and two ears
        double[][] mane = {{0, 3, 1}, {-25, 3, 1}, {-25, 2, 1}};
        for (double x : new double[] {-3.5, -1.5, 0.5, 2.5}) {
            m.chain(HEAD, true, x, 32.3, -2, 30, mane, "horn");
        }
        m.pairRot(HEAD, HEAD, -4.2, 32, -2, 2, 2, 1, 0.1, "trim", 0, 0, 20);
        // big stepped shoulder pads, like the paws of a lion
        shoulders(m, 7, 4, 8, 22);
        m.pair(RARM, LARM, -10.6, 18.5, -3.5, 3, 2, 7, 0.2, "metal");
        return m;
    }

    static Model virgo() {
        Model m = new Model("virgo", new Palette(0xF7D664, 0xB89228, 0xE8E0FF, 0xF6E7B0), VIRGO_SIGN);
        goldBase(m, 0);
        helm(m);
        // a tall fin on the crown and long pieces down the cheeks
        m.box(HEAD, -0.5, 32, -3, 1, 4, 7, 0.1, "trim");
        m.pair(HEAD, HEAD, -5.0, 22, -3.6, 1, 4, 3, 0.2, "metal");
        // shoulder pads opening like the petals of a lotus
        shoulders(m, 6, 3, 7, 25);
        for (int k = -1; k <= 1; k++) {
            m.rot(RARM, -10.2, 22, -1 + k * 2.4, 3, 1, 2, 0.1, "trim", k * 25, 0, 30);
            m.rot(LARM, 7.2, 22, -1 + k * 2.4, 3, 1, 2, 0.1, "trim", k * 25, 0, -30);
        }
        return m;
    }

    static Model libra() {
        Model m = new Model("libra", new Palette(0xF2CB52, 0xA8801E, 0x5BD08A, 0xF6E7B0), LIBRA_SIGN);
        goldBase(m, 0);
        helm(m);
        // side blades rising from the helmet
        m.chain(HEAD, false, 4.6, 30, -1, 50, new double[][] {{0, 3, 1}, {20, 3, 1}}, "horn");
        m.chain(HEAD, false, -4.6, 30, -1, 130, new double[][] {{0, 3, 1}, {-20, 3, 1}}, "horn");
        shoulders(m, 6, 3, 7, 25);
        // no cape: the round shield and two crossed swords on the back
        m.box(BODY, -4, 13, 3.0, 8, 8, 1, 0.2, "metal");
        m.box(BODY, -1, 16, 3.6, 2, 2, 1, 0.0, "gem");
        m.rot(BODY, -0.5, 7, 4.2, 1, 17, 1, 0.1, "spike", 0, 0, 35);
        m.rot(BODY, -0.5, 7, 4.2, 1, 17, 1, 0.1, "spike", 0, 0, -35);
        return m;
    }

    static Model scorpio() {
        Model m = new Model("scorpio", new Palette(0xF3C84E, 0xB0801C, 0xE0283A, 0xF6E7B0), SCORPIO_SIGN);
        goldBase(m, 0);
        helm(m);
        // the tail of the scorpion: from the back of the helmet up and over, with the red sting
        m.chain(HEAD, true, 0, 30.5, 4, 20, new double[][] {{0, 2, 2}, {35, 2, 2}, {40, 2, 2}, {40, 2, 1}, {35, 2, 1}}, "horn");
        m.box(HEAD, -0.5, 36.5, 1.0, 1, 1, 1, 0.15, "gem");
        // layered shoulder plates, like the segments of the tail
        shoulders(m, 6, 3, 7, 25);
        m.pair(RARM, LARM, -9.8, 24.2, -3, 5, 1, 6, 0.2, "trim");
        m.pair(RARM, LARM, -9.4, 25.0, -2.5, 4, 1, 5, 0.1, "metal");
        return m;
    }

    static Model sagittarius() {
        Model m = new Model("sagittarius", new Palette(0xF6D25A, 0xB98A22, 0xFFFFFF, 0xFFFFFF), SAGITTARIUS_SIGN);
        goldBase(m, 0);
        helm(m);
        // small wings on the sides of the helmet
        m.chain(HEAD, false, 4.6, 29, -2, 30, new double[][] {{0, 3, 1}, {25, 3, 1}}, "horn");
        m.chain(HEAD, false, -4.6, 29, -2, 150, new double[][] {{0, 3, 1}, {-25, 3, 1}}, "horn");
        shoulders(m, 6, 3, 7, 25);
        // no cape: the golden wings of Sagittarius, a bird wing on each side of the back
        wing(m, 1);
        wing(m, -1);
        return m;
    }

    /**
     * A golden bird wing on the back: a leading edge rising up and out from the shoulder blade, then bending down,
     * with wide flat feathers hanging from it (longer toward the tip), and a row of short coverts over them.
     */
    static void wing(Model m, int side) {
        double x = side * 1.5, y = 21.5, z = 3.2;
        double angle = side > 0 ? 72 : 108;
        double[] turns = {0, -22, -30, -36};
        int[] lens = {4, 4, 4, 3};
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < turns.length; i++) {
            angle += side > 0 ? turns[i] : -turns[i];
            double a = Math.toRadians(angle);
            int len = lens[i];
            double mx = x + Math.cos(a) * len / 2.0, my = y + Math.sin(a) * len / 2.0;
            m.cubes.add(new Cube(BODY, mx - len / 2.0, my - 1, z - 0.5, len, 2, 2, 0.05, "horn", mx, my, z + 0.5, 0, 0, ROT_Z_SIGN * angle));
            points.add(new double[] {mx, my});
            x += Math.cos(a) * len * 0.85;
            y += Math.sin(a) * len * 0.85;
            points.add(new double[] {x, y});
        }
        for (int i = 0; i < points.size(); i++) {
            double[] p = points.get(i);
            int len = 4 + i;                      // primaries get longer toward the tip
            double spread = side * (4 + i * 5.5);  // and fan outward
            m.cubes.add(new Cube(BODY, p[0] - 1, p[1] - len, z + 0.6, 2, len, 1, 0.0, "wing", p[0], p[1], z + 1.1, 0, 0, ROT_Z_SIGN * spread));
            if (i < points.size() - 1) {
                // short coverts over the base of the feathers
                m.cubes.add(new Cube(BODY, p[0] - 1, p[1] - 2.5, z + 1.4, 2, 3, 1, 0.05, "horn", p[0], p[1], z + 1.9, 0, 0, ROT_Z_SIGN * spread * 0.6));
            }
        }
    }

    static final String[] CAPRICORN_SIGN = {"#..#.....", "#..#.....", ".#.#.....", ".#.#.##..", "..##.#.#.", "..#..#.#.", "..#...##.", "..#....#.", ".......#."};
    static final String[] AQUARIUS_SIGN = {".........", ".#..#..#.", "#.##.##.#", ".........", ".#..#..#.", "#.##.##.#", ".........", ".........", "........."};
    static final String[] PISCES_SIGN = {"#.......#", ".#.....#.", "..#...#..", "#########", "..#...#..", ".#.....#.", "#.......#", ".........", "........."};

    static Model capricorn() {
        Model m = new Model("capricorn", new Palette(0xF0C850, 0xA87C1C, 0x7FD0FF, 0xF2F2F6), CAPRICORN_SIGN);
        goldBase(m, 0);
        helm(m);
        // the horns of the goat sweeping back over the head
        double[][] goat = {{0, 3, 2}, {-25, 3, 2}, {-30, 3, 1}, {-25, 2, 1}};
        m.chain(HEAD, true, -3, 31.5, -2, 70, goat, "horn");
        m.chain(HEAD, true, 3, 31.5, -2, 70, goat, "horn");
        // shoulder pads sharp as blades
        shoulders(m, 6, 3, 7, 25);
        m.pairRot(RARM, LARM, -10.8, 22.5, -3.5, 3, 1, 7, 0.1, "spike", 0, 0, 20);
        // the arm is Excalibur: a bright blade along the right forearm
        m.box(RARM, -8.9, 11, -0.5, 1, 7, 1, 0.1, "spike");
        return m;
    }

    static Model aquarius() {
        Model m = new Model("aquarius", new Palette(0xF4CE56, 0xAE8420, 0x6FE0FF, 0xE8FAFF), AQUARIUS_SIGN);
        goldBase(m, 0);
        helm(m);
        // a jar-shaped crest and fins on the sides of the helmet
        m.box(HEAD, -1.5, 32, -2, 3, 2, 3, 0.2, "trim");
        m.chain(HEAD, false, 4.6, 29, -1, 70, new double[][] {{0, 3, 1}, {25, 2, 1}}, "horn");
        m.chain(HEAD, false, -4.6, 29, -1, 110, new double[][] {{0, 3, 1}, {-25, 2, 1}}, "horn");
        // wide round shoulder pads, like the jar that pours the water of the sky
        shoulders(m, 7, 4, 8, 20);
        m.pair(RARM, LARM, -10.4, 22, -2, 1, 2, 4, 0.2, "gem");
        return m;
    }

    static Model pisces() {
        Model m = new Model("pisces", new Palette(0xF6D060, 0xB48A24, 0xFF6FA0, 0xF6E7B0), PISCES_SIGN);
        goldBase(m, 0);
        helm(m);
        // fins of the fish over the helmet
        m.chain(HEAD, true, 0, 32, -3, 80, new double[][] {{0, 3, 1}, {-40, 3, 1}, {-30, 3, 1}}, "horn");
        m.pairRot(HEAD, HEAD, -6.4, 28, -1.5, 2, 4, 1, 0.1, "trim", 0, 0, 25);
        // shoulder pads with fins, and a rose on the chest
        shoulders(m, 6, 3, 7, 25);
        m.pairRot(RARM, LARM, -10.5, 23, -2.5, 3, 1, 5, 0.1, "trim", 0, 0, 35);
        m.box(BODY, 1.5, 21, -3.3, 2, 2, 1, 0.1, "gem");
        return m;
    }


    // ------------------------------------------------------------------ Bronze, Silver and the Black Knights

    /**
     * The lighter cloths of the Bronze Saints: they cover less than the Gold ones (upper chest, belt, bracers,
     * knee guards, boots), no faulds and no cape; a tiara instead of a full helmet.
     */
    static void bronzeBase(Model m) {
        m.box(BODY, -4, 18, -2, 8, 6, 4, 0.5, "metal");                       // upper chest
        m.pairRot(BODY, BODY, -4.0, 19.5, -2.7, 4, 3, 1, 0.1, "metal", 0, 10, 0);
        m.box(BODY, -3.5, 23.4, -2.5, 7, 1, 5, 0.25, "trim");                 // collar
        m.box(BODY, -4, 12, -2, 8, 2, 4, 0.6, "trim");                        // belt
        m.box(BODY, -1.5, 11.5, -2.9, 3, 3, 1, 0.1, "emblem");
        m.pair(RARM, LARM, -8.2, 12, -2.2, 4, 5, 4, 0.4, "metal");          // bracers
        m.pair(RARM, LARM, -8.4, 16.4, -2.4, 4, 1, 4, 0.45, "trim");
        m.pairRot(RLEG, LLEG, -3.6, 4.5, -2.9, 3, 3, 1, 0.2, "metal", -8, 0, 0); // knee guards
        m.pair(RBOOT, LBOOT, -3.9, 0, -2, 4, 4, 4, 0.45, "metal");           // boots
        m.pair(RBOOT, LBOOT, -3.9, 0, -3.4, 4, 2, 2, 0.35, "trim");
        m.pair(RBOOT, LBOOT, -3.9, 3.6, -2, 4, 1, 4, 0.55, "trim");
    }

    /** The tiara of a Bronze Saint: a band around the forehead with a plate on the front. */
    static void tiara(Model m) {
        m.box(HEAD, -4, 29, -4, 8, 2, 8, 0.45, "metal");
        m.box(HEAD, -1.5, 29, -4.8, 3, 3, 1, 0.15, "trim");
        m.box(HEAD, -1, 30, -5.2, 2, 1, 1, 0.05, "gem");
    }

    static Model pegasus() {
        Model m = new Model("pegasus", new Palette(0xE6EBF2, 0x6FA9D8, 0xD23A3A, 0xFFFFFF), null);
        bronzeBase(m);
        tiara(m);
        // the small wings of Pegasus on the tiara
        m.chain(HEAD, false, 4.4, 30, -2, 40, new double[][] {{0, 2, 1}, {25, 2, 1}}, "trim");
        m.chain(HEAD, false, -4.4, 30, -2, 140, new double[][] {{0, 2, 1}, {-25, 2, 1}}, "trim");
        // the big rounded left shoulder pad with the wing, a small one on the right
        m.box(LARM, 3.4, 21, -3.4, 6, 4, 7, 0.35, "metal");
        m.chain(LARM, false, 9.2, 23, 0, 70, new double[][] {{0, 3, 1}, {-30, 2, 1}}, "trim");
        m.box(RARM, -8.2, 22, -2.6, 4, 2, 5, 0.3, "metal");
        return m;
    }

    static Model dragon() {
        Model m = new Model("dragon", new Palette(0x2FA460, 0x1B6B3E, 0xD8C070, 0xD8F0C0), null);
        bronzeBase(m);
        tiara(m);
        // the head of the dragon over the tiara
        m.chain(HEAD, true, 0, 31, 0, 120, new double[][] {{0, 2, 2}, {30, 2, 1}}, "trim");
        m.pair(RARM, LARM, -9.2, 21.5, -3, 5, 3, 6, 0.3, "metal");
        // the round shield of the Dragon, the hardest of the Bronze cloths, on the left forearm
        m.box(LARM, 8.4, 11, -4, 1, 8, 8, 0.2, "metal");
        m.box(LARM, 8.9, 13, -2, 1, 4, 4, 0.1, "trim");
        m.box(LARM, 9.4, 14, -1, 1, 2, 2, 0.0, "gem");
        return m;
    }

    static Model cygnus() {
        Model m = new Model("cygnus", new Palette(0xF4FAFF, 0x8CCDEB, 0x4FA8E0, 0xFFFFFF), null);
        bronzeBase(m);
        tiara(m);
        // the swan on the tiara: the long neck rising over the forehead
        m.chain(HEAD, true, 0, 31, -3, 95, new double[][] {{0, 3, 1}, {35, 2, 1}, {50, 2, 1}}, "trim");
        // shoulder pads like folded wings
        m.pair(RARM, LARM, -9.2, 21.5, -3, 5, 3, 6, 0.3, "metal");
        m.pairRot(RARM, LARM, -10.4, 23, -2.5, 3, 1, 5, 0.1, "trim", 0, 0, 30);
        return m;
    }

    static Model andromeda() {
        Model m = new Model("andromeda", new Palette(0xF29AC4, 0xB85D8A, 0xFFF4FA, 0xFFFFFF), null);
        bronzeBase(m);
        tiara(m);
        // round shoulder pads and the chains wound around the forearms
        m.pair(RARM, LARM, -9.0, 21.5, -3, 5, 3, 6, 0.3, "metal");
        for (int k = 0; k < 3; k++) {
            m.pair(RARM, LARM, -8.6, 12.5 + k * 1.6, -2.6, 5, 1, 5, 0.1 + k * 0.02, "spike");
        }
        return m;
    }

    static Model phoenix() {
        Model m = new Model("phoenix", new Palette(0x2C335C, 0xE0A23A, 0xFF7A1A, 0xFFB040), null);
        bronzeBase(m);
        // a real helmet: the crest of the phoenix and flaring side wings
        m.box(HEAD, -4, 29.5, -4, 8, 3, 8, 0.55, "metal");
        m.pair(HEAD, HEAD, -4.8, 26, -3, 1, 5, 6, 0.3, "metal");
        m.box(HEAD, -1, 30, -5.2, 2, 2, 1, 0.05, "gem");
        m.chain(HEAD, true, 0, 32.5, -2, 80, new double[][] {{0, 3, 1}, {-35, 3, 1}, {-30, 2, 1}}, "trim");
        m.chain(HEAD, false, 4.6, 29.5, -1, 30, new double[][] {{0, 3, 1}, {30, 2, 1}}, "trim");
        m.chain(HEAD, false, -4.6, 29.5, -1, 150, new double[][] {{0, 3, 1}, {-30, 2, 1}}, "trim");
        // spiked shoulder pads and the small wings of the phoenix on the back
        m.pair(RARM, LARM, -9.4, 21.5, -3, 5, 3, 6, 0.3, "metal");
        m.pairRot(RARM, LARM, -9.6, 24, -1, 1, 3, 1, 0.1, "spike", 0, 0, 30);
        m.chain(BODY, false, 1.5, 22, 2.8, 50, new double[][] {{0, 3, 1}, {-25, 3, 1}, {-30, 2, 1}}, "trim");
        m.chain(BODY, false, -1.5, 22, 2.8, 130, new double[][] {{0, 3, 1}, {25, 3, 1}, {30, 2, 1}}, "trim");
        return m;
    }

    static Model blackKnight() {
        Model m = new Model("black_knight", new Palette(0x2A2236, 0x4B2E7A, 0x9B5CFF, 0x6A5A80), null);
        bronzeBase(m);
        // a dark copy of the Phoenix: closed helmet with horns, spiked shoulders
        m.box(HEAD, -4, 29.5, -4, 8, 3, 8, 0.6, "metal");
        m.pair(HEAD, HEAD, -4.8, 25, -3.5, 1, 6, 7, 0.35, "metal");
        m.box(HEAD, -4, 25, 2.5, 8, 5, 2, 0.6, "metal");
        m.box(HEAD, -1, 30, -5.2, 2, 2, 1, 0.05, "gem");
        m.chain(HEAD, false, 4.4, 31, -1, 60, new double[][] {{0, 2, 2}, {20, 2, 1}, {20, 2, 1}}, "spike");
        m.chain(HEAD, false, -4.4, 31, -1, 120, new double[][] {{0, 2, 2}, {-20, 2, 1}, {-20, 2, 1}}, "spike");
        m.pair(RARM, LARM, -9.6, 21.5, -3.4, 6, 3, 7, 0.35, "metal");
        for (int k = 0; k < 2; k++) {
            m.rot(RARM, -9.2, 24.4, -2 + k * 3, 1, 3, 1, 0.1, "spike", 0, 0, 30);
            m.rot(LARM, 8.2, 24.4, -2 + k * 3, 1, 3, 1, 0.1, "spike", 0, 0, -30);
        }
        return m;
    }

    static Model lizard() {
        Model m = new Model("lizard", new Palette(0xD8DEE6, 0x8A96A6, 0x6FE0C0, 0xFFFFFF), null);
        bronzeBase(m);
        // the Silver cloth of the Lizard: helmet with a long crest of fins, fins on the shoulders
        m.box(HEAD, -4, 29.5, -4, 8, 2, 8, 0.5, "metal");
        m.box(HEAD, -4, 26, 2.5, 8, 4, 2, 0.5, "metal");
        m.box(HEAD, -1, 30, -5.1, 2, 2, 1, 0.05, "gem");
        m.chain(HEAD, true, 0, 32, -3, 70, new double[][] {{0, 2, 1}, {-30, 3, 1}, {-30, 3, 1}, {-20, 2, 1}}, "trim");
        m.pair(RARM, LARM, -9.2, 21.5, -3, 5, 3, 6, 0.3, "metal");
        m.pairRot(RARM, LARM, -10.2, 23.5, -2, 3, 1, 4, 0.1, "trim", 0, 0, 30);
        m.box(BODY, -4, 14, -2, 8, 4, 4, 0.45, "metal");
        return m;
    }


    static Model eagle() {
        Model m = new Model("eagle", new Palette(0xE4E8EE, 0x8E98A8, 0xD04A3A, 0xFFFFFF), null);
        bronzeBase(m);
        // the Silver cloth of the Eagle: a helmet with the head and beak of the eagle, folded wings on the shoulders
        m.box(HEAD, -4, 29.5, -4, 8, 2, 8, 0.5, "metal");
        m.box(HEAD, -1.5, 29, -5.4, 3, 2, 2, 0.05, "trim");
        m.box(HEAD, -0.5, 28, -6.2, 1, 2, 1, 0.0, "gem");
        m.chain(HEAD, false, 4.4, 30, -1, 30, new double[][] {{0, 3, 1}, {20, 3, 1}, {20, 2, 1}}, "trim");
        m.chain(HEAD, false, -4.4, 30, -1, 150, new double[][] {{0, 3, 1}, {-20, 3, 1}, {-20, 2, 1}}, "trim");
        m.pair(RARM, LARM, -9.4, 21.5, -3.2, 5, 3, 7, 0.35, "metal");
        m.pairRot(RARM, LARM, -10.6, 22.5, -3, 3, 1, 7, 0.1, "trim", 0, 0, 35);
        m.box(BODY, -4, 14, -2, 8, 4, 4, 0.45, "metal");
        m.box(BODY, -1, 18, -3, 2, 2, 1, 0.05, "gem");
        return m;
    }

    static Model crow() {
        Model m = new Model("crow", new Palette(0x4A4E5C, 0x22242E, 0x9A7AE8, 0xC8CCD8), null);
        bronzeBase(m);
        // the Silver cloth of the Crow: dark, a beaked helmet and black wings on the back and shoulders
        m.box(HEAD, -4, 29.5, -4, 8, 2, 8, 0.5, "metal");
        m.box(HEAD, -1, 28.5, -5.6, 2, 2, 2, 0.05, "metal");
        m.box(HEAD, -1, 30, -5.2, 2, 1, 1, 0.05, "gem");
        m.pair(RARM, LARM, -9.4, 21.5, -3.2, 5, 3, 7, 0.35, "metal");
        m.pairRot(RARM, LARM, -10.8, 23, -2.6, 3, 1, 6, 0.1, "trim", 0, 0, 40);
        m.chain(BODY, false, 2, 22, 2.6, 30, new double[][] {{0, 4, 1}, {25, 4, 1}, {25, 3, 1}}, "metal");
        m.chain(BODY, false, -2, 22, 2.6, 150, new double[][] {{0, 4, 1}, {-25, 4, 1}, {-25, 3, 1}}, "metal");
        m.box(BODY, -4, 14, -2, 8, 4, 4, 0.45, "metal");
        return m;
    }

    /** The Scale of the Kraken (orichalcum of Poseidon): orange gold, a helmet with tentacles curling back, wide round pauldrons. */
    static Model kraken() {
        Model m = new Model("kraken", new Palette(0xE8A63A, 0xB8701C, 0x3AA0E0, 0xF6D27A), null);
        bronzeBase(m);
        m.box(HEAD, -4, 29.5, -4, 8, 2, 8, 0.55, "metal");
        m.box(HEAD, -4.4, 25, -3, 1, 5, 6, 0.3, "metal");
        m.box(HEAD, 3.4, 25, -3, 1, 5, 6, 0.3, "metal");
        m.box(HEAD, -1, 30, -5.2, 2, 2, 1, 0.05, "gem");
        // the tentacles of the helmet, curling back over the head
        m.chain(HEAD, true, -2, 32, -2, 90, new double[][] {{0, 2, 1}, {-35, 3, 1}, {-40, 3, 1}, {-40, 2, 1}}, "trim");
        m.chain(HEAD, true, 2, 32, -2, 90, new double[][] {{0, 2, 1}, {-35, 3, 1}, {-40, 3, 1}, {-40, 2, 1}}, "trim");
        m.chain(HEAD, false, 4.5, 29, 0, 20, new double[][] {{0, 3, 1}, {-30, 2, 1}, {-40, 2, 1}}, "spike");
        m.chain(HEAD, false, -4.5, 29, 0, 160, new double[][] {{0, 3, 1}, {30, 2, 1}, {40, 2, 1}}, "spike");
        // round pauldrons with a tentacle hanging from each
        m.pair(RARM, LARM, -9.6, 21, -3.4, 6, 4, 7, 0.4, "metal");
        m.pair(RARM, LARM, -10, 24.6, -2.6, 6, 1, 5, 0.2, "trim");
        m.pairRot(RARM, LARM, -10.4, 18, -1, 2, 4, 2, 0.1, "spike", 0, 0, 15);
        // chest plate with the gem of Poseidon and a belt
        m.box(BODY, -4.5, 17, -2.6, 9, 7, 5, 0.5, "metal");
        m.box(BODY, -1, 19.5, -3.4, 2, 2, 1, 0.05, "gem");
        m.box(BODY, -4, 12, -2.4, 8, 2, 5, 0.45, "trim");
        return m;
    }

    // ------------------------------------------------------------------ the people of the Sanctuary

    /** The Grand Master: tall closed golden helmet with the dark mask, navy robe with a golden stole, long cape. */
    static Model pope() {
        Model m = new Model("pope", new Palette(0xE8C766, 0x1B2340, 0x9A1F2B, 0xF6E7B0), null);
        // helmet: closed, the face hidden by a dark mask, a tall crest and golden wings
        m.box(HEAD, -4, 24, -4, 8, 8, 8, 0.75, "metal");
        m.box(HEAD, -3.5, 24.5, -5.0, 7, 5, 1, 0.05, "robe");
        m.box(HEAD, -2.5, 27.5, -5.3, 2, 1, 1, 0.0, "spike");
        m.box(HEAD, 0.5, 27.5, -5.3, 2, 1, 1, 0.0, "spike");
        m.box(HEAD, -1, 30.2, -5.2, 2, 2, 1, 0.05, "gem");
        m.box(HEAD, -1, 32.4, -3, 2, 5, 6, 0.2, "metal");
        m.chain(HEAD, false, 4.6, 29, -1, 40, new double[][] {{0, 3, 2}, {25, 3, 1}, {25, 2, 1}}, "horn");
        m.chain(HEAD, false, -4.6, 29, -1, 140, new double[][] {{0, 3, 2}, {-25, 3, 1}, {-25, 2, 1}}, "horn");
        // robe with the golden stole and a mantle over the shoulders
        m.box(BODY, -4, 12, -2, 8, 12, 4, 0.55, "robe");
        m.box(BODY, -5, 21, -3, 10, 3, 6, 0.45, "metal");
        m.box(BODY, -1, 11, -2.9, 2, 11, 1, 0.1, "metal");
        m.box(BODY, -1, 18, -3.3, 2, 2, 1, 0.05, "gem");
        m.rot(BODY, -6, 0, 3.2, 12, 24, 1, 0.0, "robe", 5, 0, 0);
        // wide sleeves with golden cuffs
        m.pair(RARM, LARM, -8.6, 13, -2.6, 5, 11, 5, 0.3, "robe");
        m.pair(RARM, LARM, -8.8, 12, -2.8, 5, 2, 5, 0.4, "metal");
        // the robe down to the feet
        m.pair(RLEG, LLEG, -4.3, 1, -2.5, 5, 11, 5, 0.3, "robe");
        m.pair(RBOOT, LBOOT, -4.3, 0, -2.6, 5, 2, 5, 0.4, "metal");
        return m;
    }

    /** A guard of the Sanctuary: bronze helmet with a red crest, breastplate, leather strips, red cape. */
    static Model guard() {
        Model m = new Model("sanctuary_guard", new Palette(0xC0904A, 0x6A4022, 0xB02020, 0xE8E0D0), null);
        m.box(HEAD, -4, 27.5, -4, 8, 4, 8, 0.55, "metal");
        m.pair(HEAD, HEAD, -4.7, 24.5, -3.8, 1, 4, 5, 0.3, "metal");
        m.box(HEAD, -0.5, 25.5, -4.9, 1, 4, 1, 0.1, "metal");
        m.box(HEAD, -0.5, 31.5, -4.5, 1, 3, 10, 0.25, "redrobe");
        m.box(BODY, -4, 15, -2, 8, 9, 4, 0.55, "metal");
        m.box(BODY, -4, 13, -2, 8, 2, 4, 0.6, "robe");
        for (int k = 0; k < 4; k++) {
            m.box(BODY, -4 + k * 2, 8.5, -2.7, 2, 4, 1, 0.05, "robe");
        }
        m.rot(BODY, -5, 3, 3.1, 10, 21, 1, 0.0, "redrobe", 6, 0, 0);
        m.pair(RARM, LARM, -8.8, 21.5, -2.8, 5, 3, 6, 0.3, "metal");
        m.pair(RARM, LARM, -8.2, 12, -2.2, 4, 4, 4, 0.4, "robe");
        m.pair(RLEG, LLEG, -3.9, 2, -2.5, 4, 6, 1, 0.3, "metal");
        m.pair(RBOOT, LBOOT, -3.9, 0, -2, 4, 2, 4, 0.4, "robe");
        return m;
    }

    // ------------------------------------------------------------------ writing

    static String num(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.format(java.util.Locale.ROOT, "%.3f", d);
    }

    static final String[][] BONES = {
            {HEAD, "0", "24", "0"}, {BODY, "0", "24", "0"}, {RARM, "-5", "22", "0"}, {LARM, "5", "22", "0"},
            {RLEG, "-1.9", "12", "0"}, {LLEG, "1.9", "12", "0"}, {RBOOT, "-1.9", "12", "0"}, {LBOOT, "1.9", "12", "0"}};

    static int[][] pack(List<Cube> cubes) {
        int[][] uv = new int[cubes.size()][2];
        int x = 0, y = 0, rowH = 0;
        for (int i = 0; i < cubes.size(); i++) {
            Cube c = cubes.get(i);
            int w = 2 * (c.sx() + c.sz()), h = c.sy() + c.sz();
            if (x + w > TEX) {
                x = 0;
                y += rowH + 1;
                rowH = 0;
            }
            uv[i][0] = x;
            uv[i][1] = y;
            x += w + 1;
            rowH = Math.max(rowH, h);
        }
        if (y + rowH > TEX) {
            throw new IllegalStateException("UVs do not fit");
        }
        return uv;
    }

    static void writeModel(Model m, int[][] uv) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"format_version\": \"1.12.0\",\n  \"minecraft:geometry\": [{\n");
        sb.append("    \"description\": {\"identifier\": \"geometry.cosmocraft.").append(m.id).append("\", \"texture_width\": ").append(TEX)
                .append(", \"texture_height\": ").append(TEX).append(", \"visible_bounds_width\": 4, \"visible_bounds_height\": 4, \"visible_bounds_offset\": [0, 1.5, 0]},\n");
        sb.append("    \"bones\": [\n");
        for (int b = 0; b < BONES.length; b++) {
            String[] bone = BONES[b];
            sb.append("      {\"name\": \"").append(bone[0]).append("\", \"pivot\": [").append(bone[1]).append(", ").append(bone[2]).append(", ").append(bone[3])
                    .append("], \"cubes\": [");
            boolean first = true;
            for (int i = 0; i < m.cubes.size(); i++) {
                Cube c = m.cubes.get(i);
                if (!c.bone().equals(bone[0])) {
                    continue;
                }
                sb.append(first ? "" : ",");
                first = false;
                sb.append("\n        {\"origin\": [").append(num(c.ox())).append(", ").append(num(c.oy())).append(", ").append(num(c.oz()))
                        .append("], \"size\": [").append(c.sx()).append(", ").append(c.sy()).append(", ").append(c.sz())
                        .append("], \"inflate\": ").append(num(c.inflate()));
                if (c.rx() != 0 || c.ry() != 0 || c.rz() != 0) {
                    sb.append(", \"pivot\": [").append(num(c.px())).append(", ").append(num(c.py())).append(", ").append(num(c.pz()))
                            .append("], \"rotation\": [").append(num(c.rx())).append(", ").append(num(c.ry())).append(", ").append(num(c.rz())).append("]");
                }
                sb.append(", \"uv\": [").append(uv[i][0]).append(", ").append(uv[i][1]).append("]}");
            }
            sb.append("\n      ]}").append(b + 1 < BONES.length ? ",\n" : "\n");
        }
        sb.append("    ]\n  }]\n}\n");
        Path out = ASSETS.resolve("geo/armor/" + m.id + ".geo.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, sb.toString());
    }

    /** Cloths painted as polished metal (prototype of the new look, 02/12/2026). */
    /** Everything but the Pope's robe gets the polished metal (approved by the user on 02/12/2026). */
    static final java.util.Set<String> MATTE = java.util.Set.of("pope");
    static boolean shiny = false;

    /** Mixes the color toward another (k = 0 keeps the color, 1 gives the other). */
    static int mix(int color, int other, double k) {
        k = Math.max(0, Math.min(1, k));
        int r = (int) (((color >> 16) & 0xFF) * (1 - k) + ((other >> 16) & 0xFF) * k);
        int g = (int) (((color >> 8) & 0xFF) * (1 - k) + ((other >> 8) & 0xFF) * k);
        int b = (int) ((color & 0xFF) * (1 - k) + (other & 0xFF) * k);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Polished metal as in the anime drawings: a bright reflection of the sky high on the plate, a sharp dark line
     * (the horizon) under it, a deep middle and a little light bounced from the ground at the bottom, with a diagonal
     * glint. u, t: 0..1 across and down the face.
     */
    static int polished(int color, double light, double u, double t) {
        double f;
        double sky = 0;
        if (t < 0.12) {
            f = 1.2;
            sky = 0.25;
        } else if (t < 0.34) {
            f = 1.25;
            sky = 0.45 - (t - 0.12) * 0.8;
        } else if (t < 0.42) {
            f = 0.42 + (t - 0.34) * 4.0; // the horizon: dark line under the bright band
        } else if (t < 0.85) {
            f = 0.86 - (t - 0.42) * 0.35;
        } else {
            f = 0.75 + (t - 0.85) * 1.3; // light bounced from the ground
        }
        int c = saturate(shade(color, light * f), f < 0.9 ? 1.35 : 1.1);
        // shadows of metal go deep and rich (gold turns orange-brown), never grey
        if (f < 0.8) {
            c = mix(c, saturate(shade(color, 0.32), 1.6), (0.8 - f) * 0.9);
        }
        // the reflections are a warm light of the same metal, not plain white
        int glint = mix(color, 0xFFFFFF, 0.7);
        c = mix(c, glint, sky * 1.2 * Math.min(1, light));
        double streak = Math.abs((u - t * 0.55) - 0.22);
        if (streak < 0.07) {
            c = mix(c, glint, (0.07 - streak) / 0.07 * 0.6 * Math.min(1, light));
        }
        return c;
    }

    /** More or less saturated (k > 1: richer colors), keeping the brightness. */
    static int saturate(int color, double k) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        double grey = r * 0.3 + g * 0.59 + b * 0.11;
        r = (int) Math.max(0, Math.min(255, grey + (r - grey) * k));
        g = (int) Math.max(0, Math.min(255, grey + (g - grey) * k));
        b = (int) Math.max(0, Math.min(255, grey + (b - grey) * k));
        return (r << 16) | (g << 8) | b;
    }

    static int shade(int color, double f) {
        int r = (int) Math.max(0, Math.min(255, ((color >> 16) & 0xFF) * f));
        int g = (int) Math.max(0, Math.min(255, ((color >> 8) & 0xFF) * f));
        int b = (int) Math.max(0, Math.min(255, (color & 0xFF) * f));
        return (r << 16) | (g << 8) | b;
    }

    /** The neon lines of the cloth (white on black, added as light in the color of the Cosmo). */
    static BufferedImage neon;

    static void set(BufferedImage img, int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
            img.setRGB(x, y, 0xFF000000 | rgb);
        }
    }

    /** One face (in model units) painted at S pixels per unit. */
    static void face(BufferedImage img, BufferedImage glow, int fx, int fy, int w, int h, int color, String part, double light, String[] symbol, Random random) {
        int W = w * S, H = h * S, X = fx * S, Y = fy * S;
        for (int i = 0; i < W; i++) {
            for (int j = 0; j < H; j++) {
                double t = H <= 1 ? 0 : j / (double) (H - 1);
                int c;
                switch (part) {
                    case "robe" -> {
                        double fold = 0.9 + 0.1 * Math.sin(i * Math.PI * 2 / (S * 3.0));
                        c = shade(color, light * fold * (1.05 - 0.12 * t));
                        if (j >= H - S / 2) {
                            c = shade(0xE0B840, light);
                        }
                    }
                    case "cape" -> {
                        double fold = 0.9 + 0.1 * Math.sin(i * Math.PI * 2 / (S * 3.0));
                        c = shade(0xFFFFFF, Math.max(0.93, light) * fold * (1.03 - 0.06 * t));
                        if (i < S / 2 || i >= W - S / 2 || j >= H - S) {
                            c = shade(0xE0B840, light);
                        }
                    }
                    case "gem" -> {
                        double dx = (i - W / 2.0) / (W / 2.0), dy = (j - H / 2.0) / (H / 2.0);
                        double d = Math.sqrt(dx * dx + dy * dy);
                        c = shade(color, light * (1.35 - 0.6 * d));
                        if (d < 0.3 && i < W / 2 && j < H / 2) {
                            c = 0xFFFFFF;
                        }
                        if (glow != null) {
                            glow.setRGB(X + i, Y + j, 0xFF000000 | c);
                        }
                    }
                    case "horn" -> {
                        double band = (j / (double) S) % 1.0 < 0.25 ? 0.75 : 1.0;
                        c = shade(color, light * band * (1.15 - 0.3 * t));
                    }
                    case "spike" -> c = shiny ? polished(color, light, i / (double) Math.max(1, W - 1), t) : shade(color, light * (1.1 - 0.35 * t));
                    default -> {
                        if (shiny) {
                            c = polished(color, light, i / (double) Math.max(1, W - 1), t);
                            if (h >= 4 && (j % (S * 3)) == S * 3 - 2) {
                                c = shade(color, light * 0.5);
                            } else if (h >= 4 && (j % (S * 3)) == S * 3 - 1) {
                                c = mix(shade(color, light * 1.3), 0xFFFFFF, 0.3);
                            }
                            break;
                        }
                        // gold plate: gradient, fine noise, engraved bands every 3 units on tall faces
                        double noise = 0.97 + random.nextDouble() * 0.06;
                        c = shade(color, light * (1.12 - 0.28 * t) * noise);
                        if (h >= 4 && (j % (S * 3)) == S * 3 - 2) {
                            c = shade(color, light * 0.62);
                        } else if (h >= 4 && (j % (S * 3)) == S * 3 - 1) {
                            c = shade(color, light * 1.3);
                        }
                    }
                }
                // bevel: bright top/left edge, dark bottom/right edge
                if (shiny && !part.equals("cape") && !part.equals("gem") && !part.equals("robe")) {
                    // polished edges: a thin white rim on top and left, a deep line at the bottom and right
                    if (i == 0 || j == 0) {
                        c = mix(shade(color, light * 1.4), 0xFFFFFF, 0.55);
                    } else if (i == W - 1 || j == H - 1) {
                        c = shade(color, light * 0.4);
                    } else if (i == 1 || j == 1) {
                        c = mix(shade(color, light * 1.2), 0xFFFFFF, 0.2);
                    }
                    if (neon != null && (i == 0 || j == 0 || i == W - 1 || j == H - 1)) {
                        neon.setRGB(X + i, Y + j, 0xFFFFFFFF);
                    }
                } else if (!part.equals("cape") && !part.equals("gem") && !part.equals("robe")) {
                    if (i == 0 || j == 0) {
                        c = shade(color, light * 1.45);
                    } else if (i == W - 1 || j == H - 1) {
                        c = shade(color, light * 0.5);
                    } else if (i == 1 || j == 1) {
                        c = shade(color, light * 1.2);
                    }
                }
                img.setRGB(X + i, Y + j, 0xFF000000 | c);
            }
        }
        if (symbol != null) {
            // the sign of the House in relief, centered on the face
            int n = symbol.length, scale = Math.max(1, Math.min(W, H) / (n + 2));
            int ox = X + (W - n * scale) / 2, oy = Y + (H - n * scale) / 2;
            for (int r = 0; r < n; r++) {
                for (int q = 0; q < n; q++) {
                    if (symbol[r].charAt(q) != '#') {
                        continue;
                    }
                    for (int a = 0; a < scale; a++) {
                        for (int bb = 0; bb < scale; bb++) {
                            set(img, ox + q * scale + a, oy + r * scale + bb, shade(color, 0.5));
                            set(img, ox + q * scale + a - 1, oy + r * scale + bb - 1, shade(color, 1.45));
                        }
                    }
                }
            }
            for (int r = 0; r < n; r++) {
                for (int q = 0; q < n; q++) {
                    if (symbol[r].charAt(q) == '#') {
                        for (int a = 0; a < scale; a++) {
                            for (int bb = 0; bb < scale; bb++) {
                                set(img, ox + q * scale + a, oy + r * scale + bb, shade(color, 0.55));
                            }
                        }
                    }
                }
            }
        }
    }

    static void writeTexture(Model m, int[][] uv) throws IOException {
        BufferedImage img = new BufferedImage(TEX * S, TEX * S, BufferedImage.TYPE_INT_ARGB);
        BufferedImage glow = new BufferedImage(TEX * S, TEX * S, BufferedImage.TYPE_INT_ARGB);
        neon = new BufferedImage(TEX * S, TEX * S, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < TEX * S; x++) {
            for (int y = 0; y < TEX * S; y++) {
                neon.setRGB(x, y, 0xFF000000); // black adds no light
            }
        }
        shiny = !MATTE.contains(m.id);
        Random random = new Random(m.id.hashCode());
        Palette p = m.palette;
        for (int i = 0; i < m.cubes.size(); i++) {
            Cube c = m.cubes.get(i);
            int base = switch (c.part()) {
                case "trim" -> p.trim();
                case "gem" -> p.gem();
                case "spike" -> p.spike();
                case "horn" -> shade(p.metal(), 1.05);
                case "wing" -> shade(p.metal(), 1.15);
                case "robe" -> p.trim();
                case "redrobe" -> p.gem();
                default -> p.metal();
            };
            String part = c.part().equals("emblem") ? "metal" : c.part().equals("wing") ? "horn" : c.part().equals("redrobe") ? "robe" : c.part();
            int u = uv[i][0], v = uv[i][1], w = c.sx(), h = c.sy(), d = c.sz();
            Random r = new Random(random.nextLong());
            face(img, glow, u + d, v, w, d, base, part, 1.15, null, r);                       // top
            face(img, glow, u + d + w, v, w, d, base, part, 0.7, null, r);                    // bottom
            face(img, glow, u, v + d, d, h, base, part, 0.88, null, r);                       // east
            face(img, glow, u + d, v + d, w, h, base, part, 1.0, c.part().equals("emblem") ? m.symbol : null, r); // front
            face(img, glow, u + d + w, v + d, d, h, base, part, 0.88, null, r);               // west
            face(img, glow, u + 2 * d + w, v + d, w, h, base, part, 0.8, null, r);            // back
        }
        File out = ASSETS.resolve("textures/armor/" + m.id + "_hd.png").toFile();
        ImageIO.write(img, "png", out);
        // GeckoLib refuses an empty glow mask: one lit pixel in a corner no model uses
        glow.setRGB(TEX * S - 1, TEX * S - 1, 0xFF000000 | p.gem());
        ImageIO.write(glow, "png", ASSETS.resolve("textures/armor/" + m.id + "_hd_glowmask.png").toFile());
        if (shiny) {
            ImageIO.write(neon, "png", ASSETS.resolve("textures/armor/" + m.id + "_hd_neon.png").toFile());
        }
    }

    // ------------------------------------------------------------------ hair of the Gold Saints (64x32)

    static void hair(String skin, int color) throws IOException {
        BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(skin.hashCode());
        for (int x = 0; x < 64; x++) {
            double strand = 0.85 + 0.3 * random.nextDouble();
            for (int y = 0; y < 32; y++) {
                double f = strand * (1.1 - 0.25 * (y % 16) / 15.0);
                if ((x + y / 6) % 4 == 0) {
                    f *= 0.78;
                }
                img.setRGB(x, y, 0xFF000000 | shade(color, f));
            }
        }
        ImageIO.write(img, "png", ASSETS.resolve("textures/entity/saint_hair_" + skin + ".png").toFile());
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("hair")) {
            hair("dragon", 0x15151C); // only the hair of the Bronze Saints
            hair("andromeda", 0x3E8A4A);
            return;
        }
        for (Model m : List.of(aries(), taurus(), gemini(), cancer(), leo(), virgo(), libra(), scorpio(), sagittarius(), capricorn(), aquarius(), pisces(),
                pegasus(), dragon(), cygnus(), andromeda(), phoenix(), blackKnight(), lizard(), eagle(), crow(), kraken(), pope(), guard())) {
            int[][] uv = pack(m.cubes);
            writeModel(m, uv);
            writeTexture(m, uv);
            System.out.println(m.id + ": " + m.cubes.size() + " cubes");
        }
        hair("aries", 0xB9A2DC);
        hair("gemini", 0x3D5BAE);
        hair("gemini_dark", 0xCFCFD8);
        hair("virgo", 0xF2D46C);
        hair("scorpio", 0x34307E);
        hair("aquarius", 0x2C5868);
        hair("pisces", 0x8CCCE6);
        hair("misty", 0xF0D474);
        hair("isaak", 0x2E8A4E);
        hair("dragon", 0x15151C);
        hair("andromeda", 0x3E8A4A);
    }
}
