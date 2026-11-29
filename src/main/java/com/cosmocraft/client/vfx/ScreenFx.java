package com.cosmocraft.client.vfx;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ClientConfig;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Screen layer of the effects: a colored flash on big impacts, a Cosmo-colored vignette while charging,
 * and the world darkening during ultimates (the sky dims so the constellation and the attack stand out).
 * Can be turned off in the options.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class ScreenFx {
    private static float flash = 0, prevFlash = 0;
    private static int flashColor = 0xFFFFFF;
    private static int vignetteTicks = 0, vignetteMax = 1;
    private static int vignetteColor = 0xFFFFFF;
    private static int darkTicks = 0, darkMax = 1;

    private ScreenFx() {}

    private static boolean enabled() {
        return ClientConfig.SCREEN_FLASH.get();
    }

    public static void flash(int color, float strength) {
        if (!enabled()) {
            return;
        }
        flashColor = color;
        flash = Math.min(0.85f, Math.max(flash, strength));
    }

    public static void vignette(int color, int ticks) {
        if (!enabled()) {
            return;
        }
        vignetteColor = color;
        vignetteTicks = vignetteMax = Math.max(1, ticks);
    }

    public static void darken(int ticks) {
        if (!enabled()) {
            return;
        }
        darkTicks = darkMax = Math.max(1, ticks);
    }

    public static void tick() {
        prevFlash = flash;
        flash = Math.max(0, flash - 0.08f);
        if (vignetteTicks > 0) {
            vignetteTicks--;
        }
        if (darkTicks > 0) {
            darkTicks--;
        }
    }

    /** 0..1 darkness, with smooth in and out. */
    public static float darkness(float partial) {
        if (darkTicks <= 0) {
            return 0;
        }
        float elapsed = darkMax - darkTicks + partial;
        float in = Mth.clamp(elapsed / 6f, 0, 1);
        float out = Mth.clamp((darkTicks - partial) / 10f, 0, 1);
        return Math.min(in, out);
    }

    /** GUI layer, drawn under the HUD. */
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !enabled()) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();

        float dark = darkness(partial);
        if (dark > 0) {
            // the world itself is darkened in WorldFx (before the effects); here only soft edges
            edges(g, w, h, (int) (120 * dark) << 24, 0, Math.max(w, h) / 4);
        }
        if (vignetteTicks > 0) {
            float v = Math.min(1, vignetteTicks / (float) Math.min(8, vignetteMax));
            int a = (int) (120 * v);
            edges(g, w, h, (a << 24) | (vignetteColor & 0xFFFFFF), 0, Math.max(w, h) / 5);
        }
        float f = Mth.lerp(partial, prevFlash, flash);
        if (f > 0.01f) {
            g.fill(0, 0, w, h, ((int) (255 * f * 0.55f) << 24) | lighten(flashColor));
        }
    }

    private static int lighten(int c) {
        int r = (c >> 16) & 0xFF, gg = (c >> 8) & 0xFF, b = c & 0xFF;
        return ((r + 255) / 2 << 16) | ((gg + 255) / 2 << 8) | ((b + 255) / 2);
    }

    /** Gradient from the screen edges towards the center. */
    private static void edges(GuiGraphics g, int w, int h, int edgeColor, int centerTint, int size) {
        int clear = edgeColor & 0xFFFFFF;
        g.fillGradient(0, 0, w, size, edgeColor, clear);
        g.fillGradient(0, h - size, w, h, clear, edgeColor);
        // sides: rotate a vertical gradient by drawing thin columns
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float t = 1 - i / (float) steps;
            int a = (int) (((edgeColor >>> 24) & 0xFF) * t * t);
            int col = (a << 24) | clear;
            int x0 = i * size / steps, x1 = (i + 1) * size / steps;
            g.fill(x0, 0, x1, h, col);
            g.fill(w - x1, 0, w - x0, h, col);
        }
        if (centerTint != 0) {
            g.fill(0, 0, w, h, centerTint & 0x40000000);
        }
    }

    @SubscribeEvent
    static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float dark = darkness((float) event.getPartialTick());
        if (dark > 0) {
            float k = 1 - 0.75f * dark;
            event.setRed(event.getRed() * k);
            event.setGreen(event.getGreen() * k);
            event.setBlue(event.getBlue() * k * 1.05f);
        }
    }
}
