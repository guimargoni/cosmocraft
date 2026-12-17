import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;

import javax.imageio.ImageIO;

/**
 * Hades for the title screen (Lancamento 1 teaser, docs/LANCAMENTO_1_SPEC.md): an original model of the true body of
 * Hades in his divine Surplice, with segmented wings and his sword. Writes, all editable (Blockbench opens the geo
 * and animation files; this generator rebuilds everything):
 * <ul>
 * <li>geo/hades/hades.geo.json (GeckoLib 4 / Bedrock 1.12 format, per-face UV, bone hierarchy)</li>
 * <li>textures/hades/hades.png (512x512) and hades_glowmask.png (emissive details only)</li>
 * <li>animations/hades/hades.animation.json (8 s idle loop, keyframes every 0.2 s)</li>
 * <li>textures/gui/hades_sky.png (night sky of the Underworld with silhouettes) and hades_corona.png (eclipse)</li>
 * <li>tools/out/hades_preview.png: software render of the posed model (front, three quarters, side) to check it</li>
 * </ul>
 * Coordinates are Bedrock pixels: feet at y=0, the character faces north (-Z), his right side is -X.
 * Run: java tools/GenHades.java
 */
public class GenHades {
    static final Path ASSETS = Path.of("src/main/resources/assets/cosmocraft");
    static final int TEX = 512;

    // palette of the specification
    static final int BLACK = 0x100E18, METAL = 0x302C40, SHINE = 0x77718D, VIOLET = 0x9E57E8, LILAC = 0xD2B3FF, CORE = 0xE5D2FF;

    enum Mat { METAL, CLOTH, SKIN, FACE, HAIR, BLADE, GRIP, GEM, FEATHER }

    record Bone(String name, String parent, double[] pivot, double[] rot) {}

    static final class Cube {
        String bone;
        double[] o, s, pivot, rot;
        double inflate;
        Mat mat;
        boolean trim;
        int[][] uv = new int[6][]; // north, east, south, west, up, down: {u, v, w, h}

        Cube rot(double px, double py, double pz, double rx, double ry, double rz) {
            pivot = new double[] {px, py, pz};
            rot = new double[] {rx, ry, rz};
            return this;
        }

        /** Rotated around its own center. */
        Cube spin(double rx, double ry, double rz) {
            return rot(o[0] + s[0] / 2, o[1] + s[1] / 2, o[2] + s[2] / 2, rx, ry, rz);
        }

        Cube inf(double v) {
            inflate = v;
            return this;
        }

        Cube trim() {
            trim = true;
            return this;
        }
    }

    static final Map<String, Bone> BONES = new LinkedHashMap<>();
    static final List<Cube> CUBES = new ArrayList<>();

    static void bone(String name, String parent, double px, double py, double pz, double rx, double ry, double rz) {
        BONES.put(name, new Bone(name, parent, new double[] {px, py, pz}, new double[] {rx, ry, rz}));
    }

    /** A bone of the right side and its mirror on the left (names ending in _r / with _r_). */
    static void boneSym(String name, String parent, double px, double py, double pz, double rx, double ry, double rz) {
        bone(name, parent, px, py, pz, rx, ry, rz);
        bone(left(name), left(parent), -px, py, pz, rx, -ry, -rz);
    }

    static String left(String n) {
        return n == null ? null : n.replace("_r_", "_l_").replaceAll("_r$", "_l");
    }

    static Cube c(String bone, double x, double y, double z, double sx, double sy, double sz, Mat mat) {
        Cube k = new Cube();
        k.bone = bone;
        k.o = new double[] {x, y, z};
        k.s = new double[] {sx, sy, sz};
        k.mat = mat;
        CUBES.add(k);
        return k;
    }

    /** Mirror of every cube added since index from (x -> -x), into the left bones or the same central bone. */
    static void mirrorFrom(int from) {
        int to = CUBES.size();
        for (int i = from; i < to; i++) {
            Cube a = CUBES.get(i);
            Cube b = new Cube();
            b.bone = left(a.bone);
            b.o = new double[] {-(a.o[0] + a.s[0]), a.o[1], a.o[2]};
            b.s = a.s.clone();
            b.inflate = a.inflate;
            b.mat = a.mat;
            b.trim = a.trim;
            if (a.pivot != null) {
                b.pivot = new double[] {-a.pivot[0], a.pivot[1], a.pivot[2]};
                b.rot = new double[] {a.rot[0], -a.rot[1], -a.rot[2]};
            }
            CUBES.add(b);
        }
    }

    // ------------------------------------------------------------------ the model

