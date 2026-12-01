package com.cosmocraft.world;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.AthenaStatueEntity;
import com.cosmocraft.entity.NpcBase;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Places the prologue in a new world (DESIGN: "Início do jogo"): the guide and the Rodorio statue next to
 * the spawn, and the Sanctuary statue with the Grand Master some distance away. Only entities: no block
 * is placed, so it works in Adventure mode. Runs once per world.
 */
public final class PrologueSetup {
    public static final String RODORIO = "rodorio";
    public static final String SANCTUARY = "sanctuary";

    private PrologueSetup() {}

    public static void ensure(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (data.prologueBuilt()) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        if (!data.flag("home_chosen")) {
            // new world: move the spawn to a place where the whole campaign stands on land (any seed)
            data.setFlag("home_chosen");
            BlockPos home = HomeFinder.find(level, spawn);
            if (!home.equals(spawn)) {
                spawn = ground(level, home);
                level.setDefaultSpawnPos(spawn, 0);
                for (var player : server.getPlayerList().getPlayers()) {
                    player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), player.getXRot());
                }
            }
        }

        BlockPos guidePos = ground(level, spawn.offset(3, 0, 1));
        npc(level, ModRegistries.GUIDE.get(), guidePos);
        data.putAnchor("guide", GlobalPos.of(level.dimension(), guidePos));

        BlockPos rodorio = ground(level, spawn.offset(7, 0, -4));
        statue(level, data, RODORIO, "statue.cosmocraft.rodorio", rodorio);

        int distance = CosmoConfig.SANCTUARY_DISTANCE.get();
        BlockPos sanctuary = ground(level, spawn.offset(distance, 0, 0));
        statue(level, data, SANCTUARY, "statue.cosmocraft.sanctuary", sanctuary);
        BlockPos masterPos = ground(level, sanctuary.offset(4, 0, 3));
        npc(level, ModRegistries.MASTER.get(), masterPos);
        data.putAnchor("master", GlobalPos.of(level.dimension(), masterPos));

        data.setPrologueBuilt(true);
        ensureAltar(server);
        PrologueBuilder.ensure(server);
        Rodorio.ensurePeople(server);
        // the village raised or lowered the ground: the spawn and anyone already here go on top of the new plaza
        // and the new player looks at the plaza: the statue and the guide, not a wall
        float facing = (float) Math.toDegrees(Math.atan2(-(rodorio.getX() - spawn.getX()), rodorio.getZ() - spawn.getZ()));
        level.setDefaultSpawnPos(ground(level, spawn), facing);
        // everyone is born on the plaza itself, not scattered over the roofs around it
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_SPAWN_RADIUS).set(0, server);
        for (var player : server.getPlayerList().getPlayers()) {
            unbury(player);
        }
        Cosmocraft.LOGGER.info("Prologue placed: guide {}, Rodorio {}, Sanctuary {}", guidePos, rodorio, sanctuary);
    }

    /** The dungeon altar next to the Sanctuary statue (task 4.6); also added to worlds made before it existed. */
    public static void ensureAltar(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue sanctuary = data.statue(SANCTUARY);
        if (data.altarBuilt() || sanctuary == null) {
            return;
        }
        ServerLevel level = server.getLevel(sanctuary.pos().dimension());
        if (level == null) {
            return;
        }
        BlockPos pos = ground(level, sanctuary.pos().pos().offset(-6, 0, 4));
        com.cosmocraft.entity.DungeonAltarEntity altar = ModRegistries.DUNGEON_ALTAR.get().create(level);
        if (altar == null) {
            return;
        }
        altar.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(altar);
        data.putAnchor("dungeon_altar", GlobalPos.of(level.dimension(), pos));
        data.setAltarBuilt(true);
        Cosmocraft.LOGGER.info("Dungeon altar placed at {}", pos);
    }

    /** The altar of the Silver Ruins, on the other side of the Sanctuary statue (task 4.8). */
    public static void ensureRuinsAltar(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue sanctuary = data.statue(SANCTUARY);
        if (data.flag("ruins_altar") || sanctuary == null) {
            return;
        }
        ServerLevel level = server.getLevel(sanctuary.pos().dimension());
        if (level == null) {
            return;
        }
        BlockPos pos = ground(level, sanctuary.pos().pos().offset(-6, 0, -4));
        com.cosmocraft.entity.DungeonAltarEntity altar = ModRegistries.DUNGEON_ALTAR.get().create(level);
        if (altar == null) {
            return;
        }
        altar.setDungeon(com.cosmocraft.world.dungeon.RuinsManager.DUNGEON_ID);
        altar.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(altar);
        data.putAnchor("ruins_altar", GlobalPos.of(level.dimension(), pos));
        data.setFlag("ruins_altar");
    }

    /** The altar of the 12 Houses, in front of the steps of the temple at the Sanctuary (task 4.11). */
    public static void ensureHousesAltar(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue sanctuary = data.statue(SANCTUARY);
        if (data.flag("houses_altar") || sanctuary == null) {
            return;
        }
        ServerLevel level = server.getLevel(sanctuary.pos().dimension());
        if (level == null) {
            return;
        }
        BlockPos pos = ground(level, sanctuary.pos().pos().offset(11, 0, 0));
        com.cosmocraft.entity.DungeonAltarEntity altar = ModRegistries.DUNGEON_ALTAR.get().create(level);
        if (altar == null) {
            return;
        }
        altar.setDungeon(com.cosmocraft.world.dungeon.HousesManager.DUNGEON_ID);
        altar.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 90, 0);
        level.addFreshEntity(altar);
        data.putAnchor("houses_altar", GlobalPos.of(level.dimension(), pos));
        data.setFlag("houses_altar");
    }

    /** Puts a player who is inside blocks (or below the ground) back on top of the ground. */
    public static void unbury(net.minecraft.server.level.ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        BlockPos top = ground(level, feet);
        boolean stuck = !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
        if (stuck || feet.getY() < top.getY() - 1) {
            player.teleportTo(level, feet.getX() + 0.5, top.getY(), feet.getZ() + 0.5, player.getYRot(), player.getXRot());
            player.fallDistance = 0;
        }
    }

    /** Top of the ground at a column (generates the chunk if needed). */
    private static BlockPos ground(ServerLevel level, BlockPos pos) {
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    private static <T extends NpcBase> void npc(ServerLevel level, EntityType<T> type, BlockPos pos) {
        T npc = type.create(level);
        if (npc != null) {
            npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            level.addFreshEntity(npc);
        }
    }

    public static void statue(ServerLevel level, WorldData data, String id, String name, BlockPos pos) {
        AthenaStatueEntity statue = ModRegistries.ATHENA_STATUE.get().create(level);
        if (statue == null) {
            return;
        }
        statue.setStatueId(id);
        statue.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
        level.addFreshEntity(statue);
        data.putStatue(new WorldData.Statue(id, name, GlobalPos.of(level.dimension(), pos)));
    }
}
