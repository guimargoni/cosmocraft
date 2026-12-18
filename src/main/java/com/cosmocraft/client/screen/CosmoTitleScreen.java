package com.cosmocraft.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.title.HadesTitleScene;
import com.cosmocraft.core.ClientConfig;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The title screen of the Lancamento 1 (docs/LANCAMENTO_1_SPEC.md, section 7): on the left 42% the golden logo,
 * "AWAKEN YOUR COSMO" and the menu; on the right Hades levitating before an eclipse ({@link HadesTitleScene}) with
 * "HADES / COMING SOON"; the release and version at the bottom. The buttons of Minecraft (singleplayer, multiplayer,
 * options, quit, mods, language, accessibility, credits) keep their own actions; only their place and look change.
 * No splash text. Discord and support show only when their links are set in the client config.
 */
public class CosmoTitleScreen extends TitleScreen {
    private final long opened = Util.getMillis();
    private int textTop;

    public CosmoTitleScreen() {
        super(false, new Logo(true));
    }

    private static String key(AbstractWidget w) {
        return w.getMessage().getContents() instanceof TranslatableContents tc ? tc.getKey() : "";
    }

    @Override
    protected void init() {
        super.init();
        // no yellow splash, no Realms (and its notification icons, placed for the vanilla layout)
        try {
            net.neoforged.fml.util.ObfuscationReflectionHelper.setPrivateValue(TitleScreen.class, this, null, "splash");
            net.neoforged.fml.util.ObfuscationReflectionHelper.setPrivateValue(TitleScreen.class, this, null, "realmsNotificationsScreen");
        } catch (RuntimeException e) {
            Cosmocraft.LOGGER.warn("Title screen: could not hide the splash text", e);
        }
        Button single = null, multi = null, options = null, quit = null, mods = null;
        SpriteIconButton language = null, accessibility = null;
        net.minecraft.client.gui.components.PlainTextButton copyright = null;
        List<GuiEventListener> remove = new ArrayList<>();
        for (GuiEventListener l : children()) {
            if (l instanceof net.minecraft.client.gui.components.PlainTextButton pt) {
                copyright = pt;
                remove.add(pt);
            } else if (l instanceof SpriteIconButton sb) {
                if (key(sb).equals("options.language")) {
                    language = sb;
                } else if (key(sb).equals("options.accessibility")) {
                    accessibility = sb;
                }
            } else if (l instanceof Button b) {
                switch (key(b)) {
                    case "menu.singleplayer" -> single = b;
                    case "menu.multiplayer" -> multi = b;
                    case "menu.options" -> options = b;
                    case "menu.quit" -> quit = b;
                    case "fml.menu.mods" -> mods = b;
                    case "menu.online" -> remove.add(b);
                    default -> {
                        continue;
                    }
                }
                remove.add(b);
            }
        }
        remove.forEach(this::removeWidget);

        int colW = Math.round(width * 0.42f), cx = colW / 2;
        int bw = Mth.clamp(Math.round(colW * 0.74f), 110, 200);
        // vertical budget: logo block on top, buttons, link row, small row, the brand lines of Minecraft at the bottom
        int logoBottom = Logo.subtitleBottom(width, height) + 3 + Math.round(10 * noticeScale() * noticeLines(colW) + 10 * fanScale() * fanLines(colW)) + 4;
        String support = ClientConfig.SUPPORT_URL.get().trim(), discord = ClientConfig.DISCORD_URL.get().trim();
        boolean links = !support.isEmpty() || !discord.isEmpty();
        int rows = 4 + (links ? 1 : 0) + 1;
        int bottom = height - 36;
        int step = Mth.clamp((bottom - logoBottom - 6) / rows, 19, 26);
        int bh = Math.min(20, step - 3);
        int y = Math.max(logoBottom + 6, (logoBottom + bottom) / 2 - rows * step / 2);
        int x = cx - bw / 2;
        y = add(menu(x, y, bw, bh, "title.cosmocraft.play", single), y, step);
        y = add(menu(x, y, bw, bh, "title.cosmocraft.multiplayer", multi), y, step);
        y = add(menu(x, y, bw, bh, "title.cosmocraft.options", options), y, step);
        y = add(menu(x, y, bw, bh, "title.cosmocraft.quit", quit), y, step);
        if (links) {
            int half = (bw - 4) / 2;
            if (!discord.isEmpty() && !support.isEmpty()) {
                addRenderableWidget(new GoldButton(x, y, half, bh, Component.translatable("title.cosmocraft.discord"), b -> open(discord), false));
                addRenderableWidget(new GoldButton(x + half + 4, y, bw - half - 4, bh, Component.translatable("title.cosmocraft.support"), b -> open(support), false));
            } else {
                String url = discord.isEmpty() ? support : discord;
                String label = discord.isEmpty() ? "title.cosmocraft.support" : "title.cosmocraft.discord";
                addRenderableWidget(new GoldButton(x, y, bw, bh, Component.translatable(label), b -> open(url), false));
            }
            y += step;
        }
        // small row: language, accessibility (icons of Minecraft) and the list of mods
        int icon = 20;
        int rowX = x;
        // the icons of Minecraft in golden frames (same actions and tooltips)
        for (SpriteIconButton original : new SpriteIconButton[] {language, accessibility}) {
            if (original == null) {
                continue;
            }
            removeWidget(original);
            String sprite = original == language ? "icon/language" : "icon/accessibility";
            GoldIconButton b = new GoldIconButton(rowX, y, icon, Math.min(20, bh), original.getMessage(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace(sprite), p -> original.onPress());
            b.setTooltip(original.getTooltip());
            addRenderableWidget(b);
            rowX += icon + 4;
        }
        // the copyright line of Mojang (kept, it opens the credits) in the soft lilac of the menu
        if (copyright != null) {
            var target = copyright;
            Component text = copyright.getMessage();
            int cw = font.width(text);
            addRenderableWidget(new FooterLink(width - cw - 2, height - 10, cw, 10, text, p -> target.onPress()));
        }
        if (mods != null) {
            Button target = mods;
            addRenderableWidget(new GoldButton(rowX, y, x + bw - rowX, Math.min(20, bh), Component.translatable("title.cosmocraft.mods"), b -> target.onPress(), false));
        }
        textTop = height - 22 - 20 - Math.round(9 * teaserScale());
    }

    private int noticeLines(int colW) {
        return ClientConfig.SHOW_TITLE_NOTICE.get() ? font.split(Component.translatable("title.cosmocraft.notice"), (int) ((colW - 16) / noticeScale())).size() : 0;
    }

    private int fanLines(int colW) {
        return font.split(Component.translatable("title.cosmocraft.fanmod"), (int) ((colW - 16) / fanScale())).size();
    }

    /** Low screens (small windows, big GUI scale) get smaller lines under the logo. */
    private float noticeScale() {
        return height < 300 ? 0.75f : 1f;
    }

    private float fanScale() {
        return height < 300 ? 0.6f : 0.75f;
    }

    private int add(AbstractWidget w, int y, int step) {
        if (w != null) {
            addRenderableWidget(w);
        }
        return y + step;
    }

    private GoldButton menu(int x, int y, int w, int h, String label, Button original) {
        if (original == null) {
            return null;
        }
        GoldButton b = new GoldButton(x, y, w, h, Component.translatable(label), p -> original.onPress(), true);
        b.active = original.active;
        b.setTooltip(original.getTooltip());
        return b;
    }

    private float teaserScale() {
        return Mth.clamp(height / 110f, 1.5f, 4f);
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
    public void removed() {
        super.removed();
        HadesTitleScene.invalidate();
    }

    @Override
    protected void renderPanorama(GuiGraphics g, float partial) {
        float seconds = (Util.getMillis() - opened) / 1000f;
        int colW = Math.round(width * 0.42f);
        HadesTitleScene.render(g, width, height, colW, textTop, seconds);
        // shade behind the menu so the buttons read over the sky
        g.fillGradient(0, 0, colW, height, 0xB0040308, 0xC0040308);
        for (int i = 0; i < 24; i++) {
            int a = (int) (0xB0 * (1 - i / 24f));
            g.fill(colW + i, 0, colW + i + 1, height, a << 24 | 0x040308);
        }
        teaser(g);
    }

    /** HADES / COMING SOON under him, and the release line with the version at the bottom right. */
    private void teaser(GuiGraphics g) {
        float s = teaserScale();
        int cx = HadesTitleScene.centerX;
        Component name = Component.translatable("title.cosmocraft.teaser_name");
        g.pose().pushPose();
        g.pose().translate(cx, textTop, 0);
        g.pose().scale(s, s, 1);
        int nw = font.width(name);
        g.drawString(font, name, -nw / 2 + 1, 1, 0xFF1A0E2A, false);
        g.drawString(font, name, -nw / 2, 0, 0xFFE5D2FF, false);
        g.pose().popPose();
        Component soon = Component.translatable("title.cosmocraft.teaser_soon");
        String spaced = String.join(" ", soon.getString().split(""));
        g.drawCenteredString(font, spaced, cx, textTop + Math.round(9 * s) + 4, 0xFFC9A04E);
        String version = net.neoforged.fml.ModList.get().getModContainerById(Cosmocraft.MODID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        String release = Component.translatable("title.cosmocraft.release").getString() + "  ·  v" + version;
        // centred under Hades, shrunk if the area is narrow; the brand lines of Minecraft keep the bottom left
        int areaW = width - Math.round(width * 0.42f);
        float rs = Math.min(1f, (areaW - 8) / (float) font.width(release));
        g.pose().pushPose();
        g.pose().translate(cx, height - 22, 0);
        g.pose().scale(rs, rs, 1);
        g.drawCenteredString(font, release, 0, 0, 0xFFB8AED0);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        // the brand lines of Minecraft and NeoForge (hidden from the vanilla drawing by TitleScreenBrandingMixin), in the
        // colours of the menu: the version of the game in soft lilac, the loader line a little dimmer
        net.neoforged.neoforge.internal.BrandingControl.forEachLine(true, true, (line, text) ->
                g.drawString(font, text, 2, height - (10 + line * (font.lineHeight + 1)), line == 0 ? 0xFF9A90B8 : 0xFFB8AED0));
        net.neoforged.neoforge.internal.BrandingControl.forEachAboveCopyrightLine((line, text) ->
                g.drawString(font, text, width - font.width(text) - 2, height - (10 + (line + 1) * (font.lineHeight + 1)), 0xFF9A90B8));
        int colW = Math.round(width * 0.42f);
        int y = Logo.subtitleBottom(width, height) + 3;
        float ns = noticeScale(), fs = fanScale();
        g.pose().pushPose();
        g.pose().translate(colW / 2f, y, 0);
        g.pose().scale(ns, ns, 1);
        if (ClientConfig.SHOW_TITLE_NOTICE.get()) {
            for (FormattedCharSequence line : font.split(Component.translatable("title.cosmocraft.notice"), (int) ((colW - 16) / ns))) {
                g.drawCenteredString(font, line, 0, 0, 0xC0D8CCE8);
                g.pose().translate(0, 10, 0);
            }
        }
        g.pose().popPose();
        y += Math.round(10 * ns * noticeLines(colW));
        g.pose().pushPose();
        g.pose().translate(colW / 2f, y + 1, 0);
        g.pose().scale(fs, fs, 1);
        for (FormattedCharSequence line : font.split(Component.translatable("title.cosmocraft.fanmod"), (int) ((colW - 16) / fs))) {
            g.drawCenteredString(font, line, 0, 0, 0x90A89CC0);
            g.pose().translate(0, 10, 0);
        }
        g.pose().popPose();
    }

    /** A small square button of the menu (golden frame) with an icon sprite of Minecraft in the middle. */
    public static class GoldIconButton extends GoldButton {
        private final net.minecraft.resources.ResourceLocation sprite;

        public GoldIconButton(int x, int y, int w, int h, Component narration, net.minecraft.resources.ResourceLocation sprite, OnPress onPress) {
            super(x, y, w, h, narration, onPress, false);
            this.sprite = sprite;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            renderFrame(g);
            int s = Math.min(15, getHeight() - 4);
            g.setColor(1f, 1f, 1f, alpha);
            g.blitSprite(sprite, getX() + (getWidth() - s) / 2, getY() + (getHeight() - s) / 2, s, s);
            g.setColor(1f, 1f, 1f, 1f);
        }
    }

    /** A line of small text that can be clicked (the copyright of Mojang): lilac, golden and underlined under the mouse. */
    public static class FooterLink extends Button {
        public FooterLink(int x, int y, int w, int h, Component message, OnPress onPress) {
            super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            boolean hot = isHoveredOrFocused();
            g.drawString(font, getMessage(), getX(), getY(), hot ? 0xFFF0CC70 : 0xFF9A90B8);
            if (hot) {
                g.fill(getX(), getY() + 9, getX() + font.width(getMessage()), getY() + 10, 0xFFF0CC70);
            }
        }
    }

    /** Dark translucent button with a thin golden border that lights up under the mouse. */
    public static class GoldButton extends Button {
        private final boolean big;

        public GoldButton(int x, int y, int w, int h, Component message, OnPress onPress, boolean big) {
            super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
            this.big = big;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            renderFrame(g);
            int a = Mth.clamp(Math.round(alpha * 255), 0, 255);
            boolean hot = isHoveredOrFocused() && active;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            var font = net.minecraft.client.Minecraft.getInstance().font;
            int color = !active ? 0xFF8A8494 : hot ? 0xFFFFF0C0 : big ? 0xFFEDE6F6 : 0xFFD8D0E6;
            g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, scaleAlpha(color, a));
        }

        /** The dark body and the golden border, lit under the mouse. */
        protected void renderFrame(GuiGraphics g) {
            int a = Mth.clamp(Math.round(alpha * 255), 0, 255);
            boolean hot = isHoveredOrFocused() && active;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            g.fill(x, y, x + w, y + h, scaleAlpha(hot ? 0xD8241A36 : 0xA8100C1A, a));
            int border = scaleAlpha(hot ? 0xFFF0CC70 : 0x80B8924A, a);
            g.fill(x, y, x + w, y + 1, border);
            g.fill(x, y + h - 1, x + w, y + h, border);
            g.fill(x, y, x + 1, y + h, border);
            g.fill(x + w - 1, y, x + w, y + h, border);
            if (hot) {
                g.fill(x + 1, y + 1, x + 3, y + h - 1, scaleAlpha(0xFFF0CC70, a));
                g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, scaleAlpha(0x30F0CC70, a), 0);
            }
        }

        private static int scaleAlpha(int argb, int a) {
            int base = (argb >>> 24) & 255;
            return ((base * a / 255) << 24) | (argb & 0xFFFFFF);
        }
    }

    /** COSMOCRAFT in gold, with a dark outline and a lighter top half, and the subtitle under it. */
    public static class Logo extends LogoRenderer {
        private final boolean leftColumn;

        public Logo() {
            this(false);
        }

        /** @param leftColumn centred in the left 42% of the screen (the Lancamento 1 menu) instead of the middle */
        public Logo(boolean leftColumn) {
            super(false);
            this.leftColumn = leftColumn;
        }

        static float scale(int screenWidth) {
            int tw = net.minecraft.client.Minecraft.getInstance().font.width("COSMOCRAFT");
            return Math.min(4.2f, screenWidth * 0.42f * 0.86f / tw);
        }

        static int top(int screenHeight) {
            return Math.max(14, Math.round(screenHeight * 0.11f));
        }

        static int subtitleBottom(int screenWidth, int screenHeight) {
            return top(screenHeight) + 4 + Math.round(10 * scale(screenWidth)) + 12;
        }

        static int bottom(int screenWidth, int screenHeight) {
            // the logo, the subtitle, the notice (two lines) and the fan mod line
            return subtitleBottom(screenWidth, screenHeight) + 3 + 20 + 16;
        }

        @Override
        public void renderLogo(GuiGraphics g, int screenWidth, float transparency) {
            if (leftColumn) {
                var mc = net.minecraft.client.Minecraft.getInstance();
                draw(g, screenWidth * 0.21f, top(mc.getWindow().getGuiScaledHeight()), scale(screenWidth), transparency);
            } else {
                renderLogo(g, screenWidth, transparency, 30);
            }
        }

        @Override
        public void renderLogo(GuiGraphics g, int screenWidth, float transparency, int top) {
            draw(g, screenWidth / 2f, top, 4.2f, transparency);
        }

        private void draw(GuiGraphics g, float centerX, int top, float scale, float transparency) {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            String text = "COSMOCRAFT";
            int a = Mth.clamp((int) (transparency * 255), 0, 255);
            if (a < 8) {
                return;
            }
            int tw = font.width(text);
            g.pose().pushPose();
            g.pose().translate(centerX, top + 4, 0);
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
            int screenW = g.guiWidth();
            g.enableScissor(0, 0, screenW, (int) (top + 4 + 4 * scale));
            g.drawString(font, text, (int) x, 0, (a << 24) | 0xFFF2B0, false);
            g.disableScissor();
            g.pose().popPose();
            Component sub = Component.translatable("title.cosmocraft.subtitle");
            String spaced = sub.getString();
            g.drawCenteredString(font, spaced, Math.round(centerX), top + 4 + Math.round(10 * scale) + 2, (a << 24) | 0xE8EEF8);
        }
    }
}
