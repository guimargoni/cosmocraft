package com.cosmocraft.economy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ClothArmorItem;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.economy.MarketData.Listing;
import com.cosmocraft.economy.MarketData.Mail;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The player Market (DESIGN: "Moeda e lojas"): anyone lists an item of the inventory with a price, everyone sees
 * it; a 5% fee leaves the economy on every sale; listings last 48 hours and what is not sold goes back by the
 * mailbox, collected from the Market screen. The Destiny Stone and the cloths cannot be sold. Also the transfer of
 * Dracmas between players, with a confirmation ({@code /pagar}).
 */
@EventBusSubscriber(modid = Cosmocraft.MODID)
public final class Market {
    public static final int BUY = 0, CANCEL = 1, LIST = 2, COLLECT = 3, COLLECT_ALL = 4;

    private Market() {}

    private static long now() {
        return System.currentTimeMillis();
    }

    public static long expiryMillis() {
        return CosmoConfig.MARKET_HOURS.get() * 3600_000L;
    }

    /** Items that never go on the Market: the reroll has to keep coming from content. */
    public static boolean sellable(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(ModRegistries.DESTINY_STONE.get()) && !(stack.getItem() instanceof ClothArmorItem);
    }

    /** The whole Market and the player's mailbox, sent when the screen opens and after every action. */
    public static void send(ServerPlayer player) {
        MarketData data = MarketData.get(player.server);
        var provider = player.server.registryAccess();
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        List<Listing> all = new ArrayList<>(data.listings().values());
        // newest first, at most a few hundred (the client searches and pages)
        for (int i = all.size() - 1, n = 0; i >= 0 && n < 400; i--, n++) {
            Listing l = all.get(i);
            CompoundTag t = new CompoundTag();
            t.putLong("id", l.id());
            t.put("stack", l.stack().save(provider));
            t.putLong("price", l.price());
            t.putString("seller", l.sellerName());
            t.putBoolean("own", l.seller().equals(player.getUUID()));
            t.putLong("left", Math.max(0, l.created() + expiryMillis() - now()));
            list.add(t);
        }
        root.put("listings", list);
        ListTag box = new ListTag();
        for (Mail m : data.mailOf(player.getUUID())) {
            CompoundTag t = new CompoundTag();
            t.putLong("id", m.id());
            if (!m.stack().isEmpty()) {
                t.put("stack", m.stack().save(provider));
            }
            t.putLong("dracmas", m.dracmas());
            t.putString("reason", m.reason());
            t.putString("other", m.other());
            box.add(t);
        }
        root.put("mail", box);
        root.putDouble("fee", CosmoConfig.MARKET_FEE.get());
        root.putInt("maxListings", CosmoConfig.MARKET_MAX_LISTINGS.get());
        PacketDistributor.sendToPlayer(player, new Payloads.MarketPage(root));
    }

    public static void handle(ServerPlayer player, Payloads.MarketAction action) {
        switch (action.action()) {
            case BUY -> buy(player, action.id());
            case CANCEL -> cancel(player, action.id());
            case LIST -> list(player, action.slot(), action.count(), action.price());
            case COLLECT -> collect(player, action.id());
            case COLLECT_ALL -> {
                for (Mail m : new ArrayList<>(MarketData.get(player.server).mailOf(player.getUUID()))) {
                    if (!collect(player, m.id())) {
                        break;
                    }
                }
            }
            default -> {
            }
        }
        send(player);
    }

    private static void say(ServerPlayer p, String key, ChatFormatting color, Object... args) {
        p.displayClientMessage(Component.translatable(key, args).withStyle(color), true);
    }

    private static void list(ServerPlayer player, int slot, int count, long price) {
        MarketData data = MarketData.get(player.server);
        if (slot < 0 || slot >= player.getInventory().items.size()) {
            return;
        }
        ItemStack inSlot = player.getInventory().items.get(slot);
        if (!sellable(inSlot)) {
            say(player, "market.cosmocraft.not_sellable", ChatFormatting.RED);
            return;
        }
        if (price < 1 || price > CosmoConfig.MARKET_MAX_PRICE.get()) {
            say(player, "market.cosmocraft.bad_price", ChatFormatting.RED);
            return;
        }
        long mine = data.listings().values().stream().filter(l -> l.seller().equals(player.getUUID())).count();
        if (mine >= CosmoConfig.MARKET_MAX_LISTINGS.get()) {
            say(player, "market.cosmocraft.too_many", ChatFormatting.RED, CosmoConfig.MARKET_MAX_LISTINGS.get());
            return;
        }
        int amount = Math.max(1, Math.min(count, inSlot.getCount()));
        ItemStack listed = inSlot.split(amount);
        player.getInventory().setChanged();
        data.add(player.getUUID(), player.getGameProfile().getName(), listed, price, now());
        say(player, "market.cosmocraft.listed", ChatFormatting.GREEN, listed.getCount(), listed.getHoverName(), price);
        player.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    private static void buy(ServerPlayer player, long id) {
        MarketData data = MarketData.get(player.server);
        Listing l = data.listings().get(id);
        if (l == null) {
            say(player, "market.cosmocraft.gone", ChatFormatting.RED);
            return;
        }
        if (l.seller().equals(player.getUUID())) {
            return;
        }
        PlayerData pd = PlayerProgress.data(player);
        if (pd.dracmas() < l.price()) {
            say(player, "market.cosmocraft.no_money", ChatFormatting.RED);
            return;
        }
        data.remove(id);
        pd.setDracmas(pd.dracmas() - l.price());
        PlayerProgress.sync(player);
        ItemStack bought = l.stack().copy();
        if (!player.getInventory().add(bought)) {
            data.send(player.getUUID(), bought, 0, "market.cosmocraft.mail.bought", l.sellerName(), now());
            say(player, "market.cosmocraft.bought_mail", ChatFormatting.YELLOW, l.stack().getHoverName());
        } else {
            say(player, "market.cosmocraft.bought", ChatFormatting.GREEN, l.stack().getCount(), l.stack().getHoverName(), l.price());
        }
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.0f);
        // the seller gets the price minus the fee: right away when online, else in the mailbox
        long earned = l.price() - Math.round(l.price() * CosmoConfig.MARKET_FEE.get());
        ServerPlayer seller = player.server.getPlayerList().getPlayer(l.seller());
        if (seller != null) {
            Economy.give(seller, earned);
            PlayerProgress.sync(seller);
            seller.sendSystemMessage(Component.translatable("market.cosmocraft.sold", l.stack().getCount(), l.stack().getHoverName(),
                    player.getGameProfile().getName(), earned).withStyle(ChatFormatting.GOLD));
            seller.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        } else {
            data.send(l.seller(), ItemStack.EMPTY, earned, "market.cosmocraft.mail.sold", player.getGameProfile().getName(), now());
        }
    }

