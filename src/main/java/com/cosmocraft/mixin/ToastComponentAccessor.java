package com.cosmocraft.mixin;

import java.util.BitSet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.components.toasts.ToastComponent;

/** Which toast slots (32 GUI pixels each, top-right corner) are in use: the quest tracker moves below them (audit Q04). */
@Mixin(ToastComponent.class)
public interface ToastComponentAccessor {
    @Accessor("occupiedSlots")
    BitSet cosmocraft$occupiedSlots();
}
