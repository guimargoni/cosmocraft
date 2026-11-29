package com.cosmocraft.economy;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Equipping Cosmo items and summing their bonuses. */
public final class GearManager {
    private GearManager() {}

    public static Item itemFor(Gear.Slot slot) {
        return switch (slot) {
            case AMULET -> ModRegistries.COSMO_AMULET.get();
            case BRACELET -> ModRegistries.COSMO_BRACELET.get();
            case RELIC -> ModRegistries.COSMO_RELIC.get();
        };
    }

    public static ItemStack stackOf(Gear gear) {
        ItemStack stack = new ItemStack(itemFor(gear.slotType()));
        stack.set(ModRegistries.GEAR.get(), gear);
        return stack;
    }

    /** A new random Cosmo item (drops, chests). */
    public static ItemStack random(RandomSource random, int luck) {
        Gear.Slot slot = Gear.Slot.values()[random.nextInt(3)];
        return stackOf(Gear.roll(slot, Gear.rollRarity(random, luck), random));
    }

    public static void equip(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof CosmoGearItem item)) {
            return;
        }
        Gear gear = CosmoGearItem.gearOf(stack);
        if (gear == null) {
            gear = Gear.roll(item.slot(), Gear.Rarity.COMMON, player.getRandom());
        }
        PlayerData data = PlayerProgress.data(player);
        Gear previous = data.gear(gear.slot());
        data.setGear(gear.slot(), gear);
        stack.shrink(1);
        if (previous != null) {
            ItemStack back = stackOf(previous);
            if (!player.getInventory().add(back)) {
                player.drop(back, false);
            }
        }
        PlayerProgress.applyModifiers(player);
        PlayerProgress.sync(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_GOLD.value(), SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(Component.translatable("message.cosmocraft.gear_equipped", gear.name()).withStyle(ChatFormatting.AQUA), true);
    }

    public static void unequip(ServerPlayer player, int slot) {
        PlayerData data = PlayerProgress.data(player);
        Gear gear = data.gear(slot);
        if (gear == null) {
            return;
        }
        data.setGear(slot, null);
        ItemStack back = stackOf(gear);
        if (!player.getInventory().add(back)) {
            player.drop(back, false);
        }
        PlayerProgress.applyModifiers(player);
        PlayerProgress.sync(player);
    }

    /** Sum of a stat over every equipped item. */
    public static float bonus(PlayerData data, Gear.StatType type) {
        float sum = 0;
        for (int i = 0; i < 3; i++) {
            Gear gear = data.gear(i);
            if (gear != null) {
                sum += gear.get(type);
            }
        }
        return sum;
    }
}
