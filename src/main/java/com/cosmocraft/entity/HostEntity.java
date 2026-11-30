package com.cosmocraft.entity;

import com.cosmocraft.world.act1.Act1;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Host of the Galactic War at the Colosseum (Act 1): tells the story and calls the next opponent. */
public class HostEntity extends NpcBase {
    public HostEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            Act1.talkToHost(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
