package com.cosmocraft.client.render;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * How strongly the Cosmo of each entity is burning right now, as the client sees it: it flares while a technique is
 * being prepared (charge), while an aura lasts (Aura mode, Seventh Sense, Burning Cosmo) and stays lit while the
 * player of this client has the Aura mode on. The armor renderer uses it for the aura around the body and the neon
 * lines of the cloth. Purely visual: nothing here changes the game.
 */
public final class CosmoGlow {
    private record Flare(int color, float strength, long start, long end) {}

    private static final Map<Integer, Flare> FLARES = new HashMap<>();

    private CosmoGlow() {}

    /** The Cosmo of the entity burns with this strength (0..1) for some ticks. A stronger flare replaces a weaker one. */
    public static void flare(int entityId, int color, float strength, int ticks) {
        if (entityId < 0) {
            return;
        }
        long now = now();
        Flare old = FLARES.get(entityId);
        if (old != null && old.end > now && old.strength > strength && old.end >= now + ticks) {
            return;
        }
        FLARES.put(entityId, new Flare(color, strength, old != null && old.end > now ? old.start : now, now + Math.max(1, ticks)));
    }

    /** Strength of the glow now (0..1), with a short rise and a fade at the end. */
    public static float strength(Entity entity, float partial) {
        if (entity == null) {
            return 0;
        }
        float s = 0;
        Flare f = FLARES.get(entity.getId());
        float t = now() + partial;
        if (f != null && t < f.end) {
            float rise = Math.min(1, (t - f.start) / 6f);
            float fall = Math.min(1, (f.end - t) / 10f);
            s = f.strength * Math.min(rise, fall);
        }
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player && com.cosmocraft.client.ClientData.get().auraOn()) {
            s = Math.max(s, 0.55f);
        }
        return s;
    }

    /** Color of the current flare, or the given default. */
    public static int color(Entity entity, int fallback) {
        Flare f = entity == null ? null : FLARES.get(entity.getId());
        return f != null && f.end > now() ? f.color : fallback;
    }

    /** Drops the old flares (called once a second). */
    public static void tidy() {
        long now = now();
        for (Iterator<Flare> it = FLARES.values().iterator(); it.hasNext();) {
            if (it.next().end < now - 20) {
                it.remove();
            }
        }
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }
}
