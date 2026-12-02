package com.cosmocraft.client.screen;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.Hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** Generic NPC dialog box: portrait, name, typed line and a close button (DESIGN: "Diálogos"). */
public class NpcDialogScreen extends Screen {
    private final String npc;
    private final Component text;
    private final ResourceLocation portrait;
    private int ticks = 0;

    public NpcDialogScreen(String npc, String textKey) {
        super(Component.translatable("npc.cosmocraft." + npc));
        this.npc = npc;
        this.text = Component.translatable(textKey);
        this.portrait = Cosmocraft.id("textures/gui/" + (npc.equals("villager_guard") || npc.equals("villager_sentry") ? "guide" : npc) + "_portrait.png");
    }

    @Override
    protected void init() {
        int boxW = Math.min(420, width - 20);
        int x = (width - boxW) / 2;
        int y = height - 100;
        addRenderableWidget(Button.builder(Component.translatable("dialog.cosmocraft.ok"), b -> onClose())
                .bounds(x + boxW - 110, y + 66, 100, 18).build());
        com.cosmocraft.economy.ShopCatalog.Category wares = switch (npc) {
            case "villager_baker", "villager_fishmonger" -> com.cosmocraft.economy.ShopCatalog.Category.FOOD;
            case "villager_smith" -> com.cosmocraft.economy.ShopCatalog.Category.MATERIALS;
            case "villager_priestess" -> com.cosmocraft.economy.ShopCatalog.Category.CONSUMABLES;
            default -> null;
        };
        // the people of the hub: one button each for what they do
        Button.OnPress hub = switch (npc) {
            case "villager_hub_oracle" -> b -> {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.cosmocraft.network.Payloads.HubAction("reroll"));
                onClose();
            };
            case "villager_hub_forgemaster" -> b -> minecraft.setScreen(new CraftScreen());
            case "villager_hub_merchant" -> b -> minecraft.setScreen(new ShopScreen());
            case "villager_hub_broker" -> b -> minecraft.setScreen(new MarketScreen());
            default -> null;
        };
        if (hub != null) {
            addRenderableWidget(Button.builder(Component.translatable("dialog.cosmocraft." + npc.substring("villager_hub_".length()) + ".button"), hub)
                    .bounds(x + boxW - 216, y + 66, 100, 18).build());
        }
        if (wares != null) {
            // the merchants of Rodorio open the Shop on what they sell
            addRenderableWidget(Button.builder(Component.translatable("dialog.cosmocraft.wares"), b -> minecraft.setScreen(new ShopScreen(wares)))
                    .bounds(x + boxW - 216, y + 66, 100, 18).build());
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
        int ps = 64, px = x + 10, py = y + 13;
        g.fillGradient(px, py, px + ps, py + ps, 0xFF1A1030, 0xFF3A2450);
        if (Hud.textureExists(portrait)) {
            g.blit(portrait, px, py, ps, ps, 0, 0, 256, 256, 256, 256);
        } else if (npc.startsWith("villager_") && Hud.textureExists(com.cosmocraft.client.render.VillagerRenderer.texture(npc.substring("villager_".length())))) {
            // no painted portrait: the face of the skin, big (face and the hat layer over it)
            ResourceLocation skin = com.cosmocraft.client.render.VillagerRenderer.texture(npc.substring("villager_".length()));
            g.blit(skin, px + 4, py + 4, ps - 8, ps - 8, 8, 8, 8, 8, 64, 64);
            g.blit(skin, px + 4, py + 4, ps - 8, ps - 8, 40, 8, 8, 8, 64, 64);
        } else {
            g.fill(px + 16, py + 22, px + 48, py + ps, 0xFF7A1E1E);
            g.fill(px + 20, py + 8, px + 44, py + 30, 0xFFC8B26A);
        }
        GuiDraw.outline(g, px - 1, py - 1, ps + 2, ps + 2, GuiDraw.GOLD);
        g.drawString(font, title, px + ps + 10, y + 12, 0xFFFFE066, true);
        String full = text.getString();
        int shown = Math.min(full.length(), (int) ((ticks + partial) * 1.8f));
        int ty = y + 26;
        for (FormattedCharSequence line : font.split(Component.literal(full.substring(0, shown)), boxW - ps - 34)) {
            g.drawString(font, line, px + ps + 10, ty, 0xFFF2EEE6, false);
            ty += 10;
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ticks = Math.max(ticks, 10000);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        // tells the server the player has read the line (the host starts the next fight only then)
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.cosmocraft.network.Payloads.DialogClosed(npc));
    }
}
