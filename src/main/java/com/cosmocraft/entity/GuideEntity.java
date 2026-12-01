package com.cosmocraft.entity;

import com.cosmocraft.network.Payloads;
import com.cosmocraft.quest.QuestManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** A soldier of the Sanctuary who welcomes new arrivals and teaches the fast travel (prologue). */
public class GuideEntity extends NpcBase {
    public GuideEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        MobGear.costume(this, "sanctuary_guard");
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // NPCs saved before the costume existed get it back
        MobGear.costume(this, "sanctuary_guard");
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            String line = QuestManager.guideLine(serverPlayer);
            QuestManager.onTalk(serverPlayer, "guide");
            PacketDistributor.sendToPlayer(serverPlayer, new Payloads.OpenDialog(getId(), "guide", line));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
