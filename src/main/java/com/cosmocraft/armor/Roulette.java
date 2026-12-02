package com.cosmocraft.armor;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.entity.MasterEntity;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** The armor gacha: first awakening with the Grand Master and rerolls with the Destiny Stone. Server only. */
public final class Roulette {
    /** Ticks the client roulette animation takes before revealing the armor. */
    public static final int ANIMATION_TICKS = 110;

    private Roulette() {}

    private static int weight(ArmorTier tier) {
        return switch (tier) {
            case BRONZE -> CosmoConfig.ROULETTE_BRONZE_WEIGHT.get();
            case SILVER -> CosmoConfig.ROULETTE_SILVER_WEIGHT.get();
            case GOLD -> CosmoConfig.ROULETTE_GOLD_WEIGHT.get();
        };
    }

    /** Picks a tier by weight (ignoring tiers without armors), then an armor of that tier. */
    public static CosmoArmor roll(RandomSource random, boolean forceGold) {
        if (forceGold && !CosmoArmors.ofTier(ArmorTier.GOLD).isEmpty()) {
            List<CosmoArmor> golds = CosmoArmors.ofTier(ArmorTier.GOLD);
            return golds.get(random.nextInt(golds.size()));
        }
        List<ArmorTier> tiers = new ArrayList<>();
        int total = 0;
        for (ArmorTier tier : ArmorTier.values()) {
            if (!CosmoArmors.ofTier(tier).isEmpty() && weight(tier) > 0) {
                tiers.add(tier);
                total += weight(tier);
            }
        }
        ArmorTier chosen = ArmorTier.BRONZE;
        if (total > 0) {
            int r = random.nextInt(total);
            for (ArmorTier tier : tiers) {
                r -= weight(tier);
                if (r < 0) {
                    chosen = tier;
                    break;
                }
            }
        }
        List<CosmoArmor> pool = CosmoArmors.ofTier(chosen);
        if (pool.isEmpty()) {
            pool = CosmoArmors.all();
        }
        return pool.get(random.nextInt(pool.size()));
    }

    /** First awakening, asked from the Grand Master dialog. */
    public static void awaken(ServerPlayer player, int masterId) {
        PlayerData data = PlayerProgress.data(player);
        Entity master = player.level().getEntity(masterId);
        if (data.hasArmor() || !(master instanceof MasterEntity) || master.distanceToSqr(player) > 12 * 12) {
            return;
        }
        CosmoArmor armor = roll(player.getRandom(), false);
        data.resetUnlocks(armor.id());
        ArmorManager.switchArmor(player, armor, false);
        data.setCosmo(PlayerProgress.maxCosmo(data));
        PacketDistributor.sendToPlayer(player, new Payloads.RouletteResult(armor.id(), false, "", false));
        com.cosmocraft.quest.QuestManager.onAwaken(player);
        player.level().playSound(null, master.getX(), master.getY(), master.getZ(), com.cosmocraft.core.ModSounds.CHARGE_ULTIMATE.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
        ServerScheduler.later(ANIMATION_TICKS, () -> {
            if (player.isAlive() && !player.isRemoved()) {
                if (armor.tier() == ArmorTier.GOLD) {
                    announceGold(player, armor, master);
                }
                ArmorManager.equip(player);
                player.displayClientMessage(Component.translatable("message.cosmocraft.awakened", armor.displayName())
                        .withStyle(ChatFormatting.GOLD), false);
                player.displayClientMessage(Component.translatable("message.cosmocraft.awakened_hint").withStyle(ChatFormatting.YELLOW), false);
            }
        });
    }

    /**
     * Destiny Stone. The stone is spent; the player then chooses between the new armor and the current one.
     *
     * @return true if the stone was used
     */
    public static boolean reroll(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.hasArmor()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.reroll_no_armor").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (!data.pendingReroll().isEmpty()) {
            // a choice is still open: show it again instead of spending another stone
            PacketDistributor.sendToPlayer(player, new Payloads.RouletteResult(data.pendingReroll(), true, data.armorId(), false));
            return false;
        }
        int pity = CosmoConfig.PITY_REROLLS.get();
        boolean pityTriggered = pity > 0 && data.rerollsWithoutGold() + 1 >= pity;
        CosmoArmor armor = roll(player.getRandom(), pityTriggered);
        data.setRerollsWithoutGold(armor.tier() == ArmorTier.GOLD ? 0 : data.rerollsWithoutGold() + 1);
        data.setPendingReroll(armor.id());
        PlayerProgress.sync(player);
        PacketDistributor.sendToPlayer(player, new Payloads.RouletteResult(armor.id(), true, data.armorId(), pityTriggered));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.8f);
        if (armor.tier() == ArmorTier.GOLD) {
            ServerScheduler.later(ANIMATION_TICKS, () -> announceGold(player, armor, player));
        }
        return true;
    }

    /** Choice after a reroll. */
    public static void choose(ServerPlayer player, boolean keepNew) {
        PlayerData data = PlayerProgress.data(player);
        CosmoArmor pending = CosmoArmors.get(data.pendingReroll());
        if (pending == null) {
            return;
        }
        data.setPendingReroll("");
        if (keepNew && !pending.id().equals(data.armorId())) {
            // Reroll rules: level kept, every point given back to redistribute, new armor starts with T1
            PlayerProgress.refundAllPoints(player);
            data.resetUnlocks(pending.id());
            ArmorManager.switchArmor(player, pending, true);
            player.displayClientMessage(Component.translatable("message.cosmocraft.reroll_new", pending.displayName(), data.points())
                    .withStyle(ChatFormatting.GOLD), false);
        } else {
            player.displayClientMessage(Component.translatable("message.cosmocraft.reroll_kept", data.armor().displayName())
                    .withStyle(ChatFormatting.GRAY), false);
            PlayerProgress.sync(player);
        }
    }

    private static void announceGold(ServerPlayer player, CosmoArmor armor, Entity where) {
        if (!CosmoConfig.ANNOUNCE_GOLD.get()) {
            return;
        }
        player.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.cosmocraft.gold_announce",
                player.getDisplayName(), armor.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        PacketDistributor.sendToPlayersInDimension(player.serverLevel(),
                VfxSender.of(VfxType.LIGHT_PILLAR).pos(where.position()).color(0xFFD54A).duration(100).build());
        com.cosmocraft.world.SanctuaryHub.goldBeam(player.server); // the colossus of the hub shines for everyone
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            other.playNotifySound(com.cosmocraft.core.ModSounds.GOLD_FANFARE.get(), SoundSource.MASTER, 0.9f, 1.0f);
        }
    }
}
