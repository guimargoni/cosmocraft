package com.cosmocraft.player;

import java.util.List;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModParticles;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Celestial Feather (DESIGN: "Locomoção"): use it to fly for a while (2 minutes by default), then it needs to
 * recharge. Works in Adventure mode. The end of the flight gives a short slow fall so nobody dies of it.
 */
public class CelestialFeatherItem extends Item {
    public CelestialFeatherItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(stack);
        }
        PlayerData data = PlayerProgress.data(sp);
        long now = sp.serverLevel().getGameTime();
        if (data.flightUntil() > now) {
            sp.displayClientMessage(Component.translatable("message.cosmocraft.feather_active", (data.flightUntil() - now) / 20).withStyle(ChatFormatting.AQUA), true);
            return InteractionResultHolder.fail(stack);
        }
        int seconds = CosmoConfig.FEATHER_SECONDS.get();
        data.setFlightUntil(now + seconds * 20L);
        sp.getAbilities().mayfly = true;
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
        sp.getCooldowns().addCooldown(this, (seconds + CosmoConfig.FEATHER_COOLDOWN_SECONDS.get()) * 20);
        sp.displayClientMessage(Component.translatable("message.cosmocraft.feather_start", seconds).withStyle(ChatFormatting.AQUA), true);
        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.WIND.get(), SoundSource.PLAYERS, 1.0f, 1.3f);
        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.8f, 1.4f);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(sp.position()).color(0xFFFFFF).duration(20).send(sp.serverLevel());
        return InteractionResultHolder.consume(stack);
    }

    /** Every tick for each player: feathers while flying, warning at the end, then lands softly. */
    public static void tick(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        long until = data.flightUntil();
        if (until <= 0) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now < until && player.level().dimension().equals(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION)) {
            until = now; // the feather does not work inside dungeons
            player.displayClientMessage(Component.translatable("message.cosmocraft.feather_dungeon").withStyle(ChatFormatting.RED), true);
        }
        if (now < until) {
            if (!player.getAbilities().mayfly) {
                // after a respawn or a dimension change the ability is reset: give it back
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
            }
            if (player.getAbilities().flying && now % 3 == 0) {
                player.serverLevel().sendParticles(new ModParticles.Options(ModParticles.FEATHER.get(), 0xFFFFFF, 0.35f, 30, 0.01f),
                        player.getX(), player.getY() + 0.8, player.getZ(), 1, 0.3, 0.2, 0.3, 0.01);
            }
            long left = (until - now) / 20;
            if ((until - now) % 20 == 0 && (left == 10 || left == 5 || left <= 3 && left > 0)) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.feather_ending", left).withStyle(ChatFormatting.YELLOW), true);
            }
            return;
        }
        data.setFlightUntil(0);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false, true));
        }
        player.displayClientMessage(Component.translatable("message.cosmocraft.feather_end").withStyle(ChatFormatting.GRAY), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.cosmocraft.celestial_feather.tooltip", CosmoConfig.FEATHER_SECONDS.get(),
                CosmoConfig.FEATHER_COOLDOWN_SECONDS.get()).withStyle(ChatFormatting.AQUA));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
