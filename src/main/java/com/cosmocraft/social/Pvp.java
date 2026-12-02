package com.cosmocraft.social;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.world.MobSpawns;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * PvP by zones (DESIGN: "PvP"): never in the Sanctuary, around the Athena statues or in the places of the mod
 * (dungeons, Houses); in the open world only between players who both turned their PvP mode on ({@code /pvp},
 * with a minimum time before turning it off and no turning off in the middle of a fight); never inside the same
 * Order. A duel ({@code /duelo}) is 1 against 1 anywhere, both accept, and nobody dies: whoever would fall loses.
 * Nobody loses items in PvP; the winner in the open world takes a small part of the loser's XP.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID)
public final class Pvp {
    /** Players with the PvP mode on: game tick when it was turned on. */
    private static final Map<UUID, Long> ENABLED = new HashMap<>();
    /** Last tick each player hit or was hit by another player. */
    private static final Map<UUID, Long> COMBAT = new HashMap<>();
    /** Duel invitations: invited player -> who invited, and when. */
    private static final Map<UUID, UUID> REQUESTS = new HashMap<>();
    private static final Map<UUID, Long> REQUEST_TIME = new HashMap<>();
    /** Running duels (both players point to the same duel). */
    private static final Map<UUID, Duel> DUELS = new HashMap<>();
    /** Items of players killed in PvP, given back when they respawn. */
    private static final Map<UUID, List<ItemStack>> KEPT = new HashMap<>();

    private static final class Duel {
        final UUID a, b;
        final long start;

        Duel(UUID a, UUID b, long start) {
            this.a = a;
            this.b = b;
            this.start = start;
        }

        UUID other(UUID id) {
            return id.equals(a) ? b : a;
        }
    }

    private Pvp() {}

    private static long now(MinecraftServer server) {
        return server.getTickCount();
    }

    public static boolean enabled(ServerPlayer player) {
        return ENABLED.containsKey(player.getUUID());
    }

    /** A duel between the two, past its countdown. */
    private static boolean dueling(ServerPlayer a, ServerPlayer b) {
        Duel duel = DUELS.get(a.getUUID());
        return duel != null && duel.other(a.getUUID()).equals(b.getUUID()) && now(a.server) >= duel.start;
    }

    /** Places where nobody fights other players: around the statues (the hub) and in the instances of the mod. */
    public static boolean safeZone(ServerPlayer player) {
        Level level = player.level();
        return Cosmocraft.MODID.equals(level.dimension().location().getNamespace()) || MobSpawns.inSafeZone(player.serverLevel(), player.blockPosition());
    }

    /** May {@code attacker} hurt {@code target}? */
    public static boolean allowed(ServerPlayer attacker, ServerPlayer target) {
        if (attacker == target) {
            return true;
        }
        if (DUELS.containsKey(attacker.getUUID()) || DUELS.containsKey(target.getUUID())) {
            return dueling(attacker, target); // nobody steps into a duel, and the duelists fight only each other
        }
        if (!CosmoConfig.PVP_OPEN_WORLD.get() || !enabled(attacker) || !enabled(target) || Orders.sameOrder(attacker, target)) {
            return false;
        }
        return !safeZone(attacker) && !safeZone(target);
    }

