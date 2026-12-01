package com.cosmocraft.entity;

import com.cosmocraft.network.Payloads;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.QuestManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Grand Master of the Sanctuary: awakens the Cosmo of new knights with the armor roulette. */
public class MasterEntity extends NpcBase {
    public MasterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        MobGear.costume(this, "pope");
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // NPCs saved before the costume existed get it back
        MobGear.costume(this, "pope");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return NpcBase.createAttributes();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            QuestManager.onTalk(serverPlayer, "master");
            boolean hasArmor = PlayerProgress.data(serverPlayer).hasArmor();
            PacketDistributor.sendToPlayer(serverPlayer, new Payloads.OpenMaster(getId(), hasArmor));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
