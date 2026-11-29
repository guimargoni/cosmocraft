package com.cosmocraft.client.screen;

import com.cosmocraft.network.Payloads;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** After dying inside a dungeon: keep trying, or give up and go home (the key used to enter is lost). */
public class DungeonDeathScreen extends Screen {
    public DungeonDeathScreen() {
        super(Component.translatable("screen.cosmocraft.dungeon_death.title"));
    }

    @Override
    protected void init() {
        int w = 220, x = (width - w) / 2, y = height / 2 + 4;
        addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.dungeon_death.stay"), b -> onClose())
                .bounds(x, y, w, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.dungeon_death.leave"), b -> {
            PacketDistributor.sendToServer(Payloads.DungeonGiveUp.INSTANCE);
            onClose();
        }).bounds(x, y + 26, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        int w = 280, x = (width - w) / 2, y = height / 2 - 70;
        GuiDraw.framedPanel(g, x, y, w, 132);
        g.drawCenteredString(font, title, width / 2, y + 14, 0xFFFFD54A);
        g.drawWordWrap(font, Component.translatable("screen.cosmocraft.dungeon_death.text"), x + 14, y + 32, w - 28, 0xFFE0E0E8);
        for (var r : renderables) {
            r.render(g, mouseX, mouseY, partial);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
