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
@net.neoforged.fml.common.EventBusSubscriber(modid = com.cosmocraft.Cosmocraft.MODID, value = net.neoforged.api.distmarker.Dist.CLIENT)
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
            int hot = com.cosmocraft.client.vfx.P.lighten(c, 0.35f);
            var cam = mc.gameRenderer.getMainCamera().getPosition();
            double toCam = Math.atan2(cam.z - e.getZ(), cam.x - e.getX());
            double h = e.getBbHeight(), w = e.getBbWidth() * 0.5;
            var move = e.getDeltaMovement();
            // sharp tongues of flame rising from all over the body, a white-hot one inside some of them
            int count = com.cosmocraft.client.vfx.P.n(2 + s * 3, own);
            for (int i = 0; i < count; i++) {
                // around the sides and behind the body, not over its front: the cloth stays seen inside its fire
                double a = toCam + Math.PI * (0.35 + r.nextDouble() * 1.3);
                double y = (0.05 + 0.95 * Math.sqrt(r.nextDouble())) * h; // more on the chest and shoulders
                if (eyes && y > h * 0.45) {
                    continue; // through your own eyes only the lower flames, or they cover the screen
                }
                double radius = w * (0.75 + r.nextDouble() * 0.45);
                var at = e.position().add(Math.cos(a) * radius, y, Math.sin(a) * radius);
                var vel = new net.minecraft.world.phys.Vec3(Math.cos(a) * 0.006 + move.x, 0.07 + r.nextDouble() * 0.06, Math.sin(a) * 0.006 + move.z);
                float size = (float) (3.5 + r.nextDouble() * 3.5) * (0.75f + 0.35f * s);
                com.cosmocraft.client.vfx.P.addNear(com.cosmocraft.client.vfx.P.wisp(c, size), at, vel);
                if (r.nextFloat() < 0.2f) {
                    com.cosmocraft.client.vfx.P.addNear(com.cosmocraft.client.vfx.P.wisp(hot, size * 0.6f), at.add(0, -0.05, 0), vel);
                }
            }
            if (!eyes) {
                // the tall flames over the head and the shoulders, as the anime draws a burning Cosmo
                var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, e.getYRot());
                var right = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x);
                for (int i = 0; i < com.cosmocraft.client.vfx.P.n(1 + s * 1.5f, own); i++) {
                    double side = (r.nextDouble() - 0.5) * w * 2.4;
                    var top = e.position().add(right.scale(side)).add(0, h * (0.78 + 0.2 * (1 - Math.abs(side) / (w * 1.2))), 0);
                    float size = (float) (5 + r.nextDouble() * 4) * (0.8f + 0.3f * s);
                    com.cosmocraft.client.vfx.P.addNear(com.cosmocraft.client.vfx.P.wisp(c, size), top, new net.minecraft.world.phys.Vec3(move.x, 0.1 + r.nextDouble() * 0.06, move.z));
                }
            }
        }
    }

    // ---- the pool of light on the ground under a burning Cosmo ----

    private static final net.minecraft.resources.ResourceLocation DISC = com.cosmocraft.Cosmocraft.id("textures/misc/glow_disc.png");

    @net.neoforged.bus.api.SubscribeEvent
    public static void onRender(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || FLARES.isEmpty() && (mc.player == null || !com.cosmocraft.client.ClientData.get().auraOn())) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var cam = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        var type = com.cosmocraft.client.fx3d.FxRenderTypes.glowSkin(DISC);
        var vc = buffers.getBuffer(type);
        java.util.Set<Integer> ids = new java.util.HashSet<>(FLARES.keySet());
        if (mc.player != null) {
            ids.add(mc.player.getId());
        }
        boolean any = false;
        for (int id : ids) {
            Entity e = mc.level.getEntity(id);
            float s = strength(e, partial);
            if (e == null || s < 0.03f) {
                continue;
            }
            int c = color(e, 0xFFD54A);
            float k = s * (0.75f + 0.1f * (float) Math.sin((mc.level.getGameTime() + partial) * 0.4f));
            int r = (int) (((c >> 16) & 0xFF) * k), g = (int) (((c >> 8) & 0xFF) * k), b = (int) ((c & 0xFF) * k);
            float x = (float) (net.minecraft.util.Mth.lerp(partial, e.xo, e.getX()) - cam.x);
            float y = (float) (net.minecraft.util.Mth.lerp(partial, e.yo, e.getY()) - cam.y + 0.03);
            float z = (float) (net.minecraft.util.Mth.lerp(partial, e.zo, e.getZ()) - cam.z);
            float rad = e.getBbWidth() * 1.8f + 0.6f * s;
            int color = 0xFF000000 | (r << 16) | (g << 8) | b;
            float[][] corners = {{-rad, -rad, 0, 0}, {-rad, rad, 0, 1}, {rad, rad, 1, 1}, {rad, -rad, 1, 0}};
            for (float[] q : corners) {
                vc.addVertex(x + q[0], y, z + q[1], color, q[2], q[3], net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0xF000F0, 0, 1, 0);
            }
            any = true;
        }
        if (any) {
            buffers.endBatch(type);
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
