package com.cosmocraft.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.cosmocraft.Cosmocraft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/**
 * Builds a place only after the ground under it is generated. Asking the world for a chunk that does not exist yet
 * makes the server generate it on the spot and stop everything else (mobs, effects, techniques) until it is done: a
 * big place far from the players froze the game for 10 to 20 seconds. Here the chunks are asked with tickets, the
 * world generates them on its worker threads while the game goes on, and the place is built (fast) when all are
 * ready. Runs on the server thread.
 */
public final class AreaLoader {
    /** Chunk tickets of the mod; they expire by themselves if a build is forgotten (5 minutes). */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("cosmocraft_build", Comparator.comparingLong(ChunkPos::toLong), 20 * 300);
    /** After this long the place is built anyway (the missing chunks are then generated the old way). */
    private static final int TIMEOUT_TICKS = 20 * 90;

    private static final List<Job> JOBS = new ArrayList<>();
    private static final Set<String> PENDING = new HashSet<>();

    private AreaLoader() {}

    private record Job(String key, ServerLevel level, List<ChunkPos> chunks, Runnable build, long started, int[] age) {}

    /** True while the place with this key waits for its ground. */
    public static boolean pending(String key) {
        return PENDING.contains(key);
    }

    /** A square of ground: every block within {@code radius} of {@code center}. */
    public record Area(BlockPos center, int radius) {}

    /** Runs {@code build} once every chunk within {@code radius} blocks of {@code center} is generated. */
    public static void whenLoaded(String key, ServerLevel level, Runnable build, int radius, BlockPos center) {
        whenLoaded(key, level, build, new Area(center, radius));
    }

    /**
     * Runs {@code build} once every chunk of the areas is generated. A key already waiting is not asked twice. If
     * everything is already there, it is built right away.
     */
    public static void whenLoaded(String key, ServerLevel level, Runnable build, Area... areas) {
        if (stopping || level.getServer().isStopped() || !level.getServer().isRunning()) {
            return;
        }
        if (!PENDING.add(key)) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        List<ChunkPos> chunks = new ArrayList<>();
        for (Area a : areas) {
            BlockPos c = a.center();
            int radius = a.radius();
            for (int cx = (c.getX() - radius) >> 4; cx <= (c.getX() + radius) >> 4; cx++) {
                for (int cz = (c.getZ() - radius) >> 4; cz <= (c.getZ() + radius) >> 4; cz++) {
                    ChunkPos p = new ChunkPos(cx, cz);
                    if (seen.add(p.toLong())) {
                        chunks.add(p);
                    }
                }
            }
        }
        Job job = new Job(key, level, chunks, build, System.nanoTime(), new int[1]);
        if (ready(job)) {
            finish(job);
            return;
        }
        for (ChunkPos p : chunks) {
            // distance 0: the chunk is generated and loaded, but not ticked (no mobs, no redstone)
            level.getChunkSource().addRegionTicket(TICKET, p, 0, p);
        }
        JOBS.add(job);
        Cosmocraft.LOGGER.info("Waiting for {} chunks before building {}", chunks.size(), key);
    }

    /** Every server tick: builds the places whose ground is ready. */
    public static void tick() {
        if (JOBS.isEmpty() || stopping) {
            return;
        }
        // finishing a job may queue another one: work on a copy
        for (Job job : new ArrayList<>(JOBS)) {
            job.age()[0]++;
            if (ready(job) || job.age()[0] > TIMEOUT_TICKS) {
                JOBS.remove(job);
                for (ChunkPos p : job.chunks()) {
                    job.level().getChunkSource().removeRegionTicket(TICKET, p, 0, p);
                }
                finish(job);
            }
        }
    }

    private static boolean ready(Job job) {
        for (ChunkPos p : job.chunks()) {
            if (job.level().getChunkSource().getChunkNow(p.x, p.z) == null) {
                return false;
            }
        }
        return true;
    }

    private static void finish(Job job) {
        PENDING.remove(job.key());
        long t0 = System.nanoTime();
        try {
            job.build().run();
        } catch (RuntimeException e) {
            Cosmocraft.LOGGER.error("Building " + job.key() + " failed", e);
        }
        Cosmocraft.LOGGER.info("Built {}: ground ready in {} ms, built in {} ms", job.key(), (t0 - job.started()) / 1000000,
                (System.nanoTime() - t0) / 1000000);
    }

    /** True from the moment the server starts stopping: no new place is asked or built. */
    private static boolean stopping;

    /**
     * The server is stopping: drop the places still waiting for their ground and give back their chunk tickets, so the
     * save does not wait for (or trigger) any generation of ours. Their flags stay unset, so they are built at the next
     * start. (Seen once: quitting a minute after a big build left the "Saving world" screen spinning forever.)
     */
    public static void cancelAll() {
        stopping = true;
        for (Job job : JOBS) {
            for (ChunkPos p : job.chunks()) {
                job.level().getChunkSource().removeRegionTicket(TICKET, p, 0, p);
            }
        }
        if (!JOBS.isEmpty()) {
            Cosmocraft.LOGGER.info("Server stopping: {} place(s) not built yet, they will be built at the next start", JOBS.size());
        }
        JOBS.clear();
        PENDING.clear();
    }

    public static void clear() {
        JOBS.clear();
        PENDING.clear();
        stopping = false;
    }
}
