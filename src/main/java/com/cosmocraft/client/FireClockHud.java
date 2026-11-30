package com.cosmocraft.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The Fire Clock on screen during the 12 Houses: twelve flames in an arc at the top. Burning flames flicker,
 * burnt-out ones are grey smoke; the flame of the House being climbed shows the time it has left.
 */
public final class FireClockHud {
    /** Game time when the clock started (HIDDEN = not in the Houses; it can be negative when the climb continues), seconds per flame, Houses cleared. */
    public static final long HIDDEN = Long.MIN_VALUE;
    public static long start = HIDDEN;
    public static int flameSeconds = 300;
    public static int housesCleared = 0;

    private FireClockHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (start == HIDDEN || mc.level == null || mc.options.hideGui) {
            return;
        }
        long now = mc.level.getGameTime();
        long elapsed = Math.max(0, now - start);
        int out = (int) Math.min(12, elapsed / (flameSeconds * 20L));
        // on the left, under the status panel (the quest panel and the boss bars use the top)
        int cx = 86, top = 62;
        float time = now + delta.getGameTimeDeltaPartialTick(false);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * (0.15 + 0.7 * i / 11.0);
            int x = cx - (int) Math.round(Math.cos(a) * 72);
            int y = top + (int) Math.round((1 - Math.sin(a)) * 16);
            boolean lit = i >= out;
            boolean current = i == Math.max(out, housesCleared) && i < 12;
            // base
            g.fill(x - 4, y + 7, x + 5, y + 9, 0xFF8A6A2A);
            if (lit) {
                float flick = 0.8f + 0.2f * Mth.sin(time * 0.6f + i * 1.7f);
                int h = (int) (7 * flick) + (current ? 2 : 0);
                g.fill(x - 3, y + 7 - h / 2, x + 4, y + 7, 0xFFFF6A1A);
                g.fill(x - 2, y + 7 - h, x + 3, y + 7 - h / 3, 0xFFFFA030);
                g.fill(x - 1, y + 6 - h, x + 2, y + 5, 0xFFFFF0A0);
                if (current) {
                    g.fill(x - 5, y - 6, x + 6, y + 10, 0x30FFD54A);
                }
            } else {
                int rise = (int) ((time * 0.3f + i * 3) % 6);
                g.fill(x - 1, y + 5 - rise, x + 2, y + 7 - rise, 0x80888888);
                g.fill(x - 2, y + 6, x + 3, y + 7, 0xFF444444);
            }
        }
        // time left of the flame of the House being climbed
        if (housesCleared < 12) {
            long flameEnd = (housesCleared + 1L) * flameSeconds * 20L;
            long left = Math.max(0, (flameEnd - elapsed) / 20);
            Component text = left > 0
                    ? Component.translatable("hud.cosmocraft.fire_clock", String.format("%d:%02d", left / 60, left % 60))
                    : Component.translatable("hud.cosmocraft.fire_clock_out");
            g.drawCenteredString(mc.font, text, cx, top + 30, left > 60 ? 0xFFFFD54A : 0xFFFF6A4A);
        }
    }
}