    private static ServerPlayer attackerOf(DamageSource source) {
        return source.getEntity() instanceof ServerPlayer p ? p : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer target)) {
            return;
        }
        ServerPlayer attacker = attackerOf(event.getSource());
        if (attacker == null || attacker == target) {
            return;
        }
        if (!allowed(attacker, target)) {
            event.setCanceled(true);
            return;
        }
        long now = now(target.server);
        COMBAT.put(target.getUUID(), now);
        COMBAT.put(attacker.getUUID(), now);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead)) {
            return;
        }
        Duel duel = DUELS.get(dead.getUUID());
        if (duel != null) {
            // nobody dies in a duel: whoever would fall loses it
            event.setCanceled(true);
            dead.setHealth(Math.max(1, dead.getMaxHealth() * 0.3f));
            dead.clearFire();
            ServerPlayer winner = dead.server.getPlayerList().getPlayer(duel.other(dead.getUUID()));
            endDuel(dead.server, duel, winner, dead);
        }
    }

    /** Open-world PvP death, after everything else (the Phoenix rebirth may have saved the player). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onPvpDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead)) {
            return;
        }
        ServerPlayer killer = attackerOf(event.getSource());
        if (killer == null || killer == dead) {
            return;
        }
        // open-world PvP: the items stay with the loser, the winner takes a small part of the loser's XP
        KEPT.put(dead.getUUID(), new ArrayList<>());
        PlayerData lost = PlayerProgress.data(dead);
        long share = Math.min(lost.xp(), Math.round(PlayerProgress.xpForNextLevel(lost.level()) * CosmoConfig.PVP_XP_SHARE.get()));
        lost.setXp(lost.xp() - share);
        PlayerProgress.sync(dead);
        if (share > 0) {
            PlayerProgress.addXp(killer, share);
        }
        OrderData.get(dead.server).addPvpPoints(killer.getUUID(), 1);
        killer.sendSystemMessage(Component.translatable("pvp.cosmocraft.won", dead.getGameProfile().getName(), share).withStyle(ChatFormatting.GOLD));
        dead.sendSystemMessage(Component.translatable("pvp.cosmocraft.lost", killer.getGameProfile().getName(), share).withStyle(ChatFormatting.RED));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void onDrops(LivingDropsEvent event) {
        List<ItemStack> kept = event.getEntity() instanceof ServerPlayer p ? KEPT.get(p.getUUID()) : null;
        if (kept == null) {
            return;
        }
        for (ItemEntity item : event.getDrops()) {
            kept.add(item.getItem().copy());
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void onXpDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && KEPT.containsKey(p.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<ItemStack> kept = KEPT.remove(player.getUUID());
            if (kept != null) {
                for (ItemStack stack : kept) {
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Duel duel = DUELS.get(player.getUUID());
        if (duel != null) {
            endDuel(player.server, duel, player.server.getPlayerList().getPlayer(duel.other(player.getUUID())), player);
        }
        ENABLED.remove(player.getUUID());
        REQUESTS.remove(player.getUUID());
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        long now = now(server);
        REQUEST_TIME.entrySet().removeIf(e -> {
            boolean old = now - e.getValue() > 20L * 60;
            if (old) {
                REQUESTS.remove(e.getKey());
            }
            return old;
        });
        for (Duel duel : new ArrayList<>(DUELS.values())) {
            if (DUELS.get(duel.a) != duel) {
                continue;
            }
            ServerPlayer a = server.getPlayerList().getPlayer(duel.a), b = server.getPlayerList().getPlayer(duel.b);
            // (a player who leaves the game loses: see onLogout)
            boolean apart = a != null && b != null && (a.level() != b.level() || a.distanceTo(b) > CosmoConfig.DUEL_MAX_DISTANCE.get());
            boolean late = now - duel.start > CosmoConfig.DUEL_MAX_SECONDS.get() * 20L;
            if (apart || late) {
                endDuel(server, duel, null, null);
            }
        }
    }

    // ---------------- duels ----------------

    private static void endDuel(MinecraftServer server, Duel duel, ServerPlayer winner, ServerPlayer loser) {
        DUELS.remove(duel.a);
        DUELS.remove(duel.b);
        for (UUID id : new UUID[] {duel.a, duel.b}) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) {
                continue;
            }
            if (winner == null) {
                p.sendSystemMessage(Component.translatable("duel.cosmocraft.draw").withStyle(ChatFormatting.GRAY));
            }
            p.removeAllEffects();
        }
        if (winner != null && loser != null) {
            OrderData.get(server).addPvpPoints(winner.getUUID(), 1);
            server.getPlayerList().broadcastSystemMessage(Component.translatable("duel.cosmocraft.result", winner.getGameProfile().getName(),
                    loser.getGameProfile().getName()).withStyle(ChatFormatting.GOLD), false);
            title(winner, Component.translatable("duel.cosmocraft.victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            title(loser, Component.translatable("duel.cosmocraft.defeat").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            winner.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(winner.position()).color(0xFFD54A).duration(40).send(winner.serverLevel());
        }
    }

    private static void title(ServerPlayer p, Component text) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(4, 30, 8));
        p.connection.send(new ClientboundSetTitleTextPacket(text));
    }

    // ---------------- commands ----------------

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pvp").executes(Pvp::toggle));
        for (String[] w : new String[][] {{"duelo", "aceitar", "recusar"}, {"duel", "accept", "decline"}}) {
            dispatcher.register(Commands.literal(w[0])
                    .then(Commands.literal(w[1]).executes(ctx -> answer(ctx, true)))
                    .then(Commands.literal(w[2]).executes(ctx -> answer(ctx, false)))
                    .then(Commands.argument("player", EntityArgument.player()).executes(Pvp::challenge)));
        }
    }

    private static int toggle(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        long now = now(p.server);
        if (!enabled(p)) {
            if (!CosmoConfig.PVP_OPEN_WORLD.get()) {
                ctx.getSource().sendFailure(Component.translatable("pvp.cosmocraft.disabled_server"));
                return 0;
            }
            ENABLED.put(p.getUUID(), now);
            p.sendSystemMessage(Component.translatable("pvp.cosmocraft.on", CosmoConfig.PVP_MIN_SECONDS.get()).withStyle(ChatFormatting.RED));
            p.playNotifySound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1f, 0.8f);
            return 1;
        }
        long onFor = (now - ENABLED.get(p.getUUID())) / 20;
        long fight = (now - COMBAT.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2)) / 20;
        long wait = Math.max(CosmoConfig.PVP_MIN_SECONDS.get() - onFor, CosmoConfig.PVP_COMBAT_SECONDS.get() - fight);
        if (wait > 0) {
            ctx.getSource().sendFailure(Component.translatable("pvp.cosmocraft.wait", wait));
            return 0;
        }
        ENABLED.remove(p.getUUID());
        p.sendSystemMessage(Component.translatable("pvp.cosmocraft.off").withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int challenge(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        if (target == p) {
            return 0;
        }
        if (DUELS.containsKey(p.getUUID()) || DUELS.containsKey(target.getUUID())) {
            ctx.getSource().sendFailure(Component.translatable("duel.cosmocraft.busy"));
            return 0;
        }
        if (p.level() != target.level() || p.distanceTo(target) > CosmoConfig.DUEL_MAX_DISTANCE.get()) {
            ctx.getSource().sendFailure(Component.translatable("duel.cosmocraft.too_far"));
            return 0;
        }
        REQUESTS.put(target.getUUID(), p.getUUID());
        REQUEST_TIME.put(target.getUUID(), now(p.server));
        p.sendSystemMessage(Component.translatable("duel.cosmocraft.sent", target.getGameProfile().getName()).withStyle(ChatFormatting.YELLOW));
        Component accept = Component.translatable("duel.cosmocraft.accept_button").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duelo aceitar"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/duelo aceitar"))));
        Component decline = Component.translatable("duel.cosmocraft.decline_button").withStyle(Style.EMPTY.withColor(ChatFormatting.RED)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duelo recusar")));
        target.sendSystemMessage(Component.translatable("duel.cosmocraft.received", p.getGameProfile().getName()).withStyle(ChatFormatting.GOLD)
                .append(" ").append(accept).append(" ").append(decline));
        target.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.0f);
        return 1;
    }

    private static int answer(CommandContext<CommandSourceStack> ctx, boolean yes) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        UUID from = REQUESTS.remove(p.getUUID());
        REQUEST_TIME.remove(p.getUUID());
        ServerPlayer challenger = from != null ? p.server.getPlayerList().getPlayer(from) : null;
        if (challenger == null) {
            ctx.getSource().sendFailure(Component.translatable("duel.cosmocraft.no_request"));
            return 0;
        }
        if (!yes) {
            challenger.sendSystemMessage(Component.translatable("duel.cosmocraft.declined", p.getGameProfile().getName()).withStyle(ChatFormatting.GRAY));
            p.sendSystemMessage(Component.translatable("duel.cosmocraft.you_declined").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        if (DUELS.containsKey(p.getUUID()) || DUELS.containsKey(challenger.getUUID())) {
            ctx.getSource().sendFailure(Component.translatable("duel.cosmocraft.busy"));
            return 0;
        }
        startDuel(challenger, p);
        return 1;
    }

    public static boolean inDuel(ServerPlayer player) {
        return DUELS.containsKey(player.getUUID());
    }

    /** Turns the PvP mode on (the command, and the self tests). */
    public static void enable(ServerPlayer player) {
        ENABLED.put(player.getUUID(), now(player.server));
    }

    /** Starts a duel between the two: 3 seconds of countdown, then the fight. */
    public static void startDuel(ServerPlayer challenger, ServerPlayer p) {
        Duel duel = new Duel(challenger.getUUID(), p.getUUID(), now(p.server) + 60);
        DUELS.put(duel.a, duel);
        DUELS.put(duel.b, duel);
        for (ServerPlayer d : new ServerPlayer[] {challenger, p}) {
            d.setHealth(d.getMaxHealth());
            d.sendSystemMessage(Component.translatable("duel.cosmocraft.start", challenger.getGameProfile().getName(), p.getGameProfile().getName())
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            for (int s = 3; s >= 0; s--) {
                final int second = s;
                com.cosmocraft.core.ServerScheduler.later((3 - s) * 20, () -> {
                    if (DUELS.get(d.getUUID()) == duel) {
                        title(d, second > 0 ? Component.literal(String.valueOf(second)).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                                : Component.translatable("duel.cosmocraft.fight").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                        d.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1f, second > 0 ? 1f : 1.6f);
                    }
                });
            }
        }
    }

    public static void clear() {
        ENABLED.clear();
        COMBAT.clear();
        REQUESTS.clear();
        REQUEST_TIME.clear();
        DUELS.clear();
        KEPT.clear();
    }
}
