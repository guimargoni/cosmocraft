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
            int hot = com.cosmocraft.client.vfx.P.lighten(c, 0.3f);
            var cam = mc.gameRenderer.getMainCamera().getPosition();
            double toCam = Math.atan2(cam.z - e.getZ(), cam.x - e.getX());
            double h = e.getBbHeight(), w = e.getBbWidth() * 0.5;
            var move = e.getDeltaMovement();
            // soft clouds of light hugging the body and rising slowly, a paler one closer in now and then
            int count = com.cosmocraft.client.vfx.P.n(0.6f + s * 0.9f, own);
            for (int i = 0; i < count; i++) {
                // around the sides and behind the body, not over its front: the cloth stays seen inside its fire
                double a = toCam + Math.PI * (0.35 + r.nextDouble() * 1.3);
                double y = (0.05 + 0.95 * Math.sqrt(r.nextDouble())) * h; // more on the chest and shoulders
                if (eyes && y > h * 0.45) {
                    continue; // through your own eyes only the lower flames, or they cover the screen
                }
                double radius = w * (0.55 + r.nextDouble() * 0.45);
                var at = e.position().add(Math.cos(a) * radius, y, Math.sin(a) * radius);
                var vel = new net.minecraft.world.phys.Vec3(Math.cos(a) * 0.004 + move.x, 0.025 + r.nextDouble() * 0.025, Math.sin(a) * 0.004 + move.z);
                float size = (float) (6 + r.nextDouble() * 4) * (0.75f + 0.35f * s);
                com.cosmocraft.client.vfx.P.addNear(com.cosmocraft.client.vfx.P.wisp(c, size), at, vel);
                if (r.nextFloat() < 0.1f) {
                    com.cosmocraft.client.vfx.P.addNear(com.cosmocraft.client.vfx.P.wisp(hot, size * 0.6f), at.add(0, -0.05, 0), vel);
                }
            }
            if (!eyes) {
                // the aura is taller over the head and the shoulders, as the anime draws a burning Cosmo
                var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, e.getYRot());
                var right = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x);
                for (int i = 0; i < com.cosmocraft.client.vfx.P.n(0.3f + s * 0.5f, own); i++) {
                    double side = (r.nextDouble() - 0.5) * w * 2.4;
                    var top = e.position().add(right.scale(side)).add(0, h * (0.7 + 0.15 * (1 - Math.abs(side) / (w * 1.2))), 0);
                    float size = (float) (7 + r.nextDouble() * 4) * (0.8f + 0.3f * s);
                    com.cosmocraft.client.vfx.P.addNear(com.cosmocraft.client.vfx.P.wisp(c, size), top, new net.minecraft.world.phys.Vec3(move.x, 0.03 + r.nextDouble() * 0.03, move.z));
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
        java.util.List<float[]> clouds = new java.util.ArrayList<>();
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
            quad(vc, color, x - rad, y, z - rad, x - rad, y, z + rad, x + rad, y, z + rad, x + rad, y, z - rad);
            // the big soft glow of the anime around the whole body: a cloud of light standing a little behind the
            // wearer, always facing the eye, so the body stands dark-edged in front of it
            boolean eyes = e == mc.player && mc.options.getCameraType().isFirstPerson();
            if (!eyes) {
                float dx = x, dz = z;
                float len = (float) Math.sqrt(dx * dx + dz * dz);
                if (len > 0.01f) {
                    dx /= len;
                    dz /= len;
                }
                float lx = -dz, lz = dx; // sideways, as the eye sees it
                float h = e.getBbHeight();
                float bx = x + dx * 0.35f, bz = z + dz * 0.35f;
                int pale = 0xFFFFFF & com.cosmocraft.client.vfx.P.lighten(c, 0.35f);
                float[][] layers = {{e.getBbWidth() * 2.3f + 0.4f * s, h * 1.1f, 1.0f, 0}, {e.getBbWidth() * 1.25f + 0.2f * s, h * 0.78f, 0.5f, 1}};
                for (float[] L : layers) {
                    int base = L[3] > 0 ? pale : c & 0xFFFFFF;
                    clouds.add(new float[] {bx, y + h * 0.58f, bz, lx, lz, L[0], L[1], k * L[2], base, L[3] * 3.7f + e.getId() * 1.3f});
                }
            }
            any = true;
        }
        if (any) {
            buffers.endBatch(type);
        }
        // the clouds: two frames of the rising loop at a time, cross-faded
        float time = (mc.level.getGameTime() + partial) / 3f;
        for (float[] q : clouds) {
            float f = time + q[9];
            int a = (int) Math.floor(f);
            float w = f - a;
            for (int j = 0; j < 2; j++) {
                int frame = Math.floorMod(a + j, CLOUDS.length);
                float kk = Math.min(1, q[7] * (j == 0 ? 1 - w : w));
                int base = (int) q[8];
                int cr = (int) (((base >> 16) & 0xFF) * kk), cg = (int) (((base >> 8) & 0xFF) * kk), cb = (int) ((base & 0xFF) * kk);
                int col = 0xFF000000 | (cr << 16) | (cg << 8) | cb;
                var ct = com.cosmocraft.client.fx3d.FxRenderTypes.glowSkin(CLOUDS[frame]);
                var cv = buffers.getBuffer(ct);
                float bx = q[0], cy = q[1], bz = q[2], lx = q[3], lz = q[4], hw = q[5], hh = q[6];
                quad(cv, col, bx - lx * hw, cy - hh, bz - lz * hw, bx + lx * hw, cy - hh, bz + lz * hw, bx + lx * hw, cy + hh, bz + lz * hw, bx - lx * hw,
                        cy + hh, bz - lz * hw);
                buffers.endBatch(ct);
            }
        }
    }

    private static final net.minecraft.resources.ResourceLocation[] CLOUDS = new net.minecraft.resources.ResourceLocation[8];

    /** One frame of the rising cloud loop (any number, it wraps). */
    public static net.minecraft.resources.ResourceLocation cloudFrame(int i) {
        return CLOUDS[Math.floorMod(i, CLOUDS.length)];
    }
    static {
        for (int i = 0; i < CLOUDS.length; i++) {
            CLOUDS[i] = com.cosmocraft.Cosmocraft.id("textures/misc/aura_cloud_" + i + ".png");
        }
    }

    /** A textured quad, both windings (one of them is culled, whichever way it faces). */
    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, int color, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2,
            float z2, float x3, float y3, float z3) {
        int o = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        vc.addVertex(x0, y0, z0, color, 0, 1, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x1, y1, z1, color, 1, 1, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x2, y2, z2, color, 1, 0, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x3, y3, z3, color, 0, 0, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x3, y3, z3, color, 0, 0, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x2, y2, z2, color, 1, 0, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x1, y1, z1, color, 1, 1, o, 0xF000F0, 0, 1, 0);
        vc.addVertex(x0, y0, z0, color, 0, 1, o, 0xF000F0, 0, 1, 0);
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
