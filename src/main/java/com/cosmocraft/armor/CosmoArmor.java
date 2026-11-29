package com.cosmocraft.armor;

import java.util.List;

import com.cosmocraft.Cosmocraft;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Definition of one armor (cloth): its tier, Cosmo color, constellation and the ids of its 5 techniques.
 *
 * @param color     main Cosmo color (RGB)
 * @param accent    secondary color used in particles and the armor texture
 * @param knight    translation suffix of the canon owner (shown in the roulette)
 */
public record CosmoArmor(String id, ArmorTier tier, int color, int accent, Constellation constellation,
                         List<String> techniques, String knight) {

    public Component displayName() {
        return Component.translatable("armor.cosmocraft." + id);
    }

    public Component knightName() {
        return Component.translatable("knight.cosmocraft." + knight);
    }

    public ResourceLocation techniqueId(int slot) {
        return Cosmocraft.id(techniques.get(slot));
    }

    public ResourceLocation armorTexture() {
        return Cosmocraft.id("textures/armor/" + id + ".png");
    }

    public ResourceLocation portraitTexture() {
        return Cosmocraft.id("textures/gui/portrait/" + id + ".png");
    }
}
