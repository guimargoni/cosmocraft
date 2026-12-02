package com.cosmocraft.client;

import java.util.HashMap;
import java.util.Map;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.client.screen.GuiDraw;
import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueManager;
import com.cosmocraft.technique.TechniqueRegistry;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The Cosmocraft HUD (DESIGN: "HUD"): portrait, health, Cosmo, stamina and the 5 techniques with cooldowns. */
public final class Hud {
    private static final Map<ResourceLocation, Boolean> TEXTURE_EXISTS = new HashMap<>();
    private static String ultimateKey = "";
    private static int ultimateColor = 0xFFFFFF;
    private static int ultimateTicks = 0;
    private static int ultimateDuration = 1;
    private static long ultimateStart = 0;

    private Hud() {}

    public static void showUltimate(String key, int color, int duration) {
        if (!ClientConfig.SHOW_ULTIMATE_TITLE.get()) {
            return;
        }
        ultimateKey = key;
        ultimateColor = color;
        ultimateDuration = Math.max(1, duration);
        ultimateTicks = duration;
        ultimateStart = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
    }

    public static boolean textureExists(ResourceLocation texture) {
        return TEXTURE_EXISTS.computeIfAbsent(texture, t -> Minecraft.getInstance().getResourceManager().getResource(t).isPresent());
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null || mc.player.isSpectator() || !CosmoConfig.SPEC.isLoaded()) {
            return;
        }
        PlayerData data = ClientData.get();
        Font font = mc.font;
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        CosmoArmor armor = data.armor();
        int color = armor != null ? armor.color() : 0xFFE08A;

        // ---------------- top-left: portrait and bars ----------------
        int x = 6, y = 6, portrait = 34;
        GuiDraw.panel(g, x - 2, y - 2, portrait + 4 + 118, portrait + 4);
        GuiDraw.portrait(g, armor, x, y, portrait, mc.level.getGameTime());
        // level badge
        String level = String.valueOf(data.level());
        int badgeW = font.width(level) + 6;
        g.fill(x + portrait - badgeW + 2, y + portrait - 9, x + portrait + 2, y + portrait + 1, 0xE0101828);
        GuiDraw.outline(g, x + portrait - badgeW + 2, y + portrait - 9, badgeW, 10, 0xFFE8C766);
        g.drawString(font, level, x + portrait - badgeW + 5, y + portrait - 8, 0xFFFFE8A0, false);

        int bx = x + portrait + 5, bw = 110;
        float maxHealth = mc.player.getMaxHealth();
        float health = Mth.clamp(ClientData.shownHealth, 0, maxHealth);
        GuiDraw.bar(g, bx, y + 1, bw, 8, health / maxHealth, 0xFFB3202A, 0xFFFF5A5A);
        drawBarText(g, font, String.format("%.0f/%.0f", mc.player.getHealth(), maxHealth), bx, y + 1, bw);

        float maxCosmo = PlayerProgress.maxCosmo(data);
        float cosmo = Mth.clamp(ClientData.shownCosmo, 0, maxCosmo);
        GuiDraw.bar(g, bx, y + 11, bw, 8, maxCosmo <= 0 ? 0 : cosmo / maxCosmo, 0xFFB8860B, 0xFFFFE066);
        drawBarText(g, font, String.format("%.0f/%.0f", data.cosmo(), maxCosmo), bx, y + 11, bw);

        float maxStamina = CosmoConfig.STAMINA_MAX.get().floatValue();
        GuiDraw.bar(g, bx, y + 21, bw, 3, Mth.clamp(ClientData.shownStamina / maxStamina, 0, 1), 0xFF2B7A8C, 0xFF8BEFFF);

        long need = PlayerProgress.xpForNextLevel(data.level());
        GuiDraw.bar(g, bx, y + 27, bw, 3, Mth.clamp(data.xp() / (float) need, 0, 1), 0xFF5B2B8C, 0xFFC98BFF);

        g.drawString(font, Component.translatable("hud.cosmocraft.dracmas", data.dracmas()), x + portrait + 5, y + portrait - 3, 0xFFFFD54A, true);
        if (data.points() > 0) {
            Component points = Component.translatable("hud.cosmocraft.points", data.points(), KeyBindings.STATUS.getTranslatedKeyMessage());
            g.drawString(font, points, x, y + portrait + 5, 0xFFFFE066, true);
        }
        if (armor != null && !data.armorEquipped()) {
            g.drawString(font, Component.translatable("hud.cosmocraft.wear_hint", KeyBindings.TOGGLE_ARMOR.getTranslatedKeyMessage()),
                    x, y + portrait + (data.points() > 0 ? 15 : 5), 0xFFBBBBBB, true);
        }

        // ---------------- bottom: techniques ----------------
        if (armor != null) {
            renderTechniques(g, font, data, armor, sw, sh, mc.level.getGameTime(), delta.getGameTimeDeltaPartialTick(false));
        }

