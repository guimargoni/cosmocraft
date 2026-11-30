package com.cosmocraft.entity;

import com.cosmocraft.world.dungeon.DungeonManager;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Dungeon altar: at the Sanctuary it opens the Death Queen Island (with the key or 9 Star Fragments);
 * inside the island ({@code exit = true}) it sends the group home. An entity, so it works in Adventure mode.
 */
public class DungeonAltarEntity extends NpcBase {
    private static final EntityDataAccessor<Boolean> EXIT = SynchedEntityData.defineId(DungeonAltarEntity.class, EntityDataSerializers.BOOLEAN);

    public DungeonAltarEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EXIT, false);
    }

    public boolean isExit() {
        return entityData.get(EXIT);
    }

    public void setExit(boolean exit) {
        entityData.set(EXIT, exit);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (isExit()) {
                if (DungeonManager.runOf(serverPlayer) != null) {
                    DungeonManager.leave(serverPlayer);
                }
            } else {
                DungeonManager.openAltar(serverPlayer, this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Exit", isExit());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setExit(tag.getBoolean("Exit"));
    }

    @Override
    public boolean isPickable() {
        return true;
    }
}
