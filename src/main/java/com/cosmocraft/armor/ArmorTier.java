package com.cosmocraft.armor;

import net.minecraft.ChatFormatting;

/** Armor tiers. Roulette chances and attribute bonuses per tier live in {@link com.cosmocraft.core.CosmoConfig}. */
public enum ArmorTier {
    BRONZE("bronze", 0xD08A4A, ChatFormatting.GOLD),
    SILVER("silver", 0xD8E0EA, ChatFormatting.GRAY),
    GOLD("gold", 0xFFD54A, ChatFormatting.YELLOW);

    private final String id;
    private final int color;
    private final ChatFormatting formatting;

    ArmorTier(String id, int color, ChatFormatting formatting) {
        this.id = id;
        this.color = color;
        this.formatting = formatting;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public ChatFormatting formatting() {
        return formatting;
    }

    public String translationKey() {
        return "tier.cosmocraft." + id;
    }
}
