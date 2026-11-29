package com.cosmocraft.client.screen;

import java.util.List;

import com.cosmocraft.armor.ArmorTier;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.client.Hud;
import com.cosmocraft.network.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Constellation roulette: the constellations pass across a starry sky, slow down and stop on the armor
 * the server already chose. Then the armor is revealed with its rarity color and sound.
 */
public class RouletteScreen extends Screen {
    private static final long SPIN_MS = 4600;
    private static final int CARD_W = 74;
    private static final int CARD_H = 96;
    private static final int GAP = 10;
    private static final int LOOPS = 5;

    private final Payloads.RouletteResult result;
    private final CosmoArmor armor;
    private final CosmoArmor current;
    private final List<CosmoArmor> strip;
    private final int targetIndex;
    private long start = -1;
    private int lastCard = -1;
    private boolean revealed = false;
    private long revealTime;

    public RouletteScreen(Payloads.RouletteResult result) {
        super(Component.translatable("screen.cosmocraft.roulette"));
        this.result = result;
        this.armor = CosmoArmors.get(result.armorId());
        this.current = CosmoArmors.get(result.current());
        this.strip = CosmoArmors.all();
        int index = Math.max(0, strip.indexOf(armor));
        this.targetIndex = LOOPS * strip.size() + index;
    }

    @Override
    protected void init() {
        if (start < 0) {
            start = System.currentTimeMillis();
        }
        if (revealed) {
            addChoiceButtons();
        }
    }

