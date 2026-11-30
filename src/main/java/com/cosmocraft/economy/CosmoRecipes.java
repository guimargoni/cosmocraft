package com.cosmocraft.economy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.cosmocraft.core.ModRegistries;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Recipes of the mod's own crafting menu (DESIGN: "Servidor sem blocos e crafting"): no workbench,
 * not visible in the vanilla crafting table. Add new recipes here.
 */
public final class CosmoRecipes {
    public record Ingredient(Supplier<? extends Item> item, int count) {}

    public record Recipe(String id, Supplier<ItemStack> result, List<Ingredient> ingredients) {
        public Component name() {
            return Component.translatable("recipe.cosmocraft." + id);
        }
    }

    private static final Map<String, Recipe> BY_ID = new LinkedHashMap<>();

    static {
        add("death_queen_key", () -> new ItemStack(ModRegistries.DEATH_QUEEN_KEY.get()),
                List.of(new Ingredient(ModRegistries.STAR_FRAGMENT, 9)));
        add("silver_ruins_key", () -> new ItemStack(ModRegistries.SILVER_RUINS_KEY.get()),
                List.of(new Ingredient(ModRegistries.DUNGEON_CORE, 1), new Ingredient(ModRegistries.SHADOW_FRAGMENT, 6)));
        add("twelve_houses_key", () -> new ItemStack(ModRegistries.HOUSES_KEY.get()),
                List.of(new Ingredient(ModRegistries.SILVER_CORE, 1), new Ingredient(ModRegistries.STAR_FRAGMENT, 9)));
        add("healing_herb", () -> new ItemStack(ModRegistries.HEALING_HERB.get(), 3),
                List.of(new Ingredient(ModRegistries.STAR_FRAGMENT, 1), new Ingredient(() -> Items.BREAD, 1)));
        add("cosmo_essence", () -> new ItemStack(ModRegistries.COSMO_ESSENCE.get()),
                List.of(new Ingredient(ModRegistries.SHADOW_FRAGMENT, 2), new Ingredient(ModRegistries.STAR_FRAGMENT, 1)));
    }

    private CosmoRecipes() {}

    private static void add(String id, Supplier<ItemStack> result, List<Ingredient> ingredients) {
        BY_ID.put(id, new Recipe(id, result, ingredients));
    }

    public static Recipe get(String id) {
        return BY_ID.get(id);
    }

    public static List<Recipe> all() {
        return List.copyOf(BY_ID.values());
    }
}
