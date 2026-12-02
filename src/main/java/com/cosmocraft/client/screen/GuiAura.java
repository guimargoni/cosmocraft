package com.cosmocraft.client.screen;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The cloud of Cosmo of the world aura ({@link com.cosmocraft.client.render.CosmoGlow}) drawn flat in a screen: the
 * same rising cloud frames, added as light (black adds nothing), cross-faded two at a time, a paler layer inside.
 */
public final class GuiAura {
    private GuiAura() {}

    /**
     * @param cx center x, bottom y of the cloud (its foot), w and h its size in pixels, strength 0..1, time in ticks
     */
    public static void draw(GuiGraphics g, float cx, float bottom, float w, float h, int color, float strength, float time) {
        if (strength <= 0.01f) {
            return;
        }
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        int pale = com.cosmocraft.client.vfx.P.lighten(color, 0.4f);
        layer(g, cx, bottom, w, h, color, strength, time / 3f);
        layer(g, cx, bottom - h * 0.06f, w * 0.62f, h * 0.8f, pale, strength * 0.6f, time / 3f + 3.7f);
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    private static void layer(GuiGraphics g, float cx, float bottom, float w, float h, int color, float k, float f) {
        int a = (int) Math.floor(f);
        float wgt = f - a;
        float r = ((color >> 16) & 0xFF) / 255f, gr = ((color >> 8) & 0xFF) / 255f, b = (color & 0xFF) / 255f;
        for (int j = 0; j < 2; j++) {
            ResourceLocation frame = com.cosmocraft.client.render.CosmoGlow.cloudFrame(a + j);
            float kk = Math.min(1, k * (j == 0 ? 1 - wgt : wgt));
            g.setColor(r * kk, gr * kk, b * kk, 1);
            g.blit(frame, Math.round(cx - w / 2), Math.round(bottom - h), Math.round(w), Math.round(h), 0, 0, 128, 192, 128, 192);
        }
    }
}
