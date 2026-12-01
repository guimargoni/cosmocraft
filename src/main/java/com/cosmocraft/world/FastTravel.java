package com.cosmocraft.world;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.entity.AthenaStatueEntity;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.QuestManager;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Athena statues: activation, the travel map data and the trip itself. Server side. */
public final class FastTravel {
    private FastTravel() {}

    /** Right-click on a statue: activate it the first time, then open the map. */
    public static void interact(ServerPlayer player, AthenaStatueEntity statue) {
        String id = statue.statueId();
        WorldData world = WorldData.get(player.server);
        if (id.isEmpty() || world.statue(id) == null) {
            return;
        }
        activate(player, id);
        PacketDistributor.sendToPlayer(player, new Payloads.OpenMap(id));
    }

    public static void activate(ServerPlayer player, String id) {
        PlayerData data = PlayerProgress.data(player);
        WorldData.Statue statue = WorldData.get(player.server).statue(id);
        if (statue != null) {
            data.setLastStatue(id);
        }
        if (statue == null || !data.activateStatue(id)) {
            return;
        }
        Vec3 pos = Vec3.atBottomCenterOf(statue.pos().pos());
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(pos).color(0xFFE8A0).duration(40).send(player.serverLevel());
        player.level().playSound(null, pos.x, pos.y, pos.z, com.cosmocraft.core.ModSounds.STATUE.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        player.displayClientMessage(Component.translatable("message.cosmocraft.statue_activated", Component.translatable(statue.name()))
                .withStyle(ChatFormatting.GOLD), false);
        QuestManager.onActivate(player, id);
        PlayerProgress.sync(player);
    }

    /** After dying without a bed: back to the last statue activated or used. */
    public static void respawnAtStatue(ServerPlayer player) {
        PlayerData data = PlayerProgress.data(player);
        WorldData.Statue statue = WorldData.get(player.server).statue(data.lastStatue());
        if (statue == null || player.getRespawnPosition() != null) {
            return;
        }
        ServerLevel target = player.server.getLevel(statue.pos().dimension());
        if (target == null) {
            return;
        }
        BlockPos land = landing(target, statue.pos().pos());
        TravelLoading.show(player, target, land, statue.name(), false);
        player.teleportTo(target, land.getX() + 0.5, land.getY(), land.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
    }

    /**
     * Where a player arrives at a statue: on the ground two blocks in front of it. The chunk is loaded first (an
     * unloaded chunk reports the bottom of the world as its ground, which dropped players into the void).
     */
    public static BlockPos landing(ServerLevel level, BlockPos base) {
        int x = base.getX() + 2, z = base.getZ();
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() + 1 || Math.abs(y - base.getY()) > 12) {
            y = base.getY(); // the ground looks wrong: stand at the statue's own height
        }
        return new BlockPos(x, y, z);
    }

    /** Safety net: a player who falls below the world (overworld) is put back at the last statue or the spawn. */
    public static void rescueFromVoid(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD || player.getY() > level.getMinBuildHeight() - 6
                || player.isSpectator()) {
            return;
        }
        WorldData.Statue statue = WorldData.get(player.server).statue(PlayerProgress.data(player).lastStatue());
        BlockPos land;
        if (statue != null && statue.pos().dimension() == level.dimension()) {
            land = landing(level, statue.pos().pos());
        } else {
            BlockPos spawn = level.getSharedSpawnPos();
            level.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
            land = new BlockPos(spawn.getX(), level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()), spawn.getZ());
        }
        player.teleportTo(level, land.getX() + 0.5, land.getY(), land.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    /** Trip to an activated statue (from the map). */
    public static void travel(ServerPlayer player, String id) {
        PlayerData data = PlayerProgress.data(player);
        WorldData.Statue statue = WorldData.get(player.server).statue(id);
        if (statue == null || !data.statues().contains(id)) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (data.travelCooldownEnd() > now) {
            player.displayClientMessage(Component.translatable("message.cosmocraft.travel_cooldown",
                    (data.travelCooldownEnd() - now + 19) / 20).withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel target = player.server.getLevel(statue.pos().dimension());
        if (target == null) {
            return;
        }
        Vec3 from = player.position();
        VfxSender.of(VfxType.TELEPORT).pos(from.add(0, 1, 0)).color(0xFFE8A0).send(player.serverLevel());
        // land in front of the statue, on the ground
        BlockPos land = landing(target, statue.pos().pos());
        TravelLoading.show(player, target, land, statue.name(), true);
        player.teleportTo(target, land.getX() + 0.5, land.getY(), land.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        data.setTravelCooldownEnd(target.getGameTime() + CosmoConfig.FAST_TRAVEL_COOLDOWN.get() * 20L);
        data.setLastStatue(id);
        VfxSender.of(VfxType.TELEPORT).pos(player.position().add(0, 1, 0)).color(0xFFE8A0).send(target);
        VfxSender.of(VfxType.LIGHT_PILLAR).pos(player.position()).color(0xFFE8A0).duration(20).send(target);
        target.playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.TELEPORT.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        QuestManager.onTravel(player, id);
        PlayerProgress.sync(player);
    }

    /** Data the client needs for the map and markers: every statue (activated or not) and the quest marker. */
    public static CompoundTag clientInfo(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        PlayerData data = PlayerProgress.data(player);
        ListTag list = new ListTag();
        WorldData.get(player.server).statues().values().forEach(s -> {
            if (!s.pos().dimension().equals(player.level().dimension())) {
                return;
            }
            CompoundTag t = new CompoundTag();
            t.putString("id", s.id());
            t.putString("name", s.name());
            t.putLong("pos", s.pos().pos().asLong());
            t.putBoolean("active", data.statues().contains(s.id()));
            list.add(t);
        });
        tag.put("statues", list);
        GlobalPos marker = QuestManager.marker(player);
        if (marker != null && marker.dimension().equals(player.level().dimension())) {
            tag.putLong("marker", marker.pos().asLong());
        }
        return tag;
    }
}
