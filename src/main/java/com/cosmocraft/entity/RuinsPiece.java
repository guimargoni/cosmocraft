package com.cosmocraft.entity;

import com.cosmocraft.world.dungeon.RuinsManager;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Interactive pieces of the Silver Ruins: a constellation pillar (right-click to light its star; the order
 * matters) or a wind crystal (hit it three times to break it, it feeds the barrier of the Silver Saint).
 */
public class RuinsPiece extends NpcBase {
    public static final int PILLAR = 0, CRYSTAL = 1;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(RuinsPiece.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(RuinsPiece.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(RuinsPiece.class, EntityDataSerializers.INT);
    public int index;
    public int runId;

    public RuinsPiece(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, PILLAR);
        builder.define(LIT, false);
        builder.define(HITS, 0);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public void setKind(int kind) {
        entityData.set(KIND, kind);
    }

    public boolean lit() {
        return entityData.get(LIT);
    }

    public void setLit(boolean lit) {
        entityData.set(LIT, lit);
    }

    public int hits() {
        return entityData.get(HITS);
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (kind() == PILLAR && player instanceof ServerPlayer sp) {
            RuinsManager.onPillar(sp, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Crystals take three hits from a player (any damage), pillars nothing. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (kind() != CRYSTAL || level().isClientSide || !(source.getEntity() instanceof Player) || invulnerableTime > 0) {
            return false;
        }
        invulnerableTime = 8;
        entityData.set(HITS, hits() + 1);
        RuinsManager.onCrystalHit(this, hits() >= 3);
        if (hits() >= 3) {
            discard();
        }
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return kind() != CRYSTAL;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind());
        tag.putBoolean("Lit", lit());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(tag.getInt("Kind"));
        setLit(tag.getBoolean("Lit"));
    }

    @Override
    public boolean isPickable() {
        return true;
    }
}
