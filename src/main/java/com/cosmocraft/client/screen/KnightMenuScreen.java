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
    public enum Page { STATUS, TECHNIQUES, ITEMS, QUESTS, SETTINGS }

    private static final long URN_MS = 450;
    private static long lastOpen = 0;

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
        if (openTime == 0) {
            // the urn animation only plays when the menu is opened, not when switching pages
            openTime = System.currentTimeMillis() - (System.currentTimeMillis() - lastOpen < 1000 ? URN_MS : 0);
            lastOpen = System.currentTimeMillis();
            if (openTime > System.currentTimeMillis() - 10) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(com.cosmocraft.core.ModSounds.MENU_OPEN.get(), 1.0f, 0.8f));
            }
        }
        plusButtons.clear();
        unlockButtons.clear();

        Page[] pages = Page.values();
        for (int i = 0; i < pages.length; i++) {
            Page p = pages[i];
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.page." + p.name().toLowerCase()), b -> switchPage(p))
                    .bounds(left + 106 + i * 46, top + 10, 45, 16).build()).active = page != p;
        }

        if (page == Page.STATUS) {
            for (int i = 0; i < CosmoAttribute.VALUES.length; i++) {
                int index = i;
                Button b = Button.builder(Component.literal("+"), btn -> PacketDistributor.sendToServer(new Payloads.SpendPoint(index)))
                        .bounds(left + W - 30, top + 36 + i * 20, 16, 16).build();
                plusButtons.add(addRenderableWidget(b));
            }
        } else if (page == Page.ITEMS) {
            for (int slot = 0; slot < 3; slot++) {
                int index = slot;
                Button b = Button.builder(Component.translatable("screen.cosmocraft.gear.remove"), btn -> PacketDistributor.sendToServer(new Payloads.UnequipGear(index)))
                        .bounds(left + W - 70, top + 38 + slot * 46, 56, 16).build();
                b.active = ClientData.get().gear(slot) != null;
                addRenderableWidget(b);
            }
        } else if (page == Page.QUESTS) {
            initQuests();
        } else if (page == Page.SETTINGS) {
            initSettings();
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
        long elapsed = System.currentTimeMillis() - openTime;
        if (elapsed < URN_MS) {
            renderUrn(g, elapsed / (float) URN_MS);
            return;
        }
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
        } else if (page == Page.ITEMS) {
            renderGear(g, data);
        } else if (page == Page.QUESTS) {
            renderQuests(g, data);
        } else if (page == Page.SETTINGS) {
            renderSettings(g);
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

    // ---------------- urn opening ----------------

    /** The urn opens: the lid rises, light in the Cosmo color comes out (max 0.45 s). */
    private void renderUrn(GuiGraphics g, float t) {
        g.fill(0, 0, width, height, (int) (0xA0 * t) << 24);
        CosmoArmor armor = ClientData.get().armor();
        int color = armor != null ? armor.color() : 0xFFE08A;
        int cx = width / 2, cy = height / 2;
        int w = 70, h = 54;
        float lift = Math.min(1, t * 1.6f);
        // light rays
        for (int r = 0; r < 14; r++) {
            double angle = -Math.PI / 2 + (r - 6.5) * 0.18;
            float len = 30 + 120 * t;
            GuiDraw.line(g, cx, cy - h / 2f, cx + (float) Math.cos(angle) * len, cy - h / 2f + (float) Math.sin(angle) * len,
                    ((int) (200 * lift) << 24) | (color & 0xFFFFFF));
        }
        // box
        g.fillGradient(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, 0xFFE8C766, 0xFF8C6A1E);
        GuiDraw.outline(g, cx - w / 2, cy - h / 2, w, h, 0xFF5A4410);
        g.fill(cx - 3, cy - h / 2 + 6, cx + 3, cy + h / 2 - 6, 0xFFFFF2B0);
        g.fill(cx - 18, cy - 3, cx + 18, cy + 3, 0xFFFFF2B0);
        // lid
        int lidY = cy - h / 2 - 8 - (int) (40 * lift);
        g.fillGradient(cx - w / 2 - 4, lidY, cx + w / 2 + 4, lidY + 10, 0xFFFFE08A, 0xFFB88A1E);
        GuiDraw.outline(g, cx - w / 2 - 4, lidY, w + 8, 10, 0xFF5A4410);
        // glow from inside
        g.fill(cx - w / 2 + 4, cy - h / 2 - 2, cx + w / 2 - 4, cy - h / 2 + 2, ((int) (255 * lift) << 24) | (color & 0xFFFFFF));
    }

    // ---------------- Cosmo items ----------------

    private void renderGear(GuiGraphics g, PlayerData data) {
        int x = left + 110;
        for (int slot = 0; slot < 3; slot++) {
            int y = top + 34 + slot * 46;
            g.fill(x, y, left + W - 12, y + 42, slot % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            com.cosmocraft.economy.Gear gear = data.gear(slot);
            com.cosmocraft.economy.Gear.Slot type = com.cosmocraft.economy.Gear.Slot.values()[slot];
            g.drawString(font, Component.translatable("gear.cosmocraft.slot." + type.name().toLowerCase()), x + 4, y + 3, 0xFF8FA3C8, false);
            if (gear == null) {
                g.drawString(font, Component.translatable("screen.cosmocraft.gear.empty"), x + 4, y + 16, 0xFF777777, false);
                continue;
            }
            g.renderItem(com.cosmocraft.economy.GearManager.stackOf(gear), x + 4, y + 14);
            g.drawString(font, gear.name(), x + 24, y + 14, gear.rarityType().color | 0xFF000000, false);
            StringBuilder stats = new StringBuilder();
            for (com.cosmocraft.economy.Gear.Stat stat : gear.stats()) {
                stats.append(stats.length() > 0 ? "  " : "").append(stat.describe().getString());
            }
            g.pose().pushPose();
            g.pose().translate(x + 24, y + 26, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, stats.toString(), 0, 0, 0xFF7FD8FF, false);
            g.pose().popPose();
        }
        g.drawString(font, Component.translatable("screen.cosmocraft.gear.hint"), x + 4, top + 176, 0xFF9AA6BD, false);
    }

    // ---------------- quests ----------------

    private void initQuests() {
        PlayerData data = ClientData.get();
        int i = 0;
        for (String id : data.quests.active()) {
            if (i >= 4) {
                break;
            }
            boolean tracked = id.equals(data.quests.tracked());
            Button b = Button.builder(Component.translatable(tracked ? "screen.cosmocraft.quest.tracked" : "screen.cosmocraft.quest.track"),
                    btn -> {
                        PacketDistributor.sendToServer(new Payloads.TrackQuest(id));
                        btn.active = false;
                    }).bounds(left + W - 74, top + 36 + i * 38, 60, 16).build();
            b.active = !tracked;
            addRenderableWidget(b);
            i++;
        }
    }

    private void renderQuests(GuiGraphics g, PlayerData data) {
        int x = left + 110;
        int i = 0;
        if (data.quests.active().isEmpty()) {
            g.drawString(font, Component.translatable("screen.cosmocraft.quest.none"), x + 4, top + 40, 0xFF9AA6BD, false);
        }
        for (String id : data.quests.active()) {
            if (i >= 4) {
                break;
            }
            com.cosmocraft.quest.Quest quest = com.cosmocraft.quest.Quests.get(id);
            if (quest == null) {
                continue;
            }
            int y = top + 34 + i * 38;
            g.fill(x, y, left + W - 12, y + 34, i % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            Component act = Component.translatable(quest.act() == 0 ? "quest.cosmocraft.act.prologue" : "quest.cosmocraft.act", quest.act());
            g.drawString(font, act, x + 4, y + 3, 0xFF8FA3C8, false);
            g.drawString(font, quest.title().copy().withStyle(ChatFormatting.BOLD), x + 4, y + 13, 0xFFFFE066, false);
            int stage = Math.min(data.quests.stage(id), quest.objectives().size() - 1);
            var objective = quest.objectives().get(stage);
            Component text = quest.objectiveText(stage);
            if (objective.count() > 1) {
                text = text.copy().append(" (" + data.quests.progress(id) + "/" + objective.count() + ")");
            }
            g.drawString(font, Component.literal("› ").append(text), x + 4, y + 23, 0xFFF2EEE6, false);
            i++;
        }
        g.drawString(font, Component.translatable("screen.cosmocraft.quest.done", data.quests.done().size()), x + 4, top + 184, 0xFF9AA6BD, false);
    }

    // ---------------- settings ----------------

    private void initSettings() {
        int x = left + 112, y = top + 36, w = W - 124;
        addRenderableWidget(Button.builder(settingText("particleQuality", Component.translatable("screen.cosmocraft.quality." + com.cosmocraft.core.ClientConfig.PARTICLE_QUALITY.get().name().toLowerCase())), b -> {
            var values = com.cosmocraft.core.ClientConfig.ParticleQuality.values();
            com.cosmocraft.core.ClientConfig.PARTICLE_QUALITY.set(values[(com.cosmocraft.core.ClientConfig.PARTICLE_QUALITY.get().ordinal() + 1) % values.length]);
            saveSettings();
        }).bounds(x, y, w, 17).build());
        toggle(x, y + 19, w / 2 - 2, "screenShake", com.cosmocraft.core.ClientConfig.SCREEN_SHAKE);
        toggle(x + w / 2 + 2, y + 19, w / 2 - 2, "screenFlash", com.cosmocraft.core.ClientConfig.SCREEN_FLASH);
        toggle(x, y + 38, w, "showUltimateTitle", com.cosmocraft.core.ClientConfig.SHOW_ULTIMATE_TITLE);
        toggle(x, y + 57, w, "reduceOtherPlayersEffects", com.cosmocraft.core.ClientConfig.REDUCE_OTHERS_EFFECTS);
        toggle(x, y + 76, w, "hideVanillaHealth", com.cosmocraft.core.ClientConfig.HIDE_VANILLA_HEALTH);
        toggle(x, y + 95, w, "doubleTapSneakDash", com.cosmocraft.core.ClientConfig.DOUBLE_TAP_SNEAK_DASH);
        toggle(x, y + 114, w, "markerEdgeArrow", com.cosmocraft.core.ClientConfig.MARKER_EDGE_ARROW);
        toggle(x, y + 133, w, "showMobHealth", com.cosmocraft.core.ClientConfig.SHOW_MOB_HEALTH);
    }

    private Component settingText(String key, Component value) {
        return Component.translatable("cosmocraft.configuration." + key).append(": ").append(value);
    }

    private void toggle(int x, int y, int w, String key, net.neoforged.neoforge.common.ModConfigSpec.BooleanValue value) {
        addRenderableWidget(Button.builder(settingText(key, Component.translatable(value.get() ? "options.on" : "options.off")), b -> {
            value.set(!value.get());
            saveSettings();
        }).bounds(x, y, w, 17).build());
    }

    private void saveSettings() {
        com.cosmocraft.core.ClientConfig.SPEC.save();
        rebuildWidgets();
    }

    private void renderSettings(GuiGraphics g) {}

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
