package com.cosmocraft.client.screen;

import java.util.List;

import com.cosmocraft.client.ClientData;
import com.cosmocraft.network.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Map of the Athena statues (DESIGN: "Mapa das estátuas de fast travel"): activated statues can be clicked
 * to travel, the destination of the tracked quest is shown, each statue shows its distance to it and the
 * nearest one is highlighted. Statues not activated yet are dim.
 */
public class TravelMapScreen extends Screen {
    private static final int W = 360;
    private static final int H = 220;
    private final String fromStatue;
    private int left, top;
    private int mapX, mapY, mapW, mapH;
    private double minX, minZ, scale;
    private ClientData.StatueView hovered;

    public TravelMapScreen(String fromStatue) {
        super(Component.translatable("screen.cosmocraft.map"));
        this.fromStatue = fromStatue;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        mapX = left + 12;
        mapY = top + 26;
        mapW = W - 24;
        mapH = H - 52;
        computeBounds();
    }

    private void computeBounds() {
        List<ClientData.StatueView> statues = ClientData.statues();
        double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        java.util.List<BlockPos> points = new java.util.ArrayList<>();
        statues.forEach(s -> points.add(s.pos()));
        if (ClientData.marker() != null) {
            points.add(ClientData.marker());
        }
        if (minecraft != null && minecraft.player != null) {
            points.add(minecraft.player.blockPosition());
        }
        for (BlockPos p : points) {
            x0 = Math.min(x0, p.getX());
            z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX());
            z1 = Math.max(z1, p.getZ());
        }
        if (points.isEmpty()) {
            x0 = z0 = 0;
            x1 = z1 = 1;
        }
        double spanX = Math.max(64, x1 - x0), spanZ = Math.max(64, z1 - z0);
        scale = Math.min((mapW - 40) / spanX, (mapH - 40) / spanZ);
        minX = (x0 + x1) / 2 - (mapW / 2.0) / scale;
        minZ = (z0 + z1) / 2 - (mapH / 2.0) / scale;
    }

    private int sx(double x) {
        return mapX + (int) Math.round((x - minX) * scale);
    }

    private int sz(double z) {
        return mapY + (int) Math.round((z - minZ) * scale);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, 0xA0000000);
        GuiDraw.framedPanel(g, left, top, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        long time = minecraft.level != null ? minecraft.level.getGameTime() : 0;
        g.drawCenteredString(font, title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), left + W / 2, top + 12, 0xFFFFFFFF);

        // parchment-like map area
        g.fillGradient(mapX, mapY, mapX + mapW, mapY + mapH, 0xFFE9DDBF, 0xFFD6C59B);
        GuiDraw.outline(g, mapX, mapY, mapW, mapH, GuiDraw.GOLD_DARK);
        // light grid
        for (int i = 1; i < 6; i++) {
            g.fill(mapX + mapW * i / 6, mapY, mapX + mapW * i / 6 + 1, mapY + mapH, 0x20000000);
            g.fill(mapX, mapY + mapH * i / 6, mapX + mapW, mapY + mapH * i / 6 + 1, 0x20000000);
        }

        BlockPos marker = ClientData.marker();
        ClientData.StatueView nearest = null;
        double best = Double.MAX_VALUE;
        if (marker != null) {
            for (ClientData.StatueView s : ClientData.statues()) {
                double d = Math.sqrt(s.pos().distSqr(marker));
                if (s.active() && d < best) {
                    best = d;
                    nearest = s;
                }
            }
        }

        // quest destination
        if (marker != null) {
            int mx = sx(marker.getX()), mz = sz(marker.getZ());
            float pulse = (float) (0.6 + 0.4 * Math.sin(time * 0.25));
            diamond(g, mx, mz, 6, ((int) (255 * pulse) << 24) | 0xE8B020);
            g.drawCenteredString(font, Component.translatable("screen.cosmocraft.map.quest"), mx, mz + 8, 0xFF7A4A00);
        }
        // player
        if (minecraft.player != null) {
            int px = sx(minecraft.player.getX()), pz = sz(minecraft.player.getZ());
            g.fill(px - 2, pz - 2, px + 3, pz + 3, 0xFF2050C0);
            g.fill(px - 1, pz - 1, px + 2, pz + 2, 0xFFFFFFFF);
        }
        // statues
        hovered = null;
        for (ClientData.StatueView s : ClientData.statues()) {
            int x = sx(s.pos().getX()), z = sz(s.pos().getZ());
            boolean isNearest = s == nearest;
            boolean hover = s.active() && Math.abs(mouseX - x) <= 7 && Math.abs(mouseY - z) <= 9;
            if (hover) {
                hovered = s;
            }
            int color = !s.active() ? 0xFF9A9080 : isNearest ? 0xFFE8A000 : hover ? 0xFFFFFFFF : 0xFF4A6FA0;
            statueIcon(g, x, z, color, s.id().equals(fromStatue));
            Component name = Component.translatable(s.name());
            int textColor = s.active() ? 0xFF2A2010 : 0xFF8A8070;
            g.drawCenteredString(font, name, x, z - 18, textColor);
            if (marker != null && s.active()) {
                int meters = (int) Math.sqrt(s.pos().distSqr(marker));
                g.drawCenteredString(font, Component.literal(meters + "m"), x, z + 10, isNearest ? 0xFFB06000 : 0xFF5A5040);
            }
        }

        // footer
        var data = ClientData.get();
        long now = minecraft.level != null ? minecraft.level.getGameTime() : 0;
        Component footer;
        if (data.travelCooldownEnd() > now) {
            footer = Component.translatable("screen.cosmocraft.map.cooldown", (data.travelCooldownEnd() - now + 19) / 20);
        } else if (hovered != null) {
            footer = Component.translatable("screen.cosmocraft.map.travel_to", Component.translatable(hovered.name()));
        } else {
            footer = Component.translatable("screen.cosmocraft.map.hint");
        }
        g.drawCenteredString(font, footer, left + W / 2, top + H - 20, 0xFFFFE066);
    }

    private static void diamond(GuiGraphics g, int x, int y, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int w = r - Math.abs(i);
            g.fill(x - w, y + i, x + w + 1, y + i + 1, color);
        }
    }

    private static void statueIcon(GuiGraphics g, int x, int y, int color, boolean current) {
        g.fill(x - 4, y + 3, x + 5, y + 6, 0xFF5A5040); // base
        g.fill(x - 2, y - 6, x + 3, y + 3, color);     // body
        g.fill(x - 1, y - 9, x + 2, y - 6, color);     // head
        g.fill(x + 3, y - 8, x + 4, y + 3, 0xFF8A7A50); // spear
        if (current) {
            GuiDraw.outline(g, x - 6, y - 11, 13, 19, 0xFF2050C0);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hovered != null) {
            PacketDistributor.sendToServer(new Payloads.Travel(hovered.id()));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.5f));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
