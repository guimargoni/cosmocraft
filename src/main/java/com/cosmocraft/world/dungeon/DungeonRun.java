package com.cosmocraft.world.dungeon;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerBossEvent;

/** One run of the Death Queen Island: its instance, its players and its progress. Lives only while the server runs. */
public class DungeonRun {
    public enum Stage { AWAIT_1, WAVE_1, AWAIT_2, WAVE_2, AWAIT_BOSS, BOSS, TREASURE, DONE }

    public final int id;
    public final BlockPos origin;
    public final Set<UUID> players = new HashSet<>();
    public final Map<UUID, GlobalPos> returnTo = new HashMap<>();
    public final Set<UUID> mobs = new HashSet<>();
    /** Arena center and radius of each mob: thrown out, it is brought back. */
    public final Map<UUID, BlockPos> mobHome = new HashMap<>();
    public final Map<UUID, Integer> mobRadius = new HashMap<>();
    public Stage stage = Stage.AWAIT_1;
    public DungeonDifficulty difficulty = DungeonDifficulty.NORMAL;
    /** Deaths of each player against the boss, and who received the Blessing of Athena. */
    public final Map<UUID, Integer> bossDeaths = new HashMap<>();
    public final Set<UUID> blessed = new HashSet<>();
    public long startTick;
    public long endTick = -1;
    public int deaths = 0;
    public UUID boss;
    public UUID exitAltar;
    /** Floating sign over the treasure door. */
    public UUID doorLabel;
    public ServerBossEvent bossBar;
    /** Where players come back after dying or falling. */
    public BlockPos checkpoint;

    public DungeonRun(int id, BlockPos origin) {
        this.id = id;
        this.origin = origin;
        this.checkpoint = origin.offset(IslandBuilder.ENTRANCE);
    }

    public BlockPos at(BlockPos relative) {
        return origin.offset(relative);
    }
}
