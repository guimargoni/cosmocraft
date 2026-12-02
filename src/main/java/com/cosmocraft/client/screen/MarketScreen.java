package com.cosmocraft.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.cosmocraft.client.ClientData;
import com.cosmocraft.economy.Market;
import com.cosmocraft.network.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The player Market (DESIGN: "Moeda e lojas"): Buy (every listing, search by name and filter by rarity), Sell
 * (pick an item of the inventory, quantity and price), My listings (cancel) and Mailbox (collect unsold items,
 * Dracmas of sales). The server keeps everything; this screen only shows the last copy it sent.
 */
public class MarketScreen extends Screen {
    private static final int W = 400;
    private static final int H = 240;
    private static final int ROWS = 6;
    private static final int ROW = 26;

    public enum Tab { BUY, SELL, MINE, MAIL }

    public record Entry(long id, ItemStack stack, long price, String seller, boolean own, long left) {}

    public record MailEntry(long id, ItemStack stack, long dracmas, String reason, String other) {}

    private static final List<Entry> LISTINGS = new ArrayList<>();
    private static final List<MailEntry> MAIL = new ArrayList<>();
    private static double fee = 0.05;
    private static int maxListings = 10;

    private static Tab tab = Tab.BUY;
    private static String search = "";
    /** -1 = every rarity. */
    private static int rarity = -1;
    private int scroll = 0;
    private int selectedSlot = -1;
    private int left, top;
    private EditBox searchBox, countBox, priceBox;

    public MarketScreen() {
        super(Component.translatable("screen.cosmocraft.market"));
        PacketDistributor.sendToServer(Payloads.MarketQuery.INSTANCE);
    }

