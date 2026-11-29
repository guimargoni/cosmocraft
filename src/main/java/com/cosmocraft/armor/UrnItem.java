package com.cosmocraft.armor;

import java.util.List;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The Pandora Box of an armor. Using it puts on or stores the armor (same as the R key). */
public class UrnItem extends Item {
    public UrnItem(Properties properties) {
        super(properties);
    }

    public static ItemStack forArmor(CosmoArmor armor) {
        ItemStack stack = new ItemStack(ModRegistries.URN.get());
        stack.set(ModRegistries.ARMOR_ID.get(), armor.id());
        return stack;
    }

    public static CosmoArmor armorOf(ItemStack stack) {
        return CosmoArmors.get(stack.get(ModRegistries.ARMOR_ID.get()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        CosmoArmor armor = armorOf(stack);
        if (armor == null) {
            return InteractionResultHolder.fail(stack);
        }
        PlayerData data = PlayerProgress.data(serverPlayer);
        if (!armor.id().equals(data.armorId())) {
            if (serverPlayer.isCreative()) {
                ArmorManager.switchArmor(serverPlayer, armor, false);
            } else {
                serverPlayer.displayClientMessage(Component.translatable("message.cosmocraft.not_your_urn", armor.knightName())
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
        }
        ArmorManager.toggle(serverPlayer);
        serverPlayer.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        CosmoArmor armor = armorOf(stack);
        if (armor == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.cosmocraft.urn.named", armor.displayName()).withStyle(armor.tier().formatting());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CosmoArmor armor = armorOf(stack);
        if (armor != null) {
            tooltip.add(Component.translatable(armor.tier().translationKey()).withStyle(armor.tier().formatting()));
            tooltip.add(armor.knightName().copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        tooltip.add(Component.translatable("item.cosmocraft.urn.tooltip").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        CosmoArmor armor = armorOf(stack);
        return armor != null && armor.tier() == ArmorTier.GOLD;
    }
}
