package com.cosmocraft.client;

import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.player.Buff;
import com.cosmocraft.player.PlayerData;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The Seventh Sense on the screen (V.5): a golden glow at the edges of the view that beats like a heart while the
 * Sense is awake, and a short golden flash when it awakens. Off with the "screen flash" option.
 */
public final class SeventhSenseHud {
    private static long awakenedAt = -1;
    private static boolean wasActive = false;

    private SeventhSenseHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || !ClientConfig.SCREEN_FLASH.get()) {
            return;
        }
        PlayerData data = ClientData.get();
        long now = mc.level.getGameTime();
        // the buffs are not sent to the client; the cooldown of the Sense is: it started SEVENTH_COOLDOWN seconds before its end
        long end = data.cooldownEnd(com.cosmocraft.cosmo.SeventhSense.COOLDOWN_ID);
        boolean active = end > now && now < end - com.cosmocraft.core.CosmoConfig.SEVENTH_COOLDOWN.get() * 20L;
        if (active && !wasActive) {
            awakenedAt = now;
        }
        wasActive = active;
        if (!active) {
            return;
        }
        float t = now + delta.getGameTimeDeltaPartialTick(false);
        // heartbeat: two quick pulses, then a rest
        float phase = (t % 24) / 24f;
        float beat = (float) (Math.exp(-Math.pow((phase - 0.1) * 18, 2)) + 0.7 * Math.exp(-Math.pow((phase - 0.3) * 18, 2)));
        int w = g.guiWidth(), h = g.guiHeight();
        int edge = Math.max(24, Math.min(w, h) / 5);
        int alpha = (int) (70 + 80 * beat);
        int gold = 0xFFD54A;
        int strong = (alpha << 24) | gold, clear = gold;
        g.fillGradient(0, 0, w, edge, strong, clear);
        g.fillGradient(0, h - edge, w, h, clear, strong);
        // the sides: horizontal gradients drawn as thin columns
        for (int i = 0; i < edge; i += 2) {
            int a = (int) (alpha * (1 - i / (float) edge));
            g.fill(i, 0, i + 2, h, (a << 24) | gold);
            g.fill(w - i - 2, 0, w - i, h, (a << 24) | gold);
        }
        // a golden flash when it awakens
        float since = t - awakenedAt;
        if (awakenedAt >= 0 && since < 12) {
            int a = (int) (170 * (1 - since / 12f));
            g.fill(0, 0, w, h, (a << 24) | 0xFFF0B0);
        }
    }
}