    /** The server sent the Market: keep it and redraw the screen if it is open. */
    public static void receive(CompoundTag root) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        var provider = mc.level.registryAccess();
        LISTINGS.clear();
        for (Tag raw : root.getList("listings", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            ItemStack stack = ItemStack.parseOptional(provider, t.getCompound("stack"));
            LISTINGS.add(new Entry(t.getLong("id"), stack, t.getLong("price"), t.getString("seller"), t.getBoolean("own"), t.getLong("left")));
        }
        MAIL.clear();
        for (Tag raw : root.getList("mail", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            ItemStack stack = t.contains("stack") ? ItemStack.parseOptional(provider, t.getCompound("stack")) : ItemStack.EMPTY;
            MAIL.add(new MailEntry(t.getLong("id"), stack, t.getLong("dracmas"), t.getString("reason"), t.getString("other")));
        }
        fee = root.getDouble("fee");
        maxListings = root.getInt("maxListings");
        if (mc.screen instanceof MarketScreen screen) {
            screen.rebuildWidgets();
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            Component label = Component.translatable("screen.cosmocraft.market.tab." + t.name().toLowerCase());
            if (t == Tab.MAIL && !MAIL.isEmpty()) {
                label = label.copy().append(" (" + MAIL.size() + ")");
            }
            Button b = Button.builder(label, btn -> {
                tab = t;
                scroll = 0;
                rebuildWidgets();
            }).bounds(left + 10 + i * 80, top + 26, 78, 18).build();
            b.active = t != tab;
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.market.to_shop"), b -> minecraft.setScreen(new ShopScreen()))
                .bounds(left + W - 70, top + 26, 60, 18).build());
        switch (tab) {
            case BUY -> initBuy();
            case SELL -> initSell();
            case MINE -> initMine();
            case MAIL -> initMail();
        }
    }

    /** Switches tab (also used by the visual autotest); on Sell, the first item of the bag is picked. */
    public void openTab(Tab next) {
        tab = next;
        scroll = 0;
        if (next == Tab.SELL && minecraft.player != null) {
            for (int slot = 0; slot < 36 && selectedSlot < 0; slot++) {
                if (Market.sellable(minecraft.player.getInventory().items.get(slot))) {
                    selectedSlot = slot;
                }
            }
        }
        rebuildWidgets();
    }

    private List<Entry> visible() {
        String q = search.toLowerCase(Locale.ROOT).trim();
        List<Entry> out = new ArrayList<>();
        for (Entry e : LISTINGS) {
            if (tab == Tab.MINE) {
                if (e.own()) {
                    out.add(e);
                }
                continue;
            }
            if (rarity >= 0 && e.stack().getRarity().ordinal() != rarity) {
                continue;
            }
            if (!q.isEmpty() && !e.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            out.add(e);
        }
        return out;
    }

    private void initBuy() {
        searchBox = new EditBox(font, left + 10, top + 50, 120, 16, Component.translatable("screen.cosmocraft.market.search"));
        searchBox.setHint(Component.translatable("screen.cosmocraft.market.search").withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setValue(search);
        searchBox.setResponder(text -> {
            if (!text.equals(search)) {
                search = text;
                scroll = 0;
                rebuildWidgets();
                setFocused(searchBox);
            }
        });
        addRenderableWidget(searchBox);
        Rarity[] rarities = Rarity.values();
        for (int i = -1; i < rarities.length; i++) {
            int r = i;
            Component label = r < 0 ? Component.translatable("screen.cosmocraft.market.all")
                    : Component.translatable("screen.cosmocraft.market.rarity." + rarities[r].name().toLowerCase(Locale.ROOT)).withStyle(rarities[r].color());
            Button b = Button.builder(label, btn -> {
                rarity = r;
                scroll = 0;
                rebuildWidgets();
            }).bounds(left + 136 + (i + 1) * 51, top + 49, 50, 18).build();
            b.active = r != rarity;
            addRenderableWidget(b);
        }
        List<Entry> entries = visible();
        long wallet = ClientData.get().dracmas();
        for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
            Entry e = entries.get(scroll + row);
            Button b = Button.builder(Component.translatable(e.own() ? "screen.cosmocraft.market.yours" : "screen.cosmocraft.shop.buy"),
                    btn -> PacketDistributor.sendToServer(new Payloads.MarketAction(Market.BUY, e.id(), 0, 0, 0)))
                    .bounds(left + W - 66, top + 74 + row * ROW + 3, 56, 18).build();
            b.active = !e.own() && wallet >= e.price();
            addRenderableWidget(b);
        }
    }

    private void initMine() {
        List<Entry> entries = visible();
        for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
            Entry e = entries.get(scroll + row);
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.market.cancel"),
                    btn -> PacketDistributor.sendToServer(new Payloads.MarketAction(Market.CANCEL, e.id(), 0, 0, 0)))
                    .bounds(left + W - 66, top + 54 + row * ROW + 3, 56, 18).build());
        }
    }

    private void initMail() {
        for (int row = 0; row < ROWS && scroll + row < MAIL.size(); row++) {
            MailEntry m = MAIL.get(scroll + row);
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.market.collect"),
                    btn -> PacketDistributor.sendToServer(new Payloads.MarketAction(Market.COLLECT, m.id(), 0, 0, 0)))
                    .bounds(left + W - 66, top + 54 + row * ROW + 3, 56, 18).build());
        }
        if (!MAIL.isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("screen.cosmocraft.market.collect_all"),
                    btn -> PacketDistributor.sendToServer(new Payloads.MarketAction(Market.COLLECT_ALL, 0, 0, 0, 0)))
                    .bounds(left + W - 106, top + H - 26, 96, 18).build());
        }
    }

    private void initSell() {
        int px = left + 214;
        countBox = new EditBox(font, px + 70, top + 112, 50, 16, Component.translatable("screen.cosmocraft.market.count"));
        priceBox = new EditBox(font, px + 70, top + 134, 90, 16, Component.translatable("screen.cosmocraft.market.price"));
        countBox.setFilter(s -> s.matches("\\d{0,3}"));
        priceBox.setFilter(s -> s.matches("\\d{0,10}"));
        ItemStack selected = selected();
        if (!selected.isEmpty()) {
            countBox.setValue(String.valueOf(selected.getCount()));
        }
        addRenderableWidget(countBox);
        addRenderableWidget(priceBox);
        Button list = Button.builder(Component.translatable("screen.cosmocraft.market.list"), b -> {
            ItemStack s = selected();
            long price = parse(priceBox.getValue());
            int count = (int) Math.max(1, Math.min(s.getCount(), parse(countBox.getValue())));
            if (!s.isEmpty() && price > 0) {
                PacketDistributor.sendToServer(new Payloads.MarketAction(Market.LIST, 0, selectedSlot, count, price));
                selectedSlot = -1;
                priceBox.setValue("");
            }
        }).bounds(px + 40, top + 180, 110, 20).build();
        list.active = !selected.isEmpty() && Market.sellable(selected);
        addRenderableWidget(list);
    }

    private static long parse(String text) {
        try {
            return text.isEmpty() ? 0 : Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private ItemStack selected() {
        if (minecraft == null || minecraft.player == null || selectedSlot < 0) {
            return ItemStack.EMPTY;
        }
        return minecraft.player.getInventory().items.get(selectedSlot);
    }

    /** Position of an inventory slot in the Sell grid: the 27 slots of the bag, then the hotbar below. */
    private int[] slotPos(int slot) {
        int index = slot < 9 ? 27 + slot : slot - 9;
        return new int[] {left + 14 + (index % 9) * 20, top + 56 + (index / 9) * 20 + (index >= 27 ? 4 : 0)};
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (tab == Tab.SELL && minecraft.player != null) {
            for (int slot = 0; slot < 36; slot++) {
                int[] p = slotPos(slot);
                if (mouseX >= p[0] && mouseX < p[0] + 18 && mouseY >= p[1] && mouseY < p[1] + 18) {
                    if (!minecraft.player.getInventory().items.get(slot).isEmpty()) {
                        selectedSlot = slot;
                        rebuildWidgets();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int size = tab == Tab.MAIL ? MAIL.size() : tab == Tab.SELL ? 0 : visible().size();
        int max = Math.max(0, size - ROWS);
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
        ItemStack hovered = ItemStack.EMPTY;
        switch (tab) {
            case BUY, MINE -> {
                List<Entry> entries = visible();
                int y0 = tab == Tab.BUY ? top + 74 : top + 54;
                for (int row = 0; row < ROWS && scroll + row < entries.size(); row++) {
                    Entry e = entries.get(scroll + row);
                    int y = y0 + row * ROW;
                    g.fill(left + 8, y, left + W - 8, y + ROW - 2, row % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
                    g.renderItem(e.stack(), left + 12, y + 4);
                    g.renderItemDecorations(font, e.stack(), left + 12, y + 4);
                    g.drawString(font, e.stack().getHoverName().copy().withStyle(e.stack().getRarity().color()), left + 34, y + 3, 0xFFF2EEE6, false);
                    Component sub = tab == Tab.BUY ? Component.translatable("screen.cosmocraft.market.by", e.seller())
                            : Component.translatable("screen.cosmocraft.market.left", Math.max(1, e.left() / 3600_000L));
                    g.drawString(font, sub, left + 34, y + 13, 0xFF9AA6BD, false);
                    String price = "◆ " + e.price();
                    g.drawString(font, price, left + W - 74 - font.width(price), y + 8, 0xFFFFE066, false);
                    if (mouseX >= left + 12 && mouseX < left + 28 && mouseY >= y + 4 && mouseY < y + 20) {
                        hovered = e.stack();
                    }
                }
                if (entries.isEmpty()) {
                    g.drawCenteredString(font, Component.translatable(tab == Tab.BUY ? "screen.cosmocraft.market.empty" : "screen.cosmocraft.market.none_mine"),
                            left + W / 2, y0 + 40, 0xFF9AA6BD);
                }
                if (tab == Tab.MINE) {
                    g.drawString(font, Component.translatable("screen.cosmocraft.market.mine_count", entries.size(), maxListings), left + 12, top + H - 20, 0xFF9AA6BD, false);
                }
                pages(g, entries.size());
            }
            case MAIL -> {
                for (int row = 0; row < ROWS && scroll + row < MAIL.size(); row++) {
                    MailEntry m = MAIL.get(scroll + row);
                    int y = top + 54 + row * ROW;
                    g.fill(left + 8, y, left + W - 8, y + ROW - 2, row % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
                    if (!m.stack().isEmpty()) {
                        g.renderItem(m.stack(), left + 12, y + 4);
                        g.renderItemDecorations(font, m.stack(), left + 12, y + 4);
                        g.drawString(font, m.stack().getHoverName(), left + 34, y + 3, 0xFFF2EEE6, false);
                    } else {
                        g.drawString(font, "◆ " + m.dracmas() + " Dracmas", left + 34, y + 3, 0xFFFFE066, false);
                    }
                    g.drawString(font, Component.translatable(m.reason(), m.other()), left + 34, y + 13, 0xFF9AA6BD, false);
                }
                if (MAIL.isEmpty()) {
                    g.drawCenteredString(font, Component.translatable("screen.cosmocraft.market.mail_empty"), left + W / 2, top + 100, 0xFF9AA6BD);
                }
                pages(g, MAIL.size());
            }
            case SELL -> hovered = renderSell(g, mouseX, mouseY);
        }
        if (!hovered.isEmpty()) {
            g.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private ItemStack renderSell(GuiGraphics g, int mouseX, int mouseY) {
        ItemStack hovered = ItemStack.EMPTY;
        g.drawString(font, Component.translatable("screen.cosmocraft.market.pick"), left + 14, top + 46, 0xFF9AA6BD, false);
        if (minecraft.player != null) {
            for (int slot = 0; slot < 36; slot++) {
                int[] p = slotPos(slot);
                ItemStack s = minecraft.player.getInventory().items.get(slot);
                boolean ok = Market.sellable(s);
                g.fill(p[0], p[1], p[0] + 18, p[1] + 18, slot == selectedSlot ? 0xC0FFD54A : ok ? 0x50FFFFFF : 0x30000000);
                if (!s.isEmpty()) {
                    g.renderItem(s, p[0] + 1, p[1] + 1);
                    g.renderItemDecorations(font, s, p[0] + 1, p[1] + 1);
                    if (!ok) {
                        g.fill(p[0], p[1], p[0] + 18, p[1] + 18, 0x90300000);
                    }
                }
                if (mouseX >= p[0] && mouseX < p[0] + 18 && mouseY >= p[1] && mouseY < p[1] + 18) {
                    hovered = s;
                }
            }
        }
        int px = left + 214;
        ItemStack s = selected();
        if (s.isEmpty()) {
            g.drawWordWrap(font, Component.translatable("screen.cosmocraft.market.sell_help"), px, top + 60, 176, 0xFF9AA6BD);
            return hovered;
        }
        g.renderItem(s, px, top + 62);
        g.drawString(font, s.getHoverName().copy().withStyle(s.getRarity().color()), px + 22, top + 66, 0xFFF2EEE6, false);
        if (!Market.sellable(s)) {
            g.drawWordWrap(font, Component.translatable("market.cosmocraft.not_sellable").withStyle(ChatFormatting.RED), px, top + 86, 176, 0xFFFF6060);
            return hovered;
        }
        g.drawString(font, Component.translatable("screen.cosmocraft.market.count"), px, top + 116, 0xFFF2EEE6, false);
        g.drawString(font, Component.translatable("screen.cosmocraft.market.price"), px, top + 138, 0xFFF2EEE6, false);
        long price = parse(priceBox.getValue());
        long receive = price - Math.round(price * fee);
        g.drawString(font, Component.translatable("screen.cosmocraft.market.receive", receive, Math.round(fee * 100)), px, top + 160, 0xFFFFE066, false);
        return hovered;
    }

    private void pages(GuiGraphics g, int size) {
        if (size > ROWS) {
            g.drawCenteredString(font, Component.literal((scroll + 1) + "-" + Math.min(size, scroll + ROWS) + " / " + size), left + W / 2, top + H - 18, 0xFF9AA6BD);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean typing = getFocused() instanceof EditBox;
        if (!typing && com.cosmocraft.client.KeyBindings.SHOP.matches(keyCode, scanCode)) {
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