    static void build() {
        bone("root", null, 0, 0, 0, 0, 0, 0);
        bone("body", "root", 0, 12, 0, 0, 0, 0);
        bone("head", "body", 0, 24, 0, 9, 0, 0); // looking down a little, toward the viewer below him
        bone("hair_back", "head", 0, 30, 4, -4, 0, 0);
        bone("hair_back_low", "hair_back", 0, 16, 4.4, 6, 0, 0);
        boneSym("hair_side_r", "head", -4.4, 29, -1, 0, 0, 0);
        boneSym("arm_r", "body", -5, 22, 0, -14, 0, 14);
        bone("sword", "arm_r", -6, 12.5, 0, 18, 18, 30);
        bone("arm_l", "body", 5, 22, 0, 4, 0, -11);
        boneSym("wing_r", "body", -2.5, 21.5, 3.6, 0, -26, 22);
        boneSym("wing_r_mid", "wing_r", -17, 21.5, 3.6, 0, -8, 16);
        boneSym("wing_r_tip", "wing_r_mid", -31, 21.5, 3.6, 0, -6, 10);
        boneSym("leg_r", "root", -2, 12, 0, -6, 0, 3);
        bone("shin_r", "leg_r", -2, 6, 0, 14, 0, 0);
        bone("leg_l", "root", 2, 12, 0, 4, 0, -2);
        bone("shin_l", "leg_l", 2, 6, 0, 9, 0, 0);

        // the legs (right, then mirrored)
        int f = CUBES.size();
        c("leg_r", -4, 6, -2, 4, 6, 4, Mat.CLOTH);
        c("leg_r", -4.45, 6.6, -2.35, 1.0, 5.2, 4.7, Mat.METAL); // outer thigh plate
        c("leg_r", -3.9, 9.4, -2.6, 3.4, 2.4, 0.7, Mat.METAL); // upper thigh band
        c("shin_r", -4, 0, -2, 4, 6, 4, Mat.CLOTH);
        c("shin_r", -4.35, 0.3, -2.35, 4.7, 5.4, 4.7, Mat.METAL); // greave
        c("shin_r", -3.6, 0.8, -2.9, 3.2, 4.6, 0.7, Mat.METAL); // shin ridge
        c("shin_r", -4.5, 4.8, -3.0, 5.0, 2.4, 1.5, Mat.METAL); // knee guard
        c("shin_r", -2.6, 6.2, -3.4, 1.2, 2.6, 1.2, Mat.METAL).spin(-28, 0, 0); // knee spike
        c("shin_r", -4.4, -1.2, -3.2, 4.8, 1.6, 5.4, Mat.METAL); // boot
        c("shin_r", -3.4, -1.0, -5.0, 2.8, 1.2, 2.0, Mat.METAL).spin(0, 0, 0); // pointed toe
        c("shin_r", -2.7, -0.9, -6.1, 1.4, 0.9, 1.4, Mat.METAL).spin(0, 45, 0);
        c("shin_r", -4.7, 1.5, -1.0, 0.8, 3.2, 2.0, Mat.METAL).spin(0, 0, -14); // ankle fin
        f = mirrorFromLegs(f);

        // the waist: belt, buckle and the long plates of the skirt
        f = CUBES.size();
        c("body", -4.7, 11.0, -2.75, 4.7, 1.8, 5.5, Mat.METAL).trim();
        c("body", -1.9, 4.0, -3.1, 1.7, 7.4, 0.7, Mat.METAL).rot(-1.05, 11.2, -2.7, -8, 0, 2); // front slats of the skirt
        c("body", -3.6, 4.6, -3.0, 1.6, 6.8, 0.7, Mat.METAL).rot(-2.8, 11.2, -2.6, -8, 0, 6);
        c("body", -5.1, 5.3, -2.7, 1.5, 6.0, 0.7, Mat.METAL).rot(-4.3, 11.2, -2.3, -6, 12, 10);
        c("body", -5.4, 5.6, -2.2, 0.9, 5.8, 4.6, Mat.METAL).rot(-5, 11.2, 0, 0, 0, 9); // side tasset
        c("body", -4.2, 3.4, 2.4, 4.2, 8.0, 0.8, Mat.METAL).rot(-2, 11.2, 2.8, 9, 0, 0); // back tasset (long)
        mirrorFrom(f);
        c("body", -1.3, 10.4, -3.55, 2.6, 2.6, 0.9, Mat.METAL).spin(0, 0, 45); // buckle
        c("body", -0.7, 11.0, -3.95, 1.4, 1.4, 0.6, Mat.GEM).spin(0, 0, 45);

        // the torso
        c("body", -4, 12, -2, 8, 12, 4, Mat.CLOTH);
        f = CUBES.size();
        c("body", -3.9, 12.7, -2.75, 3.9, 1.3, 0.8, Mat.METAL); // abdomen bands
        c("body", -3.7, 14.2, -2.85, 3.7, 1.3, 0.8, Mat.METAL);
        c("body", -3.5, 15.7, -2.95, 3.5, 1.3, 0.8, Mat.METAL);
        c("body", -4.6, 17.3, -3.2, 4.5, 5.4, 1.3, Mat.METAL).trim().rot(-0.1, 20, -2.6, 0, 9, 0); // pectoral
        c("body", -4.7, 13.0, -2.4, 0.9, 9.6, 4.8, Mat.METAL); // ribs at the sides
        c("body", -4.5, 14.0, 2.0, 4.5, 9.8, 1.3, Mat.METAL); // back plate
        c("body", -3.9, 22.3, -2.7, 3.6, 2.6, 0.8, Mat.METAL).trim().rot(-2, 22.3, -2.3, -16, 12, 0); // high collar
        c("body", -4.8, 22.0, -1.6, 1.0, 3.6, 3.4, Mat.METAL).rot(-4.3, 22, 0, 0, 0, 12); // collar side
        mirrorFrom(f);
        c("body", -1.0, 19.0, -3.95, 2.0, 2.6, 0.9, Mat.GEM).spin(0, 0, 0); // heart gem
        c("body", -0.55, 17.6, -3.7, 1.1, 1.2, 0.6, Mat.METAL).spin(0, 0, 45);
        c("body", -0.55, 21.9, -3.7, 1.1, 1.2, 0.6, Mat.METAL).spin(0, 0, 45);

        // the arms: right holds the sword, left hangs relaxed
        f = CUBES.size();
        c("arm_r", -8, 12, -2, 4, 12, 4, Mat.CLOTH);
        c("arm_r", -8.5, 12.2, -2.5, 5.0, 5.4, 5.0, Mat.METAL); // bracer
        c("arm_r", -9.2, 13.2, -0.6, 1.2, 5.2, 1.2, Mat.METAL).rot(-8.6, 13.2, 0, 0, 0, -22); // bracer fin
        c("arm_r", -8.3, 10.8, -2.3, 4.6, 1.6, 4.6, Mat.METAL); // gauntlet (the fist)
        c("arm_r", -9.8, 21.6, -3.4, 6.4, 2.8, 6.8, Mat.METAL).trim().rot(-6.5, 23.6, 0, 0, 0, -14); // pauldron
        c("arm_r", -10.4, 19.8, -3.1, 5.8, 2.4, 6.2, Mat.METAL).rot(-7.0, 22.2, 0, 0, 0, -26);
        c("arm_r", -10.8, 18.1, -2.8, 5.0, 2.0, 5.6, Mat.METAL).rot(-7.6, 20.6, 0, 0, 0, -38);
        c("arm_r", -9.0, 24.0, -0.8, 1.6, 4.8, 1.6, Mat.METAL).rot(-8.2, 24, 0, 0, 0, -24); // pauldron horn
        c("arm_r", -10.9, 22.2, -0.65, 1.3, 3.8, 1.3, Mat.METAL).rot(-10.2, 22.2, 0, 0, 0, -50);
        c("arm_r", -8.0, 23.2, -3.9, 1.4, 1.4, 0.6, Mat.GEM).spin(0, 0, 45);
        // swept-up blades over the pauldron (the spiky shoulders of the Surplice)
        c("arm_r", -10.6, 23.4, -2.2, 1.2, 6.6, 3.6, Mat.METAL).trim().rot(-9.6, 23.4, -0.4, 0, 0, -32);
        c("arm_r", -11.6, 22.4, -1.4, 1.0, 5.0, 2.6, Mat.METAL).rot(-10.8, 22.4, -0.1, 0, 0, -52);
        c("arm_r", -9.4, 24.6, -3.0, 0.9, 4.0, 2.0, Mat.METAL).rot(-8.8, 24.6, -2.0, 0, 0, -14);
        int armRight = CUBES.size();
        mirrorFrom(f);

        // the sword of Hades, in the right fist, blade down
        c("sword", -6.45, 10.0, -0.45, 0.9, 4.4, 0.9, Mat.GRIP);
        c("sword", -6.75, 14.3, -0.75, 1.5, 1.0, 1.5, Mat.METAL);
        c("sword", -6.55, 15.1, -0.55, 1.1, 1.1, 1.1, Mat.GEM).spin(45, 0, 45); // pommel
        c("sword", -7.9, 9.0, -0.9, 3.8, 1.1, 1.8, Mat.METAL).trim(); // guard
        c("sword", -11.0, 9.3, -0.6, 3.4, 0.8, 1.2, Mat.METAL).trim().rot(-7.9, 9.7, 0, 0, 0, -24); // guard wings
        c("sword", -4.1, 9.3, -0.6, 3.4, 0.8, 1.2, Mat.METAL).trim().rot(-4.1, 9.7, 0, 0, 0, 24);
        c("sword", -11.6, 10.0, -0.4, 0.8, 1.9, 0.8, Mat.METAL).rot(-11.2, 10, 0, 0, 0, 20); // guard tips
        c("sword", -1.2, 10.0, -0.4, 0.8, 1.9, 0.8, Mat.METAL).rot(-0.8, 10, 0, 0, 0, -20);
        c("sword", -6.5, 8.6, -1.15, 1.0, 1.0, 0.5, Mat.GEM).spin(0, 0, 45);
        c("sword", -7.5, -17.0, -0.3, 3.0, 26.0, 0.6, Mat.BLADE); // broad blade
        c("sword", -7.12, -18.7, -0.25, 2.24, 2.24, 0.5, Mat.BLADE).spin(0, 0, 45); // point
        c("sword", -7.35, 6.0, -0.35, 2.7, 3.0, 0.7, Mat.METAL).trim(); // ricasso collar

        // the head (after the true body of Hades in Saint Seiya Awakening): a stern face, a mane of long black hair,
        // spiky and full on top, pointed locks over the brow, thick strands down the chest and a long back of hair
        c("head", -4, 24, -4, 8, 8, 8, Mat.FACE);
        c("head", -4.6, 29.2, -4.6, 9.2, 3.4, 9.2, Mat.HAIR); // crown of the hair
        c("head", -4.7, 24.4, -1.8, 9.4, 5.4, 6.5, Mat.HAIR); // back of the head
        // spikes swept up and back over the crown, the middle ones the tallest
        for (int i = -2; i <= 2; i++) {
            double len = 4.8 - Math.abs(i) * 0.5;
            c("head", i * 1.7 - 0.9, 31.4, -2.6 + Math.abs(i) * 0.5, 1.8, len, 1.8, Mat.HAIR).rot(i * 1.7, 31.8, -1.7 + Math.abs(i) * 0.5, -72 + Math.abs(i) * 4, 0, -i * 22);
            c("head", i * 1.9 - 0.8, 31.0, 1.0, 1.6, len - 1.2, 1.6, Mat.HAIR).rot(i * 1.9, 31.4, 1.8, -78, 0, -i * 18);
        }
        c("hair_back", -5.3, 14.2, 3.2, 10.6, 16.2, 1.9, Mat.HAIR);
        c("hair_back_low", -4.9, 5.6, 3.4, 9.8, 9.6, 1.6, Mat.HAIR);
        f = CUBES.size();
        // pointed strands at the end of the back hair, of different lengths, spreading a little
        c("hair_back_low", -4.8, 1.6, 3.45, 2.4, 4.4, 1.4, Mat.HAIR).rot(-3.6, 6, 4.1, 0, 0, -9);
        c("hair_back_low", -2.6, -0.6, 3.5, 2.4, 6.4, 1.4, Mat.HAIR).rot(-1.4, 6, 4.1, 0, 0, -4);
        c("hair_back", -6.4, 15.6, 3.0, 1.8, 12.0, 1.6, Mat.HAIR).rot(-5.5, 27, 3.8, 0, 0, -10); // outer strand flaring out
        c("hair_back", -6.0, 22.0, 2.6, 1.6, 6.0, 1.4, Mat.HAIR).rot(-5.2, 28, 3.3, 0, 0, -26);
        // the locks in front of the shoulders: two thick strands from the temple down to the chest, pointed ends
        c("hair_side_r", -5.1, 16.4, -3.7, 1.5, 13.0, 2.6, Mat.HAIR).rot(-4.4, 29, -2.4, 0, 0, 3);
        c("hair_side_r", -4.6, 13.6, -3.3, 1.1, 3.4, 1.8, Mat.HAIR).rot(-4.4, 16.4, -2.4, 0, 0, -8);
        c("hair_side_r", -5.6, 18.6, -1.6, 1.4, 10.6, 2.8, Mat.HAIR).rot(-5.0, 29, -0.4, 0, 0, -6);
        c("hair_side_r", -5.9, 15.6, -1.2, 1.0, 3.4, 1.8, Mat.HAIR).rot(-5.4, 18.6, -0.4, 0, 0, -16);
        // the fringe: pointed locks hanging over the brow, parted off the centre
        c("head", -4.6, 25.0, -4.7, 1.3, 5.0, 1.2, Mat.HAIR).rot(-4.0, 30, -4.1, 0, 0, -4);
        c("head", -3.4, 29.3, -4.75, 1.4, 2.0, 0.7, Mat.HAIR).rot(-2.7, 30.6, -4.4, 0, 0, -10);
        c("head", -2.0, 29.6, -4.8, 1.3, 1.6, 0.7, Mat.HAIR).rot(-1.4, 30.6, -4.4, 0, 0, 6);
        c("head", -4.4, 29.4, -4.9, 4.2, 1.6, 1.2, Mat.HAIR).rot(-0.3, 30.2, -4.1, 0, 0, -8);
        mirrorFrom(f);
        c("head", -0.7, 27.4, -4.85, 0.9, 3.6, 0.7, Mat.HAIR).rot(-0.3, 30.6, -4.4, 0, 0, 6); // the long lock between the eyes
        c("head", -2.2, 31.7, -5.0, 4.4, 0.6, 0.5, Mat.METAL).trim(); // thin circlet under the fringe
        c("head", -0.45, 31.55, -5.4, 0.9, 0.9, 0.5, Mat.GEM).spin(0, 0, 45);

        // the wings (inspired by the feathered wings of Hades in Saint Seiya Awakening): a curved arm of three segments,
        // a row of short coverts over long tapered flight feathers whose tips curve outward
        f = CUBES.size();
        c("wing_r", -4.5, 19.2, 2.6, 3.0, 4.6, 2.2, Mat.METAL).trim(); // root on the back
        c("wing_r", -17.2, 20.6, 2.9, 14.0, 2.0, 1.6, Mat.METAL).trim(); // arm 1
        // broad overlapping feathers in three rows (long flight feathers, coverts, short marginals on the arm), each
        // feather a little behind its neighbour so they layer like the wings of Hades in Saint Seiya Awakening
        for (int i = 0; i < 5; i++) {
            feather("wing_r", -5.2 - i * 2.7, 21.0, 3.3 + (i % 2) * 0.09, 8 + i * 1.3, 4.8, -14 + i * 2.5);
            feather("wing_r", -4.8 - i * 2.7, 21.6, 2.75 + (i % 2) * 0.09, 5.2, 4.6, -10 + i * 2); // covert in front
            if (i % 2 == 0) {
                feather("wing_r", -4.4 - i * 2.7, 22.2, 2.25, 2.8, 3.8, -6 + i * 2); // marginal
            }
        }
        c("wing_r_mid", -31.0, 20.8, 3.0, 14.2, 1.8, 1.4, Mat.METAL).trim(); // arm 2
        for (int i = 0; i < 6; i++) {
            feather("wing_r_mid", -18.0 - i * 2.3, 21.0, 3.3 + (i % 2) * 0.09, 13 + i * 1.6, 4.8, -20 + i * 2.6);
            feather("wing_r_mid", -18.4 - i * 2.3, 21.6, 2.75 + (i % 2) * 0.09, 6.2, 4.4, -16 + i * 2);
            if (i % 2 == 0) {
                feather("wing_r_mid", -18.2 - i * 2.3, 22.2, 2.25, 3.0, 4.0, -10 + i * 2);
            }
        }
        c("wing_r_mid", -18.5, 21.8, 3.1, 1.1, 2.6, 1.0, Mat.METAL).rot(-18, 21.8, 3.6, 0, 0, -26);
        c("wing_r_tip", -40.0, 20.9, 3.0, 9.4, 1.4, 1.2, Mat.METAL).trim(); // arm 3
        c("wing_r_tip", -44.0, 20.6, 3.05, 4.6, 1.0, 1.0, Mat.METAL).rot(-40, 21.1, 3.5, 0, 0, -16); // claw
        for (int i = 0; i < 5; i++) {
            feather("wing_r_tip", -31.8 - i * 2.0, 21.0, 3.3 + (i % 2) * 0.09, 22 + i * 1.6, 5.2, -24 + i * 6.5);
            feather("wing_r_tip", -32.2 - i * 2.0, 21.6, 2.75 + (i % 2) * 0.09, 7.0, 4.4, -18 + i * 5);
        }
        mirrorFrom(f);
    }

