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
    private static final int W = 420;
    private static final int H = 290;
    private static final net.minecraft.resources.ResourceLocation MAP = com.cosmocraft.Cosmocraft.id("textures/gui/map_parchment.png");
    private static final net.minecraft.resources.ResourceLocation ICON = com.cosmocraft.Cosmocraft.id("textures/gui/statue_icon.png");
    private ClientData.StatueView hoveredAny;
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
        mapH = H - 50;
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
        // keep the points on the land of the drawing (the sea is on the right side)
        scale = Math.min((mapW * 0.55) / spanX, (mapH * 0.6) / spanZ);
        minX = (x0 + x1) / 2 - (mapW * 0.4) / scale;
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
        g.drawCenteredString(font, title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), left + W / 2, top + 11, 0xFFFFFFFF);

        // the illustrated map on parchment
        g.blit(MAP, mapX, mapY, mapW, mapH, 0, 0, 768, 512, 768, 512);
        GuiDraw.outline(g, mapX - 1, mapY - 1, mapW + 2, mapH + 2, GuiDraw.GOLD_DARK);
        g.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);

        List<ClientData.StatueView> statues = ClientData.statues();
        BlockPos marker = ClientData.marker();
        ClientData.StatueView nearest = null;
        double best = Double.MAX_VALUE;
        if (marker != null) {
            for (ClientData.StatueView st : statues) {
                double d = Math.sqrt(st.pos().distSqr(marker));
                if (st.active() && d < best) {
                    best = d;
                    nearest = st;
                }
            }
        }
        // roads: every statue is linked to its nearest neighbour with a dotted ink line
        for (ClientData.StatueView a : statues) {
            ClientData.StatueView b = null;
            double bd = Double.MAX_VALUE;
            for (ClientData.StatueView c : statues) {
                if (c != a && c.pos().distSqr(a.pos()) < bd) {
                    bd = c.pos().distSqr(a.pos());
                    b = c;
                }
            }
            if (b != null) {
                dotted(g, sx(a.pos().getX()), sz(a.pos().getZ()), sx(b.pos().getX()), sz(b.pos().getZ()), 0xC05A3A18);
            }
        }
        // quest destination: a pulsing golden star
        if (marker != null) {
            int mx = sx(marker.getX()), mz = sz(marker.getZ());
            float pulse = (float) (0.65 + 0.35 * Math.sin(time * 0.25));
            diamond(g, mx, mz, (int) (7 + 2 * pulse), ((int) (120 * pulse) << 24) | 0xFFD54A);
            diamond(g, mx, mz, 5, 0xFFE8A000);
            diamond(g, mx, mz, 2, 0xFFFFF6C0);
            label(g, Component.translatable("screen.cosmocraft.map.quest"), mx, mz + 10, 0xFFFFE066);
        }
        // statues
        hovered = null;
        hoveredAny = null;
        java.util.List<int[]> taken = new java.util.ArrayList<>();
        for (ClientData.StatueView st : statues) {
            int x = sx(st.pos().getX()), z = sz(st.pos().getZ());
            boolean hover = Math.abs(mouseX - x) <= 10 && mouseY >= z - 22 && mouseY <= z + 2;
            if (hover) {
                hoveredAny = st;
                if (st.active()) {
                    hovered = st;
                }
            }
            if (st.id().equals(fromStatue) || hover) {
                float glow = (float) (0.5 + 0.5 * Math.sin(time * 0.2));
                g.fill(x - 11, z - 23, x + 11, z + 2, ((int) (60 + 60 * glow) << 24) | 0xFFF2B0);
            }
            if (!st.active()) {
                com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.3f, 0.3f, 0.32f, 0.9f);
            } else if (st == nearest) {
                com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.15f, 1.0f, 0.7f, 1f);
            }
            g.blit(ICON, x - 10, z - 22, 20, 22, 6, 4, 52, 58, 64, 64);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            Component name = st.active() ? Component.translatable(st.name()) : Component.literal("?");
            int w = font.width(name) / 2 + 3;
            int ly = z - 32;
            for (int tries = 0; tries < 4 && overlaps(taken, x - w, ly, x + w, ly + 10); tries++) {
                ly = tries == 0 ? z + 4 : ly + 11;
            }
            taken.add(new int[] {x - w, ly, x + w, ly + 10});
            label(g, name, x, ly, !st.active() ? 0xFFCCCCCC : st == nearest ? 0xFFFFE066 : 0xFFFFFFFF);
        }
        // player: an arrow pointing where they look
        if (minecraft.player != null) {
            int px = sx(minecraft.player.getX()), pz = sz(minecraft.player.getZ());
            g.pose().pushPose();
            g.pose().translate(px, pz, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(minecraft.player.getYRot() + 180));
            for (int i = 0; i < 7; i++) {
                g.fill(-i / 2 - 1, -4 + i, i / 2 + 2, -3 + i, i == 0 ? 0xFFFFFFFF : 0xFF2050C0);
            }
            g.pose().popPose();
        }
        g.disableScissor();

        // card of the statue under the mouse
        if (hoveredAny != null) {
            var data = ClientData.get();
            long now = minecraft.level != null ? minecraft.level.getGameTime() : 0;
            List<Component> lines = new java.util.ArrayList<>();
            lines.add(hoveredAny.active() ? Component.translatable(hoveredAny.name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    : Component.translatable("screen.cosmocraft.map.unknown").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
            if (minecraft.player != null) {
                lines.add(Component.translatable("screen.cosmocraft.map.distance", (int) Math.sqrt(hoveredAny.pos().distToCenterSqr(minecraft.player.position()))).withStyle(ChatFormatting.GRAY));
            }
            if (!hoveredAny.active()) {
                lines.add(Component.translatable("screen.cosmocraft.map.locked").withStyle(ChatFormatting.RED));
            } else if (data.travelCooldownEnd() > now) {
                lines.add(Component.translatable("screen.cosmocraft.map.cooldown", (data.travelCooldownEnd() - now + 19) / 20).withStyle(ChatFormatting.RED));
            } else {
                lines.add(Component.translatable("screen.cosmocraft.map.click").withStyle(ChatFormatting.GREEN));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
        g.drawCenteredString(font, Component.translatable("screen.cosmocraft.map.hint2"), left + W / 2, top + H - 16, 0xFFFFE066);
    }

    private static boolean overlaps(java.util.List<int[]> taken, int x0, int y0, int x1, int y1) {
        for (int[] r : taken) {
            if (x0 < r[2] && x1 > r[0] && y0 < r[3] && y1 > r[1]) {
                return true;
            }
        }
        return false;
    }

    /** Text with a dark outline, readable on the drawing. */
    private void label(GuiGraphics g, Component text, int x, int y, int color) {
        int w = font.width(text);
        g.fill(x - w / 2 - 2, y - 1, x + w / 2 + 2, y + 9, 0x90201408);
        g.drawCenteredString(font, text, x, y, color);
    }

    private static void dotted(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        double len = Math.hypot(x2 - x1, y2 - y1);
        for (double d = 0; d < len; d += 5) {
            int x = (int) (x1 + (x2 - x1) * d / len), y = (int) (y1 + (y2 - y1) * d / len);
            g.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    private static void diamond(GuiGraphics g, int x, int y, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int w = r - Math.abs(i);
            g.fill(x - w, y + i, x + w + 1, y + i + 1, color);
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
