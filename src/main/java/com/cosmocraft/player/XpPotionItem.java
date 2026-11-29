package com.cosmocraft.player;

import java.util.List;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Experience potion (like the XP potions of Black Clover Republic): monsters drop them instead of giving XP
 * directly. One click drinks one at once (no drinking time), Shift + click drinks the whole stack.
 * Four tiers; the XP of each tier is in the config.
 */
public class XpPotionItem extends Item {
    public static final int TIERS = 4;
    private static final int[] COLORS = {0x6BE36B, 0x4FB8FF, 0xB46BFF, 0xFFD54A};
    private final int tier;

    public XpPotionItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    public static long xpOf(int tier) {
        return CosmoConfig.XP_POTION_VALUES[tier].get();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            int count = player.isShiftKeyDown() ? stack.getCount() : 1;
            long xp = xpOf(tier) * count;
            PlayerProgress.addXp(sp, xp);
            PlayerProgress.sync(sp);
            sp.displayClientMessage(Component.translatable("message.cosmocraft.xp_gain", xp).withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8f, 1.2f + tier * 0.1f);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.STAR_TWINKLE.get(), SoundSource.PLAYERS, 0.5f, 1.0f + tier * 0.15f);
            VfxSender.of(VfxType.AURA).entity(sp).color(COLORS[tier]).duration(12).send(sp.serverLevel());
            if (!player.isCreative()) {
                stack.shrink(count);
            }
            player.getCooldowns().addCooldown(this, 2);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.cosmocraft.xp_potion.tooltip", xpOf(tier)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.cosmocraft.xp_potion.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier >= 2;
    }

    /** Turns the XP of a kill into potions: the biggest tiers first, the rest as a chance of a small one. */
    public static void dropFor(LivingEntity dead, long xp) {
        var random = dead.getRandom();
        for (int t = TIERS - 1; t >= 0 && xp > 0; t--) {
            long value = Math.max(1, xpOf(t));
            long n = xp / value;
            if (t == 0 && random.nextDouble() < (xp % value) / (double) value) {
                n++;
            }
            if (n > 0) {
                dead.spawnAtLocation(new ItemStack(ModRegistries.XP_POTIONS.get(t).get(), (int) Math.min(64, n)));
                xp -= n * value;
            }
        }
    }
}
