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
        // the Cosmo aura (particle cosmo_wisp_0..5), as the anime draws it: a soft cloud of light, a little taller than
        // wide, with wisps rising inside it and no hard edge (user reference 02/12/2026: "fluido e suave");
        // white so the particle tints it
        String pdir = "src/main/resources/assets/cosmocraft/textures/particle/";
        for (int frame = 0; frame < 6; frame++) {
            int m = 160;
            BufferedImage wisp = new BufferedImage(m, m, BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < m; x++) {
                for (int y = 0; y < m; y++) {
                    double u = (x + 0.5) / m * 2 - 1, v = 1 - (y + 0.5) / m * 2; // -1..1, v up
                    double warp = fbm(u * 1.8 + frame * 0.37, v * 1.4 - frame * 0.53, 7) - 0.5;
                    double dx = (u + warp * 0.35) / 0.62, dy = (v + 0.05) / 0.88;
                    double d = Math.sqrt(dx * dx + dy * dy) + warp * 0.45;
                    double body = Math.max(0, Math.min(1, 1 - d));
                    body = body * body * (3 - 2 * body); // soft edge
                    double streaks = 0.6 + 0.4 * fbm(u * 5 + frame, v * 1.6 - frame * 0.8, 11); // wisps rising
                    double a2 = body * streaks;
                    // the softness is in the brightness, alpha stays full: the particle shader throws away pixels
                    // with little alpha, which cut the soft edge into steps
                    double a3 = Math.min(1, a2 * 1.1);
                    int lum = (int) ((205 + 50 * body) * a3);
                    wisp.setRGB(x, y, 0xFF000000 | (lum << 16) | (lum << 8) | lum);
                }
            }
            ImageIO.write(wisp, "png", new File(pdir + "cosmo_wisp_" + frame + ".png"));
        }
        // the big glow of the Cosmo around the body (textures/misc/aura_cloud_0..7.png), as in the anime: narrow at the
        // feet, broad at the shoulders, rounded over the head, its inside mottled like clouds and wisps rising through
        // it; 8 frames that loop (the clouds rise), brightness premultiplied, alpha full
        int cw = 128, ch = 192, frames = 8;
        for (int f = 0; f < frames; f++) {
            double t = f / (double) frames, wl = t;
            BufferedImage cloud = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < cw; x++) {
                for (int y = 0; y < ch; y++) {
                    double u = (x + 0.5) / cw * 2 - 1, v = 1 - (y + 0.5) / ch * 2;
                    double nn = (1 - wl) * fbm(u * 2.2, (v - t) * 1.6 + 10, 7) + wl * fbm(u * 2.2, (v - t + 1) * 1.6 + 10, 7);
                    double m = (1 - wl) * fbm(u * 4.5, (v - t) * 3 + 30, 21) + wl * fbm(u * 4.5, (v - t + 1) * 3 + 30, 21);
                    double st = (1 - wl) * fbm(u * 7, (v - t) * 1.2 + 50, 11) + wl * fbm(u * 7, (v - t + 1) * 1.2 + 50, 11);
                    double sh = Math.max(0, Math.min(1, (v + 0.7) / 0.9));
                    sh = sh * sh * (3 - 2 * sh);
                    double wid = 0.45 + 0.3 * sh;
                    double dx = u / wid, dy = v / 0.92;
                    // strong shapes, or the clouds melt into a smooth egg at the size of a body
                    double e1 = Math.max(-1, Math.min(1, (nn - 0.5) * 2.6));
                    double e2 = Math.max(-1, Math.min(1, (st - 0.5) * 2.8));
                    double d = Math.sqrt(dx * dx + dy * dy) + e1 * 0.22 - e2 * 0.3 * Math.max(0, v + 0.2); // wisps rising on top
                    double body = Math.max(0, Math.min(1, 1 - d));
                    body = Math.pow(body, 0.7);
                    double mc = Math.max(0, Math.min(1, (m - 0.42) * 3.5));
                    body *= 0.3 + 0.7 * mc; // cloudy inside, patches of light and of shade
                    int lum = (int) (255 * Math.min(1, body * 1.8));
                    cloud.setRGB(x, y, 0xFF000000 | (lum << 16) | (lum << 8) | lum);
                }
            }
            ImageIO.write(cloud, "png", new File(DIR + "aura_cloud_" + f + ".png"));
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
