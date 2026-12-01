import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Contact sheet of autotest screenshots (visual pass V.7): one row per name prefix, the pictures side by side.
 * java tools/Montage.java out.png 3 640 run/screenshots/a.png run/screenshots/b.png ...
 * (columns, width of each picture, then the files in reading order)
 */
public class Montage {
    public static void main(String[] args) throws Exception {
        String out = args[0];
        int cols = Integer.parseInt(args[1]);
        int w = Integer.parseInt(args[2]);
        int n = args.length - 3;
        int h = w * 9 / 16;
        int rows = (n + cols - 1) / cols;
        BufferedImage sheet = new BufferedImage(cols * w, rows * h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        for (int i = 0; i < n; i++) {
            File f = new File(args[i + 3]);
            int x = (i % cols) * w, y = (i / cols) * h;
            if (f.exists()) {
                g.drawImage(ImageIO.read(f), x, y, w, h, null);
            }
            String label = f.getName().replace("autotest_", "").replace(".png", "");
            g.setColor(Color.BLACK);
            g.drawString(label, x + 6, y + 18);
            g.setColor(Color.YELLOW);
            g.drawString(label, x + 5, y + 17);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(out));
    }
}
