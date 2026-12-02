import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

/**
 * Reliefs of the Pandora boxes (user reference 02/12/2026: the anime boxes and the Myth Cloth boxes), embossed in gray
 * so the box tints them gold or silver:
 * textures/misc/relief/<id>.png  front: the creature of the constellation (from its portrait) in a round frame,
 *                                 arabesque scrolls in the corners, a raised border;
 * textures/misc/relief/sun.png    top of the lid: a sun with rays;
 * textures/misc/relief/side.png   sides: a faceted diamond with scrolls.
 * Run: java tools/GenRelief.java
 */
public class GenRelief {
    static final int N = 256;
    static final String PORTRAITS = "src/main/resources/assets/cosmocraft/textures/gui/portrait/";
    static final String OUT = "src/main/resources/assets/cosmocraft/textures/misc/relief/";

    public static void main(String[] args) throws IOException {
        new File(OUT).mkdirs();
        File[] files = new File(PORTRAITS).listFiles((d, n) -> n.endsWith(".png"));
        for (File f : files) {
            BufferedImage src = ImageIO.read(f);
            double[] h = new double[N * N];
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    int sx = x * src.getWidth() / N, sy = y * src.getHeight() / N;
                    int c = src.getRGB(sx, sy);
                    double l = (0.3 * ((c >> 16) & 0xFF) + 0.55 * ((c >> 8) & 0xFF) + 0.15 * (c & 0xFF)) / 255.0;
                    double u = (x + 0.5) / N * 2 - 1, v = (y + 0.5) / N * 2 - 1;
                    double r = Math.sqrt(u * u + v * v);
                    double inside = smooth(0.84, 0.78, r);
                    h[y * N + x] = smooth(0.3, 0.68, l) * inside; // the drawn lines of the art, engraved
                }
            }
            h = blur(blur(h, 1), 1);
            medallion(h);
            frame(h);
            scrolls(h, 0.82, 0.13);
            write(shade(h), OUT + f.getName());
        }
        // the sun on the lid
        double[] sun = new double[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double u = (x + 0.5) / N * 2 - 1, v = (y + 0.5) / N * 2 - 1;
                double r = Math.sqrt(u * u + v * v), a = Math.atan2(v, u);
                double dome = r < 0.2 ? Math.sqrt(1 - (r / 0.2) * (r / 0.2)) : 0;
                double ring = ridge(r, 0.25, 0.02);
                int rays = 16;
                double ang = (a / (2 * Math.PI) * rays) % 1;
                if (ang < 0) {
                    ang += 1;
                }
                double tri = 1 - Math.abs(ang - 0.5) * 2; // 1 at the middle of a ray
                double len = ((int) Math.floor((a + Math.PI) / (2 * Math.PI) * rays) % 2 == 0) ? 0.66 : 0.5;
                double ray = r > 0.27 && r < len ? smooth(0.0, 0.25, tri - (r - 0.27) / (len - 0.27) * 0.95) * 0.75 : 0;
                sun[y * N + x] = Math.max(Math.max(dome, ring * 0.8), ray);
            }
        }
        sun = blur(sun, 1);
        frame(sun);
        scrolls(sun, 0.82, 0.1);
        write(shade(sun), OUT + "sun.png");
        // the diamond on the sides
        double[] side = new double[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double u = (x + 0.5) / N * 2 - 1, v = (y + 0.5) / N * 2 - 1;
                double d = Math.abs(u) / 0.36 + Math.abs(v) / 0.56; // rhombus
                double gem = d < 1 ? 0.55 + 0.45 * (1 - d) : 0;
                // facets: a cross of grooves and a raised rim
                if (d < 1) {
                    gem -= 0.12 * ridge(u, 0, 0.012) + 0.12 * ridge(v, 0, 0.012);
                }
                gem = Math.max(gem, ridge(d, 1.08, 0.04) * 0.6);
                side[y * N + x] = gem;
            }
        }
        side = blur(side, 1);
        frame(side);
        scrolls(side, 0.8, 0.12);
        write(shade(side), OUT + "side.png");
        System.out.println("ok");
    }

    /** A raised round frame around the creature, and a small bead at its four points. */
    static void medallion(double[] h) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double u = (x + 0.5) / N * 2 - 1, v = (y + 0.5) / N * 2 - 1;
                double r = Math.sqrt(u * u + v * v);
                double ring = Math.max(ridge(r, 0.88, 0.028), ridge(r, 0.8, 0.012) * 0.6);
                for (double[] p : new double[][] {{0, -0.88}, {0, 0.88}, {-0.88, 0}, {0.88, 0}}) {
                    double dd = Math.hypot(u - p[0], v - p[1]);
                    ring = Math.max(ring, dd < 0.06 ? Math.sqrt(1 - (dd / 0.06) * (dd / 0.06)) : 0);
                }
                h[y * N + x] = Math.max(h[y * N + x], ring);
            }
        }
    }

    /** A raised border all around (the frame of the panel). */
    static void frame(double[] h) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double u = (x + 0.5) / N * 2 - 1, v = (y + 0.5) / N * 2 - 1;
                double e = Math.max(Math.abs(u), Math.abs(v));
                double b = Math.max(ridge(e, 0.965, 0.03), ridge(e, 0.9, 0.01) * 0.5);
                h[y * N + x] = Math.max(h[y * N + x], b);
            }
        }
    }

    /** Arabesque scrolls in the four corners: a curling spiral with a leaf. */
    static void scrolls(double[] h, double at, double size) {
        for (int cx = -1; cx <= 1; cx += 2) {
            for (int cy = -1; cy <= 1; cy += 2) {
                double ox = at * cx, oy = at * cy;
                for (double t = 0; t < 3.2 * Math.PI; t += 0.02) {
                    double rad = size * (1 - t / (3.4 * Math.PI));
                    double px = ox - cx * size * 0.2 + cx * Math.cos(t) * rad, py = oy - cy * size * 0.2 + cy * Math.sin(t) * rad;
                    stamp(h, px, py, 0.016, 0.75);
                }
                // the tail of the scroll running along the border
                for (double t = 0; t < 1; t += 0.01) {
                    stamp(h, ox - cx * (size * 0.2 + t * size * 2.2), oy + cy * size * 0.75 * (1 - t) - cy * size * 0.2, 0.013, 0.6 * (1 - t * 0.5));
                    stamp(h, ox + cx * size * 0.75 * (1 - t) - cx * size * 0.2, oy - cy * (size * 0.2 + t * size * 2.2), 0.013, 0.6 * (1 - t * 0.5));
                }
            }
        }
    }

    static void stamp(double[] h, double u, double v, double r, double height) {
        int x0 = (int) ((u - r * 2 + 1) / 2 * N), x1 = (int) ((u + r * 2 + 1) / 2 * N);
        int y0 = (int) ((v - r * 2 + 1) / 2 * N), y1 = (int) ((v + r * 2 + 1) / 2 * N);
        for (int y = Math.max(0, y0); y <= Math.min(N - 1, y1); y++) {
            for (int x = Math.max(0, x0); x <= Math.min(N - 1, x1); x++) {
                double pu = (x + 0.5) / N * 2 - 1, pv = (y + 0.5) / N * 2 - 1;
                double d = Math.hypot(pu - u, pv - v) / r;
                if (d < 1) {
                    h[y * N + x] = Math.max(h[y * N + x], height * Math.sqrt(1 - d * d));
                }
            }
        }
    }

    /** Embossed metal: light from the top left, polished (sky above, horizon line, warm below). */
    static int[] shade(double[] h) {
        int[] out = new int[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double a = h[Math.max(0, y - 1) * N + Math.max(0, x - 1)], b = h[Math.min(N - 1, y + 1) * N + Math.min(N - 1, x + 1)];
                double k = h[y * N + x];
                double hv = 1 - (y + 0.5) / N;
                double metal = hv > 0.6 ? 0.95 + 0.25 * (hv - 0.6) / 0.4 : hv > 0.45 ? 0.72 + 0.23 * (hv - 0.45) / 0.15 : 0.72 + 0.1 * (0.45 - hv) / 0.45;
                double s = (0.66 + (a - b) * 3.2 + k * 0.22) * metal;
                // the deep ground between the reliefs is darker
                s *= 0.82 + 0.18 * Math.min(1, k * 3);
                int g = (int) (255 * Math.max(0, Math.min(1, s)));
                out[y * N + x] = 0xFF000000 | (g << 16) | (g << 8) | g;
            }
        }
        return out;
    }

    static void write(int[] px, String path) throws IOException {
        BufferedImage img = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, N, N, px, 0, N);
        ImageIO.write(img, "png", new File(path));
    }

    static double[] blur(double[] h, int r) {
        double[] a = new double[N * N], b = new double[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double s = 0;
                int n = 0;
                for (int k = -r; k <= r; k++) {
                    int xx = x + k;
                    if (xx >= 0 && xx < N) {
                        s += h[y * N + xx];
                        n++;
                    }
                }
                a[y * N + x] = s / n;
            }
        }
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double s = 0;
                int n = 0;
                for (int k = -r; k <= r; k++) {
                    int yy = y + k;
                    if (yy >= 0 && yy < N) {
                        s += a[yy * N + x];
                        n++;
                    }
                }
                b[y * N + x] = s / n;
            }
        }
        return b;
    }

    static double ridge(double x, double at, double w) {
        double d = Math.abs(x - at) / w;
        return d < 1 ? Math.sqrt(1 - d * d) : 0;
    }

    static double smooth(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }
}
