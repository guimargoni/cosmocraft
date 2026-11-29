package com.cosmocraft.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.client.ClientData;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.player.CosmoAttribute;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueManager;
import com.cosmocraft.technique.TechniqueRegistry;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.neoforged.neoforge.network.PacketDistributor;

/** Knight Menu (equivalent of the grimoire): Status and Techniques pages. Opens with K and J. */
public class KnightMenuScreen extends Screen {
    public enum Page { STATUS, TECHNIQUES }

    private static final int W = 340;
    private static final int H = 214;

    private Page page;
    private int left;
    private int top;
    private long openTime;
    private final List<Button> plusButtons = new ArrayList<>();
    private final List<Button> unlockButtons = new ArrayList<>();

    public KnightMenuScreen(Page page) {
        super(Component.translatable("screen.cosmocraft.knight_menu"));
        this.page = page;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        openTime = System.currentTimeMillis();
        plusButtons.clear();
        unlockButtons.clear();

        addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.page.status"), b -> switchPage(Page.STATUS))
                .bounds(left + 110, top + 10, 70, 16).build()).active = page != Page.STATUS;
        addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.page.techniques"), b -> switchPage(Page.TECHNIQUES))
                .bounds(left + 184, top + 10, 70, 16).build()).active = page != Page.TECHNIQUES;

        if (page == Page.STATUS) {
            for (int i = 0; i < CosmoAttribute.VALUES.length; i++) {
                int index = i;
                Button b = Button.builder(Component.literal("+"), btn -> PacketDistributor.sendToServer(new Payloads.SpendPoint(index)))
                        .bounds(left + W - 30, top + 36 + i * 20, 16, 16).build();
                plusButtons.add(addRenderableWidget(b));
            }
        } else {
            for (int slot = 0; slot < 5; slot++) {
                int index = slot;
                Button b = Button.builder(Component.translatable("screen.cosmocraft.unlock", CosmoConfig.unlockCost(slot)),
                        btn -> PacketDistributor.sendToServer(new Payloads.UnlockTechnique(index)))
                        .bounds(left + W - 78, top + 40 + slot * 33, 64, 16).build();
                unlockButtons.add(addRenderableWidget(b));
            }
        }
        updateButtons();
    }

    private void switchPage(Page newPage) {
        page = newPage;
        rebuildWidgets();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    @Override
    public void tick() {
        updateButtons();
    }

    private void updateButtons() {
        PlayerData data = ClientData.get();
        for (int i = 0; i < plusButtons.size(); i++) {
            plusButtons.get(i).active = data.points() > 0
                    && data.attribute(CosmoAttribute.VALUES[i]) < CosmoConfig.MAX_POINTS_PER_ATTRIBUTE.get();
        }
        CosmoArmor armor = data.armor();
        for (int slot = 0; slot < unlockButtons.size(); slot++) {
            Button b = unlockButtons.get(slot);
            boolean unlocked = armor != null && data.isUnlocked(armor.id(), slot);
            b.visible = armor != null && !unlocked;
            b.active = armor != null && data.points() >= CosmoConfig.unlockCost(slot);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, 0xA0000000);
        float open = Math.min(1, (System.currentTimeMillis() - openTime) / 250f);
        int h = Math.max(8, Math.round(H * (0.6f + 0.4f * open)));
        GuiDraw.framedPanel(g, left, top + (H - h) / 2, W, h);
        GuiDraw.stars(g, left + 4, top + 10, W - 8, H - 20, Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0, 42);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        PlayerData data = ClientData.get();
        CosmoArmor armor = data.armor();
        long time = minecraft.level != null ? minecraft.level.getGameTime() : 0;

        // ---- cover: portrait, armor, level ----
        int px = left + 14, py = top + 34;
        GuiDraw.portrait(g, armor, px, py, 80, time);
        int ty = py + 86;
        if (armor != null) {
            g.drawCenteredString(font, armor.displayName().copy().withStyle(armor.tier().formatting(), ChatFormatting.BOLD), px + 40, ty, 0xFFFFFFFF);
            g.drawCenteredString(font, Component.translatable(armor.tier().translationKey()), px + 40, ty + 10, armor.tier().color() | 0xFF000000);
            g.drawCenteredString(font, armor.knightName(), px + 40, ty + 20, 0xFF9AA6BD);
        } else {
            g.drawCenteredString(font, Component.translatable("screen.cosmocraft.no_armor"), px + 40, ty, 0xFFAAAAAA);
        }
        g.drawCenteredString(font, Component.translatable("screen.cosmocraft.level", data.level()), px + 40, ty + 36, 0xFFFFE066);
        long need = PlayerProgress.xpForNextLevel(data.level());
        GuiDraw.bar(g, px, ty + 47, 80, 4, data.xp() / (float) need, 0xFF5B2B8C, 0xFFC98BFF);
        g.drawCenteredString(font, Component.literal(data.xp() + " / " + need + " XP"), px + 40, ty + 54, 0xFF9AA6BD);

        g.drawString(font, Component.translatable("screen.cosmocraft.points", data.points()), left + 110, top + 194, 0xFFFFE066, true);

        if (page == Page.STATUS) {
            renderStatus(g, data, mouseX, mouseY);
        } else {
            renderTechniques(g, data, armor, mouseX, mouseY, time);
        }
    }

    private void renderStatus(GuiGraphics g, PlayerData data, int mouseX, int mouseY) {
        int x = left + 110;
        for (int i = 0; i < CosmoAttribute.VALUES.length; i++) {
            CosmoAttribute attribute = CosmoAttribute.VALUES[i];
            int y = top + 36 + i * 20;
            g.fill(x, y, left + W - 34, y + 16, 0x40FFFFFF & (i % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF));
            g.drawString(font, Component.translatable(attribute.translationKey()), x + 4, y + 4, 0xFFF2EEE6, false);
            String value = String.valueOf(data.attribute(attribute));
            g.drawString(font, value, left + W - 40 - font.width(value), y + 4, 0xFFFFE066, false);
            g.drawString(font, effectText(data, attribute), x + 112, y + 4, 0xFF8FA3C8, false);
            if (mouseX >= x && mouseX < left + W - 34 && mouseY >= y && mouseY < y + 16) {
                g.renderTooltip(font, Component.translatable(attribute.descriptionKey()), mouseX, mouseY);
            }
        }
    }

    private Component effectText(PlayerData data, CosmoAttribute attribute) {
        int v = data.attribute(attribute);
        return switch (attribute) {
            case MAX_COSMO -> Component.literal(String.format("%.0f", PlayerProgress.maxCosmo(data)));
            case COSMO_REGEN -> Component.literal(String.format("%.1f/s", PlayerProgress.cosmoRegenPerSecond(data)));
            case HEALTH -> Component.literal(String.format("%.0f ❤", minecraft.player != null ? minecraft.player.getMaxHealth() : 20));
            case COSMO_DAMAGE -> Component.literal(String.format("+%.0f%%", (PlayerProgress.cosmoDamageMultiplier(data) - 1) * 100));
            case COSMO_RESISTANCE -> Component.literal(String.format("-%.0f%%", PlayerProgress.cosmoResistance(data) * 100));
            case STRENGTH -> Component.literal(String.format("+%.1f", v * CosmoConfig.STRENGTH_PER_POINT.get()));
            case DEFENSE -> Component.literal(String.format("+%.1f", v * CosmoConfig.DEFENSE_PER_POINT.get()));
            case SPEED -> Component.literal(String.format("+%.1f%%", v * CosmoConfig.SPEED_PER_POINT.get() * 100));
        };
    }

    private void renderTechniques(GuiGraphics g, PlayerData data, CosmoArmor armor, int mouseX, int mouseY, long time) {
        if (armor == null) {
            g.drawCenteredString(font, Component.translatable("screen.cosmocraft.no_armor_techniques"), left + 220, top + 100, 0xFFAAAAAA);
            return;
        }
        int x = left + 110;
        for (int slot = 0; slot < 5; slot++) {
            Technique technique = TechniqueRegistry.of(armor, slot);
            if (technique == null) {
                continue;
            }
            int y = top + 34 + slot * 33;
            boolean unlocked = data.isUnlocked(armor.id(), slot);
            g.fill(x, y, left + W - 12, y + 30, slot % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            GuiDraw.techniqueIcon(g, technique, armor, x + 3, y + 3, 24, unlocked, time);
            GuiDraw.outline(g, x + 2, y + 2, 26, 26, technique.isUltimate() ? 0xFFFFD54A : 0xFFB8C4D6);
            int nameColor = unlocked ? 0xFFFFFFFF : 0xFF888888;
            g.drawString(font, technique.displayName(), x + 32, y + 4, nameColor, false);
            Component info;
            if (technique.isPassive()) {
                info = Component.translatable("screen.cosmocraft.passive_info", Math.round(technique.baseCooldownTicks() / 20f));
            } else {
                info = Component.translatable("screen.cosmocraft.technique_info", Math.round(technique.cost()),
                        String.format("%.1f", TechniqueManager.cooldownTicks(technique, data) / 20f));
            }
            g.drawString(font, info, x + 32, y + 16, 0xFF9AA6BD, false);
            if (unlocked) {
                int uses = data.masteryUses(technique.id());
                int mastery = TechniqueManager.masteryLevel(uses);
                Component m = Component.translatable("screen.cosmocraft.mastery", mastery);
                g.drawString(font, m, left + W - 16 - font.width(m), y + 4, 0xFFFFE066, false);
            }
            if (mouseX >= x && mouseX < left + W - 82 && mouseY >= y && mouseY < y + 30) {
                List<Component> tip = new ArrayList<>();
                tip.add(technique.displayName().copy().withStyle(ChatFormatting.GOLD));
                tip.add(technique.description().copy().withStyle(ChatFormatting.GRAY));
                if (technique.isUltimate()) {
                    tip.add(Component.translatable("screen.cosmocraft.ultimate").withStyle(ChatFormatting.YELLOW));
                }
                g.renderComponentTooltip(font, tip, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (com.cosmocraft.client.KeyBindings.STATUS.matches(keyCode, scanCode) || com.cosmocraft.client.KeyBindings.TECHNIQUE_MENU.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
