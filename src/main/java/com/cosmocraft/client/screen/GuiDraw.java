package com.cosmocraft.client.screen;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.Constellation;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.client.Hud;
import com.cosmocraft.technique.Technique;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Drawing helpers for the interface identity: night blue, marble white and gold (DESIGN: "Guia visual da interface"). */
public final class GuiDraw {
    public static final int NIGHT = 0xF00B1226;
    public static final int NIGHT_LIGHT = 0xF0162246;
    public static final int GOLD = 0xFFE8C766;
    public static final int GOLD_DARK = 0xFF8C6A1E;
    public static final int MARBLE = 0xFFF2EEE6;

    private GuiDraw() {}

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, 0xC00B1226, 0xC0162246);
        outline(g, x, y, w, h, 0x90E8C766);
    }

    /** Marble-and-gold framed panel used by the screens. */
    public static void framedPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, NIGHT, NIGHT_LIGHT);
        outline(g, x, y, w, h, GOLD);
        outline(g, x + 2, y + 2, w - 4, h - 4, GOLD_DARK);
        greek(g, x + 4, y + 4, w - 8);
        greek(g, x + 4, y + h - 8, w - 8);
    }

    /** Greek key border (meander), drawn as a simple repeating pattern. */
    public static void greek(GuiGraphics g, int x, int y, int w) {
        for (int i = 0; i + 6 <= w; i += 6) {
            int px = x + i;
            g.fill(px, y, px + 5, y + 1, GOLD_DARK);
            g.fill(px + 4, y, px + 5, y + 4, GOLD_DARK);
            g.fill(px + 1, y + 3, px + 5, y + 4, GOLD_DARK);
            g.fill(px + 1, y + 2, px + 2, y + 4, GOLD_DARK);
        }
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int dark, int light) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0000000);
        g.fill(x, y, x + w, y + h, 0xFF1A1A22);
        int filled = Math.round(w * Mth.clamp(fraction, 0, 1));
        if (filled > 0) {
            g.fillGradient(x, y, x + filled, y + h, light, dark);
            g.fill(x, y, x + filled, y + 1, 0x60FFFFFF);
        }
    }

    /** Starry background with a few twinkling stars. */
    public static void stars(GuiGraphics g, int x, int y, int w, int h, long time, int seed) {
        java.util.Random random = new java.util.Random(seed);
        int count = w * h / 220;
        for (int i = 0; i < count; i++) {
            int sx = x + random.nextInt(Math.max(1, w));
            int sy = y + random.nextInt(Math.max(1, h));
            float twinkle = (float) (0.5 + 0.5 * Math.sin(time * 0.05 + i));
            int a = (int) (60 + 150 * twinkle * random.nextFloat());
            g.fill(sx, sy, sx + 1, sy + 1, (a << 24) | 0xFFFFFF);
        }
    }

    /** Portrait: generated art if present, otherwise the constellation on a night sky. */
    public static void portrait(GuiGraphics g, CosmoArmor armor, int x, int y, int size, long time) {
        g.fillGradient(x, y, x + size, y + size, 0xFF070B1A, 0xFF1A2550);
        if (armor != null && Hud.textureExists(armor.portraitTexture())) {
            g.blit(armor.portraitTexture(), x, y, size, size, 0, 0, 256, 256, 256, 256);
        } else if (armor != null) {
            stars(g, x, y, size, size, time, armor.id().hashCode());
            constellation(g, armor.constellation(), x + 3, y + 3, size - 6, size - 6, armor.color(), 1f, time);
        } else {
            stars(g, x, y, size, size, time, 7);
            g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font, "?", x + size / 2, y + size / 2 - 4, 0xFFAAAAAA);
        }
        outline(g, x - 1, y - 1, size + 2, size + 2, GOLD);
    }

    /**
     * Draws a constellation inside a box.
     *
     * @param progress 0..1, how many of the lines are drawn (for animations)
     */
    public static void constellation(GuiGraphics g, Constellation c, int x, int y, int w, int h, int color, float progress, long time) {
        int lineColor = 0xA0000000 | (color & 0xFFFFFF);
        int shown = Math.round(c.lines().size() * Mth.clamp(progress, 0, 1));
        for (int i = 0; i < shown; i++) {
            int[] line = c.lines().get(i);
            float[] a = c.stars().get(line[0]);
            float[] b = c.stars().get(line[1]);
            line(g, x + a[0] * w, y + a[1] * h, x + b[0] * w, y + b[1] * h, lineColor);
        }
        int index = 0;
        for (float[] s : c.stars()) {
            int sx = Math.round(x + s[0] * w);
            int sy = Math.round(y + s[1] * h);
            float twinkle = (float) (0.75 + 0.25 * Math.sin(time * 0.15 + index++));
            int a = (int) (255 * twinkle) << 24;
            g.fill(sx - 1, sy, sx + 2, sy + 1, a | 0xFFFFFF);
            g.fill(sx, sy - 1, sx + 1, sy + 2, a | 0xFFFFFF);
            g.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0x50000000 | (color & 0xFFFFFF));
        }
    }

    public static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        int steps = (int) Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 0; i <= steps; i++) {
            float t = steps == 0 ? 0 : i / (float) steps;
            int px = Math.round(x1 + dx * t);
            int py = Math.round(y1 + dy * t);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    public static ResourceLocation techniqueTexture(Technique technique) {
        return Cosmocraft.id("textures/gui/technique/" + technique.id() + ".png");
    }

    /** Technique icon: generated art if present, otherwise a glowing orb in the Cosmo color with the slot numeral. */
    public static void techniqueIcon(GuiGraphics g, Technique technique, CosmoArmor armor, int x, int y, int size, boolean active, long time) {
        ResourceLocation texture = techniqueTexture(technique);
        if (Hud.textureExists(texture)) {
            g.blit(texture, x, y, size, size, 0, 0, 64, 64, 64, 64);
            if (!active) {
                g.fill(x, y, x + size, y + size, 0x80000000);
            }
            return;
        }
        int color = armor.color();
        int dark = 0xFF000000 | darken(color, 0.25f);
        int mid = 0xFF000000 | darken(color, active ? 0.75f : 0.4f);
        g.fillGradient(x, y, x + size, y + size, mid, dark);
        int c = size / 2;
        float pulse = active ? (float) (0.8 + 0.2 * Math.sin(time * 0.2)) : 0.5f;
        for (int r = size / 3; r > 0; r--) {
            int a = (int) (pulse * 255 * (1 - r / (float) (size / 3 + 1))) << 24;
            g.fill(x + c - r, y + c - r, x + c + r, y + c + r, a | (color & 0xFFFFFF));
        }
        String numeral = switch (armor.techniques().indexOf(technique.id())) {
            case 0 -> "I";
            case 1 -> "II";
            case 2 -> "III";
            case 3 -> "IV";
            default -> "V";
        };
        var font = net.minecraft.client.Minecraft.getInstance().font;
        g.drawCenteredString(font, numeral, x + c, y + c - 4, active ? 0xFFFFFFFF : 0xFF999999);
    }

    public static int darken(int color, float factor) {
        int r = (int) (((color >> 16) & 0xFF) * factor);
        int gg = (int) (((color >> 8) & 0xFF) * factor);
        int b = (int) ((color & 0xFF) * factor);
        return (r << 16) | (gg << 8) | b;
    }
}
