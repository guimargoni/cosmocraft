package com.cosmocraft.social;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ArmorTier;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.social.OrderData.Order;
import com.cosmocraft.social.OrderData.Role;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Orders (guilds), the Sanctuary rank and the tags next to the name (DESIGN: "Ordens, postos e PvP"):
 * {@code [Order] [Rank] Name} in the chat and the tab list, and over the head with the level. Managed with
 * {@code /ordem} (or {@code /order}); {@code /oc} talks in the Order chat.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID)
public final class Orders {
    /** Colours an Order can choose: English id, Portuguese id, colour. */
    public record OrderColor(String en, String pt, int rgb) {}

    public static final OrderColor[] COLORS = {
            new OrderColor("blue", "azul", 0x4A8CFF), new OrderColor("red", "vermelho", 0xFF5050), new OrderColor("green", "verde", 0x4ACF6A),
            new OrderColor("gold", "dourado", 0xFFC83A), new OrderColor("purple", "roxo", 0xB070FF), new OrderColor("cyan", "ciano", 0x4AE0E0),
            new OrderColor("orange", "laranja", 0xFF9A3A), new OrderColor("pink", "rosa", 0xFF7AC8), new OrderColor("white", "branco", 0xF0F0F0),
            new OrderColor("gray", "cinza", 0x9A9AB0)};

    /** Sanctuary hierarchy (individual): follows the tier of the armor. */
    public enum Rank {
        ASPIRANT(0xA8A8A8), BRONZE(ArmorTier.BRONZE.color()), SILVER(ArmorTier.SILVER.color()), GOLD(ArmorTier.GOLD.color());

        public final int color;

        Rank(int color) {
            this.color = color;
        }

        public String key() {
            return "rank.cosmocraft." + name().toLowerCase();
        }
    }

    /** Invitations waiting for an answer: invited player -> Order id. */
    private static final Map<UUID, String> INVITES = new HashMap<>();
    /** What each player's tags looked like at the last check, to refresh only on change. */
    private static final Map<UUID, String> LAST = new HashMap<>();
    private static String lastPacket = "";

    private Orders() {}

    public static Rank rank(ServerPlayer player) {
        CosmoArmor armor = PlayerProgress.data(player).armor();
        if (armor == null) {
            return Rank.ASPIRANT;
        }
        return switch (armor.tier()) {
            case BRONZE -> Rank.BRONZE;
            case SILVER -> Rank.SILVER;
            case GOLD -> Rank.GOLD;
        };
    }

    public static boolean sameOrder(ServerPlayer a, ServerPlayer b) {
        OrderData data = OrderData.get(a.server);
        Order order = data.of(a.getUUID());
        return order != null && order == data.of(b.getUUID());
    }

    /** {@code [Order] [Rank] } before the name. */
    public static MutableComponent prefix(ServerPlayer player) {
        MutableComponent prefix = Component.empty();
        Order order = OrderData.get(player.server).of(player.getUUID());
        if (order != null) {
            prefix.append(Component.literal("[" + order.name + "] ").withStyle(Style.EMPTY.withColor(COLORS[order.color].rgb())));
        }
        Rank rank = rank(player);
        prefix.append(Component.literal("[").append(Component.translatable(rank.key())).append("] ").withStyle(Style.EMPTY.withColor(rank.color)));
        return prefix;
    }

