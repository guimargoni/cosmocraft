package com.cosmocraft.economy;

import java.util.List;

import com.cosmocraft.core.ModRegistries;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Cosmo item (amulet, bracelet or relic). Right-click equips it in its slot. Items bought in the Shop come
 * without rolled bonuses and get a Common roll when first equipped.
 */
public class CosmoGearItem extends Item {
    private final Gear.Slot slot;

    public CosmoGearItem(Gear.Slot slot, Properties properties) {
        super(properties);
        this.slot = slot;
    }

    public Gear.Slot slot() {
        return slot;
    }

    public static Gear gearOf(ItemStack stack) {
        return stack.get(ModRegistries.GEAR.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            GearManager.equip(serverPlayer, stack);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        Gear gear = gearOf(stack);
        return gear != null ? gear.name() : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Gear gear = gearOf(stack);
        tooltip.add(Component.translatable("gear.cosmocraft.slot." + slot.name().toLowerCase()).withStyle(ChatFormatting.GRAY));
        if (gear == null) {
            tooltip.add(Component.translatable("gear.cosmocraft.unidentified").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            return;
        }
        tooltip.add(gear.rarityType().displayName());
        for (Gear.Stat stat : gear.stats()) {
            tooltip.add(stat.describe().withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("gear.cosmocraft.lore." + slot.name().toLowerCase() + "." + gear.lore())
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("gear.cosmocraft.equip_hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        Gear gear = gearOf(stack);
        return gear != null && gear.rarity() >= Gear.Rarity.EPIC.ordinal();
    }
}
