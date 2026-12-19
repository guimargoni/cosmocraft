package com.cosmocraft.client.vfx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.cosmocraft.armor.Constellation;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.client.Hud;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.network.VfxType;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Plays the visual effects sent by the server. Each effect lives for some ticks and spawns particles every tick. */
public final class VfxManager {
    private static final List<Effect> EFFECTS = new ArrayList<>();

    private VfxManager() {}

    /** A running effect. {@link #tick} returns false when it is over. */
    private abstract static class Effect {
        final Payloads.Vfx v;
        final boolean own;
        int age = 0;

        Effect(Payloads.Vfx v) {
            this.v = v;
            Minecraft mc = Minecraft.getInstance();
            this.own = mc.player != null && (v.entityId() == mc.player.getId() || v.entityId() < 0 && mc.player.distanceToSqr(v.x(), v.y(), v.z()) < 16 * 16);
        }

        Vec3 pos() {
            return new Vec3(v.x(), v.y(), v.z());
        }

        Entity entity() {
            return Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(v.entityId());
        }

        int n(float base) {
            return P.n(base, own);
        }

        boolean tick() {
            if (age >= v.duration()) {
                return false;
            }
            boolean alive = run(age);
            age++;
            return alive;
        }

        /** @return false to stop early. */
        abstract boolean run(int t);
    }

    public static void handle(Payloads.Vfx v) {
        rendered(v);
        Effect effect = switch (v.vfxType()) {
            case CHARGE -> new Charge(v);
            case SKY_CONSTELLATION -> new SkyConstellation(v);
            case ULTIMATE_TITLE -> {
                Hud.showUltimate(v.text(), v.color(), v.duration());
                yield null;
            }
            case LEVEL_UP -> new LevelUp(v);
            case ARMOR_EQUIP -> new ArmorEquip(v, true);
            case ARMOR_REMOVE -> new ArmorEquip(v, false);
            case IMPACT -> {
                impact(v);
                yield null;
            }
            case EXPLOSION -> {
                explosion(v);
                yield null;
            }
            case SHOCKWAVE -> new Shockwave(v);
            case DASH -> new Dash(v);
            case JUMP -> {
                jump(v);
                yield null;
            }
            case AURA -> new Aura(v);
            case BEAM -> new Beam(v);
            case CHAIN -> new Chain(v);
            case ICE_PRISON -> new IcePrison(v);
            case ROOT -> new Root(v);
            case VORTEX -> new Vortex(v);
            case DRAGON_RISE -> new DragonRise(v);
            case LINGER -> new Linger(v);
            case TELEPORT -> {
                teleport(v);
                yield null;
            }
            case REVIVE -> new Revive(v);
            case LIGHT_PILLAR -> new LightPillar(v);
            case SPIRAL -> new Spiral(v);
            case SHAKE -> {
                CameraShake.add(v.scale());
                yield null;
            }
            case OBJECT -> {
                com.cosmocraft.client.fx3d.ObjectScripts.play(v);
                yield null;
            }
        };
        if (effect != null) {
            EFFECTS.add(effect);
        }
    }

    /** Rendered light layer (rings, flares, aura pillars) added on top of the particles. */
    private static void rendered(Payloads.Vfx v) {
        Vec3 pos = new Vec3(v.x(), v.y(), v.z());
        int c = v.color();
        var player = Minecraft.getInstance().player;
        boolean own = player != null && v.entityId() == player.getId();
        double dist = player == null ? 999 : player.position().distanceTo(pos);
        switch (v.vfxType()) {
            case SPIRAL -> com.cosmocraft.client.fx3d.ObjectScripts.rollingCrash(v);
            case ULTIMATE_TITLE -> {
                ScreenFx.darken(55);
                ScreenFx.flash(c, 0.45f);
            }
            case SKY_CONSTELLATION -> {
                if (dist < 48) {
                    ScreenFx.darken(50);
                }
            }
            case CHARGE -> {
                if (own) {
                    ScreenFx.vignette(c, Math.max(8, v.duration() + 4));
                }
            }
            case EXPLOSION -> {
                if (dist < 24) {
                    ScreenFx.flash(c, (float) Math.min(0.5, v.scale() * 0.07 * (1 - dist / 24)));
                }
            }
            case REVIVE -> {
                if (own) {
                    ScreenFx.flash(0xFF9A40, 0.7f);
                }
            }
            case LEVEL_UP -> {
                if (own) {
                    ScreenFx.flash(c, 0.3f);
                }
            }
            default -> {}
        }
        switch (v.vfxType()) {
            case SHOCKWAVE -> WorldFx.ring(pos, c, v.scale(), 12);
            case EXPLOSION -> {
                WorldFx.burst(pos, c, 2.5f + v.scale() * 1.6f, 14, 0);
                WorldFx.ring(pos.add(0, -0.8, 0), c, v.scale() * 1.4f, 16);
            }
            case IMPACT -> {
                if (v.scale() >= 1.0f) {
                    WorldFx.burst(pos, c, 0.8f + v.scale() * 0.7f, 6, 0);
                }
            }
            case CHARGE -> {
                WorldFx.aura(v.entityId(), pos, c, 2.4f * v.scale(), 1.0f, Math.max(6, v.duration()));
                com.cosmocraft.client.anim.TechniquePoses.charge(v.entityId(), v.duration(), v.scale() >= 1.5f);
                com.cosmocraft.client.render.CosmoGlow.flare(v.entityId(), c, v.scale() >= 1.5f ? 1.0f : 0.7f, Math.max(6, v.duration()) + 8);
            }
            case AURA -> {
                switch (v.text()) {
                    case "burning" -> {
                        WorldFx.aura(v.entityId(), pos, c, 2.3f, .28f, v.duration());
                        com.cosmocraft.client.render.CosmoGlow.flare(v.entityId(), c, .56f, v.duration());
                    }
                    case "shield" -> WorldFx.disc(v.entityId(), c, 0.95f, false, v.duration());
                    case "crystal" -> WorldFx.disc(v.entityId(), 0xE6D2FF, 1.6f, true, v.duration());
                    default -> {
                        WorldFx.aura(v.entityId(), pos, c, 2.3f, 0.55f, v.duration());
                        com.cosmocraft.client.render.CosmoGlow.flare(v.entityId(), c, v.scale() >= 2f ? 1.0f : 0.6f, v.duration());
                    }
                }
            }
            case BEAM -> {
                if ("horn".equals(v.text())) {
                    WorldFx.arc(pos, new Vec3(v.dx(), v.dy(), v.dz()), (float) new Vec3(v.dx(), v.dy(), v.dz()).length(), c, 12);
                }
            }
            case LEVEL_UP -> {
                WorldFx.aura(v.entityId(), pos, c, 7f, 1.0f, 40);
                WorldFx.ring(pos, c, 3.5f, 16);
            }
            case ARMOR_EQUIP -> {
                WorldFx.aura(v.entityId(), pos, c, 2.8f, 1.0f, v.duration());
                WorldFx.burst(pos.add(0, 1, 0), c, 4.0f, 10, v.duration() / 2);
                WorldFx.ring(pos, c, 3.0f, 14);
            }
            case JUMP -> WorldFx.ring(pos, c, 1.6f, 8);
            case TELEPORT -> WorldFx.burst(pos, c, 3.0f, 10, 0);
            case REVIVE -> {
                WorldFx.aura(v.entityId(), pos, 0xFF7A1A, 3.5f, 1.0f, v.duration());
                WorldFx.burst(pos.add(0, 1, 0), 0xFFB040, 6.0f, 16, 16);
                WorldFx.ring(pos, 0xFF7A1A, 6f, 18);
            }
            case LIGHT_PILLAR -> WorldFx.aura(-1, pos, c, 40f, 1.0f, v.duration());
            case DRAGON_RISE -> WorldFx.dragon(pos, c, 26);
            default -> {}
        }
    }