    /**
     * A tapered feather hanging from (x, y): a wide base and a narrower tip whose angle bends a little further out,
     * so the feather curves. angle in degrees, positive = the tip goes outward (to -X on the right wing).
     */
    static void feather(String bone, double x, double y, double z, double len, double w, double angle) {
        double lb = len * 0.62, lt = len * 0.45;
        c(bone, x - w / 2, y - lb, z, w, lb, 0.5, Mat.FEATHER).rot(x, y, z + 0.25, 0, 0, angle);
        double a = Math.toRadians(angle);
        double px = x - Math.sin(a) * (lb - 0.3), py = y - Math.cos(a) * (lb - 0.3);
        double wt = w * 0.48;
        c(bone, px - wt / 2, py - lt, z + 0.02, wt, lt, 0.45, Mat.FEATHER).rot(px, py, z + 0.25, 0, 0, angle + 9);
    }

    /** The legs are posed differently, so the left leg is mirrored into its own bones (leg_l, shin_l). */
    static int mirrorFromLegs(int from) {
        int to = CUBES.size();
        for (int i = from; i < to; i++) {
            Cube a = CUBES.get(i);
            Cube b = new Cube();
            b.bone = a.bone.replace("_r", "_l");
            b.o = new double[] {-(a.o[0] + a.s[0]), a.o[1], a.o[2]};
            b.s = a.s.clone();
            b.inflate = a.inflate;
            b.mat = a.mat;
            b.trim = a.trim;
            if (a.pivot != null) {
                b.pivot = new double[] {-a.pivot[0], a.pivot[1], a.pivot[2]};
                b.rot = new double[] {a.rot[0], -a.rot[1], -a.rot[2]};
            }
            CUBES.add(b);
        }
        return CUBES.size();
    }

