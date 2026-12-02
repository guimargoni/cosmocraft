package com.cosmocraft.entity;

import com.cosmocraft.world.FastTravel;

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
 * Athena statue: a fast travel point (DESIGN: "Fast travel"). It is an entity, not a block, so it works on
 * servers in Adventure mode. Right-click activates it for the player and opens the travel map.
 */
public class AthenaStatueEntity extends NpcBase {
    private static final EntityDataAccessor<String> STATUE_ID = SynchedEntityData.defineId(AthenaStatueEntity.class, EntityDataSerializers.STRING);

    public AthenaStatueEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATUE_ID, "");
    }

    public String statueId() {
        return entityData.get(STATUE_ID);
    }

    public void setStatueId(String id) {
        entityData.set(STATUE_ID, id);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && statueId().equals(com.cosmocraft.world.SanctuaryHub.COLOSSUS)) {
            com.cosmocraft.world.SanctuaryHub.colossusClicked(serverPlayer);
        } else if (player instanceof ServerPlayer serverPlayer) {
            FastTravel.interact(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("StatueId", statueId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setStatueId(tag.getString("StatueId"));
    }

    @Override
    public void tick() {
        super.tick();
        // the saved position of the statue is the truth (fixes of older worlds move it while its chunk is unloaded)
        if (!level().isClientSide && tickCount % 40 == 0 && !statueId().isEmpty()) {
            var statue = com.cosmocraft.world.WorldData.get(level().getServer()).statue(statueId());
            if (statue != null && statue.pos().dimension().equals(level().dimension()) && blockPosition().distSqr(statue.pos().pos()) > 4) {
                teleportTo(statue.pos().pos().getX() + 0.5, statue.pos().pos().getY(), statue.pos().pos().getZ() + 0.5);
            }
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }
}
