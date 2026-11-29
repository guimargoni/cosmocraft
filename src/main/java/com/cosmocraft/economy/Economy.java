package com.cosmocraft.economy;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Dracmas, the Shop and the crafting menu. Everything is validated here, on the server. */
public final class Economy {
    private Economy() {}

    // ---------------- Dracmas ----------------

    public static void give(ServerPlayer player, long amount) {
        if (amount <= 0) {
            return;
        }
        PlayerData data = PlayerProgress.data(player);
        data.setDracmas(data.dracmas() + amount);
    }

    /** Dracmas dropped by a defeated monster (more for the monsters of the mod). */
    public static void onKill(ServerPlayer killer, LivingEntity dead) {
        if (!(dead instanceof Enemy)) {
            return;
        }
        boolean modMob = "cosmocraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).getNamespace());
        double amount = dead.getMaxHealth() * (modMob ? CosmoConfig.DRACMAS_MOD_MOB.get() : CosmoConfig.DRACMAS_VANILLA_MOB.get());
        long value = Math.max(1, Math.round(amount * (0.8 + killer.getRandom().nextDouble() * 0.4)));
        give(killer, value);
        killer.displayClientMessage(Component.translatable("message.cosmocraft.dracmas_gain", value).withStyle(ChatFormatting.GOLD), true);
    }

    // ---------------- Shop ----------------

    public static int buyPrice(ShopCatalog.Entry entry) {
        return CosmoConfig.SHOP_PRICES.get(entry.key()).buy().get();
    }

    public static int sellPrice(ShopCatalog.Entry entry) {
        return CosmoConfig.SHOP_PRICES.get(entry.key()).sell().get();
    }

    private static ShopCatalog.Entry entry(String item, int category) {
        for (ShopCatalog.Entry e : ShopCatalog.DEFAULTS) {
            if (e.item().equals(item) && e.category().ordinal() == category) {
                return e;
            }
        }
        return null;
    }

    public static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Removes up to {@code amount} items from the main inventory; returns how many were removed. */
    public static int remove(Inventory inventory, Item item, int amount) {
        int left = amount;
        for (int i = 0; i < inventory.items.size() && left > 0; i++) {
            ItemStack stack = inventory.items.get(i);
            if (stack.is(item)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
        return amount - left;
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /**
     * Buy or sell from the Shop.
     *
     * @param quantity 1..64; for "sell all" pass -1
     */
    public static void trade(ServerPlayer player, String item, int category, int quantity, boolean buy) {
        ShopCatalog.Entry entry = entry(item, category);
        Item resolved = entry == null ? null : entry.resolve();
        if (resolved == null || quantity == 0 || quantity > 64) {
            return;
        }
        PlayerData data = PlayerProgress.data(player);
        if (buy) {
            int price = buyPrice(entry);
            if (price <= 0 || quantity < 0) {
                return;
            }
            long total = (long) price * quantity;
            if (data.dracmas() < total) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.not_enough_dracmas", total).withStyle(ChatFormatting.RED), true);
                player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6f, 1.0f);
                return;
            }
            data.setDracmas(data.dracmas() - total);
            int left = quantity;
            while (left > 0) {
                int n = Math.min(left, resolved.getDefaultMaxStackSize());
                giveItem(player, new ItemStack(resolved, n));
                left -= n;
            }
            player.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.6f, 1.2f);
        } else {
            int price = sellPrice(entry);
            if (price <= 0) {
                return;
            }
            int have = count(player.getInventory(), resolved);
            int amount = quantity < 0 ? have : Math.min(quantity, have);
            if (amount <= 0) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.nothing_to_sell").withStyle(ChatFormatting.RED), true);
                return;
            }
            int removed = remove(player.getInventory(), resolved, amount);
            data.setDracmas(data.dracmas() + (long) removed * price);
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 0.9f);
        }
        PlayerProgress.sync(player);
    }

    // ---------------- crafting ----------------

    public static boolean canCraft(Inventory inventory, CosmoRecipes.Recipe recipe) {
        for (CosmoRecipes.Ingredient ingredient : recipe.ingredients()) {
            if (count(inventory, ingredient.item().get()) < ingredient.count()) {
                return false;
            }
        }
        return true;
    }

    public static boolean craft(ServerPlayer player, String recipeId) {
        CosmoRecipes.Recipe recipe = CosmoRecipes.get(recipeId);
        if (recipe == null || !canCraft(player.getInventory(), recipe)) {
            return false;
        }
        for (CosmoRecipes.Ingredient ingredient : recipe.ingredients()) {
            remove(player.getInventory(), ingredient.item().get(), ingredient.count());
        }
        ItemStack result = recipe.result().get();
        giveItem(player, result);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.STAR_TWINKLE.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable("message.cosmocraft.crafted", result.getHoverName(), result.getCount()).withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    /** Automatic fusion: right-click on Star Fragments with at least 9 forms the key. */
    public static boolean fuseStarFragments(ServerPlayer player) {
        if (count(player.getInventory(), ModRegistries.STAR_FRAGMENT.get()) < 9) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.fusion_need",
                    count(player.getInventory(), ModRegistries.STAR_FRAGMENT.get())).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        return craft(player, "death_queen_key");
    }
}