    // ------------------------------------------------------------------ texture layout and painting

    /** Pixels per model unit of each material (the face gets more to carry the eyes). */
    static double density(Cube k, int face) {
        if (k.mat == Mat.FACE && face == 0) {
            return 2.2;
        }
        if (k.mat == Mat.GEM || k.mat == Mat.GRIP) {
            return 0.7;
        }
        if (k.mat == Mat.CLOTH) {
            return 0.55; // mostly hidden under the plates
        }
        return 1.0;
    }

    static double[] faceSize(Cube k, int f) {
        double sx = k.s[0], sy = k.s[1], sz = k.s[2];
        return switch (f) {
            case 0, 2 -> new double[] {sx, sy};
            case 1, 3 -> new double[] {sz, sy};
            default -> new double[] {sx, sz};
        };
    }

    static boolean layout(double d) {
        record F(Cube k, int f, int w, int h) {}
        List<F> faces = new ArrayList<>();
        for (Cube k : CUBES) {
            for (int f = 0; f < 6; f++) {
                double[] sz = faceSize(k, f);
                double dd = d * density(k, f);
                faces.add(new F(k, f, Math.max(2, (int) Math.ceil(sz[0] * dd)), Math.max(2, (int) Math.ceil(sz[1] * dd))));
            }
        }
        faces.sort(Comparator.comparingInt((F x) -> -x.h).thenComparingInt(x -> -x.w));
        int x = 0, y = 0, row = 0;
        for (F fc : faces) {
            if (x + fc.w > TEX) {
                x = 0;
                y += row;
                row = 0;
            }
            if (fc.w > TEX || y + fc.h > TEX) {
                return false;
            }
            fc.k.uv[fc.f] = new int[] {x, y, fc.w, fc.h};
            x += fc.w;
            row = Math.max(row, fc.h);
        }
        return true;
    }

    static int lerp(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static int mul(int c, double f) {
        int r = (int) Math.min(255, ((c >> 16) & 255) * f), g = (int) Math.min(255, ((c >> 8) & 255) * f), b = (int) Math.min(255, (c & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    static BufferedImage tex, glow;
    static final Random RNG = new Random(1666);

    static void px(int x, int y, int rgb) {
        tex.setRGB(x, y, 0xFF000000 | rgb);
    }

    static void glowPx(int x, int y, int rgb, int alpha) {
        glow.setRGB(x, y, (alpha << 24) | rgb);
    }

    static void paint() {
        tex = new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB);
        glow = new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB);
        for (Cube k : CUBES) {
            for (int f = 0; f < 6; f++) {
                int[] r = k.uv[f];
                paintFace(k, f, r[0], r[1], r[2], r[3]);
            }
        }
    }

    static void paintFace(Cube k, int f, int x0, int y0, int w, int h) {
        boolean side = f < 4;
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                double u = (i + 0.5) / w, v = (j + 0.5) / h; // v = 0 at the top of side faces
                boolean edge = i == 0 || j == 0 || i == w - 1 || j == h - 1;
                boolean edgeTL = i == 0 || j == 0;
                double n = RNG.nextDouble();
                int c;
                switch (k.mat) {
                    case METAL -> {
                        // black polished metal: sky reflection on top, dark horizon line under the middle, warm-violet floor
                        double t = side ? v : 0.25;
                        int base;
                        if (t < 0.38) {
                            base = lerp(0xA6A2C2, METAL, t / 0.38); // bright sky reflection: the armour stays black but reads as polished metal
                        } else if (t < 0.55) {
                            base = lerp(METAL, BLACK, (t - 0.38) / 0.17);
                        } else {
                            base = lerp(0x1A1726, 0x2A2438, (t - 0.55) / 0.45);
                        }
                        c = mul(base, 0.96 + n * 0.08);
                        if (edge) {
                            c = edgeTL ? 0xB4B0CA : BLACK;
                        } else if (w >= 10 && h >= 10 && (i == 2 || j == 2 || i == w - 3 || j == h - 3)) {
                            c = lerp(c, BLACK, 0.55); // engraved inner line
                        } else if (w >= 10 && h >= 10 && (i == 3 || j == 3) && i < w - 3 && j < h - 3) {
                            c = lerp(c, SHINE, 0.35); // its lit lip
                        }
                        if (side && Math.abs(v - 0.18) < 0.05 && !edge) {
                            c = lerp(c, 0xE6E4F4, 0.75); // sharp silver highlight band near the top
                        }
                        if (k.trim && !edge && w >= 6 && h >= 6 && (i == 1 || j == 1 || i == w - 2 || j == h - 2)) {
                            c = lerp(c, VIOLET, 0.5); // violet trim along the edges (emissive)
                            glowPx(x0 + i, y0 + j, VIOLET, 150);
                        }
                    }
                    case FEATHER -> {
                        // long plate of the wing: dark metal with a central ridge, lit edge, violet glint at the tip
                        double ridge = 1 - Math.min(1, Math.abs(u - 0.5) * 4);
                        int base = lerp(0x16141F, 0x4A4562, ridge * 0.85 + (side ? (1 - v) * 0.3 : 0)); // dark feather, lit shaft
                        c = mul(base, 0.95 + n * 0.1);
                        if (side && i == 0) {
                            c = 0xA8A4C6; // lit leading edge
                        } else if (side && i == w - 1) {
                            c = lerp(c, BLACK, 0.6); // shadowed trailing edge, so neighbours separate
                        }
                        if (side && ((i * 2 + j) % 9 == 0) && i > 0 && i < w - 1) {
                            c = lerp(c, 0x6C7AA8, 0.25); // faint slanted barbs with a cold sheen
                        }
                        if (side && v > 0.93) {
                            c = lerp(c, LILAC, (v - 0.93) / 0.07 * 0.4);
                            glowPx(x0 + i, y0 + j, VIOLET, (int) (40 + 110 * (v - 0.93) / 0.07));
                        }
                    }
                    case CLOTH -> c = mul(0x1C1928, 0.9 + n * 0.2 + ((i + j) % 2) * 0.04);
                    case SKIN -> c = mul(0xE8D8CC, 0.97 + n * 0.04);
                    case FACE -> c = f == 0 ? face(u, v) : (f == 4 ? 0x15121D : mul(0xE2D0C4, 0.97 + n * 0.04));
                    case HAIR -> {
                        // black hair in strands with a cold violet sheen
                        double strand = Math.sin(u * w * 1.7 + Math.sin(v * 9) * 1.2);
                        int base = lerp(0x0D0B13, 0x262035, 0.35 + 0.35 * strand);
                        if (side && Math.abs(v - 0.22) < 0.06) {
                            base = lerp(base, 0x5A5278, 0.45 * (1 - Math.abs(v - 0.22) / 0.06));
                        }
                        c = mul(base, 0.92 + n * 0.16);
                    }
                    case BLADE -> {
                        // dark steel, bright edges, a violet fuller down the middle (emissive)
                        double across = Math.abs(u - 0.5) * 2; // 0 center .. 1 edge
                        int base = lerp(0x3E3A4E, 0xC4BED8, Math.pow(across, 2.2));
                        if (side && (f == 0 || f == 2) && across < 0.16 && v > 0.06 && v < 0.93) {
                            base = lerp(0x6C3DB0, CORE, 1 - across / 0.16);
                            glowPx(x0 + i, y0 + j, VIOLET, (int) (120 + 120 * (1 - across / 0.16)));
                        }
                        c = mul(base, 0.97 + n * 0.06);
                    }
                    case GRIP -> c = ((j + i) % 3 == 0) ? 0x3A2E48 : mul(0x1E1828, 0.9 + n * 0.2);
                    case GEM -> {
                        double r = Math.hypot(u - 0.4, v - 0.35);
                        c = lerp(CORE, VIOLET, Math.min(1, r * 1.8));
                        if (edge) {
                            c = 0x4A2A7A;
                        }
                        glowPx(x0 + i, y0 + j, lerp(CORE, VIOLET, Math.min(1, r * 1.5)), edge ? 120 : 255);
                    }
                    default -> c = 0xFF00FF;
                }
                px(x0 + i, y0 + j, c);
            }
        }
    }

