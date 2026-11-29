import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * Copies the generated art from tools/out/raw into the mod assets at the sizes the GUI uses:
 * portraits 256x256, technique icons 64x64.
 *
 * Run from the project root:  java tools/ResizeArt.java
 */
public class ResizeArt {
    static final Path RAW = Path.of("tools/out/raw");
    static final Path GUI = Path.of("src/main/resources/assets/cosmocraft/textures/gui");

    public static void main(String[] args) throws IOException {
        int count = 0;
        File[] files = RAW.toFile().listFiles((dir, name) -> name.endsWith(".png"));
        if (files == null) {
            System.out.println("nothing in " + RAW);
            return;
        }
        for (File file : files) {
            String name = file.getName().replace(".png", "");
            Path target;
            int size;
            if (name.startsWith("portrait_")) {
                target = GUI.resolve("portrait/" + name.substring("portrait_".length()) + ".png");
                size = 256;
            } else if (name.equals("master_portrait") || name.equals("guide_portrait")) {
                target = GUI.resolve(name + ".png");
                size = 256;
            } else if (name.startsWith("technique_")) {
                target = GUI.resolve("technique/" + name.substring("technique_".length()) + ".png");
                size = 64;
            } else {
                continue;
            }
            BufferedImage src = ImageIO.read(file);
            BufferedImage out = scale(src, size);
            Files.createDirectories(target.getParent());
            ImageIO.write(out, "png", target.toFile());
            count++;
        }
        System.out.println("copied " + count + " images");
    }

    /** Smooth downscale in halving steps (keeps details without aliasing). */
    static BufferedImage scale(BufferedImage src, int size) {
        BufferedImage current = toArgb(src);
        int w = current.getWidth();
        while (w / 2 >= size) {
            w /= 2;
            current = draw(current, w);
        }
        return w == size ? current : draw(current, size);
    }

    static BufferedImage draw(BufferedImage src, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src.getScaledInstance(size, size, Image.SCALE_SMOOTH), 0, 0, null);
        g.dispose();
        return out;
    }

    static BufferedImage toArgb(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }
}
