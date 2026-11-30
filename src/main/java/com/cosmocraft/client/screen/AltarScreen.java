package com.cosmocraft.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.client.ClientData;
import com.cosmocraft.network.Payloads;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Dungeon altar: choose the mode (Normal, Hard, Nightmare), see the recommended level, the group that will
 * enter with you (players near the altar, up to 4) and whether you have the key.
 */
public class AltarScreen extends Screen {
    private static final int W = 340, H = 196;
    private static final String[] MODES = {"normal", "hard", "nightmare"};
    private static final String[] HOUSES = {"aries", "taurus", "gemini"};
    private static final int[] COLORS = {0xFF7CFF9A, 0xFFFFC83D, 0xFFFF4A5A};
    private final Payloads.OpenAltar info;
    private final List<String> party = new ArrayList<>();
    private int left, top;
    private final String dungeon;
    /** 12 Houses: House where the climb continues (0 = Aries), and whether this time it is the whole climb. */
    private int resume = 0;
    private boolean fullClimb = false;

    public AltarScreen(Payloads.OpenAltar info) {
        super(Component.translatable("dungeon.cosmocraft." + info.party().split("\n")[0].split("@")[0]));
        this.info = info;
        String[] lines = info.party().split("\n");
        String[] head = lines[0].split("@");
        this.dungeon = head[0];
        if (head.length > 1) {
            try {
                resume = Integer.parseInt(head[1]);
            } catch (NumberFormatException ignored) {
                resume = 0;
            }
        }
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                party.add(lines[i]);
            }
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        for (int i = 0; i < 3; i++) {
            int mode = i;
            boolean open = i <= info.unlocked();
            Button b = Button.builder(Component.translatable("screen.cosmocraft.altar.enter"), btn -> {
                PacketDistributor.sendToServer(new Payloads.EnterDungeon(mode + (fullClimb ? 10 : 0)));
                onClose();
            }).bounds(left + W - 84, top + 46 + i * 34, 70, 20).build();
            b.active = open && info.hasKey();
            if (!open) {
                b.setTooltip(Tooltip.create(Component.translatable("screen.cosmocraft.altar.locked", Component.translatable("dungeon.cosmocraft.mode." + MODES[i - 1]))));
            } else if (!info.hasKey()) {
                b.setTooltip(Tooltip.create(Component.translatable("message.cosmocraft.altar_need_key")));
            }
            addRenderableWidget(b);
        }
        if (resume > 0) {
            // continue from the House where the climb stopped, or climb it whole for grade S and more Gold cloths
            Button climb = Button.builder(climbLabel(), btn -> {
                fullClimb = !fullClimb;
                btn.setMessage(climbLabel());
            }).bounds(left + W - 164, top + 144, 150, 18).build();
            climb.setTooltip(Tooltip.create(Component.translatable("screen.cosmocraft.altar.full_climb.tip")));
            addRenderableWidget(climb);
        }
    }

    private Component climbLabel() {
        return fullClimb ? Component.translatable("screen.cosmocraft.altar.full_climb.on")
                : Component.translatable("screen.cosmocraft.altar.full_climb.off", Component.translatable("house.cosmocraft." + HOUSES[Math.min(resume, 2)]));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);
        GuiDraw.framedPanel(g, left, top, W, H);
        g.drawCenteredString(font, title, width / 2, top + 12, 0xFFFFD54A);
        g.drawCenteredString(font, Component.translatable("screen.cosmocraft.altar.subtitle"), width / 2, top + 26, 0xFF9AA6BD);
        int level = ClientData.get().level();
        for (int i = 0; i < 3; i++) {
            int y = top + 42 + i * 34;
            boolean open = i <= info.unlocked();
            g.fill(left + 10, y, left + W - 10, y + 28, open ? 0x30FFFFFF : 0x18000000);
            g.drawString(font, Component.translatable("dungeon.cosmocraft.mode." + MODES[i]), left + 16, y + 4, open ? COLORS[i] : 0xFF777777, false);
            int rec = info.recommended()[i];
            int color = level >= rec ? 0xFF9AE6A0 : 0xFFFF8A80;
            g.drawString(font, Component.translatable("screen.cosmocraft.altar.recommended", rec), left + 16, y + 16, open ? color : 0xFF666666, false);
            g.drawString(font, Component.translatable("screen.cosmocraft.altar.reward." + MODES[i]), left + 90, y + 4, open ? 0xFFCCCCCC : 0xFF666666, false);
        }
        int py = top + 148;
        g.drawString(font, Component.translatable("screen.cosmocraft.altar.party", party.size()), left + 14, py, 0xFFFFD54A, false);
        g.drawString(font, Component.literal(String.join(", ", party)), left + 14, py + 12, 0xFFE0E0E8, false);
        g.drawString(font, Component.translatable((info.hasKey() ? "screen.cosmocraft.altar.key_ok" : "screen.cosmocraft.altar.key_missing") + (dungeon.equals("silver_ruins") || dungeon.equals("twelve_houses") ? "." + dungeon : "")),
                left + 14, py + 28, info.hasKey() ? 0xFF9AE6A0 : 0xFFFF8A80, false);
        for (var r : renderables) {
            r.render(g, mouseX, mouseY, partial);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