    /**
     * The face of Hades, a young god, cold and stern (after the true body in Saint Seiya Awakening): pale skin with an
     * angular jaw shaded in, pointed locks of the fringe over the brow, thick straight brows lowered toward the nose,
     * narrow sharp eyes with green irises under heavy lids, a long nose and a flat, closed mouth.
     */
    static int face(double u, double v) {
        int c = 0xE4D4CA;
        double off = Math.abs(u - 0.5);
        // angular jaw: the cheeks are shaded in a V from the cheekbones to the chin, and the temples under the hair
        double jaw = off - (0.40 - Math.max(0, v - 0.52) * 0.55);
        if (jaw > 0) {
            c = lerp(c, 0xB7A197, Math.min(0.75, 0.35 + jaw * 6));
        }
        if (v > 0.58 && v < 0.66 && off > 0.25 && off < 0.37) {
            c = lerp(c, 0xC9B4A9, 0.5); // under the cheekbone
        }
        // the fringe: pointed locks of black hair over the forehead, one longer lock between the eyes
        double saw = (u * 6.0 + 0.25) % 1.0, spike = 1 - Math.abs(saw - 0.5) * 2;
        double fringe = 0.13 + 0.15 * spike * spike;
        if (Math.abs(u - 0.46) < 0.035 - (v - 0.25) * 0.12) {
            fringe = Math.max(fringe, 0.44);
        }
        if (v < fringe) {
            double sheen = Math.abs(v - fringe * 0.45) < 0.03 ? 0.4 : 0;
            return lerp(lerp(0x0D0B13, 0x262035, 0.3 + 0.3 * Math.sin(u * 60)), 0x5C6A94, sheen);
        }
        if (v < fringe + 0.05) {
            c = lerp(c, 0x8E7A78, 0.55); // shadow cast by the hair
        }
        double eyeY = 0.5;
        for (int s = -1; s <= 1; s += 2) {
            double ex = 0.5 + s * 0.19, t = (u - ex) * s; // t > 0 toward the outer corner
            // brow: thick and straight, the inner end lowered toward the nose (a stern look)
            double by = 0.392 - t * 0.17;
            if (Math.abs(t) < 0.13 && Math.abs(v - by) < 0.022 + (0.13 - Math.abs(t)) * 0.06) {
                c = 0x1A1520;
            }
            // the eye: narrow almond, the outer corner lifted
            double ey = eyeY - t * 0.16;
            double dx = (u - ex) / 0.12, dy = (v - ey) / 0.036;
            if (dx * dx + dy * dy < 1) {
                c = 0xEDE9EE;
                double ix = (u - (ex - s * 0.012)) / 0.05, iy = (v - ey) / 0.06;
                double ir = ix * ix + iy * iy;
                if (ir < 1) {
                    c = lerp(0x8FE2C8, 0x1F6E62, Math.sqrt(ir) * 0.9 + (v < ey ? 0.25 : 0)); // green iris, darker under the lid
                    if (ir < 0.16) {
                        c = 0x0F2A28;
                    }
                    double hx = (u - (ex - s * 0.03)) / 0.016, hy = (v - (ey - 0.012)) / 0.014;
                    if (hx * hx + hy * hy < 1) {
                        c = 0xFFFFFF;
                    }
                }
            }
            // heavy upper lid line, extended past the outer corner; a faint lower line
            if (dy > -1.55 && dy < -0.7 && dx > -1.05 && dx < 1.35) {
                c = 0x15111B;
            }
            if (Math.abs(dy - 1.0) < 0.25 && dx > -0.4 && dx < 1.0) {
                c = lerp(c, 0x9A8582, 0.6);
            }
        }
        // nose: long bridge shaded on one side, a short shadow under it
        if (u > 0.515 && u < 0.545 && v > 0.47 && v < 0.67) {
            c = lerp(c, 0xBCA69B, 0.55);
        }
        if (Math.abs(v - 0.678) < 0.012 && Math.abs(u - 0.505) < 0.05) {
            c = lerp(c, 0xA48C82, 0.75);
        }
        // mouth: flat and closed, a shadow under the lip and on the chin
        if (Math.abs(v - 0.79) < 0.011 && off < 0.08) {
            c = 0x7E6260;
        }
        if (Math.abs(v - 0.835) < 0.01 && off < 0.04) {
            c = lerp(c, 0xB8A096, 0.6);
        }
        return c;
    }

    // ------------------------------------------------------------------ files

    static String num(double v) {
        if (Math.abs(v - Math.round(v)) < 1e-6) {
            return Long.toString(Math.round(v));
        }
        String t = String.format(Locale.ROOT, "%.3f", v).replaceAll("0+$", "").replaceAll("[.]$", "");
        return t.equals("-0") ? "0" : t;
    }

    static String vec(double[] a) {
        return "[" + num(a[0]) + ", " + num(a[1]) + ", " + num(a[2]) + "]";
    }

    static final String[] FACES = {"north", "east", "south", "west", "up", "down"};

