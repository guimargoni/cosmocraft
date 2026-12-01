package com.cosmocraft.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

/** Visible clothes of the human monsters (never dropped). */
public final class MobGear {
    private MobGear() {}

    /** A whole costume of the mod (the 4 pieces of a cloth model, e.g. "pope"), never dropped. */
    public static void costume(Mob mob, String cloth) {
        Item[] items = {com.cosmocraft.core.ModRegistries.CLOTH_HELMET.get(), com.cosmocraft.core.ModRegistries.CLOTH_CHESTPLATE.get(),
                com.cosmocraft.core.ModRegistries.CLOTH_LEGGINGS.get(), com.cosmocraft.core.ModRegistries.CLOTH_BOOTS.get()};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            ItemStack stack = new ItemStack(items[i]);
            stack.set(com.cosmocraft.core.ModRegistries.ARMOR_ID.get(), cloth);
            mob.setItemSlot(slots[i], stack);
            mob.setDropChance(slots[i], 0);
        }
    }

    /** @param color dye for leather (-1 = none) */
    public static void wear(Mob mob, EquipmentSlot slot, Item item, int color) {
        ItemStack stack = new ItemStack(item);
        if (color >= 0) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color, false));
        }
        mob.setItemSlot(slot, stack);
        mob.setDropChance(slot, 0);
    }
}