    @SubscribeEvent
    static void onNameFormat(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setDisplayname(prefix(player).append(Component.literal("").append(event.getDisplayname()).withStyle(ChatFormatting.WHITE)));
        }
    }

    @SubscribeEvent
    static void onTabName(PlayerEvent.TabListNameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setDisplayName(prefix(player).append(Component.literal(player.getGameProfile().getName()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" " + PlayerProgress.data(player).level()).withStyle(ChatFormatting.AQUA)));
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        LAST.clear(); // everyone gets the full list again, the newcomer included
        lastPacket = "";
    }

    /**
     * Every two seconds: when a player's Order, rank, level or PvP mode changed, the name is rebuilt and every
     * client gets the tags of all players (for the plates over the heads).
     */
    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 40 != 0) {
            return;
        }
        OrderData data = OrderData.get(server);
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        StringBuilder all = new StringBuilder();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Order order = data.of(p.getUUID());
            PlayerData pd = PlayerProgress.data(p);
            data.noteLevel(p.getUUID(), p.getGameProfile().getName(), pd.level());
            CompoundTag t = new CompoundTag();
            t.putUUID("id", p.getUUID());
            t.putString("order", order != null ? order.name : "");
            t.putInt("color", order != null ? COLORS[order.color].rgb() : 0);
            t.putInt("rank", rank(p).ordinal());
            t.putInt("level", pd.level());
            t.putBoolean("pvp", Pvp.enabled(p));
            list.add(t);
            String sign = t.toString();
            all.append(sign);
            if (!Objects.equals(LAST.put(p.getUUID(), sign), sign)) {
                p.refreshDisplayName();
                p.refreshTabListName();
            }
        }
        root.put("players", list);
        String packet = all.toString();
        if (!packet.equals(lastPacket)) {
            lastPacket = packet;
            PacketDistributor.sendToAllPlayers(new Payloads.PlayerTags(root));
        }
    }

    // ---------------- commands ----------------

    /** Words of the sub-commands: Portuguese tree and English tree. */
    private static final String[][] WORDS = {
            {"ordem", "criar", "convidar", "aceitar", "sair", "expulsar", "promover", "rebaixar", "cor", "info", "lista", "chat"},
            {"order", "create", "invite", "accept", "leave", "kick", "promote", "demote", "color", "info", "list", "chat"}};

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String[] w : WORDS) {
            dispatcher.register(Commands.literal(w[0])
                    .executes(ctx -> info(ctx, null))
                    .then(Commands.literal(w[1]).then(Commands.argument("name", StringArgumentType.greedyString()).executes(ctx -> create(ctx))))
                    .then(Commands.literal(w[2]).then(Commands.argument("player", EntityArgument.player()).executes(ctx -> invite(ctx))))
                    .then(Commands.literal(w[3]).executes(ctx -> accept(ctx)))
                    .then(Commands.literal(w[4]).executes(ctx -> leave(ctx)))
                    .then(Commands.literal(w[5]).then(Commands.argument("member", StringArgumentType.word()).suggests((c, b) -> suggestMembers(c, b)).executes(ctx -> kick(ctx))))
                    .then(Commands.literal(w[6]).then(Commands.argument("member", StringArgumentType.word()).suggests((c, b) -> suggestMembers(c, b)).executes(ctx -> promote(ctx, true))))
                    .then(Commands.literal(w[7]).then(Commands.argument("member", StringArgumentType.word()).suggests((c, b) -> suggestMembers(c, b)).executes(ctx -> promote(ctx, false))))
                    .then(Commands.literal(w[8]).then(Commands.argument("color", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                            java.util.Arrays.stream(COLORS).map(col -> w == WORDS[0] ? col.pt() : col.en()), b)).executes(ctx -> color(ctx))))
                    .then(Commands.literal(w[9]).executes(ctx -> info(ctx, null))
                            .then(Commands.argument("name", StringArgumentType.greedyString()).executes(ctx -> info(ctx, StringArgumentType.getString(ctx, "name")))))
                    .then(Commands.literal(w[10]).executes(ctx -> list(ctx)))
                    .then(Commands.literal(w[11]).then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> chat(ctx)))));
        }
        dispatcher.register(Commands.literal("oc").then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> chat(ctx))));
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestMembers(CommandContext<CommandSourceStack> ctx,
            com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        ServerPlayer p = ctx.getSource().getPlayer();
        Order order = p != null ? OrderData.get(p.server).of(p.getUUID()) : null;
        return order == null ? builder.buildFuture() : SharedSuggestionProvider.suggest(order.names.values(), builder);
    }

    private static void tell(ServerPlayer p, String key, ChatFormatting color, Object... args) {
        p.sendSystemMessage(Component.translatable(key, args).withStyle(color));
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String key, Object... args) {
        ctx.getSource().sendFailure(Component.translatable(key, args));
        return 0;
    }

    private static int create(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        OrderData data = OrderData.get(p.server);
        String name = StringArgumentType.getString(ctx, "name").trim();
        if (data.of(p.getUUID()) != null) {
            return fail(ctx, "order.cosmocraft.already_member");
        }
        if (!name.matches("[\\p{L}\\p{N} ]{3,20}")) {
            return fail(ctx, "order.cosmocraft.bad_name");
        }
        if (data.byName(name) != null) {
            return fail(ctx, "order.cosmocraft.name_taken");
        }
        PlayerData pd = PlayerProgress.data(p);
        long cost = CosmoConfig.ORDER_CREATE_COST.get();
        if (pd.dracmas() < cost) {
            return fail(ctx, "order.cosmocraft.no_money", cost);
        }
        pd.setDracmas(pd.dracmas() - cost);
        PlayerProgress.sync(p);
        Order order = data.create(name, p.getRandom().nextInt(COLORS.length), p.getUUID(), p.getGameProfile().getName());
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("order.cosmocraft.created", p.getGameProfile().getName(),
                Component.literal(order.name).withStyle(Style.EMPTY.withColor(COLORS[order.color].rgb()))).withStyle(ChatFormatting.GOLD), false);
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        return 1;
    }

    private static int invite(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        OrderData data = OrderData.get(p.server);
        Order order = data.of(p.getUUID());
        if (order == null) {
            return fail(ctx, "order.cosmocraft.not_member");
        }
        Role role = order.members.get(p.getUUID());
        if (role != Role.LEADER && role != Role.VICE) {
            return fail(ctx, "order.cosmocraft.no_rights");
        }
        if (data.of(target.getUUID()) != null) {
            return fail(ctx, "order.cosmocraft.target_has_order", target.getGameProfile().getName());
        }
        if (order.members.size() >= CosmoConfig.ORDER_MAX_MEMBERS.get()) {
            return fail(ctx, "order.cosmocraft.full");
        }
        INVITES.put(target.getUUID(), order.id);
        tell(p, "order.cosmocraft.invited", ChatFormatting.GREEN, target.getGameProfile().getName());
        Component accept = Component.translatable("order.cosmocraft.accept_button").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/ordem aceitar"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/ordem aceitar"))));
        target.sendSystemMessage(Component.translatable("order.cosmocraft.invite_received", p.getGameProfile().getName(),
                Component.literal(order.name).withStyle(Style.EMPTY.withColor(COLORS[order.color].rgb()))).withStyle(ChatFormatting.GOLD).append(" ").append(accept));
        target.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
        return 1;
    }

    private static int accept(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        OrderData data = OrderData.get(p.server);
        String id = INVITES.remove(p.getUUID());
        Order order = id != null ? data.orders().get(id) : null;
        if (order == null) {
            return fail(ctx, "order.cosmocraft.no_invite");
        }
        if (data.of(p.getUUID()) != null) {
            return fail(ctx, "order.cosmocraft.already_member");
        }
        if (order.members.size() >= CosmoConfig.ORDER_MAX_MEMBERS.get()) {
            return fail(ctx, "order.cosmocraft.full");
        }
        data.join(order, p.getUUID(), p.getGameProfile().getName(), Role.MEMBER);
        toOrder(p.server, order, Component.translatable("order.cosmocraft.joined", p.getGameProfile().getName()).withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int leave(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        OrderData data = OrderData.get(p.server);
        Order order = data.of(p.getUUID());
        if (order == null) {
            return fail(ctx, "order.cosmocraft.not_member");
        }
        boolean leader = order.members.get(p.getUUID()) == Role.LEADER;
        data.leave(p.getUUID());
        tell(p, "order.cosmocraft.left", ChatFormatting.GRAY, order.name);
        if (order.members.isEmpty()) {
            data.disband(order);
            p.server.getPlayerList().broadcastSystemMessage(Component.translatable("order.cosmocraft.disbanded", order.name).withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        if (leader) {
            // the highest-ranked member takes the lead
            UUID heir = null;
            for (Role r : Role.values()) {
                for (var e : order.members.entrySet()) {
                    if (heir == null && e.getValue() == r) {
                        heir = e.getKey();
                    }
                }
            }
            order.members.put(heir, Role.LEADER);
            data.setDirty();
            toOrder(p.server, order, Component.translatable("order.cosmocraft.new_leader", order.names.get(heir)).withStyle(ChatFormatting.GOLD));
        }
        toOrder(p.server, order, Component.translatable("order.cosmocraft.member_left", p.getGameProfile().getName()).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static UUID memberByName(Order order, String name) {
        for (var e : order.names.entrySet()) {
            if (e.getValue().equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        return null;
    }

    private static int kick(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        OrderData data = OrderData.get(p.server);
        Order order = data.of(p.getUUID());
        if (order == null) {
            return fail(ctx, "order.cosmocraft.not_member");
        }
        UUID target = memberByName(order, StringArgumentType.getString(ctx, "member"));
        if (target == null) {
            return fail(ctx, "order.cosmocraft.no_such_member");
        }
        Role mine = order.members.get(p.getUUID()), theirs = order.members.get(target);
        if (target.equals(p.getUUID()) || (mine != Role.LEADER && mine != Role.VICE) || theirs.ordinal() <= mine.ordinal()) {
            return fail(ctx, "order.cosmocraft.no_rights");
        }
        String name = order.names.get(target);
        data.leave(target);
        toOrder(p.server, order, Component.translatable("order.cosmocraft.kicked", name, p.getGameProfile().getName()).withStyle(ChatFormatting.RED));
        ServerPlayer kicked = p.server.getPlayerList().getPlayer(target);
        if (kicked != null) {
            tell(kicked, "order.cosmocraft.you_were_kicked", ChatFormatting.RED, order.name);
        }
        return 1;
    }

    private static int promote(CommandContext<CommandSourceStack> ctx, boolean up) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        OrderData data = OrderData.get(p.server);
        Order order = data.of(p.getUUID());
        if (order == null) {
            return fail(ctx, "order.cosmocraft.not_member");
        }
        if (order.members.get(p.getUUID()) != Role.LEADER) {
            return fail(ctx, "order.cosmocraft.no_rights");
        }
        UUID target = memberByName(order, StringArgumentType.getString(ctx, "member"));
        if (target == null || target.equals(p.getUUID())) {
            return fail(ctx, "order.cosmocraft.no_such_member");
        }
        Role role = order.members.get(target);
        Role next;
        if (up) {
            if (role == Role.VICE) {
                // promoting the Vice-leader hands over the Order
                order.members.put(p.getUUID(), Role.VICE);
                next = Role.LEADER;
            } else {
                next = Role.values()[role.ordinal() - 1];
            }
        } else {
            if (role == Role.MEMBER) {
                return fail(ctx, "order.cosmocraft.lowest");
            }
            next = Role.values()[role.ordinal() + 1];
        }
        order.members.put(target, next);
        data.setDirty();
        toOrder(p.server, order, Component.translatable("order.cosmocraft.role_changed", order.names.get(target), Component.translatable(next.key()))
                .withStyle(ChatFormatting.AQUA));
        return 1;
    }

    private static int color(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        OrderData data = OrderData.get(p.server);
        Order order = data.of(p.getUUID());
        if (order == null) {
            return fail(ctx, "order.cosmocraft.not_member");
        }
        if (order.members.get(p.getUUID()) != Role.LEADER) {
            return fail(ctx, "order.cosmocraft.no_rights");
        }
        String word = StringArgumentType.getString(ctx, "color");
        for (int i = 0; i < COLORS.length; i++) {
            if (COLORS[i].en().equalsIgnoreCase(word) || COLORS[i].pt().equalsIgnoreCase(word)) {
                order.color = i;
                data.setDirty();
                toOrder(p.server, order, Component.translatable("order.cosmocraft.color_changed", Component.literal(order.name)
                        .withStyle(Style.EMPTY.withColor(COLORS[i].rgb()))));
                return 1;
            }
        }
        return fail(ctx, "order.cosmocraft.bad_color");
    }

    private static int info(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        OrderData data = OrderData.get(server);
        Order order;
        if (name != null) {
            order = data.byName(name);
        } else {
            ServerPlayer p = source.getPlayerOrException();
            order = data.of(p.getUUID());
            if (order == null) {
                source.sendSystemMessage(Component.translatable("order.cosmocraft.help").withStyle(ChatFormatting.GRAY));
                return 1;
            }
        }
        if (order == null) {
            return fail(ctx, "order.cosmocraft.no_such_order");
        }
        TextColor color = TextColor.fromRgb(COLORS[order.color].rgb());
        source.sendSystemMessage(Component.literal("== " + order.name + " ==").withStyle(Style.EMPTY.withColor(color).withBold(true)));
        for (Role role : Role.values()) {
            for (var e : order.members.entrySet()) {
                if (e.getValue() != role) {
                    continue;
                }
                boolean online = server.getPlayerList().getPlayer(e.getKey()) != null;
                source.sendSystemMessage(Component.literal(online ? " ● " : " ○ ").withStyle(online ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)
                        .append(Component.literal(order.names.getOrDefault(e.getKey(), "?")).withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable(role.key()).withStyle(ChatFormatting.GRAY)));
            }
        }
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        OrderData data = OrderData.get(ctx.getSource().getServer());
        if (data.orders().isEmpty()) {
            ctx.getSource().sendSystemMessage(Component.translatable("order.cosmocraft.none").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        for (Order order : data.orders().values()) {
            ctx.getSource().sendSystemMessage(Component.literal(" " + order.name).withStyle(Style.EMPTY.withColor(COLORS[order.color].rgb()))
                    .append(Component.translatable("order.cosmocraft.list_line", order.members.size(), order.names.getOrDefault(order.leader(), "?"))
                            .withStyle(ChatFormatting.GRAY)));
        }
        return 1;
    }

    private static int chat(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        Order order = OrderData.get(p.server).of(p.getUUID());
        if (order == null) {
            return fail(ctx, "order.cosmocraft.not_member");
        }
        Component line = Component.literal("[" + order.name + "] ").withStyle(Style.EMPTY.withColor(COLORS[order.color].rgb()))
                .append(Component.literal(p.getGameProfile().getName() + ": ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(StringArgumentType.getString(ctx, "message")).withStyle(ChatFormatting.AQUA));
        toOrder(p.server, order, line);
        return 1;
    }

    /** A message to every online member of the Order. */
    static void toOrder(MinecraftServer server, Order order, Component message) {
        for (UUID id : order.members.keySet()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member != null) {
                member.sendSystemMessage(message);
            }
        }
    }

    public static void clear() {
        INVITES.clear();
        LAST.clear();
        lastPacket = "";
    }
}