    private void addChoiceButtons() {
        clearWidgets();
        int y = height - 46;
        if (result.reroll() && current != null && armor != null && armor != current) {
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.roulette.keep_new", armor.displayName()), b -> choose(true))
                    .bounds(width / 2 - 154, y, 150, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.roulette.keep_current", current.displayName()), b -> choose(false))
                    .bounds(width / 2 + 4, y, 150, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.roulette.continue"), b -> {
                if (result.reroll()) {
                    choose(false);
                } else {
                    onClose();
                }
            }).bounds(width / 2 - 60, y, 120, 20).build());
        }
    }

    private void choose(boolean keepNew) {
        PacketDistributor.sendToServer(new Payloads.RerollChoice(keepNew));
        onClose();
    }

    private float position(long now) {
        float t = Mth.clamp((now - start) / (float) SPIN_MS, 0, 1);
        float eased = 1 - (float) Math.pow(1 - t, 3.2);
        return eased * targetIndex;
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        int card = (int) Math.floor(position(now) + 0.5f);
        if (card != lastCard && !revealed) {
            lastCard = card;
            float t = Mth.clamp((now - start) / (float) SPIN_MS, 0, 1);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(com.cosmocraft.core.ModSounds.ROULETTE_TICK.get(), 0.8f + t * 0.6f, 0.7f));
        }
        if (!revealed && now - start >= SPIN_MS + 250) {
            reveal();
        }
    }

    private void reveal() {
        revealed = true;
        revealTime = System.currentTimeMillis();
        var sounds = Minecraft.getInstance().getSoundManager();
        ArmorTier tier = armor != null ? armor.tier() : ArmorTier.BRONZE;
        switch (tier) {
            case GOLD -> {
                sounds.play(SimpleSoundInstance.forUI(com.cosmocraft.core.ModSounds.GOLD_FANFARE.get(), 1.0f, 1.0f));
                sounds.play(SimpleSoundInstance.forUI(SoundEvents.TOTEM_USE, 1.2f, 0.5f));
            }
            case SILVER -> sounds.play(SimpleSoundInstance.forUI(com.cosmocraft.core.ModSounds.ROULETTE_REVEAL.get(), 1.15f, 1.0f));
            default -> sounds.play(SimpleSoundInstance.forUI(com.cosmocraft.core.ModSounds.ROULETTE_REVEAL.get(), 1.0f, 1.0f));
        }
        addChoiceButtons();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, 0, width, height, 0xFF050816, 0xFF141E46);
        long time = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
        GuiDraw.stars(g, 0, 0, width, height, time, 1337);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        long now = System.currentTimeMillis();
        long time = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
        float pos = position(now);
        int cy = height / 2 - CARD_H / 2 - 10;
        int cx = width / 2;

        g.drawCenteredString(font, Component.translatable(result.reroll() ? "screen.cosmocraft.roulette.reroll_title" : "screen.cosmocraft.roulette.title")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), cx, 20, 0xFFFFFFFF);

        if (!revealed) {
            int span = CARD_W + GAP;
            int visible = width / span + 3;
            int first = (int) Math.floor(pos) - visible / 2;
            for (int i = first; i <= first + visible; i++) {
                if (i < 0) {
                    continue;
                }
                CosmoArmor a = strip.get(i % strip.size());
                float offset = (i - pos) * span;
                int x = Math.round(cx + offset - CARD_W / 2f);
                float focus = 1 - Math.min(1, Math.abs(offset) / (span * 2.5f));
                drawCard(g, a, x, cy, focus, time, false);
            }
            // selector
            GuiDraw.outline(g, cx - CARD_W / 2 - 3, cy - 3, CARD_W + 6, CARD_H + 6, 0xFFFFFFFF);
            g.fill(cx - 1, cy - 12, cx + 1, cy - 4, 0xFFFFE066);
        } else if (armor != null) {
            float t = Math.min(1, (now - revealTime) / 600f);
            int tierColor = armor.tier().color() | 0xFF000000;
            // card on the left, name on the right, light rays behind the card
            int cardX = cx - 20 - CARD_W - 20;
            int cardY = Math.max(36, (height - 46) / 2 - CARD_H / 2);
            int rayColor = armor.tier().color() & 0xFFFFFF;
            float rotation = (now - revealTime) / 1500f;
            for (int r = 0; r < 16; r++) {
                double angle = rotation + r * Math.PI / 8;
                float length = (60 + (r % 2) * 25) * t;
                float ox = cardX + CARD_W / 2f, oy = cardY + CARD_H / 2f;
                GuiDraw.line(g, ox, oy, ox + (float) Math.cos(angle) * length, oy + (float) Math.sin(angle) * length,
                        ((int) (120 * t) << 24) | rayColor);
            }
            float scale = 0.85f + 0.15f * t;
            g.pose().pushPose();
            g.pose().translate(cardX + CARD_W / 2f, cardY + CARD_H / 2f, 0);
            g.pose().scale(scale, scale, 1);
            drawCard(g, armor, -CARD_W / 2, -CARD_H / 2, 1, time, true);
            g.pose().popPose();

            int tx = cx + 40;
            int ty = cardY + 14;
            g.pose().pushPose();
            g.pose().translate(tx, ty, 0);
            g.pose().scale(2, 2, 1);
            g.drawCenteredString(font, armor.displayName().copy().withStyle(ChatFormatting.BOLD), 0, 0, tierColor);
            g.pose().popPose();
            g.drawCenteredString(font, Component.translatable(armor.tier().translationKey()), tx, ty + 26, tierColor);
            g.drawCenteredString(font, armor.knightName().copy().withStyle(ChatFormatting.ITALIC), tx, ty + 38, 0xFFB8C4D6);
            if (result.pity()) {
                g.drawCenteredString(font, Component.translatable("screen.cosmocraft.roulette.pity"), tx, ty + 54, 0xFFFFD54A);
            }
            if (result.reroll() && current != null && current != armor) {
                g.drawCenteredString(font, Component.translatable("screen.cosmocraft.roulette.choose_hint"), cx, height - 60, 0xFFB8C4D6);
            }
        }
    }

    private void drawCard(GuiGraphics g, CosmoArmor a, int x, int y, float focus, long time, boolean full) {
        int alpha = (int) (110 + 145 * focus);
        g.fillGradient(x, y, x + CARD_W, y + CARD_H, (alpha << 24) | 0x0B1226, (alpha << 24) | 0x1E2A5A);
        int border = (Math.min(255, alpha + 40) << 24) | (a.tier().color() & 0xFFFFFF);
        GuiDraw.outline(g, x, y, CARD_W, CARD_H, border);
        GuiDraw.outline(g, x + 2, y + 2, CARD_W - 4, CARD_H - 4, (alpha / 2 << 24) | (a.tier().color() & 0xFFFFFF));
        if (full && Hud.textureExists(a.portraitTexture())) {
            g.blit(a.portraitTexture(), x + 5, y + 5, CARD_W - 10, CARD_W - 10, 0, 0, 256, 256, 256, 256);
        } else {
            GuiDraw.constellation(g, a.constellation(), x + 10, y + 10, CARD_W - 20, CARD_W - 20, a.color(), 1, time);
        }
        Component name = a.displayName();
        g.pose().pushPose();
        g.pose().translate(x + CARD_W / 2f, y + CARD_H - 15, 0);
        g.pose().scale(0.8f, 0.8f, 1);
        g.drawCenteredString(font, name, 0, 0, (alpha << 24) | 0xF2EEE6);
        g.pose().popPose();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return revealed;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
