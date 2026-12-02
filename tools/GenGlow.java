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
        ImageIO.write(aura, "png", new File(DIR + "cosmo_aura.png"));
        System.out.println("ok");
    }
}
