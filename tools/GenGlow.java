import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * Textures of the glow of the cloths (white on black: black adds no light), tileable:
 * textures/misc/armor_shine.png (a soft diagonal band that slides over the metal) and
 * textures/misc/cosmo_aura.png (streaks of energy rising, the aura of the anime). Run: java tools/GenGlow.java
 */
public class GenGlow {
    static final String DIR = "src/main/resources/assets/cosmocraft/textures/misc/";

    public static void main(String[] args) throws IOException {
        int n = 512; // the textures cover the whole atlas of a cloth (128 model units): a plate sees a small piece
        int bands = 10, tongues = 12;
        BufferedImage shine = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                // one band across the tile, along the diagonal (wraps around)
                double d = (((x + y) * bands) % n) / (double) n; // 0..1, bands times across the tile
                double band = Math.exp(-Math.pow((d - 0.5) / 0.05, 2)) + 0.35 * Math.exp(-Math.pow((d - 0.6) / 0.015, 2));
                int v = (int) Math.min(255, band * 255);
                shine.setRGB(x, y, 0xFF000000 | (v << 16) | (v << 8) | v);
            }
        }
        ImageIO.write(shine, "png", new File(DIR + "armor_shine.png"));

        BufferedImage aura = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(7);
        double[] phase = new double[12], freq = new double[12], amp = new double[12];
        for (int k = 0; k < 12; k++) {
            phase[k] = r.nextDouble() * Math.PI * 2;
            freq[k] = 1 + r.nextInt(4);
            amp[k] = 0.4 + r.nextDouble() * 0.6;
        }
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                double u = x / (double) n, w = y / (double) n;
                // flame tongues: vertical streaks swaying, brighter in thin cores
                double s = 0;
                for (int k = 0; k < 6; k++) {
                    s += amp[k] * Math.sin((u * (3 + k) * tongues + Math.sin(w * Math.PI * 2 * freq[k] * tongues + phase[k]) * 0.08) * Math.PI * 2 + phase[k + 6]);
                }
                s = s / 3.0;
                double tongue = Math.pow(Math.max(0, s), 2.2);
                double flicker = 0.75 + 0.25 * Math.sin(w * Math.PI * 2 * 3 * tongues + u * Math.PI * 2 * 2 * tongues);
                int v = (int) Math.min(255, tongue * flicker * 255 * 1.2);
                aura.setRGB(x, y, 0xFF000000 | (v << 16) | (v << 8) | v);
            }
        }
        // (cosmo_aura.png: the old shell of the aura, replaced by the flame particles)
        // the tongues of the Cosmo aura (particle cosmo_wisp_0..5): soft turbulent flame-smoke, wide at the base,
        // torn into wisps at the top, brighter in the middle; white so the particle tints it
        String pdir = "src/main/resources/assets/cosmocraft/textures/particle/";
        for (int frame = 0; frame < 6; frame++) {
            int m = 64;
            BufferedImage wisp = new BufferedImage(m, m, BufferedImage.TYPE_INT_ARGB);
            long seed = 100 + frame * 31;
            for (int x = 0; x < m; x++) {
                for (int y = 0; y < m; y++) {
                    double u = (x + 0.5) / m * 2 - 1, v = 1 - (y + 0.5) / m * 2; // -1..1, v up
                    // teardrop: the flame narrows upwards and sways
                    double sway = 0.18 * Math.sin(v * 2.4 + frame * 1.05);
                    double width = 0.62 * (1 - (v + 1) / 2 * 0.65);
                    double du = (u - sway * (v + 1) / 2) / Math.max(0.05, width);
                    double dv = v < -0.55 ? (v + 0.55) / 0.45 : 0;
                    double shape = Math.max(0, 1 - du * du - dv * dv);
                    shape *= Math.min(1, (1 - v) / 0.35); // fades at the very top
                    double nz = fbm(u * 2.2, v * 2.2 - frame * 0.35, seed);
                    double a = Math.max(0, shape * (0.55 + 0.9 * nz) - 0.25);
                    a = Math.min(1, a * 1.6);
                    double core = Math.max(0, 1 - Math.abs(du) * 1.4) * (0.6 + 0.4 * nz);
                    int lum = (int) Math.min(255, 150 + 105 * core);
                    int alpha = (int) (Math.pow(a, 1.3) * 255);
                    wisp.setRGB(x, y, (alpha << 24) | (lum << 16) | (lum << 8) | lum);
                }
            }
            ImageIO.write(wisp, "png", new File(pdir + "cosmo_wisp_" + frame + ".png"));
        }
        System.out.println("ok");
    }

    /** Smooth value noise in a few octaves, 0..1. */
    static double fbm(double x, double y, long seed) {
        double sum = 0, amp = 0.5, f = 1;
        for (int o = 0; o < 4; o++) {
            sum += amp * valueNoise(x * f, y * f, seed + o * 1013);
            amp *= 0.5;
            f *= 2.1;
        }
        return sum / 0.9375;
    }

    static double valueNoise(double x, double y, long seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = hash(x0, y0, seed), b = hash(x0 + 1, y0, seed), c = hash(x0, y0 + 1, seed), d = hash(x0 + 1, y0 + 1, seed);
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy;
    }

    static double hash(int x, int y, long seed) {
        long h = seed * 6364136223846793005L + x * 1442695040888963407L + y * 2862933555777941757L;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }
}
