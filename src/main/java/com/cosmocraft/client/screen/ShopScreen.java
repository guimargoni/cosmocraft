package com.cosmocraft.client.screen;

import java.util.List;

import com.cosmocraft.client.ClientData;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.economy.ShopCatalog;
import com.cosmocraft.network.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Shop (key L, DESIGN: "Moeda e lojas"): categories, buy/sell 1, 8, 16, 32 or 64 at a time, sell all,
 * wallet always visible. Prices come from the server config.
 */
public class ShopScreen extends Screen {
    private static final int W = 380;
    private static final int H = 232;
    private static final int ROWS = 6;
    private static final int ROW = 28;
    private static final int[] QUANTITIES = {1, 8, 16, 32, 64};

    private static ShopCatalog.Category category = ShopCatalog.Category.FOOD;
    private static int quantity = 1;
    private int scroll = 0;
    private int left, top;

    public ShopScreen() {
        super(Component.translatable("screen.cosmocraft.shop"));
    }

    /** Opened by a merchant of Rodorio: starts on what they sell. */
    public ShopScreen(ShopCatalog.Category start) {
        this();
        category = start;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        ShopCatalog.Category[] categories = ShopCatalog.Category.values();
        for (int i = 0; i < categories.length; i++) {
            ShopCatalog.Category c = categories[i];
            Button b = Button.builder(Component.translatable("screen.cosmocraft.shop.category." + c.name().toLowerCase()), btn -> {
                category = c;
                scroll = 0;
                rebuildWidgets();
            }).bounds(left + 10, top + 40 + i * 24, 86, 20).build();
            b.active = c != category;
            addRenderableWidget(b);
        }
        for (int i = 0; i < QUANTITIES.length; i++) {
            int q = QUANTITIES[i];
            Button b = Button.builder(Component.literal("x" + q), btn -> {
                quantity = q;
                rebuildWidgets();
            }).bounds(left + 104 + i * 36, top + 28, 34, 16).build();
            b.active = q != quantity;
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.market"), b -> minecraft.setScreen(new MarketScreen()))
                .bounds(left + 10, top + H - 30, 86, 20).build());
        List<ShopCatalog.Entry> entries = ShopCatalog.of(category);
        for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
            ShopCatalog.Entry entry = entries.get(scroll + row);
            int y = top + 50 + row * ROW;
            int x = left + W - 152;
            if (Economy.buyPrice(entry) > 0) {
                addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.shop.buy"),
                        b -> PacketDistributor.sendToServer(new Payloads.ShopTrade(entry.item(), category.ordinal(), quantity, true)))
                        .bounds(x, y + 4, 46, 18).build());
            }
            if (Economy.sellPrice(entry) > 0) {
                addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.shop.sell"),
                        b -> PacketDistributor.sendToServer(new Payloads.ShopTrade(entry.item(), category.ordinal(), quantity, false)))
                        .bounds(x + 48, y + 4, 46, 18).build());
                addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.shop.sell_all"),
                        b -> PacketDistributor.sendToServer(new Payloads.ShopTrade(entry.item(), category.ordinal(), -1, false)))
                        .bounds(x + 96, y + 4, 46, 18).build());
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, ShopCatalog.of(category).size() - ROWS);
        int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
        if (next != scroll) {
            scroll = next;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, 0xA0000000);
        GuiDraw.framedPanel(g, left, top, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawString(font, title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), left + 12, top + 12, 0xFFFFFFFF, true);
        Component wallet = Component.translatable("screen.cosmocraft.wallet", ClientData.get().dracmas());
        g.drawString(font, wallet, left + W - 12 - font.width(wallet), top + 12, 0xFFFFE066, true);
        g.drawString(font, Component.translatable("screen.cosmocraft.shop.quantity"), left + 12, top + 30, 0xFF9AA6BD, false);

        List<ShopCatalog.Entry> entries = ShopCatalog.of(category);
        for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
            ShopCatalog.Entry entry = entries.get(scroll + row);
            Item item = entry.resolve();
            int y = top + 50 + row * ROW;
            g.fill(left + 102, y, left + W - 8, y + ROW - 2, row % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            if (item == null) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            g.renderItem(stack, left + 106, y + 5);
            g.drawString(font, stack.getHoverName(), left + 126, y + 3, 0xFFF2EEE6, false);
            int buy = Economy.buyPrice(entry), sell = Economy.sellPrice(entry);
            StringBuilder prices = new StringBuilder();
            if (buy > 0) {
                prices.append("▲ ").append(buy);
            }
            if (sell > 0) {
                prices.append(prices.length() > 0 ? "   " : "").append("▼ ").append(sell);
            }
            g.drawString(font, prices.toString(), left + 126, y + 14, 0xFFFFE066, false);
            int have = minecraft.player == null ? 0 : Economy.count(minecraft.player.getInventory(), item);
            String owned = "×" + have;
            g.drawString(font, owned, left + W - 156 - font.width(owned), y + 14, 0xFF9AA6BD, false);
        }
        if (entries.size() > ROWS) {
            g.drawCenteredString(font, Component.literal((scroll + 1) + "-" + Math.min(entries.size(), scroll + ROWS) + " / " + entries.size()),
                    left + 240, top + H - 18, 0xFF9AA6BD);
        }
        g.drawString(font, Component.translatable("screen.cosmocraft.shop.legend"), left + 12, top + H - 18, 0xFF9AA6BD, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (com.cosmocraft.client.KeyBindings.SHOP.matches(keyCode, scanCode)) {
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