    private static void cancel(ServerPlayer player, long id) {
        MarketData data = MarketData.get(player.server);
        Listing l = data.listings().get(id);
        if (l == null || !l.seller().equals(player.getUUID())) {
            return;
        }
        data.remove(id);
        ItemStack back = l.stack().copy();
        if (!player.getInventory().add(back)) {
            data.send(player.getUUID(), back, 0, "market.cosmocraft.mail.cancelled", "", now());
        }
        say(player, "market.cosmocraft.cancelled", ChatFormatting.GRAY, l.stack().getHoverName());
    }

    /** Takes one thing out of the mailbox; false when it does not fit in the inventory. */
    private static boolean collect(ServerPlayer player, long id) {
        MarketData data = MarketData.get(player.server);
        Mail m = null;
        for (Mail candidate : data.mailOf(player.getUUID())) {
            if (candidate.id() == id) {
                m = candidate;
            }
        }
        if (m == null) {
            return false;
        }
        if (!m.stack().isEmpty() && player.getInventory().getFreeSlot() < 0 && !fitsSomewhere(player, m.stack())) {
            say(player, "market.cosmocraft.inventory_full", ChatFormatting.RED);
            return false;
        }
        data.take(player.getUUID(), id);
        if (m.dracmas() > 0) {
            Economy.give(player, m.dracmas());
            PlayerProgress.sync(player);
        }
        if (!m.stack().isEmpty()) {
            ItemStack stack = m.stack().copy();
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.0f);
        return true;
    }

    private static boolean fitsSomewhere(ServerPlayer player, ItemStack stack) {
        for (ItemStack s : player.getInventory().items) {
            if (ItemStack.isSameItemSameComponents(s, stack) && s.getCount() + stack.getCount() <= s.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    /** Every minute: listings past their time go back to their seller's mailbox. */
    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 1200 != 0) {
            return;
        }
        MarketData data = MarketData.get(server);
        long now = now();
        for (Listing l : new ArrayList<>(data.listings().values())) {
            if (now > l.created() + expiryMillis()) {
                data.remove(l.id());
                data.send(l.seller(), l.stack(), 0, "market.cosmocraft.mail.expired", "", now);
                ServerPlayer seller = server.getPlayerList().getPlayer(l.seller());
                if (seller != null) {
                    seller.sendSystemMessage(Component.translatable("market.cosmocraft.expired", l.stack().getHoverName()).withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int waiting = MarketData.get(player.server).mailOf(player.getUUID()).size();
            if (waiting > 0) {
                player.sendSystemMessage(Component.translatable("market.cosmocraft.mail_waiting", waiting).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    // ---------------- transfer of Dracmas ----------------

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String[] w : new String[][] {{"pagar", "confirmar"}, {"pay", "confirm"}}) {
            dispatcher.register(Commands.literal(w[0]).then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("amount", LongArgumentType.longArg(1)).executes(ctx -> pay(ctx, false, w[0], w[1]))
                            .then(Commands.literal(w[1]).executes(ctx -> pay(ctx, true, w[0], w[1]))))));
        }
    }

    private static int pay(CommandContext<CommandSourceStack> ctx, boolean confirmed, String root, String confirmWord) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        long amount = LongArgumentType.getLong(ctx, "amount");
        if (target == p) {
            return 0;
        }
        PlayerData pd = PlayerProgress.data(p);
        if (pd.dracmas() < amount) {
            ctx.getSource().sendFailure(Component.translatable("market.cosmocraft.no_money"));
            return 0;
        }
        String name = target.getGameProfile().getName();
        if (!confirmed) {
            String command = "/" + root + " " + name + " " + amount + " " + confirmWord;
            p.sendSystemMessage(Component.translatable("pay.cosmocraft.confirm", amount, name).withStyle(ChatFormatting.YELLOW).append(" ")
                    .append(Component.translatable("pay.cosmocraft.confirm_button").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)))));
            return 1;
        }
        pd.setDracmas(pd.dracmas() - amount);
        Economy.give(target, amount);
        PlayerProgress.sync(p);
        PlayerProgress.sync(target);
        p.sendSystemMessage(Component.translatable("pay.cosmocraft.sent", amount, name).withStyle(ChatFormatting.GREEN));
        target.sendSystemMessage(Component.translatable("pay.cosmocraft.received", amount, p.getGameProfile().getName()).withStyle(ChatFormatting.GOLD));
        target.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        return 1;
    }

    /** For the self tests: a listing straight from a stack. */
    public static Listing listForTest(MinecraftServer server, UUID seller, ItemStack stack, long price) {
        return MarketData.get(server).add(seller, "test", stack, price, now());
    }
}