    static String geoJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"format_version\": \"1.12.0\",\n  \"minecraft:geometry\": [{\n");
        sb.append("    \"description\": {\"identifier\": \"geometry.cosmocraft.hades\", \"texture_width\": ").append(TEX)
                .append(", \"texture_height\": ").append(TEX)
                .append(", \"visible_bounds_width\": 6, \"visible_bounds_height\": 4, \"visible_bounds_offset\": [0, 1.5, 0]},\n");
        sb.append("    \"bones\": [\n");
        int bi = 0;
        for (Bone b : BONES.values()) {
            sb.append("      {\"name\": \"").append(b.name).append("\"");
            if (b.parent != null) {
                sb.append(", \"parent\": \"").append(b.parent).append("\"");
            }
            sb.append(", \"pivot\": ").append(vec(b.pivot));
            if (b.rot[0] != 0 || b.rot[1] != 0 || b.rot[2] != 0) {
                sb.append(", \"rotation\": ").append(vec(b.rot));
            }
            List<Cube> cubes = CUBES.stream().filter(k -> k.bone.equals(b.name)).toList();
            if (!cubes.isEmpty()) {
                sb.append(", \"cubes\": [\n");
                for (int i = 0; i < cubes.size(); i++) {
                    Cube k = cubes.get(i);
                    sb.append("        {\"origin\": ").append(vec(k.o)).append(", \"size\": ").append(vec(k.s));
                    if (k.inflate != 0) {
                        sb.append(", \"inflate\": ").append(num(k.inflate));
                    }
                    if (k.pivot != null) {
                        sb.append(", \"pivot\": ").append(vec(k.pivot)).append(", \"rotation\": ").append(vec(k.rot));
                    }
                    sb.append(", \"uv\": {");
                    for (int f = 0; f < 6; f++) {
                        int[] r = k.uv[f];
                        sb.append(f > 0 ? ", " : "").append("\"").append(FACES[f]).append("\": {\"uv\": [").append(r[0]).append(", ").append(r[1])
                                .append("], \"uv_size\": [").append(r[2]).append(", ").append(r[3]).append("]}");
                    }
                    sb.append("}}").append(i < cubes.size() - 1 ? ",\n" : "\n");
                }
                sb.append("      ]");
            }
            sb.append("}").append(++bi < BONES.size() ? ",\n" : "\n");
        }
        sb.append("    ]\n  }]\n}\n");
        return sb.toString();
    }

    // ------------------------------------------------------------------ idle animation (8 s loop)

    static final double LOOP = 8.0, STEP = 0.2;

    record Channel(String bone, String kind, DoubleUnaryOperator x, DoubleUnaryOperator y, DoubleUnaryOperator z) {}

    static double wave(double t, double period, double phase) {
        return Math.sin(2 * Math.PI * t / period + phase);
    }

    static List<Channel> channels() {
        DoubleUnaryOperator zero = t -> 0;
        List<Channel> l = new ArrayList<>();
        // levitation: +-2.4 px (0.15 block) around the centre, one slow breath of the whole body per loop
        l.add(new Channel("root", "position", t -> 0.25 * wave(t, 8, 1.3), t -> 2.4 * wave(t, 8, 0), zero));
        l.add(new Channel("root", "rotation", t -> 0.6 * wave(t, 8, 2.0), zero, t -> 0.5 * wave(t, 8, 0.6)));
        // breathing of the chest, the head following softly
        l.add(new Channel("body", "rotation", t -> 1.0 * wave(t, 4, 0), zero, zero));
        l.add(new Channel("body", "scale", t -> 1 + 0.008 * wave(t, 4, 0), t -> 1 + 0.012 * wave(t, 4, 0), t -> 1 + 0.01 * wave(t, 4, 0)));
        l.add(new Channel("head", "rotation", t -> -0.7 * wave(t, 4, 0.4) + 0.6 * wave(t, 8, 2.2), t -> 0.8 * wave(t, 8, 1.0), zero));
        // the wings breathe open and closed (4-7 degrees at the tips), the outer segments trailing
        l.add(new Channel("wing_r", "rotation", zero, t -> 2.0 * wave(t, 4, 0.3), t -> -4.0 * wave(t, 4, 0)));
        l.add(new Channel("wing_l", "rotation", zero, t -> -2.0 * wave(t, 4, 0.3), t -> 4.0 * wave(t, 4, 0)));
        l.add(new Channel("wing_r_mid", "rotation", zero, zero, t -> -1.6 * wave(t, 4, -0.6)));
        l.add(new Channel("wing_l_mid", "rotation", zero, zero, t -> 1.6 * wave(t, 4, -0.6)));
        l.add(new Channel("wing_r_tip", "rotation", zero, zero, t -> -1.4 * wave(t, 4, -1.2)));
        l.add(new Channel("wing_l_tip", "rotation", zero, zero, t -> 1.4 * wave(t, 4, -1.2)));
        // the hair moves in the rising Cosmo
        l.add(new Channel("hair_back", "rotation", t -> 1.6 * wave(t, 4, -0.8), zero, t -> 0.8 * wave(t, 8, 0.5)));
        l.add(new Channel("hair_back_low", "rotation", t -> 2.6 * wave(t, 4, -1.6), zero, t -> 1.2 * wave(t, 8, -0.3)));
        l.add(new Channel("hair_side_r", "rotation", t -> 1.2 * wave(t, 4, -1.0), zero, t -> 1.0 * wave(t, 4, -0.5)));
        l.add(new Channel("hair_side_l", "rotation", t -> 1.2 * wave(t, 4, -1.3), zero, t -> -1.0 * wave(t, 4, -0.8)));
        // arms and sword
        l.add(new Channel("arm_r", "rotation", t -> 1.0 * wave(t, 8, 0.9), zero, t -> 0.8 * wave(t, 4, -0.4)));
        l.add(new Channel("arm_l", "rotation", t -> -1.2 * wave(t, 8, 1.4), zero, t -> -1.0 * wave(t, 4, -0.6)));
        l.add(new Channel("sword", "rotation", t -> 1.2 * wave(t, 8, 0.4), t -> 3.0 * wave(t, 8, 0), t -> 1.0 * wave(t, 8, 1.1)));
        // legs hanging in the air
        l.add(new Channel("leg_r", "rotation", t -> 1.6 * wave(t, 8, 0.7), zero, t -> 0.5 * wave(t, 8, 1.7)));
        l.add(new Channel("leg_l", "rotation", t -> -1.3 * wave(t, 8, 1.2), zero, t -> -0.5 * wave(t, 8, 2.1)));
        l.add(new Channel("shin_r", "rotation", t -> 1.2 * wave(t, 8, 0.2), zero, zero));
        l.add(new Channel("shin_l", "rotation", t -> 1.0 * wave(t, 8, 0.6), zero, zero));
        return l;
    }

    static String animationJson() {
        Map<String, List<Channel>> byBone = new LinkedHashMap<>();
        for (Channel ch : channels()) {
            byBone.computeIfAbsent(ch.bone, b -> new ArrayList<>()).add(ch);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"format_version\": \"1.8.0\",\n  \"animations\": {\n    \"animation.hades.idle\": {\n");
        sb.append("      \"loop\": true,\n      \"animation_length\": ").append(num(LOOP)).append(",\n      \"bones\": {\n");
        int bi = 0;
        for (var e : byBone.entrySet()) {
            sb.append("        \"").append(e.getKey()).append("\": {");
            int ci = 0;
            for (Channel ch : e.getValue()) {
                sb.append(ci++ > 0 ? ", " : "").append("\n          \"").append(ch.kind).append("\": {");
                int n = (int) Math.round(LOOP / STEP);
                for (int i = 0; i <= n; i++) {
                    double t = i * STEP;
                    sb.append(i > 0 ? ", " : "").append("\"").append(String.format(Locale.ROOT, "%.1f", t)).append("\": [")
                            .append(num(ch.x.applyAsDouble(t))).append(", ").append(num(ch.y.applyAsDouble(t))).append(", ")
                            .append(num(ch.z.applyAsDouble(t))).append("]");
                }
                sb.append("}");
            }
            sb.append("\n        }").append(++bi < byBone.size() ? ",\n" : "\n");
        }
        sb.append("      }\n    }\n  },\n  \"geckolib_format_version\": 2\n}\n");
        return sb.toString();
    }

    // ------------------------------------------------------------------ backdrop: sky and eclipse

    static void sky(Path out) throws IOException {
        int W = 1280, H = 720;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Random r = new Random(7);
        double[][] blobs = new double[14][];
        for (int i = 0; i < blobs.length; i++) {
            blobs[i] = new double[] {r.nextDouble() * W, r.nextDouble() * H * 0.75, 120 + r.nextDouble() * 260, r.nextDouble()};
        }
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double v = y / (double) H;
                int c = lerp(0x05040A, 0x0E0F26, Math.min(1, v * 1.3)); // black on top to deep blue
                c = lerp(c, 0x1B1030, Math.max(0, v - 0.45) * 1.2); // violet low in the sky
                double neb = 0;
                for (double[] b : blobs) {
                    double d = Math.hypot(x - b[0], (y - b[1]) * 1.6) / b[2];
                    neb += Math.max(0, 1 - d) * (0.5 + 0.5 * Math.sin(x * 0.013 + y * 0.021 + b[3] * 6));
                }
                neb = Math.min(1, neb);
                c = lerp(c, b3(neb), neb * 0.32);
                img.setRGB(x, y, c);
            }
        }
        // stars
        for (int i = 0; i < 900; i++) {
            int x = r.nextInt(W), y = r.nextInt((int) (H * 0.8));
            double b = Math.pow(r.nextDouble(), 3);
            int c = lerp(img.getRGB(x, y) & 0xFFFFFF, r.nextBoolean() ? 0xDCD6FF : 0xFFF0D8, 0.35 + 0.65 * b);
            img.setRGB(x, y, c);
            if (b > 0.7) {
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int xx = x + d[0], yy = y + d[1];
                    if (xx >= 0 && yy >= 0 && xx < W && yy < H) {
                        img.setRGB(xx, yy, lerp(img.getRGB(xx, yy) & 0xFFFFFF, 0xBDB4F0, 0.4));
                    }
                }
            }
        }
        // the Underworld far away: two ranges of jagged mountains and the towers of a citadel
        int[] far = ridge(W, r, 0.80, 0.07, 0.035);
        int[] near = ridge(W, r, 0.88, 0.06, 0.05);
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                if (y >= far[x]) {
                    img.setRGB(x, y, lerp(0x120C1E, 0x0A0712, (y - far[x]) / 80.0));
                }
            }
        }
        // citadel of Giudecca on the far range, a little right of the centre
        int cx = (int) (W * 0.66), base = far[cx];
        int[][] towers = {{-60, 14, 70}, {-38, 10, 46}, {-18, 18, 112}, {0, 12, 150}, {18, 18, 104}, {40, 10, 60}, {62, 14, 76}, {-84, 8, 34}, {86, 8, 40}};
        for (int[] t : towers) {
            int tx = cx + t[0], hw = t[1] / 2, th = t[2];
            for (int x = tx - hw; x <= tx + hw; x++) {
                for (int y = base - th; y < base + 10; y++) {
                    if (x >= 0 && x < W && y >= 0 && y < H) {
                        img.setRGB(x, y, 0x0F0A18);
                    }
                }
                // spire
                int spire = (int) ((hw - Math.abs(x - tx)) * 2.2);
                for (int y = base - th - spire; y < base - th; y++) {
                    if (x >= 0 && x < W && y >= 0) {
                        img.setRGB(x, y, 0x0F0A18);
                    }
                }
            }
            // a few violet windows
            for (int k = 0; k < th / 26; k++) {
                int wy = base - th + 14 + k * 22;
                if (wy < base - 4 && r.nextInt(3) > 0) {
                    img.setRGB(tx, wy, 0x7A4AC0);
                    img.setRGB(tx, wy + 1, 0x5A3490);
                }
            }
        }
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                if (y >= near[x]) {
                    img.setRGB(x, y, lerp(0x09060F, 0x040308, (y - near[x]) / 60.0));
                }
            }
        }
        // a thin violet haze on the horizon line
        for (int x = 0; x < W; x++) {
            for (int y = Math.max(0, far[x] - 30); y < far[x]; y++) {
                double t = 1 - (far[x] - y) / 30.0;
                img.setRGB(x, y, lerp(img.getRGB(x, y) & 0xFFFFFF, 0x3A2160, 0.35 * t));
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    static int b3(double t) {
        return lerp(0x2A1650, 0x1C2C6A, t);
    }

    static int[] ridge(int w, Random r, double base, double amp, double jag) {
        int[] y = new int[w];
        double p1 = r.nextDouble() * 10, p2 = r.nextDouble() * 10;
        int H = 720;
        for (int x = 0; x < w; x++) {
            double t = x / (double) w;
            double h = Math.sin(t * 7 + p1) * 0.5 + Math.sin(t * 17 + p2) * 0.3 + Math.abs(Math.sin(t * 43 + p1)) * 0.5;
            y[x] = (int) (H * (base - amp * h - jag * Math.abs(Math.sin(t * 97 + p2))));
        }
        return y;
    }

    /** The corona of the eclipse (drawn additively; the black disc is drawn by the screen over its centre). */
    static void corona(Path out) throws IOException {
        int S = 512;
        BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(11);
        double[] rays = new double[180];
        for (int i = 0; i < rays.length; i++) {
            rays[i] = r.nextDouble();
        }
        double disc = 0.36; // radius of the black disc (fraction of half size)
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                double dx = (x + 0.5 - S / 2.0) / (S / 2.0), dy = (y + 0.5 - S / 2.0) / (S / 2.0);
                double d = Math.hypot(dx, dy);
                double a = (Math.atan2(dy, dx) / (2 * Math.PI) + 1) % 1;
                double fi = a * rays.length;
                int i0 = (int) fi % rays.length, i1 = (i0 + 1) % rays.length;
                double ray = rays[i0] + (rays[i1] - rays[i0]) * (fi - (int) fi);
                double out1 = d - disc;
                if (out1 < -0.02) {
                    continue;
                }
                double ring = Math.exp(-Math.pow(out1 / 0.025, 2)) * 1.0; // thin bright ring at the rim
                double halo = Math.exp(-out1 / (0.10 + 0.22 * ray)) * (0.55 + 0.45 * ray);
                double inten = Math.min(1.4, ring + halo * 0.9);
                // colour by distance: white-gold rim, burnt gold, red, violet outside
                int c;
                if (out1 < 0.03) {
                    c = lerp(0xFFF4DA, 0xF0B850, out1 / 0.03);
                } else if (out1 < 0.16) {
                    c = lerp(0xE0A040, 0xC0402A, (out1 - 0.03) / 0.13);
                } else {
                    c = lerp(0xB0322E, 0x6A2AA8, Math.min(1, (out1 - 0.16) / 0.3));
                }
                double edgeFade = Math.max(0, Math.min(1, (1.0 - d) / 0.25));
                int alpha = (int) Math.min(255, 255 * Math.min(1, inten) * edgeFade);
                if (alpha <= 0) {
                    continue;
                }
                img.setRGB(x, y, (alpha << 24) | c);
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    /** The black moon of the eclipse: an almost black disc, a faint violet limb, antialiased edge. */
    static void disc(Path out) throws IOException {
        int S = 256;
        BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                double d = Math.hypot(x + 0.5 - S / 2.0, y + 0.5 - S / 2.0) / (S / 2.0);
                double a = Math.max(0, Math.min(1, (0.985 - d) * S / 2.0 / 1.5));
                if (a <= 0) {
                    continue;
                }
                int c = lerp(0x040308, 0x1A1030, Math.pow(Math.max(0, d - 0.75) / 0.25, 2));
                img.setRGB(x, y, ((int) (a * 255) << 24) | c);
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    // ------------------------------------------------------------------ software preview (same maths as the game)

    static double[] matMul(double[] a, double[] b) {
        double[] m = new double[16];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                double s = 0;
                for (int k = 0; k < 4; k++) {
                    s += a[i * 4 + k] * b[k * 4 + j];
                }
                m[i * 4 + j] = s;
            }
        }
        return m;
    }

    static double[] ident() {
        return new double[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
    }

    static double[] trans(double x, double y, double z) {
        double[] m = ident();
        m[3] = x;
        m[7] = y;
        m[11] = z;
        return m;
    }

    static double[] rotX(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[] {1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0, 0, 0, 0, 1};
    }

    static double[] rotY(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[] {c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1};
    }

    static double[] rotZ(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[] {c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
    }

    static double[] apply(double[] m, double x, double y, double z) {
        return new double[] {m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]};
    }

    /** GeckoLib conversion: pivot x mirrored, rotation (-x, -y, z), order Z, Y, X around the pivot. */
    static double[] pivotRot(double[] pivot, double[] rot) {
        double px = -pivot[0] / 16, py = pivot[1] / 16, pz = pivot[2] / 16;
        double[] m = trans(px, py, pz);
        m = matMul(m, rotZ(Math.toRadians(rot[2])));
        m = matMul(m, rotY(Math.toRadians(-rot[1])));
        m = matMul(m, rotX(Math.toRadians(-rot[0])));
        return matMul(m, trans(-px, -py, -pz));
    }

    static double[] boneMatrix(String name) {
        Bone b = BONES.get(name);
        double[] parent = b.parent == null ? ident() : boneMatrix(b.parent);
        return matMul(parent, pivotRot(b.pivot, b.rot));
    }

    static void preview(Path out) throws IOException {
        int P = 560;
        double[][] panels = {{180, P / 5.4, 1.45, 0}, {205, P / 5.4, 1.45, 0}, {260, P / 5.4, 1.45, 0}, {195, P / 0.9, 1.78, 0}, {180, P / 5.4, 0, 90}};
        double[] yaws = new double[panels.length];
        BufferedImage img = new BufferedImage(P * yaws.length, P, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < P; y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                img.setRGB(x, y, lerp(0x0C0A16, 0x241634, y / (double) P));
            }
        }
        for (int v = 0; v < yaws.length; v++) {
            double[] zbuf = new double[P * P];
            java.util.Arrays.fill(zbuf, -1e9);
            double[] view = matMul(rotX(Math.toRadians(panels[v][3])), rotY(Math.toRadians(panels[v][0])));
            double scale = panels[v][1], cy = panels[v][2];
            view = matMul(view, ident());
            for (Cube k : CUBES) {
                double[] m = matMul(view, boneMatrix(k.bone));
                if (k.pivot != null) {
                    m = matMul(m, pivotRot(k.pivot, k.rot));
                }
                double inf = k.inflate;
                double x0 = (-(k.o[0] + k.s[0]) - inf) / 16, x1 = (-k.o[0] + inf) / 16;
                double y0 = (k.o[1] - inf) / 16, y1 = (k.o[1] + k.s[1] + inf) / 16;
                double z0 = (k.o[2] - inf) / 16, z1 = (k.o[2] + k.s[2] + inf) / 16;
                double[][][] quads = faceQuads(x0, y0, z0, x1, y1, z1);
                for (int f = 0; f < 6; f++) {
                    int[] r = k.uv[f];
                    double[][] q = quads[f];
                    double[][] p = new double[4][];
                    for (int i = 0; i < 4; i++) {
                        double[] w = apply(m, q[i][0], q[i][1], q[i][2]);
                        p[i] = new double[] {P / 2.0 + w[0] * scale + v * P, P * 0.5 - (w[1] - cy) * scale, w[2]};
                    }
                    double[] e1 = {p[1][0] - p[0][0], p[1][1] - p[0][1]}, e2 = {p[3][0] - p[0][0], p[3][1] - p[0][1]};
                    // shade from the transformed normal
                    double[] a = apply(m, q[0][0], q[0][1], q[0][2]), b = apply(m, q[1][0], q[1][1], q[1][2]), c = apply(m, q[3][0], q[3][1], q[3][2]);
                    double[] u = {b[0] - a[0], b[1] - a[1], b[2] - a[2]}, w2 = {c[0] - a[0], c[1] - a[1], c[2] - a[2]};
                    double nx = u[1] * w2[2] - u[2] * w2[1], ny = u[2] * w2[0] - u[0] * w2[2], nz = u[0] * w2[1] - u[1] * w2[0];
                    double nl = Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9;
                    double light = 0.45 + 0.55 * Math.abs((nx * 0.3 + ny * 0.8 + nz * 0.5) / nl);
                    raster(img, zbuf, p, r, light, v * P, P);
                }
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    /** Corners of the 6 faces (north, east, south, west, up, down) in texture order: top-left, top-right, bottom-right, bottom-left. */
    static double[][][] faceQuads(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new double[][][] {
                {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}}, // north (-Z), seen from the front
                {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}}, // east (+X java)
                {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}}, // south (+Z)
                {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}}, // west (-X java)
                {{x1, y1, z1}, {x0, y1, z1}, {x0, y1, z0}, {x1, y1, z0}}, // up
                {{x1, y0, z0}, {x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}}, // down
        };
    }

    static void raster(BufferedImage img, double[] zbuf, double[][] p, int[] r, double light, int ox, int P) {
        double[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        int[][] tris = {{0, 1, 2}, {0, 2, 3}};
        for (int[] t : tris) {
            double[] A = p[t[0]], B = p[t[1]], C = p[t[2]];
            int minX = (int) Math.max(ox, Math.floor(Math.min(A[0], Math.min(B[0], C[0]))));
            int maxX = (int) Math.min(ox + P - 1, Math.ceil(Math.max(A[0], Math.max(B[0], C[0]))));
            int minY = (int) Math.max(0, Math.floor(Math.min(A[1], Math.min(B[1], C[1]))));
            int maxY = (int) Math.min(P - 1, Math.ceil(Math.max(A[1], Math.max(B[1], C[1]))));
            double area = (B[0] - A[0]) * (C[1] - A[1]) - (B[1] - A[1]) * (C[0] - A[0]);
            if (Math.abs(area) < 1e-9) {
                continue;
            }
            for (int y = minY; y <= maxY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    double px = x + 0.5, py = y + 0.5;
                    double w0 = ((B[0] - px) * (C[1] - py) - (B[1] - py) * (C[0] - px)) / area;
                    double w1 = ((C[0] - px) * (A[1] - py) - (C[1] - py) * (A[0] - px)) / area;
                    double w2 = 1 - w0 - w1;
                    if (w0 < 0 || w1 < 0 || w2 < 0) {
                        continue;
                    }
                    double z = w0 * A[2] + w1 * B[2] + w2 * C[2];
                    int zi = y * P + (x - ox);
                    if (z <= zbuf[zi]) {
                        continue;
                    }
                    zbuf[zi] = z;
                    double u = w0 * uv[t[0]][0] + w1 * uv[t[1]][0] + w2 * uv[t[2]][0];
                    double vv = w0 * uv[t[0]][1] + w1 * uv[t[1]][1] + w2 * uv[t[2]][1];
                    int tx = Math.min(r[0] + r[2] - 1, r[0] + (int) (u * r[2])), ty = Math.min(r[1] + r[3] - 1, r[1] + (int) (vv * r[3]));
                    int c = mul(tex.getRGB(tx, ty) & 0xFFFFFF, light * 1.25);
                    int g = glow.getRGB(tx, ty);
                    int ga = (g >>> 24);
                    if (ga > 0) {
                        c = lerp(c, g & 0xFFFFFF, ga / 255.0);
                    }
                    img.setRGB(x, y, c);
                }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        build();
        double d = 12;
        while (!layout(d)) {
            d -= 0.25;
        }
        System.out.printf(Locale.ROOT, "%d bones, %d cubes, %.2f px per unit%n", BONES.size(), CUBES.size(), d);
        paint();
        Files.createDirectories(ASSETS.resolve("geo/hades"));
        Files.createDirectories(ASSETS.resolve("textures/hades"));
        Files.createDirectories(ASSETS.resolve("animations/hades"));
        Files.writeString(ASSETS.resolve("geo/hades/hades.geo.json"), geoJson());
        Files.writeString(ASSETS.resolve("animations/hades/hades.animation.json"), animationJson());
        ImageIO.write(tex, "png", ASSETS.resolve("textures/hades/hades.png").toFile());
        ImageIO.write(glow, "png", ASSETS.resolve("textures/hades/hades_glowmask.png").toFile());
        if (args.length == 0 || !args[0].equals("model")) {
            sky(ASSETS.resolve("textures/gui/hades_sky.png"));
            corona(ASSETS.resolve("textures/gui/hades_corona.png"));
            disc(ASSETS.resolve("textures/gui/hades_disc.png"));
        }
        Files.createDirectories(Path.of("tools/out"));
        preview(Path.of("tools/out/hades_preview.png"));
    }
}
