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
        // the tongues of the Cosmo aura (particle cosmo_wisp_0..5), as the anime draws them: sharp pointed flames
        // rising from a common base, one to three tongues per frame, crisp edges and a hot core (user reference
        // 02/12/2026); white so the particle tints it
        String pdir = "src/main/resources/assets/cosmocraft/textures/particle/";
        Random fr = new Random(42);
        for (int frame = 0; frame < 6; frame++) {
            int m = 64;
            int forks = 1 + frame % 3;
            double[] cx = new double[forks], top = new double[forks], wid = new double[forks], bend = new double[forks];
            for (int k = 0; k < forks; k++) {
                cx[k] = forks == 1 ? 0 : (k / (double) (forks - 1) - 0.5) * 0.55 + (fr.nextDouble() - 0.5) * 0.1;
                top[k] = 0.72 + fr.nextDouble() * 0.26 - (forks > 1 && k != forks / 2 ? 0.25 : 0);
                wid[k] = (forks == 1 ? 0.42 : 0.28) * (0.85 + fr.nextDouble() * 0.3);
                bend[k] = (fr.nextDouble() - 0.5) * 0.5;
            }
            BufferedImage wisp = new BufferedImage(m, m, BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < m; x++) {
                for (int y = 0; y < m; y++) {
                    double u = (x + 0.5) / m * 2 - 1, v = 1 - (y + 0.5) / m * 2; // -1..1, v up
                    double best = 0, core = 0;
                    for (int k = 0; k < forks; k++) {
                        double h = (v + 1) / (top[k] + 1); // 0 at the bottom, 1 at the tip
                        if (h < 0 || h > 1) {
                            continue;
                        }
                        double center = cx[k] * (0.4 + 0.6 * h) + bend[k] * h * h;
                        double half = wid[k] * Math.pow(1 - h, 1.35) * (h < 0.15 ? 0.6 + h / 0.15 * 0.4 : 1);
                        double d = Math.abs(u - center) / Math.max(0.01, half);
                        double edge = Math.max(0, Math.min(1, (1 - d) * 6)); // crisp edge
                        best = Math.max(best, edge);
                        core = Math.max(core, Math.max(0, 1 - d * 1.6) * (1 - h * 0.6));
                    }
                    int alpha = (int) (best * Math.min(1, (v + 1) / 0.45) * 255);
                    int lum = (int) (175 + 80 * core);
                    wisp.setRGB(x, y, (alpha << 24) | (lum << 16) | (lum << 8) | lum);
                }
            }
            ImageIO.write(wisp, "png", new File(pdir + "cosmo_wisp_" + frame + ".png"));
        }
        // the pool of light on the ground under a burning Cosmo: soft radial glow
        BufferedImage disc = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) {
            for (int y = 0; y < 64; y++) {
                double dx = (x + 0.5) / 32 - 1, dy = (y + 0.5) / 32 - 1;
                double d = Math.sqrt(dx * dx + dy * dy);
                double k = Math.max(0, 1 - d);
                k = k * k * (0.6 + 0.4 * k);
                int v = (int) (k * 255);
                disc.setRGB(x, y, 0xFF000000 | (v << 16) | (v << 8) | v);
            }
        }
        ImageIO.write(disc, "png", new File(DIR + "glow_disc.png"));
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
