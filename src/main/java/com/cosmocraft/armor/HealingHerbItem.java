package com.cosmocraft.armor;

import java.util.List;

import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Rodorio herb: heals at once and restores a little Cosmo (dropped by renegades and hunters). */
public class HealingHerbItem extends Item {
    public static final float HEAL = 6;
    public static final float COSMO = 15;

    public HealingHerbItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getHealth() >= player.getMaxHealth()) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.heal(HEAL);
            PlayerData data = PlayerProgress.data(serverPlayer);
            data.setCosmo(Math.min(PlayerProgress.maxCosmo(data), data.cosmo() + COSMO));
            VfxSender.of(VfxType.AURA).entity(serverPlayer).color(0x7FFF9A).duration(16).text("pulse").send(serverPlayer.serverLevel());
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8f, 1.2f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.4f);
            player.getCooldowns().addCooldown(this, 40);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.cosmocraft.healing_herb.tooltip", (int) HEAL / 2, (int) COSMO).withStyle(ChatFormatting.GREEN));
    }
}
