package com.cosmocraft.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;

/** Tiny tick scheduler for multi-tick techniques. Runs on the server thread. */
public final class ServerScheduler {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();
    private static int errors = 0;

    private ServerScheduler() {}

    private static final class Task {
        int delay;
        final int interval;
        int remaining;
        int index;
        final IntConsumer action;

        Task(int delay, int interval, int times, IntConsumer action) {
            this.delay = delay;
            this.interval = Math.max(1, interval);
            this.remaining = times;
            this.action = action;
        }
    }

    /** Runs once after {@code delay} ticks (0 = next tick). */
    public static void later(int delay, Runnable action) {
        PENDING.add(new Task(delay, 1, 1, i -> action.run()));
    }

    /**
     * Runs {@code times} times, first after {@code delay} ticks, then every {@code interval} ticks.
     * The consumer receives the run index (0, 1, 2...).
     */
    public static void repeat(int delay, int interval, int times, IntConsumer action) {
        PENDING.add(new Task(delay, interval, times, action));
    }

    public static void tick() {
        if (!PENDING.isEmpty()) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task task = it.next();
            if (task.delay > 0) {
                task.delay--;
                continue;
            }
            try {
                task.action.accept(task.index);
            } catch (RuntimeException e) {
                com.cosmocraft.Cosmocraft.LOGGER.error("Scheduled task failed", e);
                errors++;
                task.remaining = 0;
            }
            task.index++;
            task.remaining--;
            if (task.remaining <= 0) {
                it.remove();
            } else {
                task.delay = task.interval - 1;
            }
        }
    }

    /** Number of scheduled tasks that threw (used by the self tests). */
    public static int errors() {
        return errors;
    }

    public static void clear() {
        TASKS.clear();
        PENDING.clear();
    }
}