        // ---------------- ultimate title ----------------
        if (ultimateTicks > 0 && !ultimateKey.isEmpty()) {
            float elapsed = mc.level.getGameTime() - ultimateStart + delta.getGameTimeDeltaPartialTick(false);
            float life = elapsed / ultimateDuration;
            if (life >= 1) {
                ultimateTicks = 0;
            } else {
                float alpha = life < 0.15f ? life / 0.15f : life > 0.75f ? (1 - life) / 0.25f : 1;
                float scale = 3.0f + (1 - Math.min(1, life * 5)) * 1.5f;
                Component title = Component.translatable(ultimateKey);
                g.pose().pushPose();
                g.pose().translate(sw / 2f, sh / 3f, 0);
                g.pose().scale(scale, scale, 1);
                int a = Mth.clamp((int) (alpha * 255), 8, 255) << 24;
                int w = font.width(title);
                g.drawString(font, title, -w / 2 + 1, 1, a | 0x000000, false);
                g.drawString(font, title, -w / 2, 0, a | (ultimateColor & 0xFFFFFF), false);
                g.pose().popPose();
            }
        }
    }

    private static void drawBarText(GuiGraphics g, Font font, String text, int x, int y, int w) {
        g.pose().pushPose();
        g.pose().translate(x + w / 2f, y + 1.5f, 0);
        g.pose().scale(0.6f, 0.6f, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    private static void renderTechniques(GuiGraphics g, Font font, PlayerData data, CosmoArmor armor, int sw, int sh, long now, float partial) {
        int size = 20, gap = 4;
        int total = 5 * size + 4 * gap;
        int x0 = sw / 2 - total / 2;
        int y0 = sh - 66;
        for (int slot = 0; slot < 5; slot++) {
            Technique technique = TechniqueRegistry.of(armor, slot);
            if (technique == null) {
                continue;
            }
            int x = x0 + slot * (size + gap);
            boolean unlocked = data.isUnlocked(armor.id(), slot);
            long end = data.cooldownEnd(technique.id());
            float remaining = end - now - partial;
            int cooldown = TechniqueManager.cooldownTicks(technique, data) + technique.windup();
            boolean enough = data.cosmo() >= technique.cost();
            boolean usable = unlocked && data.armorEquipped();

            GuiDraw.techniqueIcon(g, technique, armor, x, y0, size, usable, now);
            if (!unlocked) {
                g.fill(x, y0, x + size, y0 + size, 0xB0000000);
                g.drawCenteredString(font, "✕", x + size / 2, y0 + 6, 0xFF888888);
            } else if (remaining > 0) {
                float frac = Mth.clamp(remaining / Math.max(1, cooldown), 0, 1);
                int h = Math.round(size * frac);
                g.fill(x, y0 + size - h, x + size, y0 + size, 0xA0000000);
                String secs = remaining > 200 ? String.valueOf((int) Math.ceil(remaining / 20)) : String.format("%.1f", remaining / 20);
                g.pose().pushPose();
                g.pose().translate(x + size / 2f, y0 + 6.5f, 0);
                g.pose().scale(0.75f, 0.75f, 1);
                g.drawCenteredString(font, secs, 0, 0, 0xFFFFFFFF);
                g.pose().popPose();
            } else if (!enough && !technique.isPassive()) {
                g.fill(x, y0, x + size, y0 + size, 0x60600000);
            }
            int border = technique.isUltimate() ? 0xFFFFD54A : 0xFFB8C4D6;
            GuiDraw.outline(g, x - 1, y0 - 1, size + 2, size + 2, border);
            // key label
            Component key = KeyBindings.TECHNIQUES[slot].getTranslatedKeyMessage();
            g.pose().pushPose();
            g.pose().translate(x + 1.5f, y0 + size - 6.5f, 0);
            g.pose().scale(0.6f, 0.6f, 1);
            g.drawString(font, key, 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
        renderActionHints(g, font, data, x0 + total + 8, y0);
    }

    /**
     * The keys of the Cosmo next to the techniques, so nobody has to find them by chance (user feedback 02/12/2026):
     * dash, Cosmo Aura (hold: Cosmo Burst) and Seventh Sense, each shown once it is unlocked.
     */
    private static void renderActionHints(GuiGraphics g, Font font, PlayerData data, int x, int y) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(hint(KeyBindings.DASH, Component.translatable("hud.cosmocraft.hint_dash"), false));
        int auraLevel = 1, burstLevel = 15;
        try {
            auraLevel = com.cosmocraft.core.CosmoConfig.AURA_LEVEL.get();
            burstLevel = com.cosmocraft.core.CosmoConfig.BURST_LEVEL.get();
        } catch (Exception ignored) {
            // config not loaded yet
        }
        if (data.level() >= auraLevel) {
            lines.add(hint(KeyBindings.COSMO_MODE, Component.translatable(data.level() >= burstLevel ? "hud.cosmocraft.hint_aura_burst" : "hud.cosmocraft.hint_aura"),
                    data.auraOn()));
        }
        if (data.seventhSense()) {
            lines.add(hint(KeyBindings.SEVENTH_SENSE, Component.translatable("hud.cosmocraft.hint_seventh"), false));
        }
        g.pose().pushPose();
        g.pose().translate(x, y + 1, 0);
        g.pose().scale(0.6f, 0.6f, 1);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 0, i * 11, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
    }

    private static Component hint(net.minecraft.client.KeyMapping key, Component label, boolean active) {
        return Component.literal("[").append(key.getTranslatedKeyMessage()).append("] ").withStyle(net.minecraft.ChatFormatting.GOLD)
                .append(label.copy().withStyle(active ? net.minecraft.ChatFormatting.YELLOW : net.minecraft.ChatFormatting.GRAY));
    }
}
