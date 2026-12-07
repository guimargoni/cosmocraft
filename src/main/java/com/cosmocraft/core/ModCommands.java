package com.cosmocraft.core;

import java.util.Collection;

import com.cosmocraft.armor.ArmorManager;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Admin commands: /cosmocraft level|xp|points|reset|armor|refill|unlockall|master|info (permission level 2). */
public final class ModCommands {
    private ModCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cosmocraft").requires(s -> s.hasPermission(2))
                .then(Commands.literal("level").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("level", IntegerArgumentType.integer(1)).executes(ctx -> forEach(ctx, p -> {
                            PlayerProgress.setLevel(p, IntegerArgumentType.getInteger(ctx, "level"), true);
                            PlayerProgress.sync(p);
                        }, "command.cosmocraft.level")))))
                .then(Commands.literal("xp").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(ctx -> forEach(ctx, p -> {
                            PlayerProgress.addXp(p, IntegerArgumentType.getInteger(ctx, "amount"));
                            PlayerProgress.sync(p);
                        }, "command.cosmocraft.xp")))))
                .then(Commands.literal("points").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("amount", IntegerArgumentType.integer()).executes(ctx -> forEach(ctx, p -> {
                            PlayerData data = PlayerProgress.data(p);
                            data.setPoints(data.points() + IntegerArgumentType.getInteger(ctx, "amount"));
                            PlayerProgress.sync(p);
                        }, "command.cosmocraft.points")))))
                .then(Commands.literal("reset").then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> forEach(ctx, p -> {
                    ArmorManager.unequip(p, false);
                    PlayerData data = PlayerProgress.data(p);
                    data.reset();
                    data.setGreeted(true);
                    PlayerProgress.applyModifiers(p);
                    PlayerProgress.sync(p);
                }, "command.cosmocraft.reset"))))
                .then(Commands.literal("armor").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("armor", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(CosmoArmors.all().stream().map(CosmoArmor::id), b))
                                .executes(ModCommands::setArmor))))
                .then(Commands.literal("refill").then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> forEach(ctx, p -> {
                    PlayerData data = PlayerProgress.data(p);
                    data.setCosmo(PlayerProgress.maxCosmo(data));
                    data.setStamina(CosmoConfig.STAMINA_MAX.get().floatValue());
                    data.clearCooldowns();
                    PlayerProgress.sync(p);
                }, "command.cosmocraft.refill"))))
                .then(Commands.literal("unlockall").then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> forEach(ctx, p -> {
                    PlayerData data = PlayerProgress.data(p);
                    if (data.hasArmor()) {
                        for (int slot = 0; slot < 5; slot++) {
                            data.unlock(data.armorId(), slot);
                        }
                    }
                    PlayerProgress.sync(p);
                }, "command.cosmocraft.unlockall"))))
                .then(Commands.literal("dungeon").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    var level = p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION);
                    if (level != null && com.cosmocraft.world.dungeon.DungeonManager.runOf(p) == null) {
                        com.cosmocraft.world.dungeon.DungeonManager.start(java.util.List.of(p), level);
                    }
                    return 1;
                }))
                .then(Commands.literal("worldboss").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (com.cosmocraft.world.WorldBoss.active(p.server) != null || !com.cosmocraft.world.WorldBoss.spawn(p.server, p)) {
                        ctx.getSource().sendFailure(Component.translatable("command.cosmocraft.worldboss_fail"));
                        return 0;
                    }
                    return 1;
                }))
                // rebuilding replaces blocks around the plaza: the plain command only explains it, "confirm" does it
                .then(Commands.literal("hub").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.cosmocraft.hub_warning"), false);
                    return 1;
                }).then(Commands.literal("confirm").executes(ctx -> {
                    int kept = com.cosmocraft.world.SanctuaryHub.rebuild(ctx.getSource().getServer());
                    if (kept < 0) {
                        ctx.getSource().sendFailure(Component.translatable("command.cosmocraft.hub_none"));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.cosmocraft.hub_done", kept), true);
                    return 1;
                })))
                .then(Commands.literal("master").executes(ctx -> {
                    CommonEvents.spawnMasterNear(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("info").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer p = EntityArgument.getPlayer(ctx, "target");
                    PlayerData d = PlayerProgress.data(p);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.cosmocraft.info", p.getDisplayName(), d.level(), d.xp(),
                            PlayerProgress.xpForNextLevel(d.level()), d.points(), d.armor() != null ? d.armor().displayName() : Component.literal("-"),
                            String.format("%.0f/%.0f", d.cosmo(), PlayerProgress.maxCosmo(d)), d.rerollsWithoutGold()), false);
                    return 1;
                }))));
    }

    private static int setArmor(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CosmoArmor armor = CosmoArmors.get(StringArgumentType.getString(ctx, "armor"));
        if (armor == null) {
            ctx.getSource().sendFailure(Component.translatable("command.cosmocraft.unknown_armor"));
            return 0;
        }
        return forEach(ctx, p -> {
            PlayerData data = PlayerProgress.data(p);
            if (!data.isUnlocked(armor.id(), 0)) {
                data.resetUnlocks(armor.id());
            }
            ArmorManager.switchArmor(p, armor, true);
        }, "command.cosmocraft.armor");
    }

    private static int forEach(CommandContext<CommandSourceStack> ctx, java.util.function.Consumer<ServerPlayer> action, String key)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        players.forEach(action);
        ctx.getSource().sendSuccess(() -> Component.translatable(key, players.size()), true);
        return players.size();
    }
}
