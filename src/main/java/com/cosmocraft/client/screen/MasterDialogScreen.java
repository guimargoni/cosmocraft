package com.cosmocraft.client.screen;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.ClientData;
import com.cosmocraft.client.Hud;
import com.cosmocraft.network.Payloads;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** Dialog with the Grand Master: NPC portrait, typed text and simple answers (DESIGN: "Diálogos"). */
public class MasterDialogScreen extends Screen {
    private static final ResourceLocation PORTRAIT = Cosmocraft.id("textures/gui/master_portrait.png");
    private final int masterId;
    private final boolean hasArmor;
    private int ticks = 0;
    private Component text;

    public MasterDialogScreen(int masterId, boolean hasArmor) {
        super(Component.translatable("entity.cosmocraft.grand_master"));
        this.masterId = masterId;
        this.hasArmor = hasArmor;
    }

    @Override
    protected void init() {
        int boxW = Math.min(420, width - 20);
        int x = (width - boxW) / 2;
        int y = height - 100;
        if (hasArmor) {
            var armor = ClientData.get().armor();
            text = Component.translatable("dialog.cosmocraft.master.awakened", armor != null ? armor.displayName() : Component.literal("?"));
            addRenderableWidget(Button.builder(Component.translatable("dialog.cosmocraft.master.bye"), b -> onClose())
                    .bounds(x + boxW - 130, y + 66, 120, 18).build());
        } else {
            text = Component.translatable("dialog.cosmocraft.master.intro");
            addRenderableWidget(Button.builder(Component.translatable("dialog.cosmocraft.master.yes"), b -> {
                PacketDistributor.sendToServer(new Payloads.Awaken(masterId));
                onClose();
            }).bounds(x + boxW - 260, y + 66, 150, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("dialog.cosmocraft.master.no"), b -> onClose())
                    .bounds(x + boxW - 104, y + 66, 94, 18).build());
        }
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fillGradient(0, height / 2, width, height, 0x00000000, 0xC0000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int boxW = Math.min(420, width - 20);
        int x = (width - boxW) / 2;
        int y = height - 100;
        GuiDraw.framedPanel(g, x, y, boxW, 90);
        // portrait
        int ps = 64;
        int px = x + 10, py = y + 13;
        g.fillGradient(px, py, px + ps, py + ps, 0xFF1A1030, 0xFF3A2450);
        if (Hud.textureExists(PORTRAIT)) {
            g.blit(PORTRAIT, px, py, ps, ps, 0, 0, 256, 256, 256, 256);
        } else {
            // simple hooded silhouette with the golden helmet
            g.fill(px + 16, py + 22, px + 48, py + ps, 0xFF1B2340);
            g.fill(px + 20, py + 10, px + 44, py + 34, 0xFFE8C766);
            g.fill(px + 24, py + 18, px + 40, py + 30, 0xFF2A2A3A);
            g.fill(px + 28, py + 4, px + 36, py + 12, 0xFFE8C766);
        }
        GuiDraw.outline(g, px - 1, py - 1, ps + 2, ps + 2, GuiDraw.GOLD);
        g.drawString(font, Component.translatable("entity.cosmocraft.grand_master"), px + ps + 10, y + 12, 0xFFFFE066, true);

        // typewriter text
        String full = text.getString();
        int shown = Math.min(full.length(), (int) ((ticks + partial) * 1.6f));
        Component part = Component.literal(full.substring(0, shown));
        int ty = y + 26;
        for (FormattedCharSequence line : font.split(part, boxW - ps - 34)) {
            g.drawString(font, line, px + ps + 10, ty, 0xFFF2EEE6, false);
            ty += 10;
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (ticks < text.getString().length() / 1.6f) {
            ticks = 10000; // skip typing
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
