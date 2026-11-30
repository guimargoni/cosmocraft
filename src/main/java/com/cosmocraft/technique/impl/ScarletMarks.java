package com.cosmocraft.technique.impl;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.LivingEntity;

/** The marks of the Scarlet Needle on enemies hit by a Scorpio player: each one makes Antares hurt more. */
public final class ScarletMarks {
    private static final Map<LivingEntity, Integer> MARKS = new WeakHashMap<>();

    private ScarletMarks() {}

    public static void add(LivingEntity target) {
        MARKS.merge(target, 1, (a, b) -> Math.min(14, a + b));
    }

    public static int take(LivingEntity target) {
        Integer marks = MARKS.remove(target);
        return marks == null ? 0 : marks;
    }
}
