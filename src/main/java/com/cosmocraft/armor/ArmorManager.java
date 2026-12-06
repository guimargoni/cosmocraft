package com.cosmocraft.armor;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Putting on and storing the armor, and keeping the cloth pieces consistent with the player data. */
public final class ArmorManager {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ArmorManager() {}

    private static ClothArmorItem pieceFor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ModRegistries.CLOTH_HELMET.get();
            case CHEST -> ModRegistries.CLOTH_CHESTPLATE.get();
            case LEGS -> ModRegistries.CLOTH_LEGGINGS.get();
            default -> ModRegistries.CLOTH_BOOTS.get();
        };
    }

    public static void toggle(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        if (!data.hasArmor()) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.no_armor").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (data.armorEquipped()) {
            unequip(player, true);
        } else {
            equip(player);
        }
    }

    public static void equip(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        CosmoArmor armor = data.armor();
        if (armor == null || player.isSpectator()) {
            return;
        }
        for (EquipmentSlot slot : SLOTS) {
            ItemStack current = player.getItemBySlot(slot);
            if (!current.isEmpty() && !(current.getItem() instanceof ClothArmorItem)) {
                if (!player.getInventory().add(current.copy())) {
                    player.drop(current.copy(), false);
                }
            }
            player.setItemSlot(slot, ClothArmorItem.piece(pieceFor(slot), armor));
        }
        float[] kept = keepRatios(player, data);
        data.setArmorEquipped(true);
        PlayerProgress.applyModifiers(player);
        restoreRatios(player, data, kept);
        PlayerProgress.sync(player);
        VfxSender.of(VfxType.ARMOR_EQUIP).entity(player).color(armor.color()).duration(30).text(armor.id()).send(player.serverLevel());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.0f, 0.8f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.ARMOR_ASSEMBLE.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
    }

    public static void unequip(ServerPlayer player, boolean effects) {
        PlayerData data = PlayerProgress.data(player);
        float[] kept = keepRatios(player, data);
        removePieces(player);
        data.setArmorEquipped(false);
        // the buffs of the techniques belong to the cloth: they end with it (no shield or power carried to another cloth)
        data.buffs.keySet().removeIf(b -> b != com.cosmocraft.player.Buff.SEVENTH_SENSE && b != com.cosmocraft.player.Buff.LIBRA_WEAPONS);
        PlayerProgress.applyModifiers(player);
        restoreRatios(player, data, kept);
        PlayerProgress.sync(player);
        CosmoArmor armor = data.armor();
        if (effects && armor != null) {
            VfxSender.of(VfxType.ARMOR_REMOVE).entity(player).color(armor.color()).duration(20).send(player.serverLevel());
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1.0f, 0.7f);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.ARMOR_REMOVE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    /**
     * Vida and Cosmo as fractions of their maximum before the cloth changes: the cloth changes the maximum, the
     * fraction stays (no Vida or Cosmo lost, nothing gained by taking the cloth off and on again).
     */
    private static float[] keepRatios(ServerPlayer player, PlayerData data) {
        float max = player.getMaxHealth(), cosmoMax = PlayerProgress.maxCosmo(data);
        return new float[] {max > 0 ? player.getHealth() / max : 1, cosmoMax > 0 ? data.cosmo() / cosmoMax : 1};
    }

    private static void restoreRatios(ServerPlayer player, PlayerData data, float[] kept) {
        if (player.isAlive() && player.getHealth() > 0) {
            player.setHealth(Math.max(1, Math.min(player.getMaxHealth(), kept[0] * player.getMaxHealth())));
        }
        data.setCosmo(Math.min(PlayerProgress.maxCosmo(data), kept[1] * PlayerProgress.maxCosmo(data)));
    }

    private static void removePieces(ServerPlayer player) {
        for (EquipmentSlot slot : SLOTS) {
            if (player.getItemBySlot(slot).getItem() instanceof ClothArmorItem) {
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    /** Changes the armor of the player (roulette, reroll, admin). Points are not touched here. */
    public static void switchArmor(ServerPlayer player, CosmoArmor armor, boolean equipAfter) {
        PlayerData data = PlayerProgress.data(player);
        boolean wasEquipped = data.armorEquipped();
        if (wasEquipped) {
            unequip(player, false);
        }
        data.setArmorId(armor.id());
        if (!data.isUnlocked(armor.id(), 0)) {
            data.unlock(armor.id(), 0);
        }
        // no urn item: the armor lives in the Cosmo of the player and is called with R (decision of 30/11/2026)
        removeUrns(player);
        if (equipAfter || wasEquipped) {
            equip(player);
        } else {
            PlayerProgress.applyModifiers(player);
            PlayerProgress.sync(player);
        }
    }

    private static void removeUrns(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof UrnItem) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** Called every few ticks: if a piece was taken off by hand, the whole armor goes back to the urn. */
    public static void validate(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        CosmoArmor armor = data.armor();
        if (data.armorEquipped()) {
            boolean complete = armor != null;
            if (complete) {
                for (EquipmentSlot slot : SLOTS) {
                    ItemStack stack = player.getItemBySlot(slot);
                    if (!(stack.getItem() instanceof ClothArmorItem) || ClothArmorItem.armorOf(stack) != armor) {
                        complete = false;
                        break;
                    }
                }
            }
            if (!complete) {
                unequip(player, true);
            }
        } else {
            for (EquipmentSlot slot : SLOTS) {
                if (player.getItemBySlot(slot).getItem() instanceof ClothArmorItem) {
                    player.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
        }
    }
}