    public static void tick() {
        if (Minecraft.getInstance().level == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        Iterator<Effect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            if (!it.next().tick()) {
                it.remove();
            }
        }
    }

    public static void clear() {
        EFFECTS.clear();
    }

    /** Distance falloff for screen shake. */
    private static void shakeAt(Vec3 pos, float strength, float range) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        double d = player.position().distanceTo(pos);
        if (d < range) {
            CameraShake.add((float) (strength * (1 - d / range)));
        }
    }

    // =================================================================================
    // Preparation layer
    // =================================================================================

    /** Aura converging on the body and the constellation behind the player. */
    private static final class Charge extends Effect {
        final CosmoArmor armor;

        Charge(Payloads.Vfx v) {
            super(v);
            armor = CosmoArmors.get(v.text());
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null) {
                return false;
            }
            Vec3 center = e.position().add(0, e.getBbHeight() * 0.55, 0);
            float scale = v.scale();
            for (int i = 0; i < n(5 * scale); i++) {
                Vec3 off = P.onSphere(1.6 * scale);
                P.add(P.spark(0xFFFFFF, 0.6f), center.add(off), off.scale(-0.09));
                P.add(P.glow(v.color(), 0.9f), center.add(off.scale(0.7)));
            }
            if (armor != null && t % 2 == 0) {
                Vec3 look = e.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0, look.z);
                flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
                Vec3 behind = e.position().add(flat.scale(-1.1)).add(0, 1.6, 0);
                float brightness = Math.min(1f, (t + 1) / (float) Math.max(1, v.duration()));
                drawConstellation(armor.constellation(), behind, flat, 1.8 * scale, v.color(), 0.5f + brightness, own, brightness > 0.6f,
                        Math.max(1, Math.round(armor.constellation().stars().size() * Math.min(1f, brightness * 1.3f))));
            }
            return true;
        }
    }

    /**
     * Draws a constellation on a vertical plane facing {@code normal}.
     *
     * @param lines also draw the lines between stars
     */
    static void drawConstellation(Constellation c, Vec3 center, Vec3 normal, double size, int color, float starScale, boolean own, boolean lines) {
        drawConstellation(c, center, normal, size, color, starScale, own, lines, c.stars().size());
    }

    static void drawConstellation(Constellation c, Vec3 center, Vec3 normal, double size, int color, float starScale, boolean own, boolean lines, int shownStars) {
        Vec3 right = new Vec3(-normal.z, 0, normal.x).normalize();
        Vec3 up = new Vec3(0, 1, 0);
        List<Vec3> points = new ArrayList<>();
        int index = 0;
        for (float[] s : c.stars()) {
            Vec3 p = center.add(right.scale((s[0] - 0.5) * size)).add(up.scale((0.5 - s[1]) * size));
            points.add(p);
            if (index++ < shownStars) {
                P.add(P.star(P.lighten(color, 0.6f), starScale), p);
            }
        }
        if (lines) {
            for (int[] line : c.lines()) {
                if (line[0] >= shownStars || line[1] >= shownStars) {
                    continue;
                }
                Vec3 a = points.get(line[0]);
                Vec3 b = points.get(line[1]);
                int steps = Math.max(2, (int) (a.distanceTo(b) / 0.25));
                steps = P.n(steps, own);
                for (int i = 1; i < steps; i++) {
                    P.add(P.glow(color, 0.35f), a.lerp(b, i / (double) steps));
                }
            }
        }
    }

    /** Ultimate: the constellation drawn line by line in the sky. */
    private static final class SkyConstellation extends Effect {
        final CosmoArmor armor;
        Vec3 center;
        Vec3 normal;

        SkyConstellation(Payloads.Vfx v) {
            super(v);
            armor = CosmoArmors.get(v.text());
        }

        @Override
        boolean run(int t) {
            if (armor == null) {
                return false;
            }
            if (center == null) {
                Entity e = entity();
                if (e == null) {
                    return false;
                }
                Vec3 look = e.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0, look.z);
                normal = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
                center = e.position().add(normal.scale(10)).add(0, 7.5, 0);
                // the constellation drawn in 3D: big stars lighting one by one and beams between them
                com.cosmocraft.client.fx3d.ObjectScripts.constellation(armor.constellation(), center, normal, 12, v.color(),
                        Math.max(30, v.duration()), 2, 1.5f);
            }
            if (t % 3 != 0) {
                return true;
            }
            // twinkle around the stars
            Constellation c = armor.constellation();
            double size = 12;
            Vec3 right = new Vec3(-normal.z, 0, normal.x).normalize();
            for (float[] s : c.stars()) {
                Vec3 p = center.add(right.scale((s[0] - 0.5) * size)).add(0, (0.5 - s[1]) * size, 0);
                P.add(P.glow(v.color(), 2.0f), p.add(P.onSphere(0.4)));
            }
            return true;
        }
    }

    // =================================================================================
    // Progression and armor
    // =================================================================================

    private static final class LevelUp extends Effect {
        LevelUp(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            Vec3 base = e != null ? e.position() : pos();
            if (t == 0) {
                for (int i = 0; i < n(40); i++) {
                    double a = i / 40.0 * Math.PI * 2;
                    P.add(P.spark(0xFFFFFF, 0.6f), base.add(Math.cos(a) * 0.8, 0.1, Math.sin(a) * 0.8), new Vec3(Math.cos(a) * 0.15, 0.05, Math.sin(a) * 0.15));
                }
            }
            for (int i = 0; i < n(6); i++) {
                double a = P.R.nextDouble() * Math.PI * 2;
                double r = 0.6 * P.R.nextDouble();
                P.add(P.spark(0xFFFFFF, 0.6f), base.add(Math.cos(a) * r, P.R.nextDouble() * 1.5, Math.sin(a) * r), new Vec3(0, 0.35, 0));
                P.add(P.glow(v.color(), 1.6f), base.add(Math.cos(a) * r, P.R.nextDouble() * 6, Math.sin(a) * r));
            }
            return true;
        }
    }

    /** Pieces of light flying onto the body (equip) or leaving it (store). */
    private static final class ArmorEquip extends Effect {
        final boolean equip;

        ArmorEquip(Payloads.Vfx v, boolean equip) {
            super(v);
            this.equip = equip;
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null) {
                return false;
            }
            Vec3 center = e.position().add(0, 1.0, 0);
            int half = v.duration() / 2;
            float progress = Math.min(1, t / (float) half);
            float radius = equip ? 2.6f * (1 - progress) + 0.3f : 0.3f + 2.2f * progress;
            for (int piece = 0; piece < 6; piece++) {
                double a = piece / 6.0 * Math.PI * 2 + t * 0.35;
                double y = (piece % 3 - 1) * 0.7;
                Vec3 p = center.add(Math.cos(a) * radius, y * (equip ? 1 - progress : progress) + y * 0.3, Math.sin(a) * radius);
                for (int i = 0; i < n(3); i++) {
                    P.add(P.glow(v.color(), 1.4f), P.jitter(p, 0.12));
                }
                P.add(P.spark(0xFFFFFF, 0.6f), p);
            }
            if (equip && t == half) {
                P.flash(center);
                for (int i = 0; i < n(50); i++) {
                    Vec3 off = P.onSphere(1);
                    P.add(ParticleTypes.FIREWORK, center.add(off.scale(0.4)), off.scale(0.35));
                    P.add(P.glow(v.color(), 1.2f), center.add(off.scale(1.2)));
                }
                if (own) {
                    CameraShake.add(0.25f);
                }
            }
            return equip || t <= half;
        }
    }

    // =================================================================================
    // Impact layer
    // =================================================================================

    private static void impact(Payloads.Vfx v) {
        boolean own = Minecraft.getInstance().player != null && Minecraft.getInstance().player.distanceToSqr(v.x(), v.y(), v.z()) < 20 * 20;
        Vec3 pos = new Vec3(v.x(), v.y(), v.z());
        float s = v.scale();
        for (int i = 0; i < P.n(6 * s, own); i++) {
            Vec3 off = P.onSphere(1);
            P.add(P.spark(P.lighten(v.color(), 0.4f), 1.0f + s * 0.2f), pos, off.scale(0.35 * s));
            P.add(P.glow(v.color(), 1.0f + s * 0.4f), pos.add(off.scale(0.4 * s)));
        }
        P.add(P.ring(v.color(), 0.8f + s * 0.5f), pos);
        for (int i = 0; i < P.n(3 * s, own); i++) {
            P.add(ParticleTypes.ELECTRIC_SPARK, P.jitter(pos, 0.3), P.onSphere(0.4));
        }
        if (s >= 1.5f) {
            P.flash(pos);
            CameraShake.punch(3);
        }
        if (s >= 2.5f) {
            P.add(ParticleTypes.EXPLOSION, pos);
        }
        shakeAt(pos, 0.12f * s, 20);
    }

    private static void explosion(Payloads.Vfx v) {
        Vec3 pos = new Vec3(v.x(), v.y(), v.z());
        float r = v.scale();
        P.add(r >= 4 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, pos);
        P.flash(pos);
        for (int i = 0; i < P.n(25 * r, true); i++) {
            Vec3 off = P.onSphere(1);
            P.add(P.spark(0xFFFFFF, 0.6f), pos, off.scale(0.12 * r));
            P.add(P.glow(v.color(), 2.0f), pos.add(off.scale(r * P.R.nextDouble())));
        }
        for (int i = 0; i < P.n(8 * r, true); i++) {
            P.add(ParticleTypes.FIREWORK, pos, P.onSphere(0.08 * r));
        }
        shakeAt(pos, 0.18f * r, 12 + r * 4);
    }

    private static void jump(Payloads.Vfx v) {
        Vec3 pos = new Vec3(v.x(), v.y(), v.z());
        for (int i = 0; i < P.n(24, true); i++) {
            double a = i / 24.0 * Math.PI * 2;
            Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
            P.add(P.glow(v.color(), 1.2f), pos.add(dir.scale(0.5)));
            P.add(P.spark(0xFFFFFF, 0.6f), pos, dir.scale(0.12).add(0, -0.05, 0));
        }
        P.add(ParticleTypes.FIREWORK, pos, new Vec3(0, -0.1, 0));
    }

    private static void teleport(Payloads.Vfx v) {
        Vec3 pos = new Vec3(v.x(), v.y(), v.z());
        P.flash(pos);
        for (int i = 0; i < P.n(40, true); i++) {
            Vec3 off = P.onSphere(1);
            P.add(ParticleTypes.REVERSE_PORTAL, pos.add(off.scale(0.8)), off.scale(0.2));
            P.add(P.glow(v.color(), 1.0f), pos.add(off.scale(1.2)));
            P.add(P.spark(0xFFFFFF, 0.6f), pos, off.scale(0.15));
        }
    }

    /** Ring expanding on the ground. */
    private static final class Shockwave extends Effect {
        Shockwave(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            int frames = 8;
            if (t >= frames) {
                return false;
            }
            float r = v.scale() * (t + 1) / frames;
            int count = n(10 + r * 10);
            for (int i = 0; i < count; i++) {
                double a = i / (double) count * Math.PI * 2;
                Vec3 p = pos().add(Math.cos(a) * r, 0.15, Math.sin(a) * r);
                P.add(P.glow(v.color(), 1.5f), p);
                if (i % 4 == 0) {
                    P.add(ParticleTypes.CLOUD, p, new Vec3(Math.cos(a) * 0.1, 0.02, Math.sin(a) * 0.1));
                }
            }
            if (t == 0) {
                P.add(ParticleTypes.GUST, pos().add(0, 0.3, 0));
                shakeAt(pos(), 0.08f * v.scale(), 16);
            }
            return true;
        }
    }

    // =================================================================================
    // Execution layer
    // =================================================================================

    private static final class Dash extends Effect {
        Vec3 last;

        Dash(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null) {
                return false;
            }
            Vec3 now = e.position().add(0, 0.9, 0);
            if (last == null) {
                last = now;
            }
            int steps = Math.max(2, (int) (last.distanceTo(now) / 0.25));
            for (int i = 0; i < steps; i++) {
                Vec3 p = last.lerp(now, i / (double) steps);
                switch (v.text()) {
                    case "feather" -> {
                        if (P.R.nextFloat() < 0.6f * P.n(1, own)) {
                            P.add(P.feather(0xFFFFFF, 1.0f), P.jitter(p, 0.4), new Vec3(P.r(0.03), 0.01, P.r(0.03)));
                        }
                        P.add(P.glow(0xFFFFFF, 1.4f), P.jitter(p, 0.35));
                        P.add(P.glow(v.color(), 1.0f), P.jitter(p, 0.5));
                    }
                    case "dragon" -> {
                        P.add(P.glow(v.color(), 2.0f), P.jitter(p, 0.4));
                        if (i % 2 == 0) {
                            P.add(ParticleTypes.SPLASH, P.jitter(p, 0.4));
                        }
                    }
                    case "fire" -> {
                        P.add(P.spark(0xFFAD42, .7f), P.jitter(p, 0.4), new Vec3(0, 0.03, 0));
                        if (i % 2 == 0) {
                            P.add(P.glow(0xFF5816, .82f), P.jitter(p, 0.3));
                        }
                    }
                    case "bull" -> {
                        P.add(P.glow(v.color(), 1.8f), P.jitter(p, 0.6));
                        P.add(ParticleTypes.CLOUD, P.jitter(p.add(0, -0.8, 0), 0.5), new Vec3(0, 0.02, 0));
                    }
                    default -> {
                        P.add(P.glow(v.color(), 1.2f), P.jitter(p, 0.3));
                        if (i % 2 == 0) {
                            P.add(P.spark(0xFFFFFF, 0.6f), P.jitter(p, 0.2));
                        }
                    }
                }
            }
            if ("dragon".equals(v.text())) {
                // dragon head in front
                Vec3 head = now.add(e.getDeltaMovement().normalize().scale(1.2));
                for (int i = 0; i < n(10); i++) {
                    P.add(P.glow(P.lighten(v.color(), 0.3f), 2.4f), P.jitter(head, 0.45));
                }
            }
            last = now;
            return true;
        }
    }

    /** Aura around an entity while a buff lasts. */
    private static final class Aura extends Effect {
        Aura(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null || !e.isAlive()) {
                return false;
            }
            Vec3 base = e.position();
            double h = e.getBbHeight();
            switch (v.text()) {
                case "burning" -> {
                    // Two rising streams leave the armour visible between the wings.
                    for (int i = 0; i < n(2); i++) {
                        double a = t * .24 + i * Math.PI;
                        Vec3 p = base.add(Math.cos(a) * .89, P.R.nextDouble() * h * .88, Math.sin(a) * .89);
                        P.add(P.glow(v.color(), .67f), p, new Vec3(0, .09, 0));
                        P.add(P.spark(0xC1F7FF, .38f), p, new Vec3(0, .16, 0));
                    }
                }
                case "shield" -> {
                    Vec3 look = e.getLookAngle();
                    Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
                    Vec3 right = new Vec3(-flat.z, 0, flat.x);
                    Vec3 center = base.add(flat.scale(0.9)).add(0, 1.1, 0);
                    int count = n(14);
                    for (int i = 0; i < count; i++) {
                        double a = i / (double) count * Math.PI * 2 + t * 0.1;
                        Vec3 p = center.add(right.scale(Math.cos(a) * 0.8)).add(0, Math.sin(a) * 0.8, 0);
                        P.add(P.glow(v.color(), 1.0f), p);
                    }
                    P.add(P.glow(P.lighten(v.color(), 0.5f), 1.6f), center);
                }
                case "pulse" -> {
                    if (t % 20 < 6) {
                        float r = 0.5f + (t % 20) * 0.25f;
                        for (int i = 0; i < n(16); i++) {
                            double a = i / 16.0 * Math.PI * 2;
                            P.add(P.glow(v.color(), 1.2f), base.add(Math.cos(a) * r, 1.0, Math.sin(a) * r));
                        }
                    }
                    P.add(P.glow(v.color(), 0.8f), base.add(P.r(0.35), P.R.nextDouble() * h, P.r(0.35)));
                }
                case "chains" -> {
                    for (int k = 0; k < 2; k++) {
                        double a = t * 0.45 + k * Math.PI;
                        for (int i = 0; i < n(4); i++) {
                            double aa = a + i * 0.12;
                            P.add(P.glow(v.color(), 0.9f), base.add(Math.cos(aa) * 1.3, 0.3 + (i + k * 4) * 0.2, Math.sin(aa) * 1.3));
                        }
                    }
                }
                case "fire" -> {
                    for (int i = 0; i < n(5); i++) {
                        double a = P.R.nextDouble() * Math.PI * 2;
                        double r = 0.4 + P.R.nextDouble() * 2.6;
                        P.add(P.flame(v.color(), 1.2f), base.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), new Vec3(0, 0.04, 0));
                    }
                    P.add(P.spark(0xFFDB70, .62f), base.add(P.r(0.4), P.R.nextDouble() * h, P.r(0.4)), new Vec3(0, 0.04, 0));
                }
                case "crystal" -> {
                    Vec3 look = e.getLookAngle();
                    Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
                    Vec3 right = new Vec3(-flat.z, 0, flat.x);
                    Vec3 center = base.add(flat.scale(1.3));
                    for (int i = 0; i < n(6); i++) {
                        Vec3 p = center.add(right.scale(P.r(1.3))).add(0, P.R.nextDouble() * 2.4, 0);
                        P.add(P.glow(P.lighten(0xD9B8FF, 0.4f), 0.8f), p);
                        if (P.R.nextInt(4) == 0) {
                            P.add(P.spark(0xFFFFFF, 0.6f), p);
                        }
                    }
                }
                default -> { // gold
                    double a = t * 0.3;
                    for (int i = 0; i < n(4); i++) {
                        double aa = a + i * Math.PI / 2;
                        P.add(P.glow(v.color(), 1.3f), base.add(Math.cos(aa) * 0.8, (t % 20) / 20.0 * h, Math.sin(aa) * 0.8));
                    }
                    if (t % 3 == 0) {
                        P.add(ParticleTypes.WAX_ON, base.add(P.r(0.5), P.R.nextDouble() * h, P.r(0.5)));
                    }
                }
            }
            return true;
        }
    }

    /** Beam from a point along a vector. Grows forward during the first ticks. */
    private static final class Beam extends Effect {
        Beam(Payloads.Vfx v) {
            super(v);
            Vec3 origin = new Vec3(v.x(), v.y(), v.z());
            Vec3 end = origin.add(v.dx(), v.dy(), v.dz());
            // start a bit ahead so the beam does not cover the screen of its user
            Vec3 start = origin.add(end.subtract(origin).normalize().scale(Math.min(1.6, origin.distanceTo(end) * 0.3)));
            int color = switch (v.text()) {
                case "execution" -> 0x9FE8FF;
                case "aurora" -> 0x7FFFD4;
                case "phantom" -> 0xB37BFF;
                default -> v.color();
            };
            float width = "phantom".equals(v.text()) ? 0.3f : v.scale();
            if (!"horn".equals(v.text()) && !"frost".equals(v.text()) && !"palm".equals(v.text()) && !"blade".equals(v.text())) {
                BeamRenderer.add(start, end, width, color, v.duration() + 2, true);
            }
            if ("aurora".equals(v.text())) {
                BeamRenderer.add(start, end, width * 0.7f, 0xC77DFF, v.duration() + 2, true);
            }
        }

        @Override
        boolean run(int t) {
            Vec3 start = pos();
            Vec3 vec = new Vec3(v.dx(), v.dy(), v.dz());
            double length = vec.length();
            if (length < 0.1) {
                return false;
            }
            Vec3 dir = vec.normalize();
            double shown = length * Math.min(1, (t + 1) / 3.0);
            float width = v.scale();
            if (t % 2 == 1) {
                return true;
            }
            int steps = n((float) (shown / 1.1));
            for (int i = 0; i < steps; i++) {
                double d = shown * i / Math.max(1, steps);
                Vec3 p = start.add(dir.scale(d));
                switch (v.text()) {
                    case "frost" -> {
                        Vec3 spread = P.onSphere(width * (0.2 + d / length));
                        P.add(P.crystal(i % 3 == 0 ? 0xFFFFFF : 0xBFEFFF, 0.9f), p.add(spread), dir.scale(0.6).add(spread.scale(0.05)));
                        if (i % 2 == 0) {
                            P.add(ParticleTypes.SNOWFLAKE, p.add(spread.scale(1.3)), dir.scale(0.45));
                        }
                        P.add(P.glow(0xDDF6FF, 1.4f), p.add(spread.scale(1.2)), dir.scale(0.3));
                        P.add(ParticleTypes.SNOWFLAKE, p.add(spread.scale(0.8)), dir.scale(0.55).add(spread.scale(0.04)));
                    }
                    case "aurora" -> {
                        int[] colors = {0x7FFFD4, 0x7FD8FF, 0xC77DFF, 0x9BFFB0};
                        int c = colors[(i + t) % colors.length];
                        P.add(P.glow(c, 1.2f), P.jitter(p, width * 0.4));
                        if (i % 3 == 0) {
                            P.add(ParticleTypes.SNOWFLAKE, P.jitter(p, width * 0.5), dir.scale(0.05));
                        }
                    }
                    case "execution" -> {
                        P.add(P.glow(0xFFFFFF, 3.0f), P.jitter(p, width * 0.25));
                        P.add(P.glow(0x9FE8FF, 2.5f), P.jitter(p, width * 0.6));
                        if (i % 2 == 0) {
                            P.add(ParticleTypes.SNOWFLAKE, P.jitter(p, width), P.onSphere(0.08));
                        }
                    }
                    case "phantom" -> {
                        P.add(P.glow(0xB37BFF, 0.6f), p);
                        if (i % 3 == 0) {
                            P.add(ParticleTypes.WITCH, p);
                        }
                    }
                    case "palm", "blade" -> {
                        // Virgo T1 palm, Capricorn half-moons: the 3D object is the effect; only a light golden dust marks the path
                        if (i % 2 == 0) {
                            P.add(P.glow(v.color(), 0.9f), P.jitter(p, width * (0.3 + d / length)), dir.scale(0.15));
                        }
                    }
                    case "horn" -> {
                        P.add(P.glow(v.color(), 2.0f), P.jitter(p, width * 0.5 * (0.4 + d / length)));
                        if (i % 2 == 0) {
                            P.add(ParticleTypes.CLOUD, P.jitter(p, width * 0.5), dir.scale(0.2));
                        }
                    }
                    default -> { // gold
                        P.add(P.glow(v.color(), 1.8f), P.jitter(p, width * 0.3));
                        if (i % 2 == 0) {
                            P.add(P.spark(0xFFFFFF, 0.6f), P.jitter(p, width * 0.3), dir.scale(0.1));
                        }
                    }
                }
            }
            if (t == 0 && "execution".equals(v.text())) {
                shakeAt(start, 0.7f, 30);
            }
            return true;
        }
    }

    private static final class Chain extends Effect {
        Chain(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            if (t % 3 != 0) {
                return true;
            }
            Vec3 start = pos();
            Vec3 vec = new Vec3(v.dx(), v.dy(), v.dz());
            int steps = Math.max(2, (int) (vec.length() / 0.22));
            for (int i = 0; i <= steps; i++) {
                Vec3 p = start.add(vec.scale(i / (double) steps));
                double wobble = Math.sin(i * 0.9 + t) * 0.06;
                P.add(i % 2 == 0 ? P.link(v.color(), 0.9f) : P.glow(0xFFFFFF, 0.4f), p.add(0, wobble, 0));
            }
            Vec3 end = start.add(vec);
            for (int i = 0; i < n(4); i++) {
                P.add(ParticleTypes.ELECTRIC_SPARK, end, P.onSphere(0.3));
            }
            return true;
        }
    }

    // =================================================================================
    // Control effects
    // =================================================================================

    private static final class IcePrison extends Effect {
        IcePrison(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null) {
                return false;
            }
            double r = e.getBbWidth() * 0.9 + 0.35;
            double h = e.getBbHeight() + 0.5;
            Vec3 base = e.position();
            if (t == 0) {
                for (int i = 0; i < n(30); i++) {
                    P.add(ParticleTypes.ITEM_SNOWBALL, base.add(P.r(r), 0.1, P.r(r)), new Vec3(0, 0.3, 0));
                }
            }
            if (t % 2 == 0) {
                double grow = Math.min(1, (t + 1) / 8.0);
                for (int side = 0; side < 6; side++) {
                    double a = side / 6.0 * Math.PI * 2;
                    for (int k = 0; k < n(4); k++) {
                        double y = P.R.nextDouble() * h * grow;
                        P.add(P.crystal(0xCFF4FF, 1.2f), base.add(Math.cos(a) * r, y, Math.sin(a) * r));
                    }
                }
                P.add(P.glow(0xFFFFFF, 1.6f), base.add(0, h * grow, 0));
            }
            if (t == v.duration() - 1) {
                for (int i = 0; i < n(40); i++) {
                    P.add(ParticleTypes.ITEM_SNOWBALL, P.jitter(base.add(0, h / 2, 0), r), P.onSphere(0.3));
                    P.add(ParticleTypes.SNOWFLAKE, P.jitter(base.add(0, h / 2, 0), r), P.onSphere(0.15));
                }
            }
            return true;
        }
    }

    private static final class Root extends Effect {
        Root(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null || !e.isAlive()) {
                return false;
            }
            Vec3 base = e.position();
            double r = e.getBbWidth() * 0.8 + 0.3;
            switch (v.text()) {
                case "phantom" -> {
                    if (t % 2 == 0) {
                        double a = t * 0.4;
                        P.add(ParticleTypes.WITCH, base.add(Math.cos(a) * 0.4, e.getBbHeight() + 0.3, Math.sin(a) * 0.4));
                        P.add(P.glow(0xB37BFF, 0.7f), base.add(Math.cos(a + Math.PI) * 0.4, e.getBbHeight() + 0.3, Math.sin(a + Math.PI) * 0.4));
                    }
                }
                default -> {
                    int color = "crystal".equals(v.text()) ? 0xE6D2FF : v.color();
                    for (int ring = 0; ring < 2; ring++) {
                        double y = ring == 0 ? 0.2 : e.getBbHeight() * 0.55;
                        double a = t * (ring == 0 ? 0.3 : -0.3);
                        for (int i = 0; i < n(6); i++) {
                            double aa = a + i / 6.0 * Math.PI * 2;
                            P.add(P.glow(color, 0.8f), base.add(Math.cos(aa) * r, y, Math.sin(aa) * r));
                        }
                    }
                }
            }
            return true;
        }
    }

    private static final class Vortex extends Effect {
        Vortex(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Vec3 c = pos();
            float radius = v.scale();
            switch (v.text()) {
                case "ice" -> {
                    for (int i = 0; i < n(18); i++) {
                        double y = P.R.nextDouble() * 6;
                        double r = 0.5 + radius * 0.5 * (y / 6.0);
                        double a = t * 0.5 + y * 1.3 + i * 2.1;
                        Vec3 p = c.add(Math.cos(a) * r, y, Math.sin(a) * r);
                        P.add(P.crystal(0xFFFFFF, 1.1f), p);
                        if (i % 3 == 0) {
                            P.add(ParticleTypes.SNOWFLAKE, p, new Vec3(-Math.sin(a) * 0.3, 0.05, Math.cos(a) * 0.3));
                        }
                    }
                }
                case "nebula" -> {
                    for (int i = 0; i < n(26); i++) {
                        double rr = P.R.nextDouble() * radius;
                        double a = t * 0.25 + rr * 0.6 + (i % 3) * 2.09;
                        Vec3 p = c.add(Math.cos(a) * rr, 0.3 + P.R.nextDouble() * 2.5, Math.sin(a) * rr);
                        P.add(P.glow(i % 4 == 0 ? 0xFFFFFF : v.color(), 1.6f), p);
                        if (i % 5 == 0) {
                            P.add(ParticleTypes.CHERRY_LEAVES, p, new Vec3(-Math.sin(a) * 0.4, 0.05, Math.cos(a) * 0.4));
                        }
                    }
                    if (t % 4 == 0) {
                        for (int i = 0; i < n(20); i++) {
                            double a = i / 20.0 * Math.PI * 2 + t * 0.1;
                            P.add(P.glow(v.color(), 2.5f), c.add(Math.cos(a) * radius * 0.6, 10, Math.sin(a) * radius * 0.6));
                        }
                    }
                }
                case "triangle" -> {
                    double rot = t * 0.06;
                    Vec3[] corners = new Vec3[3];
                    for (int k = 0; k < 3; k++) {
                        double a = rot + k * Math.PI * 2 / 3;
                        corners[k] = c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
                    }
                    for (int k = 0; k < 3; k++) {
                        Vec3 a = corners[k], b = corners[(k + 1) % 3];
                        int steps = n((float) (a.distanceTo(b) / 0.4));
                        for (int i = 0; i < steps; i++) {
                            P.add(P.glow(v.color(), 1.4f), a.lerp(b, i / (double) steps));
                        }
                    }
                    for (int i = 0; i < n(6); i++) {
                        Vec3 off = new Vec3(P.r(radius), P.R.nextDouble() * 2, P.r(radius));
                        P.add(P.spark(0xFFFFFF, 0.6f), c.add(off), off.scale(-0.08));
                    }
                }
                case "labyrinth" -> {
                    for (int ring = 1; ring <= 3; ring++) {
                        double r = radius * ring / 3.0;
                        int count = n(8 * ring);
                        for (int i = 0; i < count; i++) {
                            double a = i / (double) count * Math.PI * 2 + t * 0.05 * (ring % 2 == 0 ? 1 : -1);
                            P.add(P.glow(ring % 2 == 0 ? 0xB58CFF : v.color(), 1.0f), c.add(Math.cos(a) * r, 0.2 + P.R.nextDouble() * 2.2, Math.sin(a) * r));
                        }
                    }
                    P.add(ParticleTypes.REVERSE_PORTAL, c.add(P.r(radius), 1, P.r(radius)));
                }
                case "dimension" -> {
                    for (int i = 0; i < n(20); i++) {
                        Vec3 off = P.onSphere(radius);
                        P.add(ParticleTypes.PORTAL, c.add(off), off.scale(-0.4));
                        P.add(P.glow(0x2A0F4A, 2.0f), c.add(off.scale(0.5)));
                    }
                    P.add(ParticleTypes.REVERSE_PORTAL, c, P.onSphere(0.3));
                }
                case "galaxy" -> {
                    for (int i = 0; i < n(40); i++) {
                        double rr = P.R.nextDouble() * radius;
                        double a = rr * 0.9 - t * 0.2 + (i % 2) * Math.PI;
                        int color = i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xB58CFF : 0xFFD54A;
                        P.add(P.glow(color, 1.8f), c.add(Math.cos(a) * rr, P.r(0.4), Math.sin(a) * rr));
                    }
                }
                default -> { // stars falling in
                    for (int i = 0; i < n(12); i++) {
                        Vec3 off = new Vec3(P.r(radius), 4 + P.R.nextDouble() * 4, P.r(radius));
                        P.add(P.spark(0xFFFFFF, 0.6f), c.add(off), off.scale(-0.12));
                        P.add(P.glow(v.color(), 1.6f), c.add(off.scale(P.R.nextDouble())));
                    }
                }
            }
            return true;
        }
    }

    private static final class DragonRise extends Effect {
        DragonRise(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Vec3 base = pos();
            for (int seg = 0; seg <= t; seg += Math.max(1, t / 6)) {
                double y = seg * 0.35;
                double a = seg * 0.6;
                Vec3 p = base.add(Math.cos(a) * 0.9, y, Math.sin(a) * 0.9);
                P.add(P.glow(v.color(), seg == t ? 2.6f : 1.4f), P.jitter(p, 0.15));
            }
            double y = t * 0.35;
            double a = t * 0.6;
            Vec3 head = base.add(Math.cos(a) * 0.9, y, Math.sin(a) * 0.9);
            for (int i = 0; i < n(8); i++) {
                P.add(P.glow(P.lighten(v.color(), 0.4f), 2.2f), P.jitter(head, 0.5));
            }
            P.add(ParticleTypes.SPLASH, P.jitter(head, 0.4));
            P.add(ParticleTypes.FALLING_WATER, P.jitter(head, 0.6));
            if (t == 0) {
                shakeAt(base, 0.3f, 16);
            }
            return true;
        }
    }

    // =================================================================================
    // Trail layer
    // =================================================================================

    private static final class Linger extends Effect {
        Linger(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            if (t % 3 != 0) {
                return true;
            }
            float r = v.scale();
            for (int i = 0; i < n(3 + r * 2); i++) {
                double a = P.R.nextDouble() * Math.PI * 2;
                double d = Math.sqrt(P.R.nextDouble()) * r;
                Vec3 p = pos().add(Math.cos(a) * d, 0.1, Math.sin(a) * d);
                switch (v.text()) {
                    case "fire" -> {
                        P.add(P.spark(0xFFBB55, .62f), p, new Vec3(0, 0.06, 0));
                        if (i % 2 == 0) {
                            P.add(P.glow(0xFF5719, .75f), p, new Vec3(0, 0.04, 0));
                        }
                    }
                    case "ice" -> {
                        P.add(P.glow(0xE8FBFF, 1.2f), p);
                        if (i % 2 == 0) {
                            P.add(ParticleTypes.SNOWFLAKE, p.add(0, 2 + P.R.nextDouble() * 2, 0), new Vec3(0, -0.05, 0));
                        }
                    }
                    default -> {
                        P.add(P.glow(v.color(), 1.0f), p);
                        if (i % 3 == 0) {
                            P.add(ParticleTypes.WAX_ON, p.add(0, 0.5, 0));
                        }
                    }
                }
            }
            return true;
        }
    }

    private static final class Revive extends Effect {
        Revive(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            Vec3 base = e != null ? e.position() : pos();
            if (t < 16) {
                for (int i = 0; i < n(10); i++) {
                    double a = t * 0.5 + i;
                    double r = 1.6 - t * 0.08;
                    P.add(ParticleTypes.WHITE_ASH, base.add(Math.cos(a) * r, P.R.nextDouble() * 2, Math.sin(a) * r));
                    P.add(ParticleTypes.LARGE_SMOKE, base.add(Math.cos(a) * r, P.R.nextDouble() * 2, Math.sin(a) * r), new Vec3(0, 0.02, 0));
                }
            } else if (t == 16) {
                P.flash(base.add(0, 1, 0));
                for (int i = 0; i < n(80); i++) {
                    Vec3 off = P.onSphere(1);
                    P.add(P.spark(0xFFC353, .85f), base.add(0, 1, 0), off.scale(0.4));
                    P.add(P.glow(v.color(), .88f), base.add(0, 1, 0).add(off.scale(2)));
                }
                shakeAt(base, 0.7f, 20);
            } else if (false) {
                // fire bird rising (now a 3D bird: ObjectScripts "phoenix_rebirth")
                double y = (t - 16) * 0.25;
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < n(5); k++) {
                        double wing = k * 0.35;
                        P.add(ParticleTypes.FLAME, base.add(side * wing, 1.5 + y - wing * 0.4, 0), new Vec3(0, 0.05, 0));
                    }
                }
                P.add(P.glow(v.color(), 2.4f), base.add(0, 1.8 + y, 0));
            }
            return true;
        }
    }

    private static final class LightPillar extends Effect {
        LightPillar(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            if (t % 2 != 0) {
                return true;
            }
            for (int i = 0; i < n(20); i++) {
                double y = P.R.nextDouble() * 40;
                P.add(P.spark(0xFFFFFF, 0.6f), pos().add(P.r(0.3), y, P.r(0.3)), new Vec3(0, 0.2, 0));
                P.add(P.glow(v.color(), 3.0f), pos().add(P.r(0.5), y, P.r(0.5)));
            }
            return true;
        }
    }

    private static final class Spiral extends Effect {
        Spiral(Payloads.Vfx v) {
            super(v);
        }

        @Override
        boolean run(int t) {
            Entity e = entity();
            if (e == null) {
                return false;
            }
            Vec3 base = e.position();
            for (int k = 0; k < 2; k++) {
                for (int i = 0; i < n(6); i++) {
                    double a = t * 0.8 + k * Math.PI + i * 0.5;
                    double y = i * 0.35;
                    Vec3 p = base.add(Math.cos(a) * 1.4, y, Math.sin(a) * 1.4);
                    P.add(P.glow(v.color(), 1.3f), p);
                    if (i % 2 == 0) {
                        P.add(P.spark(0xFFFFFF, 0.6f), p);
                    }
                }
            }
            return true;
        }
    }
}
