package com.cosmocraft.economy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Items of the Shop (DESIGN: "Moeda e lojas"), by category, with default prices in Dracmas.
 * Prices are written to the server config the first time; the config values are the ones used.
 */
public final class ShopCatalog {
    public enum Category { FOOD, DROPS, MATERIALS, CONSUMABLES, COSMO_ITEMS }

    /** @param buy price to buy one (0 = not sold), @param sell price paid for one (0 = not bought) */
    public record Entry(Category category, String item, int buy, int sell) {
        public Item resolve() {
            Item value = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
            return value == Items.AIR ? null : value;
        }

        /** Config key (item id without the namespace separator). */
        public String key() {
            return item.replace(':', '_');
        }
    }

    public static final List<Entry> DEFAULTS = new ArrayList<>();

    static {
        // food
        add(Category.FOOD, "minecraft:bread", 4, 1);
        add(Category.FOOD, "minecraft:cooked_beef", 8, 2);
        add(Category.FOOD, "minecraft:cooked_chicken", 6, 2);
        add(Category.FOOD, "minecraft:baked_potato", 3, 1);
        add(Category.FOOD, "minecraft:golden_carrot", 20, 5);
        add(Category.FOOD, "minecraft:apple", 3, 1);
        // monster drops (bought by the shop)
        add(Category.DROPS, "cosmocraft:star_fragment", 0, 12);
        add(Category.DROPS, "cosmocraft:shadow_fragment", 0, 30);
        add(Category.DROPS, "minecraft:rotten_flesh", 0, 1);
        add(Category.DROPS, "minecraft:bone", 0, 2);
        add(Category.DROPS, "minecraft:string", 0, 2);
        add(Category.DROPS, "minecraft:gunpowder", 0, 4);
        add(Category.DROPS, "minecraft:spider_eye", 0, 3);
        // materials
        add(Category.MATERIALS, "minecraft:iron_nugget", 2, 1);
        add(Category.MATERIALS, "minecraft:iron_ingot", 18, 6);
        add(Category.MATERIALS, "minecraft:gold_ingot", 30, 10);
        add(Category.MATERIALS, "minecraft:copper_ingot", 8, 2);
        add(Category.MATERIALS, "minecraft:diamond", 200, 60);
        add(Category.MATERIALS, "minecraft:amethyst_shard", 15, 4);
        // consumables
        // experience potions: bought for 1 Dracma per XP, sold for a fifth of that (keys and Destiny Stones are never sold)
        add(Category.CONSUMABLES, "cosmocraft:xp_potion_minor", 10, 2);
        add(Category.CONSUMABLES, "cosmocraft:xp_potion_common", 50, 10);
        add(Category.CONSUMABLES, "cosmocraft:xp_potion_greater", 200, 40);
        add(Category.CONSUMABLES, "cosmocraft:xp_potion_supreme", 1000, 200);
        add(Category.CONSUMABLES, "cosmocraft:healing_herb", 25, 6);
        add(Category.CONSUMABLES, "cosmocraft:cosmo_essence", 90, 20);
        add(Category.CONSUMABLES, "minecraft:torch", 1, 0);
        add(Category.CONSUMABLES, "minecraft:arrow", 2, 0);
        add(Category.CONSUMABLES, "minecraft:ender_pearl", 40, 15);
        // common Cosmo items (bonuses rolled when equipped)
        add(Category.COSMO_ITEMS, "cosmocraft:cosmo_amulet", 150, 30);
        add(Category.COSMO_ITEMS, "cosmocraft:cosmo_bracelet", 150, 30);
        add(Category.COSMO_ITEMS, "cosmocraft:cosmo_relic", 150, 30);
    }

    private ShopCatalog() {}

    private static void add(Category category, String item, int buy, int sell) {
        DEFAULTS.add(new Entry(category, item, buy, sell));
    }

    public static List<Entry> of(Category category) {
        return DEFAULTS.stream().filter(e -> e.category() == category).toList();
    }
}
