package com.cosmocraft.client.screen;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ClientConfig;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The title screen of Cosmocraft (4.17): the painted Sanctuary at night behind the menu, the golden COSMOCRAFT logo,
 * the support and Discord buttons (only when their links are set in the client config) and a line describing the
 * campaign (singleplayer or with friends; no promise of an official server, audit Q03). Everything else is the title
 * screen of Minecraft.
 */
public class CosmoTitleScreen extends TitleScreen {
    private static final ResourceLocation BACKGROUND = Cosmocraft.id("textures/gui/title_background.png");
    private static final int BG_W = 1024, BG_H = 683;
    private final long opened = Util.getMillis();

    public CosmoTitleScreen() {
        super(false, new Logo());
    }

    @Override
    protected void init() {
        super.init();
        int y = height - 46;
        String support = ClientConfig.SUPPORT_URL.get().trim(), discord = ClientConfig.DISCORD_URL.get().trim();
        int x = 6;
        if (!support.isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("title.cosmocraft.support"), b -> open(support)).bounds(x, y, 98, 18).build());
            x += 102;
        }
        if (!discord.isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("title.cosmocraft.discord"), b -> open(discord)).bounds(x, y, 98, 18).build());
        }
    }

    private void open(String url) {
        minecraft.setScreen(new ConfirmLinkScreen(yes -> {
            if (yes) {
                Util.getPlatform().openUri(url);
            }
            minecraft.setScreen(this);
        }, url, true));
    }

    @Override
    protected void renderPanorama(GuiGraphics g, float partial) {
        // the painted Sanctuary, covering the screen, drifting very slowly
        float t = (Util.getMillis() - opened) / 1000f;
        float scale = Math.max(width / (float) BG_W, height / (float) BG_H) * (1.06f + 0.02f * Mth.sin(t * 0.05f));
        int w = Math.round(BG_W * scale), h = Math.round(BG_H * scale);
        int x = (width - w) / 2 + Math.round(Mth.sin(t * 0.03f) * (w - width) * 0.4f), y = (height - h) / 2;
        g.blit(BACKGROUND, x, y, w, h, 0, 0, BG_W, BG_H, BG_W, BG_H);
        g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, 0xA0000010);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        if (ClientConfig.SHOW_TITLE_NOTICE.get()) {
            g.drawCenteredString(font, Component.translatable("title.cosmocraft.notice"), width / 2, 6, 0xC0E8D8A8);
        }
    }

    /** COSMOCRAFT in gold over the menu, with a dark outline and a soft glow, and the subtitle under it. */
    public static class Logo extends LogoRenderer {
        public Logo() {
            super(false);
        }

        @Override
        public void renderLogo(GuiGraphics g, int screenWidth, float transparency) {
            renderLogo(g, screenWidth, transparency, 30);
        }

        @Override
        public void renderLogo(GuiGraphics g, int screenWidth, float transparency, int top) {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            String text = "COSMOCRAFT";
            float scale = 4.2f;
            int a = Mth.clamp((int) (transparency * 255), 0, 255);
            if (a < 8) {
                return;
            }
            int tw = font.width(text);
            g.pose().pushPose();
            g.pose().translate(screenWidth / 2f, top + 4, 0);
            g.pose().scale(scale, scale, 1);
            float x = -tw / 2f;
            int outline = (a << 24) | 0x1A0E02;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx != 0 || dy != 0) {
                        g.drawString(font, text, (int) x + dx, dy, outline, false);
                    }
                }
            }
            g.drawString(font, text, (int) x, 0, (a << 24) | 0xFFD54A, false);
            // a lighter band over the upper half of the letters
            g.pose().translate(0, 0, 1);
            g.enableScissor(0, 0, screenWidth, (int) (top + 4 + 4 * scale));
            g.drawString(font, text, (int) x, 0, (a << 24) | 0xFFF2B0, false);
            g.disableScissor();
            g.pose().popPose();
            Component sub = Component.translatable("title.cosmocraft.subtitle");
            g.drawCenteredString(font, sub, screenWidth / 2, top + 4 + (int) (10 * scale), (a << 24) | 0xE8EEF8);
        }
    }
}
