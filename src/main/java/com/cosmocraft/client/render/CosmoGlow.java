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

    /**
     * The aura of the anime around every entity whose Cosmo burns: tongues of flame-smoke rising all around the body,
     * bright ones in the color of the Cosmo and darker ones that give the flames their depth, a crown above the head
     * when it burns hard. Called every client tick.
     */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        if (mc.level.getGameTime() % 20 == 0) {
            tidy();
        }
        java.util.Set<Integer> ids = new java.util.HashSet<>(FLARES.keySet());
        if (mc.player != null) {
            ids.add(mc.player.getId());
        }
        java.util.Random r = new java.util.Random();
        for (int id : ids) {
            Entity e = mc.level.getEntity(id);
            float s = strength(e, 0);
            if (e == null || s < 0.03f) {
                continue;
            }
            boolean own = e == mc.player;
            boolean eyes = own && mc.options.getCameraType().isFirstPerson();
            int fallback = 0xFFD54A;
            if (e instanceof net.minecraft.world.entity.LivingEntity living) {
                var cloth = com.cosmocraft.armor.ClothArmorItem.armorOf(living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
                if (cloth != null) {
                    fallback = cloth.color();
                }
            }
            int c = color(e, fallback);
            int dark = com.cosmocraft.client.vfx.P.darken(c, 0.3f);
            int light = com.cosmocraft.client.vfx.P.lighten(c, 0.45f);
            double h = e.getBbHeight(), w = e.getBbWidth() * 0.5;
            var move = e.getDeltaMovement();
            int count = com.cosmocraft.client.vfx.P.n(2 + s * 5, own);
            for (int i = 0; i < count; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                double y = Math.pow(r.nextDouble(), 0.85) * h;
                if (eyes && y > h * 0.5) {
                    continue; // through your own eyes only the lower flames, or they cover the screen
                }
                double radius = (w + 0.1 + r.nextDouble() * 0.3 * (1 + s * 0.5)) * (1 - 0.25 * y / h);
                boolean smoke = r.nextFloat() < 0.35f;
                double out = smoke ? 0.12 : 0;
                var at = e.position().add(Math.cos(a) * (radius + out), y, Math.sin(a) * (radius + out));
                var vel = new net.minecraft.world.phys.Vec3(Math.cos(a) * 0.01 + move.x, 0.03 + r.nextDouble() * 0.05 * (0.5 + s), Math.sin(a) * 0.01 + move.z);
                float size = (float) ((smoke ? 7 : 5.5) + r.nextDouble() * 3) * (0.7f + 0.4f * s);
                var opt = smoke ? com.cosmocraft.client.vfx.P.smoke(dark, size) : com.cosmocraft.client.vfx.P.wisp(r.nextFloat() < 0.4f ? light : c, size);
                com.cosmocraft.client.vfx.P.add(opt, at, vel);
            }
            if (s > 0.5f && !eyes && r.nextFloat() < s) {
                // the crown of flame over the head
                var top = e.position().add((r.nextDouble() - 0.5) * w, h * 0.95, (r.nextDouble() - 0.5) * w);
                com.cosmocraft.client.vfx.P.add(com.cosmocraft.client.vfx.P.wisp(c, 8 + r.nextFloat() * 4), top, new net.minecraft.world.phys.Vec3(move.x, 0.08 + r.nextDouble() * 0.05, move.z));
            }
        }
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
