package com.cosmocraft.entity;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A person of Rodorio (DESIGN: "Rodório com vida"): the smith, the baker, the children... Each has a role (its look,
 * name and lines), a place of work where it spends the day walking a little around, and a home where it goes at
 * night (opening the doors). It cannot be hurt. Talking to it is handled by {@link com.cosmocraft.world.Rodorio}.
 */
public class VillagerNpc extends NpcBase {
    private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(VillagerNpc.class, EntityDataSerializers.STRING);

    private BlockPos work = BlockPos.ZERO, home = BlockPos.ZERO;
    private int wander = 3;
    private boolean nightOwl = false;

    public VillagerNpc(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanPassDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROLE, "elder");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 6.0f, 0.6f));
        goalSelector.addGoal(2, new DailyRoutineGoal(this));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** Sets who this is and where it lives and works. Guards and the innkeeper stay at their post at night. */
    public void setup(String role, BlockPos work, BlockPos home, int wander, boolean nightOwl) {
        entityData.set(ROLE, role);
        this.work = work;
        this.home = home;
        this.wander = wander;
        this.nightOwl = nightOwl;
        if (isChild()) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.62);
        }
        if (role.startsWith("guard") || role.startsWith("sentry")) {
            MobGear.costume(this, "sanctuary_guard");
        }
    }

    public String role() {
        return entityData.get(ROLE);
    }

    public boolean isChild() {
        String role = role();
        return role.equals("boy") || role.equals("girl");
    }

    /** The texture and the dialog name: guards wear the Sanctuary guard look. */
    public String look() {
        String role = role();
        return role.startsWith("guard") ? "guard" : role.startsWith("sentry") ? "sentry" : role.startsWith("spectator_") ? role.substring(10) : role;
    }

    /** Whose lines this person says: the spectators of the Colosseum all cheer the same way. */
    public String voice() {
        return role().startsWith("spectator_") ? "spectator" : look();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            getNavigation().stop();
            getLookControl().setLookAt(player);
            com.cosmocraft.world.Rodorio.talk(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Role", role());
        tag.put("Work", NbtUtils.writeBlockPos(work));
        tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putInt("Wander", wander);
        tag.putBoolean("NightOwl", nightOwl);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        String role = tag.getString("Role");
        BlockPos w = NbtUtils.readBlockPos(tag, "Work").orElse(blockPosition());
        BlockPos h = NbtUtils.readBlockPos(tag, "Home").orElse(w);
        setup(role.isEmpty() ? "elder" : role, w, h, tag.getInt("Wander"), tag.getBoolean("NightOwl"));
    }

    /** By day: at work, strolling a little around it. By night: at home (except the night owls). */
    static class DailyRoutineGoal extends Goal {
        private final VillagerNpc npc;
        private int cooldown = 0;

        DailyRoutineGoal(VillagerNpc npc) {
            this.npc = npc;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (npc.work.equals(BlockPos.ZERO) || --cooldown > 0) {
                return false;
            }
            cooldown = 20 + npc.random.nextInt(40);
            return true;
        }

        @Override
        public void start() {
            boolean night = npc.level().isNight() && !npc.nightOwl;
            BlockPos spot = night ? npc.home : npc.work;
            double d = Math.sqrt(npc.distanceToSqr(Vec3.atBottomCenterOf(spot)));
            if (d > 40) {
                npc.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5); // lost (a chunk reload): back home
                return;
            }
            if (d > (night ? 1.5 : npc.wander + 1)) {
                npc.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.6);
            } else if (!night && npc.wander > 0 && npc.random.nextInt(3) == 0) {
                int x = spot.getX() + npc.random.nextInt(npc.wander * 2 + 1) - npc.wander;
                int z = spot.getZ() + npc.random.nextInt(npc.wander * 2 + 1) - npc.wander;
                npc.getNavigation().moveTo(x + 0.5, spot.getY(), z + 0.5, npc.isChild() ? 0.8 : 0.45);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !npc.getNavigation().isDone();
        }
    }
}
