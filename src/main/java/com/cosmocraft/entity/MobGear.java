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
