package com.cosmocraft.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.entity.KrakenBoss;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The world boss (DESIGN: "World bosses"): every so often (30 minutes by default) Isaak, Marina General of the
 * Kraken, comes out near a player in the overworld. Everyone is told in chat where, and a beam of light rises there.
 * Only one at a time; he leaves after a while if nobody beats him. Everyone who hurt him shares the reward.
 */
public final class WorldBoss {
    /** Server tick of the next appearance; -1 = not counted yet. */
    private static long next = -1;

    private WorldBoss() {}

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0 || !CosmoConfig.WORLD_BOSS_ENABLED.get()) {
            return;
        }
        long now = server.getTickCount();
        long interval = CosmoConfig.WORLD_BOSS_INTERVAL.get() * 60L * 20L;
        if (next < 0) {
            next = now + interval;
            return;
        }
        if (now < next) {
            return;
        }
        next = now + interval;
        if (active(server) == null) {
            spawn(server, null);
        }
    }

    /** The world boss alive right now, if any. */
    public static KrakenBoss active(MinecraftServer server) {
        ServerLevel level = server.overworld();
        for (var e : level.getAllEntities()) {
            if (e instanceof KrakenBoss boss && boss.isAlive()) {
                return boss;
            }
        }
        return null;
    }

    /**
     * Brings the boss near a player (the given one, or a random one who can fight). Returns false when there is no
     * good place right now (nobody in the overworld, everybody in the safe zone...).
     */
    public static boolean spawn(MinecraftServer server, ServerPlayer near) {
        ServerLevel level = server.overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && (near == null || p == near)) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        RandomSource random = level.random;
        ServerPlayer target = candidates.get(random.nextInt(candidates.size()));
        BlockPos at = null;
        for (int attempt = 0; attempt < 24 && at == null; attempt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = 22 + random.nextDouble() * 14;
            BlockPos p = Encounters.surface(level, (int) Math.floor(target.getX() + Math.cos(a) * d), (int) Math.floor(target.getZ() + Math.sin(a) * d));
            if (p != null && Math.abs(p.getY() - target.getBlockY()) < 20 && !MobSpawns.inSafeZone(level, p)) {
                at = p;
            }
        }
        if (at == null) {
            return false;
        }
        KrakenBoss boss = ModRegistries.MARINA_KRAKEN.get().create(level);
        if (boss == null) {
            return false;
        }
        boss.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        int players = level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(64), ServerPlayer::isAlive).size();
        boss.scale(Math.max(1, players));
        boss.lifeLeft = CosmoConfig.WORLD_BOSS_DURATION.get() * 60 * 20;
        level.addFreshEntity(boss);
        // the announcement: chat with the place, a beam of light, a sound for everyone
        Vec3 pos = boss.position();
        server.getPlayerList().broadcastSystemMessage(Component.translatable("message.cosmocraft.world_boss_spawn",
                Component.translatable("entity.cosmocraft.marina_kraken"), at.getX(), at.getY(), at.getZ()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        PacketDistributor.sendToPlayersInDimension(level, VfxSender.of(VfxType.LIGHT_PILLAR).pos(pos).color(KrakenBoss.COLOR).duration(200).build());
        VfxSender.of(VfxType.SHOCKWAVE).pos(pos).color(KrakenBoss.COLOR).scale(8).send(level);
        VfxSender.of(VfxType.OBJECT).pos(pos).color(KrakenBoss.COLOR).duration(40).scale(4).text("ice_ring").send(level);
        level.playSound(null, pos.x, pos.y, pos.z, ModSounds.FROST_WIND.get(), SoundSource.HOSTILE, 3f, 0.5f);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.playNotifySound(ModSounds.GOLD_FANFARE.get(), SoundSource.MASTER, 0.7f, 0.6f);
        }
        Cosmocraft.LOGGER.info("World boss: Kraken at {} near {}", at, target.getName().getString());
        return true;
    }

    /** Everyone who hurt the boss (and is still around) gets XP, Dracmas and a chance at a Destiny Stone. */
    public static void reward(ServerLevel level, KrakenBoss boss, Set<UUID> fighters) {
        Component name = Component.translatable("entity.cosmocraft.marina_kraken");
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.cosmocraft.world_boss_defeated", name)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (UUID id : fighters) {
            if (!(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) || p.level() != level || p.distanceTo(boss) > 96) {
                continue;
            }
            PlayerProgress.addXp(p, CosmoConfig.WORLD_BOSS_XP.get());
            Economy.give(p, CosmoConfig.WORLD_BOSS_DRACMAS.get());
            boolean stone = level.random.nextDouble() < CosmoConfig.WORLD_BOSS_DESTINY_CHANCE.get();
            if (stone) {
                ItemStack s = new ItemStack(ModRegistries.DESTINY_STONE.get());
                if (!p.getInventory().add(s)) {
                    p.drop(s, false);
                }
            }
            p.displayClientMessage(Component.translatable(stone ? "message.cosmocraft.world_boss_reward_stone" : "message.cosmocraft.world_boss_reward",
                    CosmoConfig.WORLD_BOSS_XP.get(), CosmoConfig.WORLD_BOSS_DRACMAS.get()).withStyle(ChatFormatting.GOLD), false);
            PlayerProgress.sync(p);
        }
    }

    public static void clear() {
        next = -1;
    }

}
