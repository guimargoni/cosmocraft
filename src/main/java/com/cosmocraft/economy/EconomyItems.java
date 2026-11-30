package com.cosmocraft.economy;

import java.util.List;

import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Items of the economy: Star Fragment (fusion), the dungeon key and the Cosmo Essence. */
public final class EconomyItems {
    private EconomyItems() {}

    /** Star Fragment: 9 of them fuse into the key of the first dungeon (right-click). */
    public static class StarFragment extends Item {
        public StarFragment(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer serverPlayer && Economy.fuseStarFragments(serverPlayer)) {
                VfxSender.of(VfxType.TELEPORT).pos(player.position().add(0, 1, 0)).color(0xFFD54A).send(serverPlayer.serverLevel());
                return InteractionResultHolder.consume(stack);
            }
            return InteractionResultHolder.pass(stack);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            // a warning appears when 9 fragments are gathered
            if (!level.isClientSide && entity instanceof ServerPlayer player && player.tickCount % 200 == 0
                    && Economy.count(player.getInventory(), this) >= 9 && player.getInventory().items.indexOf(stack) == firstSlot(player)) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.fusion_ready").withStyle(ChatFormatting.GOLD), true);
            }
        }

        private int firstSlot(ServerPlayer player) {
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                if (player.getInventory().items.get(i).is(this)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.cosmocraft.star_fragment.tooltip").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Key that opens the Death Queen Island (tier 1 dungeon, task 4.6). */
    public static class DungeonKey extends Item {
        public DungeonKey(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.cosmocraft.death_queen_key.tooltip").withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }
    }

    /** Key dropped by the Black Leader: opens the treasure room of the island (right-click near the sealed door). */
    public static class TreasureKey extends Item {
        public TreasureKey(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp && (com.cosmocraft.world.dungeon.DungeonManager.useTreasureKey(sp) || com.cosmocraft.world.dungeon.RuinsManager.useTreasureKey(sp))) {
                stack.shrink(1);
                return InteractionResultHolder.consume(stack);
            }
            return InteractionResultHolder.pass(stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.cosmocraft.treasure_key.tooltip").withStyle(ChatFormatting.GOLD));
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }
    }

    /** Plain item with one line of description (Island Core). */
    public static class Tooltip extends Item {
        private final String key;

        public Tooltip(String key, Properties properties) {
            super(properties);
            this.key = key;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Cosmo Essence: refills the whole Cosmo bar. */
    public static class CosmoEssence extends Item {
        public CosmoEssence(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer serverPlayer) {
                PlayerData data = PlayerProgress.data(serverPlayer);
                float max = PlayerProgress.maxCosmo(data);
                if (data.cosmo() >= max) {
                    return InteractionResultHolder.fail(stack);
                }
                data.setCosmo(max);
                PlayerProgress.sync(serverPlayer);
                VfxSender.of(VfxType.CHARGE).entity(serverPlayer).color(0xFFE08A).duration(14).text(data.armorId()).send(serverPlayer.serverLevel());
                level.playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.COSMO_BURST.get(), SoundSource.PLAYERS, 0.9f, 1.2f);
                player.getCooldowns().addCooldown(this, 200);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.cosmocraft.cosmo_essence.tooltip").withStyle(ChatFormatting.GOLD));
        }
    }
}
