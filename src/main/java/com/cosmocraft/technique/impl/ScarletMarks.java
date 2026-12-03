package com.cosmocraft.technique.impl;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.LivingEntity;

/** The marks of the Scarlet Needle on enemies hit by a Scorpio player: each one makes Antares hurt more. */
public final class ScarletMarks {
    private static final Map<LivingEntity, Integer> MARKS = new WeakHashMap<>();

    private ScarletMarks() {}

    /** Adds a mark and returns how many the target has now (at most 14). */
    public static int add(LivingEntity target) {
        return MARKS.merge(target, 1, (a, b) -> Math.min(14, a + b));
    }

    /** How many marks the target has, without taking them. */
    public static int count(LivingEntity target) {
        return MARKS.getOrDefault(target, 0);
    }

    public static int take(LivingEntity target) {
        Integer marks = MARKS.remove(target);
        return marks == null ? 0 : marks;
    }
}
