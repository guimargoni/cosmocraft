package com.cosmocraft.client.fx3d;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.cosmocraft.network.Payloads;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Choreography of the 3D objects of every technique, keyed by technique id (played when the technique executes)
 * or by a named effect sent by the technique (ice coffin, chains binding a target...).
 * New techniques must add their script here: each power has its own animated objects.
 */
public final class ObjectScripts {
    private static final Map<String, Consumer<Payloads.Vfx>> SCRIPTS = new HashMap<>();
    private static final RandomSource R = RandomSource.create();
    /** Colours of the half-moon of Capricorn: amber body, light golden rim, warm white core. */
    private static final int BLADE_BODY = 0xFFB040, BLADE_RIM = 0xFFE08A, BLADE_CORE = 0xFFF6E0;

    private ObjectScripts() {}

    public static void play(Payloads.Vfx v) {
        // the body takes the pose of the technique (players and the Saints that fight them)
        com.cosmocraft.client.anim.TechniquePoses.strike(v.entityId(), v.text());
        Consumer<Payloads.Vfx> script = SCRIPTS.get(v.text());
        if (script != null && Minecraft.getInstance().level != null) {
            script.accept(v);
        }
    }

    // ------------------------------------------------------------------ helpers

    public static void rollingCrash(Payloads.Vfx v) {
        Entity e = entity(v);
        if (e == null) {
            return;
        }
        // around one's own camera the spiral turns wider, so it never covers the screen
        boolean eyes = ownFirstPerson(v.entityId());
        float radius = eyes ? 1.87f : 1.15f;
        for (int k = 0; k < 2; k++) {
            FxObject band = FxObjects.solid(Meshes.CRASH_SPIRAL, e.position()).follow(e.getId(), Vec3.ZERO)
                    .tint(k == 0 ? 0xFFFFFF : 0x66DFFF).rotate(0, k * 180, 0).spin(0, -41, 0)
                    .scale(radius).life(16).fade(2, 5).edge(Meshes.CRASH_SPIRAL, 0x68CFFF, .94f);
            band.stretchY = band.prevStretchY = 1 / radius;
            band.alpha = eyes ? .44f : .81f;
            band.onTick(o -> o.stretchY = (.48f + .52f * Math.min(1, o.age / 7f)) / radius);
        }
    }

    private static Entity entity(Payloads.Vfx v) {
        return Minecraft.getInstance().level.getEntity(v.entityId());
    }

    private static Vec3 pos(Payloads.Vfx v) {
        return new Vec3(v.x(), v.y(), v.z());
    }

    private static Vec3 dir(Payloads.Vfx v) {
        Vec3 d = new Vec3(v.dx(), v.dy(), v.dz());
        return d.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : d.normalize();
    }

    private static Vec3 flat(Vec3 d) {
        Vec3 f = new Vec3(d.x, 0, d.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 side(Vec3 d) {
        Vec3 f = flat(d);
        return new Vec3(-f.z, 0, f.x);
    }

    /** Point in front of the chest of the caster at cast time. */
    private static Vec3 hand(Payloads.Vfx v) {
        return pos(v).add(dir(v).scale(0.9)).add(0, -0.35, 0);
    }

    private static double r(double a) {
        return (R.nextDouble() - 0.5) * 2 * a;
    }

    private static void shards(Vec3 at, int count, int color, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3 velocity = new Vec3(r(1), R.nextDouble() * 0.8 + 0.2, r(1)).normalize().scale(speed * (0.5 + R.nextDouble()));
            FxObjects.solid(Meshes.SHARD, at.add(r(0.5), r(0.6), r(0.5))).tint(color).vel(velocity).gravity(0.04).drag(0.96)
                    .spin((float) r(25), (float) r(25), (float) r(25)).scale(1.2f + (float) R.nextDouble()).life(22 + R.nextInt(10)).fade(0, 8);
        }
    }

    /** A thin glowing thread from a to b (nets, webs, constellation lines). */
    private static FxObject thread(Vec3 a, Vec3 b, int tint, int life, int delay) {
        Vec3 d = b.subtract(a);
        FxObject t = FxObjects.glow(Meshes.THREAD, a).tint(tint).face(d).rotate(90, 0, 0).life(life).fade(2, 6).delay(delay);
        t.stretchY = t.prevStretchY = (float) d.length();
        t.bloom = false;
        return t;
    }

    /** A bow of golden light: curved limbs bending back toward the archer and a bright string (Sagittarius). */
    private static void bowOfLight(Vec3 at, Vec3 d, int color, float size, int life) {
        FxObject limbs = FxObjects.glow(Meshes.BLADE_CRESCENT_EDGE, at).tint(color).face(d).rotate(0, -90, 0).scale(size * 0.6f).growTo(size, 0.5f)
                .life(life).fade(1, 5);
        limbs.bloom = false;
        FxObjects.glow(Meshes.BLADE_CRESCENT_CORE, at).tint(0xFFF6E0).face(d).rotate(0, -90, 0).scale(size * 0.6f).growTo(size, 0.5f)
                .life(life).fade(1, 5);
        Vec3 up = new Vec3(0, 1, 0);
        thread(at.add(up.scale(size * 0.97)).subtract(d.scale(size * 0.7)), at.subtract(up.scale(size * 0.97)).subtract(d.scale(size * 0.5)), 0xFFFFFF, life, 0);
    }

    /** A jagged bolt of electricity from a along d (length blocks), with short forks; flickers for life ticks. */
    private static void boltOfLight(Vec3 a, Vec3 d, double length, int color, int life) {
        Vec3 dir = d.normalize(), s = side(dir), u = s.cross(dir).normalize();
        Vec3 prev = a;
        int steps = 9;
        for (int i = 1; i <= steps; i++) {
            Vec3 next = a.add(dir.scale(length * i / steps)).add(s.scale(i < steps ? r(0.6) : 0)).add(u.scale(i < steps ? r(0.6) : 0));
            thread(prev, next, i % 3 == 0 ? 0xFFFFFF : color, life, i / 3);
            if (i % 3 == 1 && i < steps) {
                Vec3 fork = next.add(dir.scale(length * 0.12)).add(s.scale(r(1.4))).add(u.scale(r(1.4)));
                thread(next, fork, color, life - 2, i / 3 + 1);
            }
            prev = next;
        }
    }

    private static void rocks(Vec3 at, int count, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3 velocity = new Vec3(r(1), 0.6 + R.nextDouble() * 0.6, r(1)).normalize().scale(speed * (0.6 + R.nextDouble() * 0.6));
            FxObjects.solid(Meshes.STONE_CHUNK, at.add(r(1), 0.2, r(1))).vel(velocity).gravity(0.06).drag(0.98)
                    .spin((float) r(20), (float) r(20), (float) r(20)).scale(0.5f + (float) R.nextDouble() * 0.5f).life(26).fade(0, 6);
        }
    }

    /** A dragon (head + body) flying along a path function p(t) with t in 0..1. */
    private static void dragonAlong(java.util.function.Function<Float, Vec3> path, int color, int life, float size, int segments, int delay) {
        dragonAlong(path, color, life, size, segments, delay, false);
    }

    /** solid: a dragon of coloured matter (no additive light), for big or many dragons that would turn the screen white. */
    private static void dragonAlong(java.util.function.Function<Float, Vec3> path, int color, int life, float size, int segments, int delay, boolean solid) {
        for (int k = segments; k >= 0; k--) {
            final int index = k;
            Mesh mesh = k == 0 ? Meshes.DRAGON_HEAD : Meshes.DRAGON_SEGMENT;
            float segScale = k == 0 ? size : size * (1 - k / (float) (segments + 3));
            FxObject part = (solid ? FxObjects.solid(mesh, path.apply(0f)).tint(Mesh.lighten(color, 0.15f)) : FxObjects.glow(mesh, path.apply(0f)).tint(color))
                    .scale(segScale).life(life).fade(3, 8).delay(delay);
            part.alpha = solid ? .85f : k == 0 ? .47f : .35f;
            part.bloom = k == 0;
            part.onTick(o -> {
                float t = Math.max(0, (o.age - index * 1.4f) / (float) life);
                Vec3 here = path.apply(t);
                Vec3 ahead = path.apply(Math.min(1, t + 0.02f));
                o.pos = here;
                o.face(ahead.subtract(here));
            });
        }
    }

    /** Round shield (Dragon): a disc with a raised boss in the middle, facing +Z. */
    private static final Mesh SHIELD = Mesh.builder()
            .push().rotateX(90).crystal(16, 0.85f, 0.1f, 0.0f, false, 0xFFFFFF).pop()
            .push().rotateX(90).translate(0, 0.1f, 0).crystal(8, 0.3f, 0.12f, 0.15f, false, 0xE8FFF0).pop()
            .build();

    /** Humanoid afterimage (Aries teleport). */
    private static final Mesh SILHOUETTE = CosmoForms.spirit(false);

    static {
        // ============================== PEGASUS ==============================

        // Meteoro de Pegaso: a standing circle in front of the knight, from the feet to the head; every punch leaves from
        // a point inside it and flies straight ahead, all parallel, like light running through an invisible tube
        SCRIPTS.put("pegasus_meteor", v -> {
            Vec3 d = dir(v), f = flat(d), s = side(d);
            Vec3 u = s.cross(d).normalize();
            if (u.y < 0) {
                u = u.scale(-1);
            }
            // the mouth of the tube: from just above the feet to the top of the head, a little ahead (same circle as the server)
            double radius = 0.9;
            Vec3 mouth = pos(v).add(0, -0.65, 0).add(d.scale(1.3));
            constellation(com.cosmocraft.armor.CosmoArmors.PEGASUS.constellation(), pos(v).add(f.scale(13)).add(0, 1.6, 0), f, 7, v.color(), 22, 1, 0.9f);
            boolean own = ownFirstPerson(v.entityId());
            // Fourteen waves of three visual strokes. Only server hits trigger impacts.
            // Offset each wave by the golden angle to keep adjacent silhouettes apart.
            double phase = R.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < 42; i++) {
                int wave = i / 3;
                double angle = phase + wave * 2.39996323 + (i % 3) * Math.PI * 2 / 3;
                double radial = radius * (.61 + .38 * ((i * 7 % 13) / 12.0));
                Vec3 start = mouth.add(s.scale(Math.cos(angle) * radial)).add(u.scale(Math.sin(angle) * radial));
                if (own) {
                    start = start.add(d.scale(1.62));
                    if (start.subtract(pos(v)).cross(d).lengthSqr() < .24) {
                        start = start.add(s.scale(Math.cos(angle) >= 0 ? .53 : -.53));
                    }
                }
                Vec3 velocity = d.scale(2.2);
                float size = (own ? .59f : .82f) * (i % 3 == 0 ? 1.16f : .92f);
                float roll = (float) (Math.cos(angle) * 31);
                FxObject fist = FxObjects.solid(Meshes.METEOR_FIST, start).face(d).rotate(0, 0, roll)
                        .edge(Meshes.METEOR_RIM, 0x53CBFF, 1.28f).vel(velocity).scale(size)
                        .life(9).fade(1, 4).delay(wave);
                fist.alpha = .84f;
                Vec3 wrist = start.subtract(u.scale(size * .22)).subtract(d.scale(.17));
                FxObject tail = FxObjects.glow(Meshes.METEOR, wrist).face(d).rotate(0, 0, roll)
                        .tint(0x36AEFF).vel(velocity).scale(size * 1.72f).life(9).fade(1, 5).delay(wave);
                tail.bloom = false;
                tail.alpha = .63f;
                FxObjects.glow(Meshes.STAR, wrist).tint(0xCBF8FF).face(d).spin(0, 0, 12)
                        .vel(velocity).scale(size * .27f).life(8).fade(1, 4).delay(wave).alpha = .68f;
            }
        });
        // Investida de Pegaso: wings open on the back and feathers of light are left in the air (and rush past the eyes)
        SCRIPTS.put("pegasus_rush", v -> {
            wings(v, 0xBCEAFF, 12, 1.06f, true);
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(7);
            driver.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                Vec3 at = owner.position().add(0, 1.0, 0);
                Vec3 look = owner.getLookAngle();
                Vec3 sd = side(look);
                for (int k = 0; k < 2; k++) {
                    Vec3 flank = at.add(sd.scale((k == 0 ? 1 : -1) * (1.14 + R.nextDouble() * .49))).add(0, r(.67), 0);
                    feather(flank, k == 0 ? 0xFFFFFF : 0x77CBFF, 24, look.scale(-.045).add(0, .035, 0), .62f);
                    FxObjects.glow(Meshes.STREAK, flank).face(look).tint(0x7FDAFF).scale(1.34f)
                            .vel(look.scale(-.23)).life(5).fade(1, 4).bloom = false;
                }
            });
        });
        // Cometa de Pegaso: the meteors gather into one sphere ahead of the fist before the comet leaves
        SCRIPTS.put("pegasus_comet", v -> {
            Vec3 d = dir(v);
            Vec3 c = pos(v).add(d.scale(2.4)).add(0, -0.25, 0);
            Vec3 lateral = side(d), up = lateral.cross(d).normalize();
            for (int i = 0; i < 14; i++) {
                double angle = i * Math.PI / 7;
                Vec3 from = c.add(lateral.scale(Math.cos(angle) * 2.4)).add(up.scale(Math.sin(angle) * 1.7));
                Vec3 path = c.subtract(from);
                FxObjects.glow(Meshes.METEOR, from).tint(i % 2 == 0 ? 0x69CBFF : 0xD5F5FF)
                        .face(path).vel(path.scale(.25)).scale(.54f).life(5).fade(1, 2).bloom = false;
            }
            FxObjects.glow(Meshes.SPHERE, c).tint(v.color()).scale(0.3f).growTo(1.12f, .45f).life(5).fade(1, 3).alpha = .27f;
            FxObjects.glow(Meshes.RING_THIN, c.add(d.scale(0.8))).tint(v.color()).face(d).scale(0.3f).growTo(1.3f, .4f).life(7).fade(0, 5).bloom = false;
        });
        // the comet bursts: a ring of light on the ground, one standing, stars flying out
        SCRIPTS.put("comet_burst", v -> {
            Vec3 at = pos(v);
            float radius = Math.max(2, v.scale());
            FxObjects.glow(Meshes.SPHERE, at).tint(0xFFFFFF).scale(0.5f).growTo(radius * 1.1f, 0.5f).life(7).fade(0, 6).alpha = .23f;
            FxObjects.glow(Meshes.RING_THIN, at.add(0, -0.6, 0)).tint(v.color()).rotate(90, 0, 0).scale(0.5f).growTo(radius, .3f).life(14).fade(0, 10).bloom = false;
            FxObjects.glow(Meshes.RING_THIN, at.add(0, -0.4, 0)).tint(0xFFFFFF).rotate(90, 0, 0).scale(0.5f).growTo(radius * .78f, .4f).life(10).fade(0, 8).bloom = false;
            FxObjects.glow(Meshes.RING_THIN, at).tint(v.color()).rotate(0, (float) r(180), 0).scale(0.5f).growTo(radius * 1.3f, 0.35f).life(11).fade(0, 8);
            starBurst(at, v.color(), 14, 0.5f);
        });
        // Rolling Crash: a double spiral of light turns around the pair while they rise
        SCRIPTS.put("pegasus_rolling_crash", v -> {}); // SPIRAL confirms the grab
        // the fall of the Rolling Crash: a crater of light, a short pillar and stones thrown up
        SCRIPTS.put("pegasus_crash_land", v -> {
            Vec3 at = ground(pos(v));
            if (Math.abs(at.y - v.y()) > .7) return; // airborne hit: omit the ground decal and debris
            for (int i = 0; i < 3; i++) {
                FxObjects.glow(Meshes.RING_THIN, at.add(0, 0.1, 0)).tint(i == 1 ? 0xFFFFFF : v.color()).rotate(90, 0, 0).scale(0.4f)
                        .growTo(3.2f + i * 0.9f, 0.3f).life(16).fade(0, 10).delay(i * 2);
            }
            FxObjects.glow(Meshes.STREAK, at).tint(0xFFFFFF).face(new Vec3(0, 1, 0)).scale(1.0f).growTo(3.5f, 0.5f).life(8).fade(0, 6);
            FxObjects.glow(Meshes.SPHERE, at.add(0, 0.5, 0)).tint(v.color()).scale(0.6f).growTo(2.4f, 0.5f).life(7).fade(0, 6);
            rocks(at, 12, 0.7);
            starBurst(at.add(0, 0.6, 0), v.color(), 10, 0.45f);
        });
        // Cosmo Ardente: blue flames rise around the knight, wings open and the winged horse rears above, in profile
        SCRIPTS.put("pegasus_burning_cosmo", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            Vec3 f = flat(dir(v));
            // the spirit appears over the battlefield, in profile, rearing: seen in first and in third person
            Vec3 spirit = e.position().add(f.scale(8.3)).add(side(f).scale(2.35)).add(0, 1.6, 0);
            FxObject horse = FxObjects.solid(Meshes.HORSE, spirit).tint(Mesh.lighten(v.color(), .48f)).edge(Meshes.HORSE, v.color(), .65f).face(side(f).scale(-1)).scale(0.6f).growTo(1.9f, 0.12f).life(60).fade(6, 16);
            horse.alpha = .68f;
            horse.rotate(-30, 0, 0);
            // the wing rises from its back, seen from the side
            FxObject horseWing = FxObjects.glow(Meshes.WING_BACK, spirit.add(0, 2.4, 0)).tint(v.color()).face(f).scale(0.3f).growTo(1.3f, 0.12f)
                    .life(60).fade(6, 16);
            horseWing.alpha = .37f;
            horseWing.bloom = false;
            horseWing.rotate(0, 0, 55);
            // Release feathers from the dissolving wing before the last glints fade.
            for (int i = 0; i < 12; i++) {
                Vec3 root = spirit.add(0, 2.62 + r(.47), 0).add(side(f).scale(r(1.43)));
                FxObjects.solid(Meshes.FEATHER, root).tint(i % 3 == 0 ? 0xFFFFFF : 0x7FCEFF)
                        .rotate(30, i * 29, 10).spin(3, 6, 2).vel(f.scale(.052).add(0, -.04, 0))
                        .gravity(.004).scale(.58f).life(24).delay(43 + i).fade(3, 12);
            }
            wings(v, v.color(), 60, 1.0f);
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(50);
            driver.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                double min = ownFirstPerson(v.entityId()) ? 1.8 : 0.7;
                for (int k = 0; k < 2; k++) {
                    double a = R.nextDouble() * Math.PI * 2, rad = min + R.nextDouble() * 0.6;
                    FxObject flame = FxObjects.glow(Meshes.FLAME, owner.position().add(Math.cos(a) * rad, R.nextDouble() * 0.4, Math.sin(a) * rad))
                            .tint(k == 0 ? v.color() : Mesh.lighten(v.color(), 0.5f)).vel(new Vec3(0, 0.12 + R.nextDouble() * 0.06, 0)).drag(0.97)
                            .scale(0.5f + (float) R.nextDouble() * 0.4f).growTo(0.1f, 0.06f).life(16).fade(2, 8);
                    flame.alpha = .34f;
                    flame.bloom = false;
                }
            });
        });

        // ============================== DRAGON ==============================

        // Cólera do Dragão: a dragon rises in a spiral with the uppercut
        SCRIPTS.put("dragon_rising_dragon", v -> {
            Vec3 base = pos(v).add(flat(dir(v)).scale(1.5)).add(0, -1.4, 0);
            dragonAlong(t -> base.add(Math.cos(t * 12) * (0.6 + t), t * 9, Math.sin(t * 12) * (0.6 + t)), v.color(), 28, 1.3f, 10, 0);
        });
        // Escudo do Dragão: the round metal shield of the cloth on the left arm, the dragon shining on its face
        SCRIPTS.put("dragon_shield", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            boolean own = ownFirstPerson(v.entityId());
            int life = 100;
            float size = own ? 0.5f : 0.75f;
            FxObject shield = FxObjects.solid(Meshes.ROUND_SHIELD, e.position()).tint(0xFFFFFF).follow(e.getId(), new Vec3(0, 1.1, 0))
                    .scale(0.2f).growTo(size, 0.35f).life(life).fade(2, 8);
            FxObject emblem = FxObjects.glow(Meshes.DRAGON_HEAD, e.position()).tint(v.color()).follow(e.getId(), new Vec3(0, 1.1, 0))
                    .scale(0.1f).growTo(size * 0.42f, 0.35f).life(life).fade(4, 8);
            emblem.alpha = 0.8f;
            FxObject[] parts = {shield, emblem};
            for (int i = 0; i < 2; i++) {
                final boolean isEmblem = i == 1;
                parts[i].onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner == null) {
                        return;
                    }
                    Vec3 look = owner.getLookAngle(), f = flat(look), left = side(look).scale(-1);
                    // on the left arm; through one's own eyes, low on the left of the view
                    Vec3 off = own ? new Vec3(0, owner.getEyeHeight() - 0.5, 0).add(look.scale(1.1)).add(left.scale(0.55))
                            : new Vec3(0, 1.05, 0).add(f.scale(0.5)).add(left.scale(0.42));
                    if (isEmblem) {
                        off = off.add((own ? look : f).scale(0.08 * size / 0.75));
                    }
                    o.offset = off;
                    o.face(own ? look : f);
                    if (isEmblem) {
                        o.rot.rotateX((float) Math.toRadians(-90)).rotateZ((float) Math.PI);
                    }
                });
            }
        });
        // a blow stopped by a shield (Dragon, Libra, Crystal Wall...): sparks fly from the front of the knight
        SCRIPTS.put("shield_block", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            Vec3 f = flat(e.getLookAngle());
            Vec3 at = e.position().add(0, 1.1, 0).add(f.scale(0.8));
            starBurst(at, v.color(), 8, 0.3f);
            for (int i = 0; i < 10; i++) {
                Vec3 vel = f.scale(0.2).add(r(0.25), 0.1 + R.nextDouble() * 0.2, r(0.25));
                FxObjects.glow(Meshes.STREAK, at).tint(i % 2 == 0 ? 0xFFF0A0 : 0xFFFFFF).face(vel).vel(vel).gravity(0.03).scale(0.35f).life(7).fade(0, 3);
            }
            FxObject ring = FxObjects.glow(Meshes.RING_THIN, at).tint(v.color()).face(f).scale(0.3f).growTo(1.2f, 0.45f).life(6).fade(0, 4);
            ring.alpha = 0.8f;
        });
        // Dragão Voador: the knight rushes as a dragon of light: the head leads, the body waves behind and above
        SCRIPTS.put("dragon_flying_dragon", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            boolean own = ownFirstPerson(v.entityId());
            int life = 16;
            FxObject head = FxObjects.glow(Meshes.DRAGON_HEAD, e.position()).tint(v.color()).follow(e.getId(), Vec3.ZERO).scale(0.4f)
                    .growTo(own ? 1.1f : 1.4f, 0.4f).life(life).fade(2, 6);
            head.alpha = 0.75f;
            head.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                Vec3 look = owner.getLookAngle();
                o.offset = own ? new Vec3(0, owner.getEyeHeight() - 0.5, 0).add(look.scale(3.2)) : new Vec3(0, 1.1, 0).add(look.scale(1.5));
                o.face(look);
            });
            for (int k = 1; k <= (own ? 0 : 9); k++) {
                final int index = k;
                FxObject seg = FxObjects.solid(Meshes.DRAGON_SEGMENT, e.position()).tint(Mesh.lighten(v.color(), 0.2f)).follow(e.getId(), Vec3.ZERO)
                        .scale(1.2f - k * 0.08f).life(life).fade(2, 6);
                seg.alpha = 0.8f;
                seg.onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner == null) {
                        return;
                    }
                    Vec3 f = flat(owner.getLookAngle()), sd = side(f);
                    double wave = Math.sin(o.age * 0.9 - index * 0.8);
                    // the body runs behind and rises over the head, so the camera behind still sees the knight
                    o.offset = new Vec3(0, 1.3 + index * 0.22, 0).add(f.scale(1.0 - index * 0.45)).add(sd.scale(wave * 0.7));
                    o.face(f.add(0, 0.2, 0).add(sd.scale(Math.cos(o.age * 0.9 - index * 0.8) * 0.5)));
                });
            }
        });
        // Despertar do Dragão: the dragon tattoo lights up on the back, and a ghost dragon coils up around the knight
        SCRIPTS.put("dragon_awakening", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            boolean own = ownFirstPerson(v.entityId());
            int life = 240;
            // the tattoo: a dragon drawn up the back, from the waist to the shoulder, head turned to the left shoulder
            double[][] path = {{-0.12, 0.85}, {0.05, 0.98}, {0.16, 1.1}, {0.08, 1.22}, {-0.08, 1.32}, {-0.16, 1.44}, {-0.05, 1.56}, {0.12, 1.62}};
            for (int k = 0; k < path.length; k++) {
                final int index = k;
                final double sx = path[k][0], y = path[k][1];
                boolean headPart = k == path.length - 1;
                FxObject part = FxObjects.glow(headPart ? Meshes.DRAGON_HEAD : Meshes.DRAGON_SEGMENT, e.position()).tint(v.color()).follow(e.getId(), Vec3.ZERO)
                        .scale(headPart ? 0.32f : 0.26f).life(life).fade(4, 20).delay(k * 2);
                part.alpha = 0.85f;
                part.onTick(o -> {
                    if (!(Minecraft.getInstance().level.getEntity(v.entityId()) instanceof net.minecraft.world.entity.LivingEntity owner)) {
                        return;
                    }
                    double yaw = Math.toRadians(owner.yBodyRot);
                    Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-fwd.z, 0, fwd.x);
                    o.offset = fwd.scale(-0.2).add(right.scale(sx)).add(0, y, 0);
                    Vec3 next = index + 1 < path.length ? new Vec3(path[index + 1][0] - sx, path[index + 1][1] - y, 0) : new Vec3(0.3, 0.2, 0);
                    // lying flat on the back, pointing along the drawing
                    o.face(right.scale(next.x).add(0, next.y, 0));
                    o.scale = (float) ((headPart ? 0.32 : 0.26) * (0.9 + 0.12 * Math.sin(o.age * 0.25)));
                });
            }
            // the ghost dragon coiling up around the body
            Vec3 c = e.position();
            double radius = own ? 3.2 : 1.3;
            dragonAlong(t -> c.add(Math.cos(t * 11) * radius, 0.2 + t * 4.5, Math.sin(t * 11) * radius), v.color(), 32, own ? 0.6f : 0.9f, 9, 0, true);
        });
        // Cem Dragões: the waterfall of Rozan pours far ahead, a giant dragon leaps out of it and arcs over the field while the
        // hundred dragons (projectiles) fly
        SCRIPTS.put("dragon_hundred_dragons", v -> {
            Vec3 d = flat(dir(v)), s = side(d);
            Vec3 fall = ground(pos(v).add(d.scale(18)));
            for (int i = 0; i < 70; i++) {
                double x = r(5.5);
                Vec3 top = fall.add(s.scale(x)).add(0, 10 + R.nextDouble() * 2, 0);
                FxObject drop = FxObjects.solid(Meshes.STREAK, top).tint(i % 3 == 0 ? 0xFFFFFF : Mesh.lighten(v.color(), 0.35f)).face(new Vec3(0, -1, 0))
                        .vel(new Vec3(0, -0.75 - R.nextDouble() * 0.3, 0)).scale(2.0f + (float) R.nextDouble()).life(15).fade(2, 3).delay(i % 30);
                drop.alpha = 0.55f;
            }
            for (int i = 0; i < 8; i++) {
                FxObject foam = FxObjects.solid(Meshes.SPHERE_LOW, fall.add(s.scale(r(5)))).tint(0xF0FFFA).scale(0.4f).growTo(1.2f, 0.2f).life(30).fade(4, 10)
                        .delay(i * 2);
                foam.alpha = 0.5f;
            }
            Vec3 start = fall.add(0, 2, 0);
            // it leaps out of the waterfall and arcs high over the knight
            Vec3 knight = pos(v).add(d.scale(-2)).add(0, 7, 0);
            dragonAlong(t -> start.add(knight.subtract(start).scale(t)).add(0, Math.sin(t * Math.PI) * 6, 0).add(s.scale(Math.sin(t * 7) * 1.5)),
                    v.color(), 36, 2.2f, 14, 4, true);
            // the hundred dragons: five more rise behind the knight and snake forward, each on its own path
            for (int k = 0; k < 5; k++) {
                final double lane = (k - 2) * 2.2, phase = k * 1.3, lift = 2.5 + (k % 2) * 1.5;
                Vec3 from = pos(v).add(d.scale(-3)).add(s.scale(lane * 0.6)).add(0, lift, 0);
                Vec3 to = pos(v).add(d.scale(16)).add(s.scale(lane)).add(0, -0.5, 0);
                dragonAlong(t -> from.add(to.subtract(from).scale(t)).add(0, Math.sin(t * Math.PI) * 2.5, 0).add(s.scale(Math.sin(t * 9 + phase) * 1.1)),
                        Mesh.lighten(v.color(), 0.1f * (k % 3)), 24, 1.1f, 9, 2 + k * 3, true);
            }
        });

        // ============================== CYGNUS ==============================

        // Pó de Diamante: a freezing gust that turns as it opens, made of glittering ice crystals; the ground freezes on its path
        SCRIPTS.put("cygnus_diamond_dust", v -> {
            Vec3 d = dir(v), f = flat(d), s = side(d);
            Vec3 u = s.cross(d).normalize();
            if (u.y < 0) {
                u = u.scale(-1);
            }
            boolean own = ownFirstPerson(v.entityId());
            // from one's own eyes the gust is born a little further on, or the first crystals cover the screen; seen from outside
            // it leaves the raised fist above the head and dives a little on the target (from behind, the body would hide it)
            Vec3 origin = own ? hand(v).add(d.scale(1.8)) : pos(v).add(0, 0.55, 0).add(d.scale(0.7));
            if (!own) {
                d = pos(v).add(d.scale(11)).add(0, -0.9, 0).subtract(origin).normalize();
                s = side(d);
                u = s.cross(d).normalize();
                if (u.y < 0) {
                    u = u.scale(-1);
                }
            }
            final Vec3 up = u, dd = d, ss = s;
            for (int i = 0; i < 70; i++) {
                final double phase = R.nextDouble() * Math.PI * 2;
                final double spread = 0.35 + R.nextDouble() * 0.65;
                final double speed = 0.85 + R.nextDouble() * 0.35;
                boolean sparkle = i % 3 == 0;
                FxObject c = sparkle
                        ? FxObjects.glow(i % 9 == 0 ? Meshes.SNOW : Meshes.STAR, origin).face(dd).spin(0, 0, 9).tint(i % 2 == 0 ? 0xFFFFFF : v.color()).scale((own ? 0.1f : 0.17f) + (float) R.nextDouble() * 0.08f)
                        : FxObjects.solid(Meshes.SHARD, origin).tint(i % 4 == 1 ? 0xFFFFFF : 0xD8F6FF).scale((own ? 0.9f : 1.5f) + (float) R.nextDouble() * 0.8f)
                                .spin((float) r(30), (float) r(30), (float) r(30));
                c.life(13 + R.nextInt(4)).fade(1, 5).delay(i / 6);
                if (sparkle) {
                    c.alpha = 0.7f;
                    if (i % 9 == 0) c.scale(own ? .24f : .42f);
                }
                // the gust turns around its axis while it opens like a cone
                c.onTick(o -> {
                    double dist = o.age * speed;
                    double a = phase + o.age * 0.32;
                    double radius = (0.3 + dist * 0.24) * spread;
                    o.pos = origin.add(dd.scale(dist)).add(ss.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
                });
            }
            // white wind lines turning with the gust
            for (int i = 0; i < (own ? 0 : 8); i++) {
                final double phase = i * Math.PI * 2 / 8;
                FxObject w = FxObjects.solid(Meshes.STREAK, origin).tint(0xFFFFFF).scale(1.3f).life(12).fade(1, 6).delay(i % 3);
                w.alpha = 0.5f;
                w.onTick(o -> {
                    double dist = o.age * 1.0;
                    double a = phase + o.age * 0.32;
                    double radius = 0.3 + dist * 0.18;
                    Vec3 at = origin.add(dd.scale(dist)).add(ss.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
                    Vec3 tangent = dd.add(ss.scale(-Math.sin(a) * 0.5)).add(up.scale(Math.cos(a) * 0.5)).normalize();
                    o.pos = at;
                    o.face(tangent);
                });
            }
            // the ground freezes along the path, patch by patch, as the gust passes
            Vec3 feet = pos(v).add(0, -1.62, 0);
            for (int i = 0; i < 9; i++) {
                double dist = 2.6 + i * 1.1;
                Vec3 at = feet.add(f.scale(dist)).add(s.scale(r(0.5 + i * 0.12)));
                frostPatch(ground(at), 0.4f + i * 0.04f, 70, (int) dist);
            }
        });
        // Trovão Aurora: three ribbons of the northern lights (green, blue, violet) wave around a white core, frost rings run along
        SCRIPTS.put("cygnus_aurora_thunder", v -> {
            int life = Math.max(20, v.duration() - 8);
            int[] colors = {0x7CFFB2, v.color(), 0xC59CFF};
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, pos(v)).scale(0).life(life);
            driver.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                Vec3 look = owner.getLookAngle();
                Vec3 sd = side(look), up = sd.cross(look).normalize();
                boolean own = ownFirstPerson(v.entityId());
                Vec3 start = owner.getEyePosition().add(look.scale(own ? 2.4 : 0.9)).add(0, -0.35, 0);
                double length = reach(owner.getEyePosition(), look, 18);
                for (int k = 0; k < 3; k++) {
                    Vec3 prev = null;
                    for (double t = 0; t <= length; t += 0.8) {
                        double a = t * 0.8 - o.age * 0.7 + k * Math.PI * 2 / 3;
                        double amp = own ? 0.15 + Math.min(1, t / 4) * 0.25 : 0.35 + Math.min(1, t / 3) * 0.8;
                        Vec3 p = start.add(look.scale(t)).add(sd.scale(Math.cos(a) * amp)).add(up.scale(Math.sin(a) * amp));
                        if (prev != null) {
                            Vec3 seg = p.subtract(prev);
                            FxObject piece = FxObjects.solid(Meshes.STREAK, prev).tint(colors[k]).face(seg).scale(own ? 0.55f : 1.1f).life(2).fade(0, 1);
                            piece.alpha = 0.7f;
                        }
                        prev = p;
                    }
                }
                // a frost ring leaves the hand and runs along the beam
                if (o.age % 4 == 0) {
                    FxObject ring = FxObjects.solid(Meshes.RING_THIN, start).tint(0xFFFFFF).face(look).vel(look.scale(1.2)).scale(0.3f).growTo(own ? 0.5f : 0.9f, 0.3f)
                            .life((int) Math.max(4, length / 1.2)).fade(1, 3);
                    ring.alpha = 0.6f;
                }
                // crystals grow where the light hits
                if (o.age % 3 == 0) {
                    Vec3 end = owner.getEyePosition().add(look.scale(length));
                    FxObjects.solid(Meshes.CRYSTAL, end.add(r(0.6), r(0.6), r(0.6))).tint(0xDFF7FF).rotate((float) r(180), (float) r(180), 0)
                            .scale(0.15f).growTo(0.7f, 0.3f).life(24).fade(1, 8);
                }
            });
        });
        // Esquife de Gelo, the cast: a cold spiral flies from the hand towards the target
        SCRIPTS.put("cygnus_ice_coffin", v -> {
            Vec3 d = dir(v), s = side(d), u = s.cross(d).normalize();
            boolean own = ownFirstPerson(v.entityId());
            Vec3 origin = hand(v).add(d.scale(own ? 1.6 : 0.2));
            for (int i = 0; i < 24; i++) {
                final double phase = i * Math.PI * 2 / 8;
                FxObject c = (i % 2 == 0 ? FxObjects.solid(Meshes.SHARD, origin).tint(0xE6FAFF).scale(0.8f).spin(20, 25, 0)
                        : FxObjects.glow(Meshes.STAR, origin).tint(v.color()).scale(0.14f)).life(10).fade(1, 4).delay(i / 3);
                c.onTick(o -> {
                    double dist = o.age * 1.6;
                    double a = phase + o.age * 0.9;
                    o.pos = origin.add(d.scale(dist)).add(s.scale(Math.cos(a) * 0.45)).add(u.scale(Math.sin(a) * 0.45));
                });
            }
        });
        // Esquife de Gelo (named effect on the target): crystals rise from the frozen ground around it, the coffin closes, and at
        // the end it bursts into big pieces of ice
        SCRIPTS.put("ice_coffin", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            int life = Math.max(10, v.duration());
            float size = Math.max(0.8f, target.getBbHeight() / 2.1f) * v.scale();
            Vec3 base = target.position();
            frostPatch(base.add(0, 0.02, 0), 1.6f * size, life + 30, 0);
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7 + r(0.2);
                Vec3 at = base.add(Math.cos(a) * 1.1 * size, 0, Math.sin(a) * 1.1 * size);
                FxObjects.solid(Meshes.CRYSTAL, at).tint(i % 2 == 0 ? 0xE6FAFF : 0xBFEFFF).face(new Vec3(-Math.cos(a) * 0.35, 1, -Math.sin(a) * 0.35))
                        .rotate(90, 0, 0).scale(0.1f).growTo((0.4f + (float) R.nextDouble() * 0.3f) * size, 0.3f).life(life).fade(1, 2).delay(i % 3);
            }
            iceBlock(target, life, v.scale(), false);
            FxObjects.glow(Meshes.SPHERE, base.add(0, 1, 0)).tint(0xFFFFFF).scale(0.3f).growTo(1.2f * size, 0.5f).life(5).fade(0, 4).delay(2);
        });
        // Furacão de Gelo: a tall white tornado around the knight, wind lines and ice crystals turning in it; a ring of frost
        // on the ground marks how far it pulls
        SCRIPTS.put("cygnus_ice_hurricane", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            int life = 60;
            boolean own = ownFirstPerson(v.entityId());
            double minRadius = own ? 2.2 : 1.0;
            FxObject area = FxObjects.glow(Meshes.RING_THIN, e.position()).tint(v.color()).rotate(90, 0, 0).scale(1f).growTo(7f, 0.25f).life(life).fade(2, 10);
            area.alpha = 0.45f;
            // the funnel: thin rings, wider as they rise, that sway
            for (int i = 0; i < 9; i++) {
                final int level = i;
                FxObject ring = FxObjects.solid(Meshes.RING_THIN, e.position()).tint(i % 2 == 0 ? 0xFFFFFF : 0xCFF4FF).follow(e.getId(), Vec3.ZERO)
                        .scale((float) (minRadius + i * 0.3)).life(life).fade(3 + i, 10);
                ring.alpha = 0.45f;
                ring.onTick(o -> {
                    double sway = Math.sin(o.age * 0.25 + level * 0.7) * 0.25 * level / 8.0;
                    o.offset = new Vec3(sway, 0.2 + level * 0.85, Math.cos(o.age * 0.25 + level * 0.7) * 0.25 * level / 8.0);
                    o.rot.identity().rotateX((float) Math.toRadians(90 + Math.sin(o.age * 0.3 + level) * 6));
                });
            }
            // wind lines and crystals turning around (this is what shows the spin)
            for (int i = 0; i < 30; i++) {
                final double phase = R.nextDouble() * Math.PI * 2;
                final double height = R.nextDouble() * 7.5;
                final double speed = 0.35 + R.nextDouble() * 0.15;
                boolean wind = !own && i % 5 == 0;
                FxObject o0 = wind ? FxObjects.solid(Meshes.STREAK, e.position()).tint(0xFFFFFF).scale(1.1f)
                        : FxObjects.solid(Meshes.SHARD, e.position()).tint(i % 2 == 0 ? 0xE6FAFF : 0xBFEFFF).scale(1.0f + (float) R.nextDouble() * 0.6f)
                                .spin((float) r(30), (float) r(30), (float) r(30));
                o0.follow(e.getId(), Vec3.ZERO).life(life - R.nextInt(10)).fade(4, 10).delay(i % 6);
                if (wind) {
                    o0.alpha = 0.55f;
                }
                o0.onTick(o -> {
                    double a = phase + o.age * speed;
                    double h = (height + o.age * 0.06) % 7.5;
                    double radius = minRadius + 0.3 + h * 0.3;
                    o.offset = new Vec3(Math.cos(a) * radius, h, Math.sin(a) * radius);
                    if (wind) {
                        o.face(new Vec3(-Math.sin(a), 0.15, Math.cos(a)));
                    }
                });
            }
        });
        // Execução Aurora, the charge (windup): the hands join above the head, the jar of Aquarius appears in the Cosmo and
        // the cold is sucked into the hands
        SCRIPTS.put("cygnus_execution_charge", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            int life = Math.max(12, v.duration());
            boolean own = ownFirstPerson(v.entityId());
            Vec3 f = flat(dir(v));
            // behind the knight, like the image of his master; through one's own eyes it shows high up ahead instead
            Vec3 jarOffset = own ? f.scale(7).add(0, 2.6, 0) : f.scale(-0.5).add(0, 2.35, 0);
            FxObject jar = FxObjects.solid(Meshes.VASE, e.position()).tint(0x7FD8FF).follow(e.getId(), jarOffset).scale(0.3f).growTo(own ? 2.0f : 1.2f, 0.15f)
                    .spin(0, 3, 0).life(life + 8).fade(4, 8);
            jar.alpha = 0.85f;
            // a thin halo around it, so it stands out against the light of the charge
            FxObject halo = FxObjects.glow(Meshes.RING_THIN, e.position()).tint(0xFFFFFF).follow(e.getId(), jarOffset.add(0, own ? 1.4 : 0.85, 0))
                    .face(f).scale(0.3f).growTo(own ? 1.7f : 1.1f, 0.15f).spin(0, 0, 4).life(life + 8).fade(4, 8);
            halo.alpha = 0.5f;
            // tilted forward at the end, as if it were poured
            jar.onTick(o -> {
                if (o.age > life - 4) {
                    o.rot.rotateX((float) Math.toRadians(-4));
                }
            });
            Vec3 hands = new Vec3(0, 2.15, 0).add(f.scale(0.25));
            if (!own) {
                FxObjects.glow(Meshes.SPHERE, e.position()).tint(0xFFFFFF).follow(e.getId(), hands).scale(0.1f).growTo(0.55f, 0.1f).life(life).fade(2, 2);
            }
            // cold air spiralling into the hands
            for (int i = 0; i < 36; i++) {
                final double phase = R.nextDouble() * Math.PI * 2;
                final double startRadius = 2.5 + R.nextDouble() * 1.5;
                final int t0 = i * life / 36;
                FxObject c = (i % 2 == 0 ? FxObjects.solid(Meshes.SHARD, e.position()).tint(0xE6FAFF).scale(0.7f)
                        : FxObjects.glow(Meshes.STAR, e.position()).tint(i % 4 == 1 ? 0x7CFFB2 : v.color()).scale(0.13f))
                        .follow(e.getId(), hands).life(10).fade(1, 2).delay(t0);
                c.onTick(o -> {
                    double k = 1 - o.age / 10.0;
                    double a = phase + o.age * 0.5;
                    double rad = startRadius * k;
                    o.offset = hands.add(Math.cos(a) * rad, -1.2 * k, Math.sin(a) * rad);
                });
            }
        });
        // Execução Aurora: the jar pours a giant beam of absolute zero; aurora ribbons wind around it, frost rings run along it and
        // a row of crystals erupts on its path
        SCRIPTS.put("cygnus_aurora_execution", v -> {
            Vec3 d = dir(v), s = side(d), u = s.cross(d).normalize();
            boolean own = ownFirstPerson(v.entityId());
            Vec3 start = pos(v).add(0, -0.2, 0).add(d.scale(own ? 3.5 : 0.8));
            double length = reach(pos(v), d, 32);
            int[] colors = {0x7CFFB2, v.color(), 0xC59CFF};
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, start).scale(0).life(28);
            driver.onTick(o -> {
                double amp = (own ? 0.9 : 1.5) * Math.min(1, o.age / 3.0) * (o.age > 20 ? (28 - o.age) / 8.0 : 1);
                for (int k = 0; k < 3; k++) {
                    Vec3 prev = null;
                    for (double t = 0; t <= length; t += 1.2) {
                        double a = t * 0.45 - o.age * 0.5 + k * Math.PI * 2 / 3;
                        double grow = Math.min(1, t / 5);
                        Vec3 p = start.add(d.scale(t)).add(s.scale(Math.cos(a) * amp * grow)).add(u.scale(Math.sin(a) * amp * grow));
                        if (prev != null) {
                            FxObject piece = FxObjects.solid(Meshes.STREAK, prev).tint(colors[k]).face(p.subtract(prev)).scale(own ? 0.75f : 1.3f).life(2).fade(0, 1);
                            piece.alpha = 0.7f;
                        }
                        prev = p;
                    }
                }
                if (o.age % 3 == 0 && o.age < 22) {
                    FxObject ring = FxObjects.solid(Meshes.RING_THIN, start).tint(0xFFFFFF).face(d).vel(d.scale(2.0)).scale(0.6f).growTo(1.9f, 0.3f)
                            .life((int) Math.max(4, length / 2.0)).fade(0, 3);
                    ring.alpha = 0.6f;
                }
            });
            for (int i = 0; i < 12; i++) {
                double t = 3.5 + i * (length - 3.5) / 12;
                Vec3 at = start.add(d.scale(t)).add(r(1), r(1), r(1));
                FxObject crystal = FxObjects.solid(Meshes.CRYSTAL, at).tint(i % 2 == 0 ? 0xBFEFFF : 0xE6FAFF).rotate((float) r(180), (float) r(180), (float) r(180))
                        .scale(0.2f).growTo(1.6f, 0.25f).life(26).fade(2, 1).delay(i);
                crystal.onDeath(o -> shards(o.pos, 5, 0xE6FAFF, 0.4));
            }
        });

        // ============================== ANDROMEDA ==============================

        // Corrente Nebulosa: real chain links stretch to the target with the triangle tip
        SCRIPTS.put("andromeda_nebula_chain", v -> {}); // the chain is sent by the technique itself ("chain_strike"), towards its target
        // named: a real chain from the hand of the entity to pos (zigzag: the Thunder Wave)
        SCRIPTS.put("chain_strike", v -> chainStrike(v.entityId(), pos(v).subtract(dir(v).scale(v.scale())), pos(v), v.color(), Math.max(14, v.duration()), false));
        SCRIPTS.put("chain_zigzag", v -> chainStrike(v.entityId(), pos(v).subtract(dir(v).scale(v.scale())), pos(v), v.color(), Math.max(14, v.duration()), true));
        // named: chain from pos along dir with length = scale
        SCRIPTS.put("chain_line", v -> chainLine(pos(v), dir(v), v.scale(), v.color(), Math.max(8, v.duration())));
        // Defesa Circular: as in the anime, the chain lies coiled in a spiral on the ground around the knight, turning
        // slowly, and a ring of chain spins fast at the waist; every hit makes sparks fly from the links
        SCRIPTS.put("andromeda_rolling_defense", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            int life = 120; // as long as the buff
            int tint = metal(v.color());
            // the coil on the ground: an Archimedean spiral from the feet out to 2.6 blocks
            double turn = 0;
            for (int i = 0; i < 64; i++) {
                double r = 0.7 + turn / (Math.PI * 2) * 0.55;
                if (r > 2.7) {
                    break;
                }
                final double phase = turn, radius = r;
                final boolean twisted = i % 2 == 0;
                FxObject link = chainLink(Meshes.CHAIN_LINK, e.position(), tint).scale(1.0f).life(life).fade(4, 10).delay(i / 8);
                link.onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner == null) {
                        return;
                    }
                    double a = phase + o.age * 0.05;
                    o.pos = owner.position().add(Math.cos(a) * radius, 0.08, Math.sin(a) * radius);
                    alongChain(o, new Vec3(-Math.sin(a), 0, Math.cos(a)), twisted);
                });
                turn += 0.34 / r; // one link length along the spiral
            }
            // the spinning ring at the waist, leaning a little
            for (int i = 0; i < 26; i++) {
                final double phase = i * Math.PI * 2 / 26;
                final boolean twisted = i % 2 == 0;
                FxObject link = chainLink(Meshes.CHAIN_LINK, e.position(), tint).scale(1.05f).life(life).fade(4, 10);
                link.onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner == null) {
                        return;
                    }
                    double a = phase + o.age * 0.3;
                    double y = 1.0 + Math.sin(a) * 0.25;
                    o.pos = owner.position().add(Math.cos(a) * 1.45, y, Math.sin(a) * 1.45);
                    alongChain(o, new Vec3(-Math.sin(a), Math.cos(a) * 0.17, Math.cos(a)), twisted);
                });
            }
        });
        // named: sparks of metal where the chain struck (Rolling Defense hits and blocks)
        SCRIPTS.put("chain_spark", v -> {
            Vec3 at = pos(v);
            for (int k = 0; k < 9; k++) {
                FxObjects.glow(Meshes.STAR, at).tint(k % 3 == 0 ? 0xFFFFFF : Mesh.lighten(v.color(), 0.5f)).scale(0.14f + (float) R.nextDouble() * 0.12f)
                        .vel(new Vec3(r(0.45), 0.1 + R.nextDouble() * 0.3, r(0.45))).drag(0.82).life(9).fade(0, 5);
            }
            chainLink(Meshes.CHAIN_TIP, at, metal(v.color())).face(dir(v)).scale(1.2f).life(6).fade(0, 4);
            // a ripple of pink light runs out from the point of contact
            FxObject ripple = FxObjects.glow(Meshes.RING_THIN, at).tint(v.color()).face(dir(v)).scale(0.2f).growTo(1.3f, 0.35f).life(8).fade(0, 6);
            ripple.bloom = false;
        });
        // Onda Relâmpago: drawn by the projectile renderer (chain tip and links)
        // Rede de Corrente (named on each target): rings of chain holding the target
        SCRIPTS.put("chain_bind", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            for (int ring = 0; ring < 2; ring++) {
                for (int i = 0; i < 10; i++) {
                    final double phase = i * Math.PI * 2 / 10;
                    final double y = 0.3 + ring * target.getBbHeight() * 0.45;
                    final double radius = target.getBbWidth() * 0.8 + 0.2;
                    FxObject link = chainLink(Meshes.CHAIN_LINK, target.position(), metal(v.color())).scale(1.0f).life(Math.max(10, v.duration())).fade(2, 6);
                    link.onTick(o -> {
                        Entity t = Minecraft.getInstance().level.getEntity(v.entityId());
                        if (t == null) {
                            return;
                        }
                        double a = phase + o.age * 0.05;
                        o.pos = t.position().add(Math.cos(a) * radius, y, Math.sin(a) * radius);
                        o.face(new Vec3(-Math.sin(a), 0, Math.cos(a)));
                    });
                }
            }
        });
        // Rede de Corrente: the net is drawn on the ground in metal chain, eight spokes from the knight and two rings
        SCRIPTS.put("andromeda_chain_net", v -> {}); // the ground net is sent by the technique ("chain_net_ground", with its radius)
        SCRIPTS.put("chain_net_ground", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position().add(0, 0.06, 0) : pos(v);
            int life = Math.max(30, v.duration());
            int tint = metal(v.color());
            double radius = Math.max(3, v.scale());
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4 + 0.2;
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                int links = (int) (radius / 0.5);
                for (int i = 1; i <= links; i++) {
                    FxObject link = chainLink(i == links ? Meshes.CHAIN_TIP : Meshes.CHAIN_LINK, c.add(d.scale(i * 0.5)), tint).scale(1.25f)
                            .life(life).fade(0, 10).delay(i / 2);
                    if (i == links) {
                        link.face(d);
                    } else {
                        alongChain(link, d, i % 2 == 0);
                    }
                }
            }
            for (double ring : new double[] {radius * 0.45, radius * 0.9}) {
                int links = (int) (Math.PI * 2 * ring / 0.55);
                for (int i = 0; i < links; i++) {
                    double a = i * Math.PI * 2 / links;
                    FxObject link = chainLink(Meshes.CHAIN_LINK, c.add(Math.cos(a) * ring, 0, Math.sin(a) * ring), tint).scale(1.25f)
                            .life(life).fade(0, 10).delay((int) (ring / 0.5) / 2);
                    alongChain(link, new Vec3(-Math.sin(a), 0, Math.cos(a)), i % 2 == 0);
                }
            }
            for (int k = 0; k < 16; k++) {
                double a = R.nextDouble() * Math.PI * 2, r = R.nextDouble() * radius;
                FxObjects.glow(Meshes.STAR, c.add(Math.cos(a) * r, 0.2, Math.sin(a) * r)).tint(Mesh.lighten(v.color(), 0.5f)).scale(0.2f)
                        .vel(new Vec3(0, 0.05, 0)).life(14).fade(0, 8).delay(4 + R.nextInt(8));
            }
        });
        // Tempestade Nebulosa: a huge pink nebula turns high around the knight (thin veils, never in front of the eyes) and
        // three rings of metal chain spin inside it at different heights and speeds
        SCRIPTS.put("andromeda_nebula_storm", v -> {
            Entity e = entity(v);
            Vec3 center = e != null ? e.position() : pos(v);
            int life = Math.max(60, v.duration());
            // veils of pink and violet nebula turning around the field at different heights and radii: translucent ribbons
            // with depth, never an opaque cloud
            for (int i = 0; i < 12; i++) {
                final double phase = i * Math.PI * 2 / 12 + (i % 2) * 0.4;
                final float radius = 4.5f + (i % 3) * 1.6f;
                final double y = 0.8 + (i % 4) * 1.15;
                final double speed = (i % 2 == 0 ? 0.07 : 0.05) * (i % 3 == 1 ? -1 : 1);
                FxObject veil = FxObjects.glow(Meshes.VEIL, center.add(0, y, 0)).tint(i % 3 == 0 ? 0xC48CFF : i % 3 == 1 ? v.color() : 0xFF9AD5)
                        .scale(radius * 0.4f).growTo(radius, 0.08f).life(life).fade(12, 16);
                veil.alpha = 0.22f;
                veil.bloom = false;
                veil.onTick(o -> {
                    double a = phase + o.age * speed;
                    o.pos = center.add(0, y + Math.sin(o.age * 0.06 + phase) * 0.35, 0);
                    o.rot.identity().rotateY((float) a).rotateZ((float) (Math.sin(o.age * 0.05 + phase) * 0.12));
                });
            }
            for (int i = 0; i < 22; i++) {
                final double phase = R.nextDouble() * Math.PI * 2;
                final double radius = 3 + R.nextDouble() * 7;
                final double y = 0.5 + R.nextDouble() * 5;
                FxObject star = FxObjects.glow(Meshes.STAR, center).tint(i % 3 == 0 ? 0xFFFFFF : Mesh.lighten(v.color(), 0.4f)).scale(0.18f + (float) R.nextDouble() * 0.2f)
                        .spin(0, 8, 0).life(life).fade(6, 10);
                star.onTick(o -> {
                    double a = phase + o.age * 0.14;
                    o.pos = center.add(Math.cos(a) * radius, y, Math.sin(a) * radius);
                });
            }
            int tint = metal(v.color());
            double[][] rings = {{2.4, 0.6, 0.22}, {4.0, 1.5, -0.15}, {5.8, 2.6, 0.1}};
            for (double[] ring : rings) {
                int links = (int) (Math.PI * 2 * ring[0] / 0.38);
                for (int i = 0; i < links; i++) {
                    final double phase = i * Math.PI * 2 / links, radius = ring[0], y = ring[1], speed = ring[2];
                    final boolean twisted = i % 2 == 0;
                    FxObject link = chainLink(Meshes.CHAIN_LINK, center, tint).scale(1.15f).life(life).fade(6, 10);
                    link.onTick(o -> {
                        double a = phase + o.age * speed;
                        o.pos = center.add(Math.cos(a) * radius, y + Math.sin(a * 2 + o.age * 0.1) * 0.3, Math.sin(a) * radius);
                        alongChain(o, new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(Math.signum(speed)), twisted);
                    });
                }
            }
        });

        // ============================== SILVER ==============================

        // Barreira de Ar (Lizard T2): curved sheets of compressed wind turn around the knight for the whole buff
        SCRIPTS.put("lizard_air_barrier", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            int life = 100;
            boolean own = ownFirstPerson(v.entityId());
            for (int i = 0; i < 6; i++) {
                final double phase = i * Math.PI * 2 / 6;
                final double y = 0.35 + (i % 3) * 0.6;
                final double speed = i % 2 == 0 ? 0.16 : -0.12;
                FxObject veil = FxObjects.glow(Meshes.VEIL, e.position()).tint(i % 2 == 0 ? 0xE8FFF6 : v.color()).scale(0.4f).growTo(own ? 2.2f : 1.45f, 0.25f)
                        .life(life).fade(4, 12);
                veil.alpha = own ? 0.14f : 0.3f;
                veil.bloom = false;
                veil.onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner == null) {
                        return;
                    }
                    o.pos = owner.position().add(0, y, 0);
                    o.rot.identity().rotateY((float) (phase + o.age * speed)).rotateZ((float) (Math.sin(o.age * 0.1 + phase) * 0.15));
                });
            }
        });
        // Agilidade do Lagarto (T3): pale afterimages left along the real path and ribbons of wind around the body
        SCRIPTS.put("lizard_agility", v -> afterimages(v, 0xD8FFF0, 7, 0.32f));
        // Voo da Aguia (Eagle T3): wings of light open on the back for the whole flight; light feathers float down
        SCRIPTS.put("eagle_flight", v -> {
            wings(v, 0xFFF0C8, 160, 1.15f);
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(160);
            driver.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null || o.age % 5 != 0) {
                    return;
                }
                Vec3 back = flat(owner.getLookAngle()).scale(-0.5);
                FxObjects.solid(Meshes.FEATHER, owner.position().add(back).add(r(0.8), 1.2 + R.nextDouble() * 0.6, r(0.8))).tint(0xFFF6E0)
                        .rotate((float) r(60), (float) r(180), (float) r(60)).vel(new Vec3(r(0.02), -0.015, r(0.02))).spin((float) r(6), (float) r(6), 0)
                        .scale(0.8f).life(30).fade(2, 12);
                if (owner.getDeltaMovement().lengthSqr() > 0.04) {
                    FxObject line = FxObjects.glow(Meshes.STREAK, owner.position().add(r(0.6), 0.5 + R.nextDouble() * 1.4, r(0.6))).tint(0xFFFFFF)
                            .face(owner.getDeltaMovement().scale(-1)).scale(0.7f).life(5).fade(0, 4);
                    line.alpha = 0.45f;
                }
            });
        });
        // Mergulho da Aguia (T4): a spirit eagle with folded wings rides the leap and the dive; at the landing (18 ticks,
        // the real impact of the technique) it opens its wings over the shock wave
        SCRIPTS.put("eagle_dive", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            bird(v.entityId(), e.position(), flat(dir(v)), 0xFFF0C0, 18, 1.6f, Vec3.ZERO, 0, true);
            FxObject open = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(1).delay(18);
            open.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                Vec3 at = owner.position();
                Vec3 f = flat(owner.getLookAngle());
                for (int s = -1; s <= 1; s += 2) {
                    FxObject wing = FxObjects.glow(Meshes.WING_BACK, at.add(0, 0.6, 0)).tint(0xFFF0C0).scale(1.0f).growTo(3.2f, 0.35f).life(12).fade(0, 8);
                    wing.alpha = 0.6f;
                    float yaw = (float) Math.atan2(f.x, f.z);
                    wing.rot.identity().rotateY(yaw + (s > 0 ? (float) Math.PI : 0)).rotateZ(0.15f);
                    wing.prevRot.set(wing.rot);
                }
                FxObject ring = FxObjects.glow(Meshes.RING_THIN, at.add(0, 0.1, 0)).tint(0xFFF0C0).rotate(90, 0, 0).scale(0.5f).growTo(4.5f, 0.35f).life(10).fade(0, 7);
                ring.bloom = false;
            });
        });
        // Voo do Corvo (Crow T3): dark wings open during the dash and break into black feathers at its end
        SCRIPTS.put("crow_flight", v -> {
            wings(v, 0x1A1622, 9, 1.3f, true);
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject end = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(1).delay(8);
            end.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                for (int i = 0; i < 16; i++) {
                    FxObjects.solid(Meshes.FEATHER, owner.position().add(r(0.9), 0.8 + R.nextDouble() * 1.0, r(0.9))).tint(i % 4 == 0 ? 0x4A3A66 : 0x1A1622)
                            .rotate((float) r(90), (float) r(180), (float) r(90)).vel(new Vec3(r(0.08), 0.02 + R.nextDouble() * 0.05, r(0.08))).gravity(0.004)
                            .drag(0.93).spin((float) r(10), (float) r(10), (float) r(10)).scale(0.9f).life(26 + R.nextInt(10)).fade(0, 10);
                }
            });
        });
        // Tempestade de Corvos (Crow T5): a flock of crows circles the field at different heights and speeds (the far ones
        // are simpler), with veils of violet wind turning in the centre, for the real duration
        SCRIPTS.put("crow_storm", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position() : pos(v);
            int life = 70;
            for (int i = 0; i < 14; i++) {
                double radius = 3 + (i % 4) * 1.6;
                orbitCrow(c, radius, 0.8 + (i % 5) * 0.7, i * Math.PI * 2 / 14, (i % 2 == 0 ? 0.11 : 0.08) * (6 / radius), life, i % 4 < 2, i % 7);
            }
            for (int i = 0; i < 5; i++) {
                final double phase = i * Math.PI * 2 / 5;
                final double y = 0.4 + i * 0.7;
                FxObject veil = FxObjects.glow(Meshes.VEIL, c.add(0, y, 0)).tint(i % 2 == 0 ? 0x9A7AE8 : 0x5A3E9A).scale(1f).growTo(2.4f + i * 0.4f, 0.12f)
                        .life(life).fade(6, 14);
                veil.alpha = 0.25f;
                veil.bloom = false;
                veil.onTick(o -> o.rot.identity().rotateY((float) (phase + o.age * 0.18)));
            }
        });

        // Marble Tripper: a circle of wind marks the ground in front, then a column of wind blades spirals up out of it
        SCRIPTS.put("lizard_marble_tripper", v -> {
            Entity e = entity(v);
            Vec3 feet = e != null ? e.position() : pos(v).add(0, -1.6, 0);
            Vec3 c = feet.add(flat(dir(v)).scale(4)).add(0, 0.08, 0);
            FxObject circle = FxObjects.solid(Meshes.RING_THIN, c).tint(0xF0F8FF).rotate(90, 0, 0).scale(1f).growTo(10f, 0.3f).life(24).fade(2, 10);
            circle.alpha = 0.6f;
            windColumn(c, 3.0, 7, 26, 4);
            rocks(c, 6, 0.5);
        });
        // Marble Tornado: a great tornado of wind blades around Misty, with stones and dust turning in it
        SCRIPTS.put("lizard_marble_tornado", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position() : pos(v).add(0, -1.6, 0);
            windColumn(c, 6.5, 11, 60, 0);
            for (int i = 0; i < 12; i++) {
                final double phase = R.nextDouble() * Math.PI * 2, y = R.nextDouble() * 8, radius = 2.5 + y * 0.5;
                FxObject stone = FxObjects.solid(Meshes.STONE_CHUNK, c).scale(0.4f + (float) R.nextDouble() * 0.4f).spin((float) r(20), (float) r(20), (float) r(20))
                        .life(60).fade(4, 10);
                stone.onTick(o -> {
                    double a = phase + o.age * 0.28;
                    o.pos = c.add(Math.cos(a) * radius, y + Math.sin(o.age * 0.1) * 0.5, Math.sin(a) * radius);
                });
            }
        });
        // Eagle Claw: the claws cut the air in an X of light
        SCRIPTS.put("eagle_claw", v -> {
            Vec3 d = dir(v);
            Vec3 at = hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 1.8 : 0.8));
            Vec3 sd = side(d);
            for (int k = -1; k <= 1; k++) {
                FxObject cut = FxObjects.solid(Meshes.BLADE_CRESCENT, at.add(sd.scale(k * 0.45))).tint(0xFFF6DA).face(d).rotate(0, 0, 25).scale(0.5f).growTo(1.3f, 0.5f)
                        .vel(d.scale(0.8)).life(10).fade(0, 6).delay(1 + k).edge(Meshes.BLADE_CRESCENT_EDGE, 0xFFE08A, 0.9f);
                cut.alpha = 0.45f;
            }
        });
        // Eagle Toe Flash: the body becomes an eagle of light for the kick
        SCRIPTS.put("eagle_toe_flash", v -> {
            if (v.entityId() >= 0 && !ownFirstPerson(v.entityId())) {
                Entity e = entity(v);
                bird(v.entityId(), e != null ? e.position() : pos(v), dir(v), 0xFFF0C0, 10, 1.0f, Vec3.ZERO, 0, true);
            }
        });
        // Black Wing Shaft: a giant black wing sweeps along the line, black feathers burst from it
        SCRIPTS.put("crow_black_wing_shaft", v -> {
            Vec3 d = dir(v);
            Vec3 start = hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 1.5 : 0.5));
            FxObject wing = FxObjects.solid(Meshes.WING_BACK, start).tint(0x1A1622).scale(1.5f).growTo(5.5f, 0.35f).vel(d.scale(0.9)).drag(0.9).life(16).fade(0, 8);
            wing.face(d);
            wing.rot.rotateX((float) Math.toRadians(90));
            wing.prevRot.set(wing.rot);
            wing.alpha = 0.9f;
            for (int i = 0; i < 22; i++) {
                double t = 1 + R.nextDouble() * 12;
                FxObjects.solid(Meshes.FEATHER, start.add(d.scale(t)).add(r(0.8), r(0.8), r(0.8))).tint(0x1E1A26).scale(1.4f).vel(new Vec3(r(0.12), 0.05 + R.nextDouble() * 0.08, r(0.12)))
                        .gravity(0.006).drag(0.92).spin((float) r(20), (float) r(20), (float) r(20)).life(30).fade(0, 12).delay((int) (t / 3));
            }
        });

        // ============================== PHOENIX ==============================

        // Ave Fênix: the wings open on the back and fire bursts from the fists; the bird itself is a 3D phoenix that rides the
        // projectile (ProjectileVisuals -> firebird)
        SCRIPTS.put("phoenix_phoenix_wing", v -> {
            wings(v, Mesh.lighten(v.color(), 0.2f), 18, 1.0f, true);
            Vec3 d = dir(v);
            Vec3 at = hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 2.0 : 0.6));
            for (int i = 0; i < 8; i++) {
                Vec3 vel = d.scale(0.25).add(r(0.15), 0.05 + R.nextDouble() * 0.12, r(0.15));
                fire(at.add(r(0.3), r(0.3), r(0.3)), 0.6f + (float) R.nextDouble() * 0.4f, 10, vel);
            }
        });
        // Investida Flamejante: a wall of fire grows behind the knight all along the dash and keeps burning
        SCRIPTS.put("phoenix_flaming_rush", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(9);
            driver.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                Vec3 look = flat(owner.getLookAngle()), sd = side(look);
                Vec3 feet = ground(owner.position().subtract(look.scale(0.8)));
                for (int k = -1; k <= 1; k++) {
                    Vec3 at = feet.add(sd.scale(k * 0.45 + r(0.15))).add(look.scale(r(0.3)));
                    FxObject flame = fire(at, 1.0f + (float) R.nextDouble() * 0.6f, 55 + R.nextInt(15), Vec3.ZERO);
                    final float base = flame.scaleTarget;
                    final double ph = R.nextDouble() * 6;
                    flame.onTick(f -> f.scale = base * (0.85f + 0.2f * (float) Math.sin(f.age * 0.7 + ph)));
                }
                fire(owner.position().add(0, 1.0, 0).add(r(0.4), r(0.5), r(0.4)), 0.5f, 8, new Vec3(0, 0.08, 0));
            });
            FxObject burst = FxObjects.glow(Meshes.RING_THIN, ground(e.position())).tint(v.color()).rotate(90, 0, 0).scale(0.4f).growTo(2.2f, 0.35f).life(10).fade(0, 7);
            burst.alpha = 0.7f;
        });
        // Golpe Fantasma: a thin violet needle of light leaves the finger (and a ghost fist, seen from outside)
        SCRIPTS.put("phoenix_phantom_fist", v -> {
            Vec3 d = dir(v);
            boolean own = ownFirstPerson(v.entityId());
            Vec3 start = hand(v).add(d.scale(own ? 1.5 : 0.2));
            FxObjects.glow(Meshes.STREAK, start).tint(0xC08CFF).face(d).vel(d.scale(2.6)).scale(0.9f).life(8).fade(0, 3);
            if (!own) {
                FxObject fist = FxObjects.glow(Meshes.FIST, hand(v)).tint(0xB37BFF).face(d).vel(d.scale(1.8)).scale(0.5f).growTo(0.9f, 0.3f).life(10).fade(0, 4);
                fist.alpha = 0.55f;
            }
        });
        // the mark of the phantom on the target: a spark on the forehead, then pale ghost faces turning around its head
        SCRIPTS.put("phantom_mark", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            double head = target.getBbHeight() * 0.88;
            starBurst(target.position().add(0, head, 0), 0xC08CFF, 8, 0.3f);
            Vec3 vd = dir(v), behind = target.position().add(vd.x * 0.9, 0, vd.z * 0.9);
            FxObject ghost = FxObjects.solid(SILHOUETTE, behind).tint(0x8A5AD0).face(new Vec3(-vd.x, 0, -vd.z)).scale(target.getBbHeight() / 1.8f * 0.9f)
                    .growTo(target.getBbHeight() / 1.8f * 1.15f, 0.08f).life(26).fade(2, 14).edge(SILHOUETTE, 0xE0402A, 0.45f);
            ghost.alpha = 0.3f;
            ghost.vel(new Vec3(vd.x * 0.03, 0.01, vd.z * 0.03));
            ghost.onTick(o -> o.pos = o.pos.add(Math.sin(o.age * 1.7) * 0.03, 0, Math.cos(o.age * 1.3) * 0.03));
            FxObjects.glow(Meshes.SPHERE_LOW, target.position().add(0, head, 0)).tint(0xFFFFFF).scale(0.2f).growTo(0.8f, 0.6f).life(5).fade(0, 4);
            FxObject ring = FxObjects.glow(Meshes.RING_THIN, target.position()).tint(0xB37BFF).follow(target.getId(), new Vec3(0, target.getBbHeight() + 0.25, 0))
                    .rotate(90, 0, 0).scale(0.45f).life(100).fade(4, 10);
            ring.alpha = 0.7f;
            for (int i = 0; i < 3; i++) {
                final double phase = i * Math.PI * 2 / 3;
                FxObject face = FxObjects.solid(Meshes.SOUL_FACE, target.position()).tint(i == 1 ? 0xE6D8FF : 0xB59BE0).follow(target.getId(), Vec3.ZERO)
                        .scale(0.8f).life(100).fade(8, 12).delay(4 + i * 3);
                face.alpha = 0.55f;
                face.onTick(o -> {
                    double a = phase + o.age * 0.09;
                    double radius = 0.85;
                    o.offset = new Vec3(Math.cos(a) * radius, head + 0.15 + Math.sin(o.age * 0.15 + phase) * 0.15, Math.sin(a) * radius);
                    // they look at the victim
                    o.face(new Vec3(-Math.cos(a), 0, -Math.sin(a)));
                });
            }
        });
        // Chamas da Fênix: a crown of fire turns around the knight, the wings of fire stay open on the back, embers rise; a ring
        // of fire on the ground marks how far it burns
        SCRIPTS.put("phoenix_phoenix_flames", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            int life = 160;
            boolean own = ownFirstPerson(v.entityId());
            double radius = own ? 2.4 : 1.5;
            wings(v, Mesh.lighten(v.color(), 0.2f), life, 1.0f, true);
            FxObject area = FxObjects.glow(Meshes.RING_THIN, e.position()).tint(v.color()).follow(e.getId(), new Vec3(0, 0.05, 0)).rotate(90, 0, 0)
                    .scale(1f).growTo(3.5f, 0.25f).life(life).fade(3, 12);
            area.alpha = 0.55f;
            for (int i = 0; i < 12; i++) {
                final double phase = i * Math.PI * 2 / 12;
                FxObject flame = fire(e.position(), own ? 0.7f : 0.9f, life, Vec3.ZERO).follow(e.getId(), Vec3.ZERO);
                flame.onTick(o -> {
                    double a = phase + o.age * 0.1;
                    o.offset = new Vec3(Math.cos(a) * radius, 0.02, Math.sin(a) * radius);
                    o.scale = (own ? 0.7f : 0.95f) * (0.8f + 0.3f * (float) Math.sin(o.age * 0.6 + phase * 3));
                });
            }
            FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(life);
            driver.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null || o.age % 2 != 0) {
                    return;
                }
                double a = R.nextDouble() * Math.PI * 2, rad = radius * (0.6 + R.nextDouble() * 0.6);
                FxObject ember = FxObjects.glow(Meshes.SPHERE_LOW, owner.position().add(Math.cos(a) * rad, 0.3 + R.nextDouble(), Math.sin(a) * rad))
                        .tint(R.nextBoolean() ? 0xFFD040 : v.color()).vel(new Vec3(r(0.02), 0.09, r(0.02))).scale(0.09f).life(22).fade(2, 10);
                ember.alpha = 0.8f;
            });
        });
        // Renascer das Cinzas: a pillar of fire, a burst of burning feathers, a ring of fire on the ground and the phoenix rising to
        // the sky from the knight
        SCRIPTS.put("phoenix_rebirth", v -> {
            Entity e = entity(v);
            Vec3 at = e != null ? e.position() : pos(v);
            boolean own = e != null && ownFirstPerson(e.getId());
            FxObject ring = FxObjects.glow(Meshes.RING_THIN, ground(at)).tint(v.color()).rotate(90, 0, 0).scale(0.5f).growTo(5f, 0.3f).life(22).fade(0, 12);
            ring.alpha = 0.8f;
            Vec3 look0 = e != null ? flat(e.getLookAngle()) : new Vec3(0, 0, 1);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI * 2 / 16;
                // through one's own eyes the fire burns further away and not right in front of the camera
                if (own && new Vec3(Math.cos(a), 0, Math.sin(a)).dot(look0) > 0.3) {
                    continue;
                }
                double rad = own ? 3.2 : 0.7 + R.nextDouble() * 0.5;
                fire(at.add(Math.cos(a) * rad, 0, Math.sin(a) * rad), (own ? 0.8f : 1.1f) + (float) R.nextDouble() * 0.5f, 18 + R.nextInt(8), new Vec3(0, 0.1, 0));
            }
            for (int i = 0; i < (own ? 14 : 28); i++) {
                Vec3 vel = new Vec3(r(1), 0.3 + R.nextDouble() * 0.8, r(1)).normalize().scale(0.25 + R.nextDouble() * 0.2);
                feather(at.add(own ? look0.scale(3) : Vec3.ZERO).add(0, 1.0, 0).add(r(0.4), r(0.4), r(0.4)), i % 3 == 0 ? 0xFFD040 : v.color(), 30 + R.nextInt(10), vel, 0.7f);
            }
            Vec3 f = e != null ? flat(e.getLookAngle()) : new Vec3(0, 0, 1);
            // the phoenix rises in front of the knight, where the eye can follow it up to the sky
            Vec3 birdStart = at.add(f.scale(own ? 6 : 2.0)).add(0, own ? 1.6 : 1.2, 0);
            firebird(-1, birdStart, new Vec3(f.x * 0.25, 1, f.z * 0.25), v.color(), 40, 1.6f, new Vec3(f.x * 0.04, 0.2, f.z * 0.04), 4);
        });

        // ============================== ARIES ==============================

        // Revolução da Poeira Estelar: stars drawn by the projectile renderer; Mu opens his arms in a halo of stars
        SCRIPTS.put("aries_stardust_revolution", v -> {
            Vec3 c = hand(v);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2 / 12;
                Vec3 at = c.add(side(dir(v)).scale(Math.cos(a) * 1.3)).add(0, Math.sin(a) * 1.3, 0);
                FxObjects.glow(Meshes.STAR, at).tint(v.color()).face(dir(v)).spin(0, 0, 20).scale(0.4f).life(10).fade(2, 4);
            }
        });
        // Parede de Cristal: a wall of hexagonal crystal panels in front of Mu
        SCRIPTS.put("aries_crystal_wall", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            Vec3 d = flat(dir(v)), s = side(dir(v));
            for (int row = 0; row < 3; row++) {
                for (int col = -2; col <= 2; col++) {
                    Vec3 off = d.scale(1.6).add(s.scale(col * 0.95 + (row % 2) * 0.47)).add(0, 0.35 + row * 0.82, 0);
                    int prism = new int[] {0xF4EEFF, 0xE6F6FF, 0xFFF4E6}[(col + 2 + row) % 3];
                    FxObject panel = FxObjects.solid(Meshes.CRYSTAL_PANEL, e.position()).tint(prism).follow(e.getId(), off).face(d)
                            .scale(0.1f).growTo(1.0f, 0.3f).life(120).fade(2, 10).delay(Math.abs(col) + row).edge(Meshes.CRYSTAL_PANEL, 0xFFD86A, 0.22f);
                    panel.alpha = ownFirstPerson(v.entityId()) ? 0.16f : 0.28f;
                }
            }
        });
        // Teletransporte: a golden afterimage stays where Mu was
        SCRIPTS.put("aries_teleport", v -> {
            Vec3 at = pos(v).add(0, -1.6, 0);
            FxObjects.glow(SILHOUETTE, at).tint(v.color()).face(dir(v)).life(14).fade(0, 12).growTo(1.15f, 0.1f);
        });
        // Rede de Cristal (named on each target): crystal spikes close around the target
        SCRIPTS.put("crystal_bind", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI * 2 / 6;
                Vec3 off = new Vec3(Math.cos(a) * 1.1, 0, Math.sin(a) * 1.1);
                FxObject spike = FxObjects.solid(Meshes.CRYSTAL, target.position()).tint(0xEDE2FF).follow(target.getId(), off)
                        .face(off.scale(-1).add(0, 1.2, 0)).rotate(90, 0, 0).scale(0.2f).growTo(1.0f, 0.3f).life(Math.max(10, v.duration())).fade(2, 6);
                spike.alpha = 0.7f;
            }
            // the net: prismatic and golden threads in two rings and a zigzag between them, wrapping the body
            int life = Math.max(10, v.duration());
            Vec3 base = target.position();
            double rad = Math.max(0.9, target.getBbWidth() * 1.1), top = target.getBbHeight() * 0.9;
            Vec3[] low = new Vec3[6], high = new Vec3[6];
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI * 2 / 6, b = a + Math.PI / 6;
                low[i] = base.add(Math.cos(a) * rad, 0.25, Math.sin(a) * rad);
                high[i] = base.add(Math.cos(b) * rad * 0.8, top, Math.sin(b) * rad * 0.8);
            }
            Vec3 crown = base.add(0, top + 0.5, 0);
            for (int i = 0; i < 6; i++) {
                int gold = 0xFFD86A, prism = i % 2 == 0 ? 0xE6D8FF : 0xBFF4FF;
                thread(low[i], low[(i + 1) % 6], gold, life, 2);
                thread(high[i], high[(i + 1) % 6], gold, life, 4);
                thread(low[i], high[i], prism, life, 3 + i % 3);
                thread(high[i], low[(i + 1) % 6], prism, life, 3 + i % 3);
                thread(high[i], crown, gold, life, 6);
            }
        });
        SCRIPTS.put("aries_crystal_net", v -> {});
        // Extinção Estelar (named at the point): a giant star and a dome of starlight
        SCRIPTS.put("starlight", v -> {
            Vec3 at = pos(v);
            FxObjects.glow(Meshes.STAR, at.add(0, 3, 0)).tint(v.color()).spin(0, 6, 0).scale(1f).growTo(6f, 0.2f).life(28).fade(4, 10);
            FxObjects.glow(Meshes.SPHERE, at).tint(0xFFF6D0).scale(1f).growTo(v.scale() * 2.2f, 0.25f).life(20).fade(2, 12).alpha = 0.5f;
            // the cosmic expansion: tilted orbits growing out, stars thrown along them and a wave of light on the ground
            for (int i = 0; i < 3; i++) {
                FxObjects.glow(Meshes.RING_THIN, at.add(0, 1.2, 0)).tint(i == 1 ? 0xE6D8FF : v.color()).rotate(90 + (i - 1) * 35, i * 60, 0).spin(0, 3, 0)
                        .scale(0.5f).growTo(v.scale() * (1.2f + i * 0.4f), 0.12f).life(30).fade(2, 14).delay(i * 2);
            }
            for (int i = 0; i < 18; i++) {
                double a = i * Math.PI * 2 / 18, up = r(0.4);
                Vec3 out = new Vec3(Math.cos(a), up, Math.sin(a)).normalize().scale(v.scale() * 0.09);
                FxObjects.glow(Meshes.STAR, at.add(0, 1.2, 0)).tint(i % 3 == 0 ? 0xFFFFFF : v.color()).spin(0, 0, 10).scale(0.25f).vel(out).drag(0.92f).life(26).fade(2, 12)
                        .delay(2 + i % 4);
            }
            FxObjects.glow(Meshes.RING_THIN, at.add(0, 0.1, 0)).tint(0xFFF6D0).rotate(90, 0, 0).scale(0.5f).growTo(v.scale() * 2.4f, 0.1f).life(22).fade(0, 16);
        });
        SCRIPTS.put("aries_starlight_extinction", v -> {});
        // Explosão de Cosmo: a sphere of Cosmo bursts out of the body and a star of light spins over it
        SCRIPTS.put("cosmo_burst", v -> {
            Vec3 at = pos(v);
            FxObjects.glow(Meshes.SPHERE, at).tint(v.color()).scale(1f).growTo(v.scale() * 2f, 0.3f).life(16).fade(1, 10).alpha = 0.45f;
            FxObjects.glow(Meshes.SPHERE_LOW, at).tint(0xFFFFFF).scale(0.6f).growTo(v.scale() * 1.2f, 0.35f).life(10).fade(1, 8).alpha = 0.6f;
            FxObjects.glow(Meshes.STAR, at.add(0, 2.2, 0)).tint(v.color()).spin(0, 9, 0).scale(0.3f).growTo(1.6f, 0.25f).life(18).fade(2, 10).alpha = 0.7f;
        });

        // ============================== TAURUS ==============================

        // Grande Chifre: a golden bull charges out of the punch
        SCRIPTS.put("taurus_great_horn", v -> bull(pos(v).add(0, -1.6, 0), flat(dir(v)), v.color(), 1.3f, 1.1, 0));
        // Postura do Touro: the spirit of the bull stands behind Aldebaran
        SCRIPTS.put("taurus_bull_stance", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject spirit = FxObjects.solid(Meshes.BULL, e.position()).tint(0xFFE7A0).follow(e.getId(), flat(dir(v)).scale(-1.4).add(0, 1.6, 0))
                    .face(flat(dir(v))).scale(0.5f).growTo(1.7f, 0.15f).life(120).fade(6, 20).edge(Meshes.BULL, v.color(), 0.35f);
            spirit.alpha = 0.22f;
            spirit.bloom = false;
        });
        // Investida do Touro: a bull of light runs with Aldebaran
        SCRIPTS.put("taurus_bull_charge", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            boolean eyes = ownFirstPerson(v.entityId());
            FxObject bull = FxObjects.solid(Meshes.BULL, e.position()).tint(0xFFE7A0).follow(e.getId(), flat(dir(v)).scale(eyes ? 3.0 : 0.9)).face(flat(dir(v)))
                    .scale(1.3f).life(14).fade(2, 6).edge(Meshes.BULL, v.color(), eyes ? 0.3f : 0.5f);
            bull.alpha = eyes ? 0.18f : 0.3f;
        });
        // Nova Titânica: a giant golden fist falls from the sky and the ground bursts into rocks
        SCRIPTS.put("taurus_titans_nova", v -> {
            Vec3 ground = pos(v).add(0, -1.6, 0);
            FxObject fist = FxObjects.glow(Meshes.GIANT_FIST, ground.add(0, 9, 0)).tint(v.color()).vel(new Vec3(0, -1.6, 0)).scale(4.5f)
                    .life(6).fade(1, 1);
            // through your own eyes the rocks burst a little ahead, or one of them fills the screen
            Vec3 burst = ownFirstPerson(v.entityId()) ? ground.add(flat(dir(v)).scale(5.0)) : ground;
            fist.onDeath(o -> rocks(burst, 14, 0.9));
        });
        // Grande Chifre Supremo: three bulls stampede
        SCRIPTS.put("taurus_supreme_great_horn", v -> {
            Vec3 d = flat(dir(v)), s = side(dir(v));
            for (int i = 0; i < 3; i++) {
                bull(pos(v).add(0, -1.6, 0).add(s.scale((i - 1) * 2.2)), d, v.color(), 2.0f, 1.3, i * 5);
            }
        });

        // ============================== CANCER ==============================

        // Fogo-Fátuo: pale green flames gather in the fingers before flying
        SCRIPTS.put("cancer_soul_fire", v -> {
            boolean eyes = ownFirstPerson(v.entityId());
            Vec3 c = hand(v).add(dir(v).scale(eyes ? 1.8 : 0));
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7;
                Vec3 at = c.add(side(dir(v)).scale(Math.cos(a) * 0.7)).add(0, Math.sin(a) * 0.7, 0);
                FxObjects.glow(Meshes.FLAME, at).tint(0x7FFFC8).scale(0.5f).growTo(1.3f, 0.2f).life(14).fade(2, 6).delay(i);
            }
        });
        // Rostos dos Mortos: the faces of his victims circle Death Mask
        SCRIPTS.put("cancer_dead_faces", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            for (int i = 0; i < 6; i++) {
                final double phase = i * Math.PI * 2 / 6;
                FxObject face = FxObjects.solid(Meshes.SOUL_FACE, e.position()).tint(0xBFEFE0).scale(0.9f).life(160).fade(10, 20);
                face.alpha = 0.55f;
                face.onTick(o -> {
                    double a = phase + o.age * 0.05;
                    Vec3 off = new Vec3(Math.cos(a) * 2.2, 1.2 + Math.sin(o.age * 0.1 + phase) * 0.3, Math.sin(a) * 2.2);
                    o.pos = e.position().add(off);
                    o.face(new Vec3(Math.cos(a), 0, Math.sin(a)));
                });
            }
        });
        SCRIPTS.put("cancer_soul_grasp", v -> {});
        // Mãos do Yomotsu (named at the point): hands of the dead rise in a ring and close in
        SCRIPTS.put("soul_hands", v -> {
            Vec3 c = pos(v);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2 / 12;
                Vec3 at = c.add(Math.cos(a) * v.scale() * 0.8, -0.8, Math.sin(a) * v.scale() * 0.8);
                FxObject hand = FxObjects.solid(Meshes.DEAD_HAND, at).tint(0x9FD8C0).scale(1.6f).life(30).fade(4, 8).delay(i % 4);
                hand.alpha = 0.8f;
                hand.vel(new Vec3(-Math.cos(a) * 0.12, 0.06, -Math.sin(a) * 0.12)).drag(0.9);
                hand.face(new Vec3(-Math.cos(a), 0.01, -Math.sin(a)));
            }
        });
        SCRIPTS.put("cancer_yomotsu_gate", v -> {});
        // Portão do Yomotsu (named at the point): a dark hole on the ground with faces rising out of it
        SCRIPTS.put("yomotsu_hole", v -> {
            Vec3 c = pos(v).add(0, 0.1, 0);
            FxObjects.glow(Meshes.PORTAL_RING, c).tint(0x5BE0B0).rotate(90, 0, 0).spin(0, 0, 3).scale(0.3f).growTo(v.scale(), 0.2f).life(v.duration()).fade(4, 10);
            FxObject dark = FxObjects.solid(Meshes.PORTAL_RING, c.add(0, -0.05, 0)).tint(0x05100C).rotate(90, 0, 0).scale(0.3f).growTo(v.scale() * 0.8f, 0.2f)
                    .life(v.duration()).fade(4, 10);
            dark.alpha = 0.9f;
            dark.onTick(o -> {
                if (o.age % 12 == 0) {
                    FxObject face = FxObjects.solid(Meshes.SOUL_FACE, c.add(r(v.scale() * 0.6), 0, r(v.scale() * 0.6))).tint(0xBFEFE0)
                            .vel(new Vec3(0, 0.06, 0)).scale(0.7f).life(20).fade(4, 8);
                    face.alpha = 0.5f;
                }
            });
        });
        // Ondas do Inferno (named on each target): the soul is torn out of the body and floats away
        SCRIPTS.put("soul_torn", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            FxObject soul = FxObjects.solid(Meshes.SOUL_FACE, target.position().add(0, target.getBbHeight() * 0.7, 0)).tint(0xE0FFF4)
                    .vel(new Vec3(0, 0.05, 0)).scale(0.8f).growTo(1.3f, 0.05f).life(Math.max(20, v.duration())).fade(6, 14);
            soul.alpha = 0.6f;
            FxObjects.glow(Meshes.PORTAL_RING, target.position().add(0, target.getBbHeight() * 0.5, 0)).tint(0x5BE0B0).rotate(90, 0, 0)
                    .scale(0.4f).growTo(1.6f, 0.2f).life(16).fade(2, 8);
        });
        // Ondas do Inferno: rings of the underworld leave the pointing finger
        SCRIPTS.put("cancer_underworld_waves", v -> {
            Vec3 d = dir(v);
            for (int i = 0; i < 4; i++) {
                FxObjects.glow(Meshes.PORTAL_RING, hand(v)).tint(i % 2 == 0 ? 0x5BE0B0 : 0x9A6AFF).face(d).vel(d.scale(0.9)).spin(0, 0, 12)
                        .scale(0.4f).growTo(3.5f, 0.12f).life(20).fade(2, 8).delay(i * 4);
            }
        });

        // ============================== LEO ==============================

        // Relâmpago de Leão: the golden lion leaps out of the punch
        SCRIPTS.put("leo_lightning_bolt", v -> {
            Vec3 d = dir(v);
            FxObjects.glow(Meshes.LION_HEAD, hand(v)).tint(v.color()).face(d).vel(d.scale(1.8)).scale(0.6f).growTo(1.4f, 0.3f).life(10).fade(0, 4);
            // a branched golden bolt leaps from the fist along the line (irregular, not a cylinder)
            boltOfLight(hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 1.2 : 0.4)), d, 12, v.color(), 6);
        });
        // Coração de Leão: the spirit of the lion stands behind Aiolia
        SCRIPTS.put("leo_lions_heart", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject spirit = FxObjects.solid(Meshes.LION_HEAD, e.position()).tint(0xFFE9A8).follow(e.getId(), flat(dir(v)).scale(-1.3).add(0, 2.2, 0))
                    .face(flat(dir(v))).scale(0.5f).growTo(1.8f, 0.15f).life(160).fade(6, 20).edge(Meshes.LION_HEAD, v.color(), 0.4f);
            spirit.alpha = 0.22f;
            spirit.bloom = false;
            spirit.onTick(o -> {
                if (o.age > 10 && o.age % 9 == 0 && o.age < 140) {
                    // the mane turns into small golden sparks of electricity
                    Vec3 at = o.pos.add(r(0.9), 0.3 + r(0.6), r(0.9));
                    boltOfLight(at, new Vec3(r(1), -0.6, r(1)), 1.2, 0xFFE066, 3);
                }
            });
        });
        // Presa Relâmpago: the lion runs ahead with the Saint
        SCRIPTS.put("leo_lightning_fang", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            boolean eyes = ownFirstPerson(v.entityId());
            FxObject lion = FxObjects.glow(Meshes.LION_HEAD, e.position()).tint(v.color()).follow(e.getId(), flat(dir(v)).scale(eyes ? 3.2 : 1.0).add(0, 1.2, 0))
                    .face(flat(dir(v))).scale(1.3f).life(12).fade(2, 6);
            if (eyes) {
                lion.alpha = 0.45f;
            }
        });
        // Relâmpago de Plasma: a web of light flashes in front of the fist
        SCRIPTS.put("leo_lightning_plasma", v -> {
            boolean eyes = ownFirstPerson(v.entityId());
            Vec3 d = dir(v), c = hand(v).add(d.scale(eyes ? 3.0 : 1.5));
            // the web of light: hundreds of millions of punches as a fan of golden lightning out of the fist
            Vec3 from = hand(v).add(d.scale(eyes ? 1.2 : 0.3));
            for (int i = 0; i < 12; i++) {
                double spread = (i / 11.0 - 0.5) * 1.6;
                Vec3 to = from.add(d.scale(6 + R.nextDouble() * 4)).add(side(d).scale(spread * 5)).add(0, r(2.0), 0);
                bolt(from, to, v.color(), 4, 0.35);
            }
            for (int i = 0; i < 16; i++) {
                Vec3 at = c.add(side(d).scale(r(2.5))).add(0, r(1.5), 0).add(d.scale(r(1.0)));
                FxObjects.glow(Meshes.STAR, at).tint(i % 3 == 0 ? 0xFFFFFF : v.color()).face(d).spin(0, 0, 40).scale(0.2f).growTo(0.6f, 0.4f)
                        .life(6).fade(0, 3).delay(i % 8);
            }
            FxObjects.glow(Meshes.LION_HEAD, c).tint(v.color()).face(d).scale(1.5f).life(14).fade(2, 8).alpha = eyes ? 0.35f : 0.6f;
        });
        // Explosão de Fótons: a small sun grows in the fist
        SCRIPTS.put("leo_photon_burst", v -> {
            boolean eyes = ownFirstPerson(v.entityId());
            Vec3 c = hand(v).add(dir(v).scale(eyes ? 2.6 : 0));
            FxObjects.glow(Meshes.SPHERE, c).tint(0xFFF6D0).scale(0.2f).growTo(eyes ? 0.9f : 1.6f, 0.08f).life(22).fade(2, 4);
            FxObjects.glow(Meshes.LION_HEAD, c.add(0, 1.4, 0)).tint(v.color()).face(dir(v)).scale(0.5f).growTo(2.4f, 0.1f).life(24).fade(4, 8).alpha = 0.55f;
        });

        // ============================== VIRGO ==============================

        // Rendição Demoníaca: a lotus opens in Shaka's palm and a wall of light leaves it
        // Rendição Demoníaca (Tenma Kofuku): a giant open palm of golden light pushes through the cone of the technique.
        // The damage is applied at once by the server, so the palm crosses the whole cone in a few ticks.
        SCRIPTS.put("virgo_demon_subjugation", v -> {
            Vec3 d = dir(v);
            Vec3 up = side(d).cross(d).normalize();
            Vec3 start = hand(v).add(d.scale(0.7));
            int travel = 5;
            double reach = 7.5;
            float s0 = 0.5f, s1 = 2.9f;
            // gold of the palm: amber translucent body, light golden outline (not the white of a saturated additive)
            int bodyColor = 0xFFC24A, lineColor = 0xFFD36A;
            Vec3 seal = start.add(d.scale(reach + 0.26)).add(up.scale(s1 * 0.38));
            FxObject halo = FxObjects.glow(Meshes.HALO, seal).face(d).tint(0xFFB549).scale(.36f)
                    .growTo(2.78f, .32f).spin(0, 0, 1.6f).delay(3).life(17).fade(3, 10);
            halo.bloom = false;
            halo.alpha = .84f;
            for (int layer = 0; layer < 2; layer++) {
                final int lag = layer * 2;
                final boolean body = layer == 0;
                FxObject palm = body ? FxObjects.solid(Meshes.PALM, start).tint(bodyColor).edge(Meshes.PALM_LINES, 0xFFDE86, 1.75f)
                        : FxObjects.glow(Meshes.PALM_LINES, start).tint(lineColor);
                palm.face(d).scale(s0).life(body ? 14 : 8).fade(1, body ? 7 : 4);
                palm.alpha = body ? .55f : .19f;
                palm.bloom = false;
                palm.onTick(o -> {
                    float k = Math.max(0, Math.min(1f, (o.age - lag) / (float) travel));
                    float ease = 1 - (1 - k) * (1 - k);
                    float s = s0 + (s1 - s0) * ease;
                    // the palm rises with its size so its heel stays above the ground
                    o.pos = start.add(d.scale(reach * ease)).add(up.scale(s * 0.35));
                    o.scale = s;
                });
                if (body) {
                    palm.onDeath(o -> {
                        Vec3 sd = side(d);
                        for (int i = 0; i < 26; i++) {
                            Vec3 at = o.pos.add(sd.scale(r(o.scale * 0.45))).add(up.scale(r(o.scale * 0.55)));
                            FxObjects.glow(Meshes.STAR, at).tint(i % 3 == 0 ? 0xFFF2C0 : lineColor).scale(0.07f + (float) R.nextDouble() * 0.06f)
                                    .vel(up.scale(0.03 + R.nextDouble() * 0.04).add(d.scale(0.04))).drag(0.92).spin((float) r(20), (float) r(20), 0)
                                    .life(12 + R.nextInt(8)).fade(0, 8);
                        }
                    });
                }
            }
        });
        // Kahn: a golden sphere closes around the Saint
        SCRIPTS.put("virgo_khan", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            FxObject sphere = FxObjects.glow(Meshes.SPHERE, e.position()).tint(v.color()).follow(e.getId(), new Vec3(0, 1.0, 0)).scale(0.5f)
                    .growTo(3.2f, 0.3f).life(80).fade(4, 12);
            sphere.alpha = 0.16f;
            sphere.bloom = false;
            FxObjects.solid(Meshes.LOTUS, e.position()).tint(v.color()).follow(e.getId(), new Vec3(0, 0.05, 0)).scale(0.5f).growTo(2.2f, 0.2f)
                    .spin(0, 2, 0).life(80).fade(4, 12).edge(Meshes.LOTUS, 0xFFC677, .64f).alpha = .55f;
        });
        SCRIPTS.put("virgo_six_paths", v -> {});
        // Seis Caminhos (named at the point): six rings, one for each world, turn around the enemies
        SCRIPTS.put("six_paths", v -> {
            Vec3 c = pos(v).add(0, 1.5, 0);
            int[] worlds = {0xFFF4C0, 0xFF5A5A, 0x9A6AFF, 0x5BE0B0, 0xFFA040, 0x6FA9FF};
            for (int i = 0; i < 6; i++) {
                final double phase = i * Math.PI * 2 / 6;
                // a spirit panel for each world (translucent, outlined in its colour) with its own symbol before it
                FxObject ring = FxObjects.solid(Meshes.MIRROR, c).tint(worlds[i]).scale(0.3f).growTo(0.75f, 0.2f).life(v.duration()).fade(4, 8)
                        .edge(Meshes.MIRROR, worlds[i], 0.6f);
                ring.alpha = 0.3f;
                Mesh symbol = new Mesh[] {Meshes.LOTUS, Meshes.FLAME, Meshes.SOUL_FACE, Meshes.CRYSTAL, Meshes.STAR, Meshes.WHEEL}[i];
                FxObject sign = FxObjects.glow(symbol, c).tint(worlds[i]).scale(0.1f).growTo(0.4f, 0.2f).life(v.duration()).fade(4, 8).delay(3);
                sign.onTick(o -> {
                    o.pos = ring.pos.add(0, 0.8, 0);
                    o.rot.set(ring.rot);
                    o.prevRot.set(o.rot);
                });
                ring.onTick(o -> {
                    double a = phase + o.age * 0.12;
                    o.pos = c.add(Math.cos(a) * v.scale() * 0.6, Math.sin(o.age * 0.15 + phase) * 0.6, Math.sin(a) * v.scale() * 0.6);
                    o.face(new Vec3(Math.cos(a), 0, Math.sin(a)));
                });
            }
            FxObjects.glow(Meshes.WHEEL, c.add(0, 2.5, 0)).tint(v.color()).rotate(90, 0, 0).spin(0, 0, 8).scale(0.5f).growTo(v.scale() * 0.6f, 0.2f)
                    .life(v.duration()).fade(4, 8).bloom = false;
            // the mandala under the panels
            FxObjects.solid(Meshes.LOTUS, c.add(0, -1.4, 0)).edge(Meshes.LOTUS, 0xFFB443, .5f).tint(v.color()).spin(0, 2, 0).scale(0.3f).growTo(v.scale() * 0.35f, 0.2f).life(v.duration()).fade(4, 8).alpha = .46f;
            FxObjects.glow(Meshes.RING_THIN, c.add(0, -1.4, 0)).tint(0xFFF4C0).rotate(90, 0, 0).spin(0, 0, -3).scale(0.5f).growTo(v.scale() * 0.65f, 0.2f)
                    .life(v.duration()).fade(4, 8);
        });
        SCRIPTS.put("virgo_spirit_assault", v -> {});
        // Rendição dos Espíritos (named on the caster): spirits of light spiral out and strike
        SCRIPTS.put("spirits", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position().add(0, 1, 0) : pos(v);
            // humanoid spirits of light (translucent bodies, golden outline) rise around Shaka, circle and then rush in
            int life = Math.max(20, v.duration());
            for (int i = 0; i < 8; i++) {
                final double phase = i * Math.PI * 2 / 8;
                FxObject spirit = FxObjects.solid(SILHOUETTE, c.add(0, -1, 0)).tint(0xFFE6A0).scale(0.7f).growTo(0.95f, 0.2f).life(life).fade(3, 8).delay(i)
                        .edge(SILHOUETTE, 0xFFD36A, 0.55f);
                spirit.alpha = 0.28f;
                spirit.onTick(o -> {
                    double a = phase + o.age * 0.12;
                    float k = Math.min(1f, Math.max(0f, (o.age - life * 0.55f) / (life * 0.3f)));
                    double rad = Math.min(v.scale(), 0.6 + o.age * 0.25) * (1 - k * 0.9);
                    o.pos = c.add(Math.cos(a) * rad, -1 + Math.sin(o.age * 0.2 + phase) * 0.4 + (1 - k) * 0.6, Math.sin(a) * rad);
                    o.face(new Vec3(-Math.cos(a), 0, -Math.sin(a)));
                    if (o.age % 3 == 0) {
                        FxObjects.glow(Meshes.STREAK, o.pos.add(0, 1.0, 0)).tint(0xFFD36A).face(new Vec3(-Math.sin(a), 0, Math.cos(a))).scale(0.5f).life(8).fade(0, 6);
                    }
                });
            }
            for (int i = 0; i < 8; i++) {
                final double phase = i * Math.PI * 2 / 8 + 0.4;
                FxObject mote = FxObjects.glow(Meshes.SPHERE_LOW, c).tint(i % 2 == 0 ? 0xFFFFFF : v.color()).scale(0.18f).life(life).fade(2, 8);
                mote.onTick(o -> {
                    double a = phase + o.age * 0.2;
                    double rad = Math.min(v.scale(), 0.5 + o.age * 0.3);
                    o.pos = c.add(Math.cos(a) * rad, Math.sin(o.age * 0.3 + phase) * 0.8, Math.sin(a) * rad);
                });
            }
        });
        SCRIPTS.put("virgo_treasure_of_heaven", v -> {});
        // Tesouro do Céu (named on the caster): Shaka sits on a giant lotus and the wheel of heaven turns above
        SCRIPTS.put("treasure_of_heaven", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position() : pos(v);
            FxObject lotus = FxObjects.solid(Meshes.LOTUS, c.add(0, 0.05, 0)).tint(0xFFE4A0).spin(0, 1, 0).scale(0.5f).growTo(4f, 0.06f).life(v.duration())
                    .fade(6, 12).edge(Meshes.LOTUS, v.color(), ownFirstPerson(v.entityId()) ? 0.25f : 0.55f);
            lotus.alpha = ownFirstPerson(v.entityId()) ? 0.12f : 0.3f; // Shaka sits in it: the petals rise around the camera
            lotus.bloom = false;
            FxObjects.glow(Meshes.WHEEL, c.add(0, 6, 0)).tint(v.color()).rotate(90, 0, 0).spin(0, 0, 4).scale(0.5f).growTo(v.scale() * 0.8f, 0.1f)
                    .life(v.duration()).fade(6, 12);
            FxObject dome = FxObjects.glow(Meshes.SPHERE, c).tint(0xFFF6D0).scale(1f).growTo(v.scale() * 2f, 0.1f).life(v.duration()).fade(6, 16);
            dome.alpha = 0.18f;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI * 2 / 8;
                FxObjects.glow(Meshes.LOTUS, c.add(Math.cos(a) * v.scale() * 0.8, 0.1, Math.sin(a) * v.scale() * 0.8)).tint(i % 2 == 0 ? 0xFFE8A8 : 0xFFC8D8)
                        .scale(0.2f).growTo(1f, 0.2f).life(v.duration()).fade(6, 12).delay(i * 3).alpha = 0.55f;
            }
        });

        // ============================== LIBRA ==============================

        // Espadas Gêmeas: two golden swords cross in front of the Saint as he runs
        SCRIPTS.put("libra_twin_swords", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            Vec3 d = flat(dir(v));
            for (int i = -1; i <= 1; i += 2) {
                final int side = i;
                FxObject sword = FxObjects.glow(Meshes.SWORD, e.position()).tint(v.color()).follow(e.getId(), d.scale(0.8).add(side(d).scale(side * 0.5)).add(0, 1.1, 0))
                        .face(d).scale(1.2f).life(12).fade(1, 5);
                sword.spin(0, 0, side * 30);
            }
        });
        // Escudo de Libra: the round shield turns in front of the Saint
        SCRIPTS.put("libra_shield", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            boolean eyes = ownFirstPerson(v.entityId());
            Vec3 at = flat(dir(v)).scale(eyes ? 1.6 : 1.0).add(0, eyes ? 0.6 : 1.2, 0);
            FxObject shield = FxObjects.solid(Meshes.ROUND_SHIELD, e.position()).tint(0xE8B848).follow(e.getId(), at).face(flat(dir(v)))
                    .scale(0.3f).growTo(eyes ? 0.7f : 1.1f, 0.3f).life(100).fade(4, 10).edge(Meshes.ROUND_SHIELD, 0xFFE08A, eyes ? 0.25f : 0.5f);
            shield.alpha = eyes ? 0.25f : 0.7f;
            FxObjects.glow(Meshes.RING_THIN, e.position()).tint(v.color()).follow(e.getId(), at.add(flat(dir(v)).scale(0.05))).face(flat(dir(v)))
                    .spin(0, 0, 6).scale(0.3f).growTo(eyes ? 0.75f : 1.2f, 0.3f).life(100).fade(4, 10);
        });
        // Tridente de Libra: the trident flies straight ahead
        SCRIPTS.put("libra_trident", v -> {
            Vec3 d = dir(v);
            FxObjects.glow(Meshes.TRIDENT, hand(v)).tint(v.color()).face(d).vel(d.scale(2.2)).scale(1.3f).life(8).fade(0, 3);
        });
        // Bastão Triplo: three staff sections spin around the Saint
        SCRIPTS.put("libra_tri_staff", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position().add(0, 1, 0) : pos(v);
            for (int i = 0; i < 3; i++) {
                final double phase = i * Math.PI * 2 / 3;
                FxObject staff = FxObjects.glow(Meshes.STAFF, c).tint(v.color()).scale(1.6f).life(22).fade(2, 6);
                staff.onTick(o -> {
                    double a = phase + o.age * 0.5;
                    Vec3 base = e != null ? e.position().add(0, 1, 0) : c;
                    o.pos = base.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6);
                    o.face(new Vec3(-Math.sin(a), 0, Math.cos(a)));
                    o.rotate(90, 0, 0);
                });
            }
        });
        // Cem Dragões de Rozan: the same hundred dragons of the Dragon, golden and green
        SCRIPTS.put("libra_rozan_hundred_dragons", v -> {
            var dragons = SCRIPTS.get("dragon_hundred_dragons");
            if (dragons != null) {
                dragons.accept(v);
            }
            Vec3 d = flat(dir(v)), sd = side(dir(v)), sky = pos(v).add(d.scale(6)).add(0, 6, 0);
            double[][] stars = {{0, 2.2}, {0, 1.2}, {-1.6, 1.0}, {1.6, 1.0}, {-2.0, -0.2}, {2.0, -0.2}, {0, -0.4}};
            Vec3[] p = new Vec3[stars.length];
            for (int i = 0; i < stars.length; i++) {
                p[i] = sky.add(sd.scale(stars[i][0])).add(0, stars[i][1], 0);
                FxObjects.glow(Meshes.STAR, p[i]).tint(0xFFF2C0).spin(0, 0, 6).scale(0.1f).growTo(0.45f, 0.3f).life(50).fade(4, 14).delay(i * 2);
            }
            int[][] lines = {{0, 1}, {1, 2}, {1, 3}, {2, 4}, {3, 5}, {1, 6}};
            for (int[] l : lines) {
                thread(p[l[0]], p[l[1]], 0xFFD86A, 46, 8);
            }
        });

        // ============================== SCORPIO ==============================

        // Agulha Escarlate: the red nail of the index finger grows and the needle flies
        SCRIPTS.put("scorpio_scarlet_needle", v -> {
            Vec3 d = dir(v);
            Vec3 finger = hand(v).add(side(d).scale(0.25)).add(d.scale(ownFirstPerson(v.entityId()) ? 0.9 : 0.2));
            // the scarlet nail grows from the index finger, then the sting flies as a red streak
            FxObjects.glow(Meshes.NEEDLE, finger).tint(0xFF2030).face(d).scale(0.2f).growTo(1.1f, 0.5f).life(7).fade(0, 3);
            FxObjects.glow(Meshes.STAR, finger.add(d.scale(0.7))).tint(0xFF5060).spin(0, 0, 25).scale(0.08f).growTo(0.3f, 0.5f).life(5).fade(0, 3);
            FxObjects.glow(Meshes.STREAK, finger.add(d.scale(0.6))).tint(0xFF2030).face(d).vel(d.scale(2.8)).scale(1.2f).life(7).fade(0, 3);
        });
        // the marks of the Scarlet Needle draw the constellation of the Scorpion on the body, one star per sting, joined
        // by red lines (scale = how many marks the target has); Antares, on the heart, is the fifteenth
        SCRIPTS.put("scarlet_mark", v -> {
            Entity target = entity(v);
            if (target != null) {
                scorpionMarks(target, dir(v), Math.max(1, Math.round(v.scale())), false);
            }
        });
        SCRIPTS.put("scorpio_restriction", v -> {});
        // Restrição (named on each target): red rings tighten around the body
        SCRIPTS.put("restriction", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            for (int i = 0; i < 3; i++) {
                FxObjects.glow(Meshes.PORTAL_RING, target.position()).tint(0xFF3A4A).follow(target.getId(), new Vec3(0, 0.4 + i * 0.6, 0)).rotate(90, 0, 0)
                        .spin(0, 0, 8 - i * 5).scale(1.2f).growTo(0.55f, 0.2f).life(Math.max(10, v.duration())).fade(2, 8).delay(i * 2);
            }
            // scarlet lines like the legs of a scorpion: four bent legs on each side close over the body
            int life = Math.max(10, v.duration());
            Vec3 base = target.position();
            double top = target.getBbHeight() + 0.6, w = Math.max(0.5, target.getBbWidth() * 0.6);
            Vec3 spine = base.add(0, top, 0);
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 4; k++) {
                    double a = Math.toRadians(-60 + k * 40);
                    Vec3 out = new Vec3(Math.sin(a), 0, Math.cos(a) * side);
                    Vec3 knee = spine.add(out.scale(w + 0.9)).add(0, 0.25, 0);
                    Vec3 foot = base.add(out.scale(w * 0.9)).add(0, 0.25 + k * 0.15, 0);
                    thread(spine, knee, 0xFF3A4A, life, 2 + k);
                    thread(knee, foot, 0xC81E32, life, 5 + k);
                }
            }
        });
        // Ferrão Veloz: a scarlet scorpion tail of needles trails behind
        SCRIPTS.put("scorpio_stinger_dash", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            for (int i = 0; i < 5; i++) {
                FxObjects.glow(Meshes.NEEDLE, e.position().add(0, 1, 0)).tint(0xFF2030).face(flat(dir(v))).scale(0.8f).life(10).fade(0, 6).delay(i);
            }
        });
        // Catorze Agulhas: the fourteen stars of the Scorpion light up in front of the finger
        SCRIPTS.put("scorpio_fourteen_needles", v -> {
            Vec3 d = dir(v), c = hand(v).add(d.scale(1.2));
            for (int i = 0; i < 14; i++) {
                double t = i / 13.0;
                Vec3 at = c.add(side(d).scale(Math.sin(t * Math.PI * 1.4) * 1.2)).add(0, 1.0 - t * 1.6, 0);
                FxObjects.glow(Meshes.STAR, at).tint(0xFF2030).face(d).scale(0.1f).growTo(0.3f, 0.4f).life(26).fade(2, 8).delay(i * 2);
            }
        });
        SCRIPTS.put("scorpio_antares", v -> {
            Vec3 d = dir(v);
            FxObjects.glow(Meshes.NEEDLE, hand(v)).tint(0xFF2030).face(d).vel(d.scale(3.0)).scale(2.5f).life(8).fade(0, 3);
        });
        // Antares (named on the target): the heart of the Scorpion bursts in a red star
        SCRIPTS.put("antares_hit", v -> {
            Entity target = entity(v);
            if (target != null) {
                scorpionMarks(target, dir(v), 15, true);
            }
            Vec3 at = target != null ? target.position().add(0, target.getBbHeight() * 0.6, 0) : pos(v);
            FxObjects.glow(Meshes.STAR, at).tint(0xFF2030).spin(0, 0, 20).scale(0.3f).growTo(2.4f * v.scale(), 0.3f).life(24).fade(2, 10);
            FxObjects.glow(Meshes.SPHERE, at).tint(0xFFB0B0).scale(0.3f).growTo(2.0f * v.scale(), 0.3f).life(14).fade(1, 8).alpha = 0.5f;
        });

        // ============================== SAGITTARIUS ==============================

        // Flecha Dourada: the golden bow draws and an arrow of light flies
        SCRIPTS.put("sagittarius_golden_arrow", v -> {
            Vec3 d = dir(v);
            FxObjects.glow(Meshes.ARROW, hand(v)).tint(v.color()).face(d).vel(d.scale(2.8)).scale(1.4f).life(10).fade(0, 3);
            bowOfLight(hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 1.6 : 0.6)), d, v.color(), 1.0f, 10);
        });
        // Asas de Sagitário: the golden wings open on the back
        SCRIPTS.put("sagittarius_wings", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            Vec3 back = flat(dir(v)).scale(-0.4);
            for (int i = -1; i <= 1; i += 2) {
                FxObject wing = FxObjects.glow(Meshes.WING, e.position()).tint(v.color()).follow(e.getId(), back.add(side(dir(v)).scale(i * 0.5)).add(0, 1.3, 0))
                        .face(side(dir(v)).scale(i)).scale(0.3f).growTo(1.05f, 0.2f).life(200).fade(6, 20);
                wing.alpha = 0.32f;
                wing.bloom = false;
                // the wings are on your back: through your own eyes they would only hide the field
                wing.onTick(o -> o.alpha = ownFirstPerson(v.entityId()) ? 0 : 0.32f);
            }
        });
        // Trovão Atômico: golden flashes in front of the fists
        SCRIPTS.put("sagittarius_atomic_thunderbolt", v -> {
            Vec3 d = dir(v), c = hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 2.6 : 1.2));
            for (int i = 0; i < 10; i++) {
                FxObjects.glow(Meshes.STAR, c.add(side(d).scale(r(1.6))).add(0, r(1.0), 0)).tint(i % 2 == 0 ? 0xFFFFFF : v.color()).face(d)
                        .scale(0.2f).growTo(0.5f, 0.4f).life(6).fade(0, 3).delay(i);
            }
        });
        SCRIPTS.put("sagittarius_arrow_rain", v -> {});
        // Chuva de Flechas (named at the point): arrows of light fall from the sky
        SCRIPTS.put("arrow_rain", v -> {
            Vec3 c = pos(v);
            for (int i = 0; i < 24; i++) {
                Vec3 at = c.add(r(v.scale()), 12 + R.nextDouble() * 4, r(v.scale()));
                // each arrow on its own slant, and a small ring where it lands
                Vec3 fall = new Vec3(r(0.25), -1.4, r(0.25));
                FxObjects.glow(Meshes.ARROW, at).tint(i % 3 == 0 ? 0xFFFFFF : v.color()).face(fall).vel(fall)
                        .scale(1.0f).life(10).fade(0, 2).delay(i);
                Vec3 land = at.add(fall.scale(at.y - c.y > 0 ? (at.y - c.y) / 1.4 : 9)).add(0, 0.1, 0);
                FxObjects.glow(Meshes.RING_THIN, new Vec3(land.x, c.y + 0.1, land.z)).tint(v.color()).rotate(90, 0, 0).scale(0.2f).growTo(0.9f, 0.3f).life(10).fade(0, 8)
                        .delay(i + (int) Math.min(10, (at.y - c.y) / 1.4));
            }
        });
        // Flecha da Justiça: a giant golden arrow crosses the field
        SCRIPTS.put("sagittarius_arrow_of_justice", v -> {
            Vec3 d = dir(v);
            // a monumental bow of Cosmo stands before Aiolos, the great arrow leaves it with a long trail, and the field
            // lights in a radial burst where the line ends
            boolean eyes = ownFirstPerson(v.entityId());
            Vec3 h = eyes ? hand(v).add(d.scale(3.5)) : hand(v);
            bowOfLight(h.add(d.scale(eyes ? 2.5 : 1.2)), d, v.color(), eyes ? 2.2f : 3.0f, 18);
            FxObject arrow = FxObjects.glow(Meshes.ARROW, h).tint(0xFFF2C0).face(d).vel(d.scale(3.0)).scale(eyes ? 3f : 5f).life(12).fade(0, 4);
            arrow.onTick(o -> {
                FxObject ghost = FxObjects.glow(Meshes.STREAK, o.pos).tint(v.color()).face(d).scale(2.2f).life(10).fade(0, 10);
                ghost.bloom = false;
            });
            FxObjects.glow(Meshes.WING, h.add(0, 1.4, 0)).tint(v.color()).face(d).scale(0.6f).growTo(2.4f, 0.2f).life(16).fade(2, 8).alpha = 0.5f;
            Vec3 end = h.add(d.scale(26));
            FxObjects.glow(Meshes.RING_THIN, end).tint(v.color()).face(d).scale(0.5f).growTo(4.5f, 0.25f).life(14).fade(0, 10).delay(8);
            FxObjects.glow(Meshes.STAR, end).tint(0xFFFFFF).spin(0, 0, 12).scale(0.5f).growTo(3.0f, 0.3f).life(12).fade(0, 8).delay(8);
        });

        // ============================== CAPRICORN ==============================

        // Excalibur: as Shura in the anime, the raised arm becomes a blade of light; it falls in one stroke, a crescent of
        // light cuts the air and the ground splits open in a straight line far ahead, light bursting out of the crack
        SCRIPTS.put("capricorn_excalibur", v -> excalibur(v, 14, 1f, 3)); // the script plays at the strike: the blade shows raised for a moment and falls
        SCRIPTS.put("capricorn_jumping_stone", v -> {});
        SCRIPTS.put("jumping_stone", v -> {
            Entity target = entity(v);
            if (target != null) {
                rocks(target.position(), 6, 0.6);
            }
        });
        SCRIPTS.put("capricorn_sacred_sword", v -> {
            Entity e = entity(v);
            if (e != null) {
                // a golden blade along the arm during the dash, then a small half-moon where the dash ends
                FxObjects.glow(Meshes.SWORD, e.position()).tint(BLADE_RIM).follow(e.getId(), flat(dir(v)).scale(1.0).add(0, 1.0, 0)).face(flat(dir(v)))
                        .scale(2.0f).life(10).fade(1, 4);
                FxObject end = FxObjects.glow(Meshes.STAR, e.position()).scale(0).life(1).delay(6);
                end.onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner != null) {
                        flyingCrescent(owner.position().add(0, 1.1, 0).add(flat(dir(v)).scale(0.8)), flat(dir(v)), 90f, 1.0f, 0, 4, 2.5);
                    }
                });
            }
        });
        // Corte em Cruz: two half-moons, rolled to make an X, fly along the two real lines of the cut (22 degrees apart)
        SCRIPTS.put("capricorn_cross_cut", v -> {
            Vec3 d = flat(dir(v));
            for (int k = -1; k <= 1; k += 2) {
                double a = Math.toRadians(k * 22);
                Vec3 line = new Vec3(d.x * Math.cos(a) - d.z * Math.sin(a), 0, d.x * Math.sin(a) + d.z * Math.cos(a));
                flyingCrescent(hand(v).add(d.scale(0.6)), line, k * 45f, 1.5f, 0, 6, 10);
            }
        });
        // Excalibur Sagrada: the monumental stroke, followed by two thinner residual cuts
        SCRIPTS.put("capricorn_holy_excalibur", v -> {
            excalibur(v, 26, 2.2f, 4);
            Entity e = entity(v);
            Vec3 d = flat(dir(v));
            Vec3 feet = e != null ? e.position() : pos(v).add(0, -1.6, 0);
            for (int k = -1; k <= 1; k += 2) {
                flyingCrescent(feet.add(d.scale(1.5)).add(0, 2.4, 0), d, k * 28f, 2.2f, 4 + 2 + (k + 1), 7, 22);
            }
        });

        // ============================== AQUARIUS ==============================

        // Pó de Diamante: a cloud of ice crystals leaves the fist
        SCRIPTS.put("aquarius_diamond_dust", v -> {
            Vec3 d = dir(v);
            for (int i = 0; i < 14; i++) {
                FxObjects.solid(Meshes.SHARD, hand(v)).tint(0xE6FAFF).vel(d.scale(1.2).add(r(0.3), r(0.3), r(0.3))).spin((float) r(30), (float) r(30), (float) r(30))
                        .scale(1.4f).life(12).fade(0, 4).delay(i % 5);
            }
            Vec3 gust = hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 2.0 : 0.6));
            FxObject ring = FxObjects.solid(Meshes.SNOW, gust).spin(0, 0, 4).edge(Meshes.SNOW, 0x96EDFF, .8f).tint(0xCFF4FF).face(d).scale(0.2f).growTo(1.1f, 0.35f).life(8).fade(0, 6);
            ring.alpha = 0.6f;
            for (int i = 0; i < 6; i++) {
                FxObjects.glow(Meshes.STAR, gust.add(d.scale(1 + i * 0.9)).add(side(d).scale(r(0.8))).add(0, r(0.6), 0)).tint(0xFFFFFF).spin(0, 0, 20)
                        .scale(0.08f).growTo(0.22f, 0.4f).life(6).fade(0, 4).delay(1 + i);
            }
        });
        SCRIPTS.put("aquarius_freezing_coffin", v -> {});
        // Esquife de Gelo de Aquario (named on the target): the finer coffin, on a wide frost patch
        SCRIPTS.put("ice_coffin_refined", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            int life = Math.max(10, v.duration());
            frostPatch(target.position().add(0, 0.02, 0), 2.0f * Math.max(0.8f, target.getBbHeight() / 2.1f), life + 30, 0);
            iceBlock(target, life, v.scale(), true);
        });
        SCRIPTS.put("aquarius_cold_tornado", v -> {
            Entity e = entity(v);
            Vec3 c = e != null ? e.position() : pos(v);
            for (int i = 0; i < 18; i++) {
                final double phase = i * Math.PI * 2 / 18, h = (i % 6) * 0.5;
                FxObject shard = FxObjects.solid(Meshes.SHARD, c).tint(0xE6FAFF).scale(1.5f).life(30).fade(2, 8);
                shard.onTick(o -> {
                    double a = phase + o.age * 0.35;
                    o.pos = c.add(Math.cos(a) * (1.5 + h), h + o.age * 0.05, Math.sin(a) * (1.5 + h));
                });
            }
        });
        // Kraken (world boss): a tentacle of ice bursts out of the ground, lashes and shatters
        SCRIPTS.put("kraken_tentacle", v -> {
            Vec3 base = ground(pos(v));
            double lean = R.nextDouble() * Math.PI * 2;
            Vec3 bend = new Vec3(Math.cos(lean), 0, Math.sin(lean));
            int segments = 9;
            for (int k = 0; k < segments; k++) {
                final double t = k / (double) (segments - 1);
                Vec3 at = base.add(bend.scale(Math.sin(t * 2.4) * 1.1)).add(0, t * 4.2, 0);
                float size = (float) (1.15 - t * 0.75);
                // standing up, leaning along the curve of the tentacle (+Y of the crystal tilted towards the bend)
                double ang = 40 * Math.cos(t * 2.4);
                FxObject seg = FxObjects.solid(Meshes.CRYSTAL, at.add(0, -1.5, 0)).tint(k % 2 == 0 ? 0xCFF4FF : 0xA8E4FF)
                        .rotate((float) (bend.z * ang), 0, (float) (-bend.x * ang)).scale(size * 0.3f).growTo(size, 0.35f).life(26).fade(1, 6).delay(k);
                seg.alpha = 0.92f;
                seg.onTick(o -> {
                    // rises out of the ground, then sways like a living tentacle
                    double rise = Math.min(1, o.age / 4.0);
                    double sway = Math.sin(o.age * 0.5) * 0.35 * t;
                    o.pos = at.add(0, -1.5 * (1 - rise), 0).add(bend.scale(sway));
                });
                if (k % 3 == 0) {
                    FxObjects.solid(Meshes.SHARD, at).tint(0xFFFFFF).vel(new Vec3(r(0.3), 0.2 + R.nextDouble() * 0.2, r(0.3))).gravity(0.04)
                            .scale(0.6f).life(16).fade(0, 6).delay(24 + k);
                }
            }
            frostPatch(base, 2.2f, 40, 0);
            FxObject ring = FxObjects.solid(Meshes.RING_THIN, base.add(0, 0.1, 0)).tint(0xE6FAFF).rotate(90, 0, 0).scale(0.5f).growTo(2.6f, 0.4f).life(10).fade(0, 6);
            ring.alpha = 0.7f;
        });
        SCRIPTS.put("aquarius_ice_ring", v -> {});
        SCRIPTS.put("ice_ring", v -> {
            Vec3 c = pos(v).add(0, 0.1, 0);
            FxObjects.glow(Meshes.PORTAL_RING, c).tint(0x9FE8FF).rotate(90, 0, 0).scale(v.scale() * 1.4f).growTo(v.scale(), 0.3f).life(v.duration()).fade(2, 10);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI * 2 / 16;
                FxObjects.solid(Meshes.CRYSTAL, c.add(Math.cos(a) * v.scale(), 0, Math.sin(a) * v.scale())).tint(0xCFF4FF).scale(0.2f).growTo(1.3f, 0.3f)
                        .life(v.duration()).fade(2, 10).delay(i % 4);
            }
        });
        // Execução Aurora: the jar of Aquarius over the joined hands
        SCRIPTS.put("aquarius_aurora_execution", v -> {
            Vec3 at = hand(v).add(0, 1.6, 0).add(dir(v).scale(ownFirstPerson(v.entityId()) ? 3.0 : 0));
            FxObject jar = FxObjects.solid(Meshes.SPHERE, at).tint(0xCFF4FF).scale(0.3f).growTo(1.1f, 0.1f).life(26).fade(2, 6).edge(Meshes.SPHERE, 0x7FFFD4, 0.55f);
            jar.alpha = 0.35f;
            for (int i = 0; i < 8; i++) {
                FxObjects.solid(Meshes.SHARD, at.add(r(0.3), -0.4, r(0.3))).tint(i % 2 == 0 ? 0xE6FAFF : 0x9FE8FF).vel(dir(v).scale(0.9).add(0, -0.15, 0))
                        .spin((float) r(30), (float) r(30), (float) r(30)).scale(1.1f).life(12).fade(0, 4).delay(4 + i * 2);
            }
            FxObjects.glow(Meshes.PORTAL_RING, at).tint(0x7FFFD4).face(dir(v)).spin(0, 0, 10).scale(0.5f).growTo(2.4f, 0.1f).life(26).fade(2, 6);
        });

        // ============================== PISCES ==============================

        // Rosas Diabólicas Reais: red roses fly from the fingers
        SCRIPTS.put("pisces_royal_demon_rose", v -> {
            Vec3 d = dir(v);
            for (int i = 0; i < 6; i++) {
                flyingRose(v, d.add(r(0.12), r(0.1), r(0.12)).normalize(), 0xC8102A, 1.4, 1.7f, 14, i * 2);
            }
        });
        // Espinhos da Rosa: petals whirl around the Saint
        SCRIPTS.put("pisces_rose_thorns", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            for (int i = 0; i < 10; i++) {
                final double phase = i * Math.PI * 2 / 10;
                FxObject rose = FxObjects.solid(Meshes.ROSE, e.position()).tint(0xD01830).scale(0.9f).life(160).fade(6, 16);
                rose.onTick(o -> {
                    double a = phase + o.age * 0.08;
                    o.pos = e.position().add(Math.cos(a) * 1.6, 0.6 + (Math.sin(o.age * 0.1 + phase) + 1) * 0.6, Math.sin(a) * 1.6);
                    o.face(new Vec3(-Math.sin(a), 0, Math.cos(a)));
                });
            }
        });
        // Rosas Piranhas: black roses fly fast
        SCRIPTS.put("pisces_piranha_rose", v -> {
            Vec3 d = dir(v);
            for (int i = 0; i < 8; i++) {
                flyingRose(v, d.add(r(0.08), r(0.08), r(0.08)).normalize(), 0x22202A, 2.2, 1.6f, 10, i).spin(0, 0, 30)
                        .edge(Meshes.ROSE, 0x8A1030, 0.5f);
            }
        });
        SCRIPTS.put("pisces_rose_garden", v -> {});
        // Jardim de Rosas (named at the point): roses bloom on the ground
        SCRIPTS.put("rose_garden", v -> {
            Vec3 c = pos(v);
            for (int i = 0; i < 26; i++) {
                Vec3 at = c.add(r(v.scale()), 0.05, r(v.scale()));
                FxObjects.solid(Meshes.ROSE, at.add(0, 0.5, 0)).tint(i % 5 == 0 ? 0x22202A : 0xC8102A).face(new Vec3(r(0.25), 1, r(0.25))).scale(0.2f).growTo(1.4f, 0.2f)
                        .life(v.duration()).fade(4, 14).delay(i % 8);
            }
            // petals whirl over the garden, and the sweet poison hangs in a pink haze
            for (int i = 0; i < 24; i++) {
                final double phase = R.nextDouble() * Math.PI * 2, radius = 0.5 + R.nextDouble() * v.scale(), y = 0.3 + R.nextDouble() * 2.2;
                FxObject petal = FxObjects.solid(Meshes.PETAL, c).tint(i % 6 == 0 ? 0x22202A : 0xD81838).scale(1.4f).spin((float) r(20), (float) r(20), (float) r(20))
                        .life(v.duration()).fade(6, 14).delay(i % 10);
                petal.onTick(o -> {
                    double a = phase + o.age * 0.07;
                    o.pos = c.add(Math.cos(a) * radius, y + Math.sin(o.age * 0.12 + phase) * 0.25, Math.sin(a) * radius);
                });
            }
            for (int i = 0; i < 5; i++) {
                FxObject haze = FxObjects.solid(Meshes.SPHERE_LOW, c.add(r(v.scale() * 0.6), 0.6, r(v.scale() * 0.6))).tint(0xFF8FB0).scale(v.scale() * 0.7f)
                        .life(v.duration()).fade(10, 20);
                haze.alpha = 0.12f;
            }
        });
        SCRIPTS.put("pisces_bloody_rose", v -> flyingRose(v, dir(v), 0xFFFFFF, 2.6, 1.6f, 8, 0));
        // Rosa Sangrenta (named on the target): a white rose stuck in the chest slowly turns red
        SCRIPTS.put("bloody_rose", v -> {
            Entity target = entity(v);
            if (target == null) {
                return;
            }
            FxObject rose = FxObjects.solid(Meshes.ROSE, target.position()).tint(0xFFFFFF).follow(target.getId(), new Vec3(0, target.getBbHeight() * 0.65, 0))
                    .face(dir(v).scale(-1)).scale(1.4f).life(Math.max(20, v.duration())).fade(2, 8);
            rose.onTick(o -> {
                float t = Math.min(1, o.age / (float) Math.max(20, v.duration()));
                int g = (int) (255 * (1 - t)), r = 255;
                o.tint((r << 16) | (g << 8) | g);
            });
        });

        // ============================== GEMINI ==============================

        // Satã Imperial (named on the target): a ghost fist enters the head, an evil mark appears
        SCRIPTS.put("gemini_demon_emperor_fist", v -> {
            Vec3 d = dir(v);
            FxObjects.glow(Meshes.FIST, hand(v)).tint(0xB58CFF).face(d).vel(d.scale(1.6)).scale(0.4f).life(12).fade(0, 4);
        });
        // Labirinto de Gêmeos: mirrors orbit around, reflecting the enemies
        SCRIPTS.put("gemini_labyrinth", v -> {
            Entity e = entity(v);
            Vec3 center = e != null ? e.position() : pos(v);
            for (int i = 0; i < 10; i++) {
                final double phase = i * Math.PI * 2 / 10;
                FxObject mirror = FxObjects.solid(Meshes.MIRROR, center).tint(0xFFFFFF).life(60).fade(6, 12);
                mirror.alpha = 0.45f;
                mirror.onTick(o -> {
                    double a = phase + o.age * 0.06;
                    o.pos = center.add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
                    o.face(new Vec3(-Math.cos(a), 0, -Math.sin(a)));
                });
            }
        });
        // Outra Dimensão (named on the target): a portal opens and swallows the target
        SCRIPTS.put("dimension_portal", v -> {
            Entity target = entity(v);
            Vec3 at = target != null ? target.position().add(0, target.getBbHeight() * 0.5, 0) : pos(v);
            // as in the anime: space cracks like glass behind the target, a tear opens on a void full of stars, the
            // target is pulled into it and the tear snaps shut (the server then drops the target from the sky)
            Vec3 d = flat(dir(v)).lengthSqr() > 1.0E-4 ? flat(dir(v)) : new Vec3(0, 0, 1);
            Vec3 c = at.add(d.scale(0.9)); // just behind the target, as seen by the caster
            int life = 24;
            // the jagged outline of the tear (plane XY, facing the caster)
            int n = 22;
            org.joml.Vector3f[] edge = new org.joml.Vector3f[n];
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n;
                double jag = 0.75 + R.nextDouble() * 0.45;
                edge[i] = new org.joml.Vector3f((float) (Math.cos(a) * 0.9 * jag), (float) (Math.sin(a) * 1.7 * jag), 0);
            }
            Mesh.Builder voidB = Mesh.builder(), rimB = Mesh.builder();
            org.joml.Vector3f mid = new org.joml.Vector3f();
            for (int i = 0; i < n; i++) {
                org.joml.Vector3f p = edge[i], q = edge[(i + 1) % n];
                voidB.quad(mid, p, q, q, 0x0A0418).quad(mid, q, p, p, 0x0A0418);
                // the rim: a thin glowing strip pushed a little outwards
                org.joml.Vector3f po = new org.joml.Vector3f(p).mul(1.08f), qo = new org.joml.Vector3f(q).mul(1.08f);
                rimB.quad(p, q, qo, po, 0xC890FF).quad(po, qo, q, p, 0xC890FF);
            }
            Mesh voidMesh = voidB.build(), rimMesh = rimB.build();
            java.util.function.Consumer<FxObject> closeLate = o -> {
                if (o.age > 18) {
                    o.scale = Math.max(0, o.scale * 0.55f); // the tear snaps shut
                }
            };
            FxObject hole = FxObjects.solid(voidMesh, c).tint(0xFFFFFF).face(d.scale(-1)).scale(0.05f).growTo(1.25f, 0.35f).life(life).fade(0, 3);
            hole.alpha = 0.92f;
            hole.onTick(closeLate);
            FxObject rim = FxObjects.glow(rimMesh, c).tint(0xFFFFFF).face(d.scale(-1)).scale(0.05f).growTo(1.25f, 0.35f).life(life).fade(0, 3);
            rim.onTick(closeLate);
            // cracks running out from the tear, like broken glass
            Vec3 side = side(d);
            for (int k = 0; k < 7; k++) {
                double a = k * Math.PI * 2 / 7 + r(0.3);
                Vec3 out = side.scale(Math.cos(a) * 1.1).add(0, Math.sin(a) * 1.9, 0);
                bolt(c.add(out.scale(0.8)), c.add(out.scale(1.6 + R.nextDouble() * 0.6)), 0x9A60FF, 8, 0.12);
            }
            // the void is full of stars and a small galaxy turning in the depth
            for (int k = 0; k < 18; k++) {
                final double sx = r(0.75), sy = r(1.4);
                FxObject star = FxObjects.glow(Meshes.STAR, c).tint(k % 3 == 0 ? 0xB58CFF : 0xFFFFFF).face(d.scale(-1)).scale(0.04f + (float) R.nextDouble() * 0.07f)
                        .spin(0, 0, 8).life(life).fade(4, 3);
                star.onTick(o -> {
                    float open = Math.min(1, o.age / 7f) * (o.age > 18 ? Math.max(0, 1 - (o.age - 18) / 3f) : 1);
                    o.pos = c.add(side.scale(sx * open)).add(0, sy * open, 0).add(d.scale(0.05));
                });
            }
            for (int k = 0; k < 10; k++) {
                final double phase = k * 0.63, rr = 0.08 + k * 0.05;
                FxObject spiral = FxObjects.glow(Meshes.SPHERE_LOW, c).tint(k % 2 == 0 ? 0xD0B0FF : 0x8FA8FF).scale(0.06f).life(life).fade(4, 3);
                spiral.onTick(o -> {
                    double a = phase - o.age * 0.35;
                    float open = Math.min(1, o.age / 7f) * (o.age > 18 ? Math.max(0, 1 - (o.age - 18) / 3f) : 1);
                    o.pos = c.add(side.scale(Math.cos(a) * rr * open)).add(0, Math.sin(a) * rr * open * 1.4, 0).add(d.scale(0.04));
                });
            }
            // shards of space fly out as it breaks open, then everything is sucked in
            for (int k = 0; k < 12; k++) {
                Vec3 out = side.scale(r(1.0)).add(0, r(1.6), 0).add(d.scale(-0.3 - R.nextDouble() * 0.4));
                FxObject shard = FxObjects.glow(Meshes.TRIANGLE, c.add(out.scale(0.5))).tint(k % 2 == 0 ? 0xE6D8FF : 0x9A60FF).scale(0.12f + (float) R.nextDouble() * 0.12f)
                        .spin((float) r(25), (float) r(25), (float) r(25)).vel(out.scale(0.12)).drag(0.85).life(life).fade(0, 4);
                shard.alpha = 0.7f;
                shard.onTick(o -> {
                    if (o.age > 10) {
                        o.pos = o.pos.add(c.subtract(o.pos).scale(0.3)); // pulled into the tear
                    }
                });
            }
            // the snap: a thin flash where the tear was
            FxObjects.glow(Meshes.STAR, c).tint(0xE6D8FF).face(d.scale(-1)).spin(0, 0, 20).scale(0.1f).growTo(1.6f, 0.6f).life(6).fade(0, 4).delay(20);
        });
        SCRIPTS.put("gemini_another_dimension", v -> {});
        // Triângulo Dourado (named at the point): a golden triangle turns over the ground
        SCRIPTS.put("golden_triangle", v -> {
            Vec3 at = pos(v);
            FxObjects.glow(Meshes.TRIANGLE, at.add(0, 0.2, 0)).tint(v.color()).rotate(90, 0, 0).spin(0, 0, 4).scale(0.5f).growTo(v.scale(), 0.15f)
                    .life(Math.max(20, v.duration())).fade(6, 10);
            FxObjects.glow(Meshes.TRIANGLE, at.add(0, 1.6, 0)).tint(0xFFF2C0).spin(0, 5, 0).scale(0.5f).growTo(v.scale() * 0.5f, 0.15f)
                    .life(Math.max(20, v.duration())).fade(6, 10);
            // the dark inside of the triangle: a flat lens of the void, with faint stars sinking into it
            FxObject voidLens = FxObjects.solid(Meshes.SPHERE, at.add(0, 0.25, 0)).tint(0x0C0618).scale(0.3f).growTo(v.scale() * 0.42f, 0.15f)
                    .life(Math.max(20, v.duration())).fade(6, 10);
            voidLens.stretchY = voidLens.prevStretchY = 0.06f;
            voidLens.alpha = 0.8f;
            for (int i = 0; i < 10; i++) {
                double a = R.nextDouble() * Math.PI * 2, rr = v.scale() * (0.15 + R.nextDouble() * 0.3);
                FxObjects.glow(Meshes.STAR, at.add(Math.cos(a) * rr, 0.3, Math.sin(a) * rr)).tint(0xD8C8FF).scale(0.12f).vel(new Vec3(-Math.cos(a) * rr * 0.02, -0.01, -Math.sin(a) * rr * 0.02))
                        .life(24).fade(2, 10).delay(4 + i * 2);
            }
        });
        SCRIPTS.put("gemini_golden_triangle", v -> {});
        // Explosão Galáctica: planets gather between the raised hands and fly with the galaxy
        SCRIPTS.put("gemini_galaxian_explosion", v -> {
            Entity e = entity(v);
            if (e == null) {
                return;
            }
            // as Saga in the anime: the planets line up over the raised hands, crash into one another in a flash of
            // stars, and the galaxy is thrown (the projectile); where it lands the galaxy explodes ("galaxy_burst")
            int[] colors = {0xE8B060, 0x6F9BFF, 0xC8643A, 0xE0D0A0, 0x9BC8FF, 0xB07A50, 0xFFE8A0};
            for (int i = 0; i < 7; i++) {
                final double phase = i * Math.PI * 2 / 7;
                final double radius = 1.6 + (i % 3) * 0.6;
                final float size = 0.4f + (i % 3) * 0.18f;
                FxObject planet = FxObjects.solid(Meshes.SPHERE, e.position()).tint(colors[i]).scale(size).life(22).fade(2, 3);
                planet.onTick(o -> {
                    Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                    if (owner == null) {
                        return;
                    }
                    double a = phase + o.age * 0.22;
                    double shrink = Math.max(0.0, 1 - o.age / 18.0);
                    o.pos = owner.position().add(Math.cos(a) * radius * shrink, 3.2 + Math.sin(a * 2) * 0.4 * shrink, Math.sin(a) * radius * shrink);
                });
                if (i == 3) {
                    // one of them has rings
                    FxObject ring = FxObjects.solid(Meshes.RING_THIN, e.position()).tint(0xF0E0B0).scale(size * 2.2f).life(22).fade(2, 3).rotate(70, 0, 20);
                    ring.alpha = 0.7f;
                    ring.onTick(o -> o.pos = planet.pos);
                }
            }
            // the crash: a flash of stars over the head
            for (int k = 0; k < 14; k++) {
                FxObjects.glow(Meshes.STAR, e.position().add(0, 3.2, 0)).tint(k % 2 == 0 ? 0xFFFFFF : 0xFFD54A).scale(0.15f + (float) R.nextDouble() * 0.15f)
                        .vel(new Vec3(r(0.4), r(0.4), r(0.4))).drag(0.86).life(14).fade(0, 8).delay(17);
            }
        });
        // named at the point: the galaxy explodes, a spiral of stars turning and growing, a bright core, planets thrown out
        SCRIPTS.put("galaxy_burst", v -> {
            Vec3 c = pos(v);
            float radius = Math.max(3, v.scale());
            int life = Math.max(40, v.duration());
            // the disc leans a little, like a galaxy seen from the side
            org.joml.Quaternionf tilt = new org.joml.Quaternionf().rotateY((float) R.nextDouble() * 6.28f).rotateX(0.35f);
            int[] colors = {0xFFFFFF, 0xFFE8A0, 0xB58CFF, 0x8FC8FF, 0xFFB0E0};
            for (int arm = 0; arm < 2; arm++) {
                for (int i = 0; i < 34; i++) {
                    final double t = i / 34.0;
                    final double phase = arm * Math.PI + t * 4.2;
                    final double spread = r(0.35);
                    FxObject star = FxObjects.glow(Meshes.STAR, c).tint(colors[i % colors.length]).scale((float) (0.32 - t * 0.2)).life(life).fade(3, 14)
                            .spin(0, 0, 10);
                    star.onTick(o -> {
                        double grow = Math.min(1, o.age / 10.0);
                        double rr = (0.4 + t * radius) * grow + spread;
                        double a = phase + o.age * 0.06;
                        org.joml.Vector3f p = new org.joml.Vector3f((float) (Math.cos(a) * rr), (float) (spread * 0.4), (float) (Math.sin(a) * rr));
                        tilt.transform(p);
                        o.pos = c.add(p.x, p.y, p.z);
                    });
                }
            }
            // the haze of the disc, faint so it never whitens the screen
            for (int i = 0; i < 8; i++) {
                final double phase = i * Math.PI / 4;
                FxObject haze = FxObjects.glow(Meshes.SPHERE_LOW, c).tint(i % 2 == 0 ? 0xB58CFF : 0x6F8FFF).scale(radius * 0.5f).life(life).fade(6, 16);
                haze.alpha = 0.1f;
                haze.onTick(o -> {
                    double a = phase + o.age * 0.05;
                    org.joml.Vector3f p = new org.joml.Vector3f((float) (Math.cos(a) * radius * 0.45), 0, (float) (Math.sin(a) * radius * 0.45));
                    tilt.transform(p);
                    o.pos = c.add(p.x, p.y, p.z);
                });
            }
            FxObject core = FxObjects.glow(Meshes.SPHERE, c).tint(0xFFF0C0).scale(0.4f).growTo(radius * 0.35f, 0.4f).life(life / 2).fade(1, 12);
            core.alpha = 0.6f;
            int[] planets = {0xE8B060, 0x6F9BFF, 0xC8643A, 0xE0D0A0};
            for (int i = 0; i < 4; i++) {
                Vec3 out = new Vec3(r(1), 0.3 + R.nextDouble() * 0.5, r(1)).normalize().scale(0.35 + R.nextDouble() * 0.2);
                FxObjects.solid(Meshes.SPHERE, c).tint(planets[i]).scale(0.5f + (float) R.nextDouble() * 0.4f).vel(out).drag(0.95).gravity(0.01).life(30).fade(0, 10);
            }
        });
    }

    // ------------------------------------------------------------------ shared pieces

    /**
     * Feathered wings open on the back of the caster (Pegasus, Phoenix): they unfold from folded, beat slowly and
     * sweep a little backwards, so they read from behind (third person) and from the front.
     */
    private static void wings(Payloads.Vfx v, int color, int life, float size) {
        wings(v, color, life, size, false);
    }

    /** Wings opening on the back; solid = coloured matter (fire) instead of additive light. */
    private static void wings(Payloads.Vfx v, int color, int life, float size, boolean solid) {
        Entity e = entity(v);
        if (e == null) {
            return;
        }
        if (ownFirstPerson(v.entityId())) {
            return; // on one's own back: not seen in first person, and it would only flash in front of the camera
        }
        for (int s = -1; s <= 1; s += 2) {
            final float sideSign = s;
            boolean rush = "pegasus_rush".equals(v.text());
            FxObject wing = (solid ? FxObjects.solid(Meshes.WING_BACK, e.position()) : FxObjects.glow(Meshes.WING_BACK, e.position())).tint(color)
                    .scale(0.3f).growTo(size, 0.25f).life(life).fade(2, 8);
            wing.alpha = solid ? .75f : .39f;
            if (rush) {
                wing.growTo(size, .74f).edge(Meshes.WING_BACK, 0x69BEFF, .88f);
            }
            wing.bloom = false;
            wing.onTick(o -> {
                Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
                if (owner == null) {
                    return;
                }
                Vec3 look = flat(owner.getLookAngle());
                Vec3 right = new Vec3(-look.z, 0, look.x);
                o.pos = owner.position().add(look.scale(-0.3)).add(right.scale(sideSign * 0.18)).add(0, 1.3, 0);
                float yaw = (float) Math.atan2(look.x, look.z);
                float open = Math.min(1, o.age / 6f);
                float beat = (float) Math.sin(o.age * 0.45) * 0.18f;
                // the mesh extends along +X: the left-hand wing (+X in world when facing +Z is the left) and a mirror
                o.rot.identity().rotateY(yaw);
                if (sideSign > 0) {
                    o.rot.rotateY((float) Math.PI);
                }
                if (rush) {
                    float fold = Math.min(1, Math.max(0, (o.age - 2) / 4f));
                    o.rot.rotateY(-sideSign * (.22f + fold * .94f)).rotateZ(.46f - fold * .65f);
                } else {
                    o.rot.rotateY(sideSign > 0 ? -0.25f : 0.25f).rotateZ(-0.9f + open * 1.1f + beat);
                }
            });
        }
    }

    /**
     * A constellation drawn in 3D: stars that light up one after another and beams of light between them, on a
     * vertical plane facing the viewer ({@code normal} points away from them). Used by the techniques and the sky.
     */
    public static void constellation(com.cosmocraft.armor.Constellation c, Vec3 center, Vec3 normal, double size, int color, int life,
                                     int delayPerStar, float starScale) {
        Vec3 n = flat(normal);
        Vec3 right = new Vec3(-n.z, 0, n.x);
        java.util.List<Vec3> points = new java.util.ArrayList<>();
        int i = 0;
        for (float[] s : c.stars()) {
            Vec3 p = center.add(right.scale((s[0] - 0.5) * size)).add(0, (0.5 - s[1]) * size, 0);
            points.add(p);
            int delay = i++ * delayPerStar;
            FxObjects.glow(Meshes.STAR, p).tint(Mesh.lighten(color, 0.6f)).face(n).spin(0, 0, 5).scale(0.1f).growTo(starScale, 0.35f)
                    .life(Math.max(4, life - delay)).fade(1, 8).delay(delay);
            FxObject halo = FxObjects.glow(Meshes.SPHERE_LOW, p).tint(color).scale(starScale * 0.55f).life(Math.max(4, life - delay)).fade(2, 8).delay(delay);
            halo.alpha = 0.45f;
        }
        float thick = (float) Math.max(0.03, size * 0.006);
        int linesAt = (points.size() - 1) * delayPerStar;
        for (int[] line : c.lines()) {
            Vec3 a = points.get(line[0]), b = points.get(line[1]);
            float len = (float) a.distanceTo(b);
            Mesh beam = Mesh.builder().box(-thick, -thick, 0, thick, thick, len, 0xFFFFFF).build();
            FxObject o = FxObjects.glow(beam, a).tint(color).face(b.subtract(a)).life(Math.max(4, life - linesAt)).fade(3, 8).delay(linesAt / 2);
            o.alpha = 0.75f;
        }
    }

    /** Height of the ground under a point (the point itself if nothing is found). */
    private static Vec3 ground(Vec3 at) {
        var level = Minecraft.getInstance().level;
        var player = Minecraft.getInstance().player;
        if (level == null || player == null) {
            return at;
        }
        var hit = level.clip(new net.minecraft.world.level.ClipContext(at.add(0, 2, 0), at.add(0, -6, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? at : hit.getLocation().add(0, 0.02, 0);
    }

    /** How far a beam from eye along dir goes before a block (at most max). */
    private static double reach(Vec3 eye, Vec3 dir, double max) {
        var level = Minecraft.getInstance().level;
        var player = Minecraft.getInstance().player;
        if (level == null || player == null) {
            return max;
        }
        var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(dir.scale(max)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? max : Math.max(2, hit.getLocation().distanceTo(eye));
    }

    /** A patch of frost on the ground: a flat hexagon of ice with little spikes, appearing after a delay. */
    /**
     * The ice coffin: a translucent block of ice with six clear faces fitted to the body it holds, frosted (whiter,
     * more opaque) edges and fine inner cracks. It grows from the ground up, lasts the real immobilization (life) and
     * breaks into pieces of ice when it ends. refined: the finer coffin of Aquarius (more cracks, ice crystals on the
     * corners, a cold glint).
     */
    private static void iceBlock(Entity target, int life, float scale, boolean refined) {
        float w = (target.getBbWidth() + (refined ? 0.6f : 0.45f)) * scale;
        float h = (target.getBbHeight() + (refined ? 0.45f : 0.35f)) * scale;
        int grow = refined ? 9 : 6;
        float full = h / w;
        java.util.function.Consumer<FxObject> rise = o -> {
            float k = Math.min(1f, o.age / (float) grow);
            o.stretchY = Math.max(0.02f, full * (1 - (1 - k) * (1 - k) * (1 - k)));
        };
        Vec3 offset = new Vec3(0, -0.05, 0);
        FxObject body = FxObjects.solid(Meshes.ICE_BLOCK, target.position()).tint(refined ? 0xC8ECFF : 0xD8F4FF).follow(target.getId(), offset).scale(w)
                .life(life).fade(2, 1).edge(refined ? Meshes.ICE_BLOCK_CRACKS_FINE : Meshes.ICE_BLOCK_CRACKS, 0xE8FAFF, refined ? 0.45f : 0.35f);
        body.alpha = refined ? 0.36f : 0.42f;
        FxObject frame = FxObjects.solid(Meshes.ICE_BLOCK_FRAME, target.position()).tint(0xF2FBFF).follow(target.getId(), offset).scale(w).life(life).fade(2, 1);
        frame.alpha = refined ? 0.9f : 0.8f;
        for (FxObject o : new FxObject[] {body, frame}) {
            o.stretchY = o.prevStretchY = 0.02f;
            o.onTick(rise);
        }
        if (refined) {
            // crystals of ice growing on the four top corners, and a cold glint running up the block
            for (int i = 0; i < 4; i++) {
                double cx = (i % 2 == 0 ? -0.5 : 0.5) * w, cz = (i < 2 ? -0.5 : 0.5) * w;
                FxObject crystal = FxObjects.solid(Meshes.CRYSTAL, target.position()).tint(0xE6FAFF).follow(target.getId(), new Vec3(cx, h - 0.1, cz))
                        .face(new Vec3(cx, w * 0.9, cz)).rotate(90, 0, 0).scale(0.05f).growTo(0.45f * scale, 0.3f).life(life).fade(1, 1).delay(grow);
                crystal.alpha = 0.85f;
            }
            FxObject glint = FxObjects.glow(Meshes.RING_THIN, target.position()).tint(0xE6FAFF).follow(target.getId(), Vec3.ZERO).rotate(90, 0, 0)
                    .scale(w * 0.75f).life(grow + 6).fade(0, 4);
            glint.bloom = false;
            glint.onTick(o -> o.offset = new Vec3(0, h * Math.min(1, o.age / (double) (grow + 4)), 0));
        }
        body.onDeath(o -> {
            // the block breaks into pieces of ice, flying out and falling
            Vec3 c = o.pos.add(0, h / 2, 0);
            int pieces = refined ? 12 : 9;
            for (int i = 0; i < pieces; i++) {
                Vec3 at = o.pos.add(r(w * 0.4), R.nextDouble() * h, r(w * 0.4));
                Vec3 vel = at.subtract(c).add(0, 0.6, 0).normalize().scale(0.18 + R.nextDouble() * 0.18);
                FxObject chunk = FxObjects.solid(Meshes.ICE_BLOCK, at).tint(0xD8F4FF).rotate((float) r(180), (float) r(180), (float) r(180)).vel(vel)
                        .gravity(0.045).drag(0.97).spin((float) r(18), (float) r(18), (float) r(18)).scale(w * (0.18f + (float) R.nextDouble() * 0.14f))
                        .life(22 + R.nextInt(8)).fade(0, 8).edge(Meshes.ICE_BLOCK_FRAME, 0xE8FAFF, 0.5f);
                chunk.alpha = 0.6f;
                chunk.stretchY = chunk.prevStretchY = 0.6f + (float) R.nextDouble() * 0.9f;
            }
            shards(c, refined ? 22 : 16, 0xE6FAFF, 0.5);
            FxObject ring = FxObjects.glow(Meshes.RING_THIN, o.pos.add(0, 0.1, 0)).tint(0xCFF4FF).rotate(90, 0, 0).scale(0.5f).growTo(2.6f * w, 0.3f).life(12).fade(0, 8);
            ring.bloom = false;
        });
    }

    /** Afterimages of the caster left along its real path for some ticks, with ribbons of wind (dashes). */
    private static void afterimages(Payloads.Vfx v, int color, int ticks, float alpha) {
        Entity e = entity(v);
        if (e == null) {
            return;
        }
        FxObject driver = FxObjects.glow(Meshes.SPHERE_LOW, e.position()).scale(0).life(ticks);
        driver.onTick(o -> {
            Entity owner = Minecraft.getInstance().level.getEntity(v.entityId());
            if (owner == null) {
                return;
            }
            Vec3 f = flat(owner.getLookAngle());
            FxObject ghost = FxObjects.solid(SILHOUETTE, owner.position()).tint(color).face(f).scale(1f).life(8).fade(0, 8);
            ghost.alpha = ownFirstPerson(v.entityId()) ? 0 : alpha;
            Vec3 m = owner.getDeltaMovement();
            if (m.lengthSqr() > 1.0E-3) {
                for (int k = 0; k < 2; k++) {
                    FxObject wind = FxObjects.glow(Meshes.STREAK, owner.position().add(r(0.5), 0.3 + R.nextDouble() * 1.4, r(0.5))).tint(0xF2FFFA).face(m.scale(-1))
                            .scale(0.9f).life(6).fade(0, 5);
                    wind.alpha = 0.5f;
                }
            }
        });
    }

    /** One crow circling a centre (Crow Storm); simple = body only (far, many crows), else with beating wings. */
    private static void orbitCrow(Vec3 c, double radius, double y, double phase, double speed, int life, boolean simple, int delay) {
        FxObject body = FxObjects.solid(Meshes.BIRD_BODY, c).tint(0x1A1622).scale(0.8f).life(life).fade(4, 10).delay(delay);
        body.onTick(o -> {
            double a = phase + o.age * speed;
            o.pos = c.add(Math.cos(a) * radius, y + Math.sin(o.age * 0.2 + phase) * 0.3, Math.sin(a) * radius);
            o.face(new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(Math.signum(speed)));
        });
        if (simple) {
            return;
        }
        for (int s = -1; s <= 1; s += 2) {
            final int sideSign = s;
            FxObject wing = FxObjects.solid(Meshes.WING_BACK, c).tint(0x241C30).scale(0.75f).life(life).fade(4, 10).delay(delay);
            wing.onTick(o -> {
                o.pos = body.pos;
                o.prevPos = body.prevPos;
                float flap = (float) Math.sin(o.age * 0.9 + phase * 3) * 0.7f;
                o.rot.set(body.rot).rotateZ(sideSign > 0 ? flap : (float) Math.PI - flap).rotateX((float) Math.toRadians(90));
                o.prevRot.set(o.rot);
            });
        }
    }

    private static void frostPatch(Vec3 at, float size, int life, int delay) {
        FxObject patch = FxObjects.solid(Meshes.FROST_PATCH, at).tint(0xE6FAFF).rotate(0, (float) r(180), 0).scale(size * 0.3f).growTo(size, 0.35f)
                .life(life).fade(1, 15).delay(delay);
        patch.alpha = 0.8f;
    }

    /** A tongue of fire (red outside, yellow inside) at a point, rising with vel; returns it so it can be animated. */
    private static FxObject fire(Vec3 at, float size, int life, Vec3 vel) {
        FxObject flame = FxObjects.solid(Meshes.FIRE, at).tint(0xFFFFFF).rotate(0, (float) r(180), 0).vel(vel).scale(size * 0.3f).growTo(size, 0.4f)
                .spin(0, (float) r(6), 0).life(life).fade(2, Math.min(10, life / 2));
        flame.alpha = 0.85f;
        return flame;
    }

    /**
     * A 3D bird of fire (the Phoenix, and any bird-shaped projectile in its own color): body, two feathered wings beating and
     * tail flames. With followId it rides that entity (a projectile) and faces where it flies; otherwise it flies with vel.
     */
    public static void firebird(int followId, Vec3 at, Vec3 dir, int color, int life, float size, Vec3 vel) {
        firebird(followId, at, dir, color, life, size, vel, 0);
    }

    public static void firebird(int followId, Vec3 at, Vec3 dir, int color, int life, float size, Vec3 vel, int delay) {
        float lum = (((color >> 16) & 0xFF) * 0.3f + ((color >> 8) & 0xFF) * 0.59f + (color & 0xFF) * 0.11f) / 255f;
        boolean dark = lum < 0.35f;
        FxObject body = FxObjects.solid(Meshes.BIRD_BODY, at).tint(dark ? color : Mesh.lighten(color, 0.15f)).face(dir).scale(size * 1.0f)
                .life(life).fade(2, 6).delay(delay);
        body.alpha = 0.9f;
        if (followId >= 0) {
            Entity target = Minecraft.getInstance().level.getEntity(followId);
            double h = target != null ? target.getBbHeight() * 0.5 : 0;
            body.follow(followId, new Vec3(0, h, 0));
            body.onTick(o -> {
                Entity t = Minecraft.getInstance().level.getEntity(followId);
                if (t != null && t.getDeltaMovement().lengthSqr() > 1.0E-4) {
                    o.face(t.getDeltaMovement());
                }
            });
        } else {
            body.vel(vel);
        }
        int wingColor = dark ? color : Mesh.lighten(color, 0.25f);
        if (!dark) {
            FxObject heart = FxObjects.glow(Meshes.SPHERE_LOW, at).tint(0xFFD040).scale(size * 0.3f).life(life).fade(2, 6).delay(delay);
            heart.alpha = 0.5f;
            if (followId >= 0) {
                heart.follow(followId, Vec3.ZERO);
            }
            heart.onTick(o -> {
                o.pos = body.pos;
                o.prevPos = body.prevPos;
            });
        }
        for (int s = -1; s <= 1; s += 2) {
            final int sideSign = s;
            FxObject wing = FxObjects.solid(Meshes.WING_BACK, at).tint(wingColor).scale(size * 0.95f).life(life).fade(2, 6).delay(delay);
            wing.alpha = 0.85f;
            if (followId >= 0) {
                wing.follow(followId, Vec3.ZERO); // only so that it goes away with the projectile
            }
            wing.onTick(o -> {
                o.pos = body.pos;
                o.prevPos = body.prevPos;
                float flap = (float) Math.sin(o.age * 0.75) * 0.65f;
                // the arm goes out sideways, the feathers trail back: rotateX(90) turns the hanging feathers backwards
                o.rot.set(body.rot).rotateZ(sideSign > 0 ? flap : (float) Math.PI - flap).rotateX((float) Math.toRadians(90));
                o.prevRot.set(o.rot);
            });
        }
        // tail of fire
        FxObject tail = FxObjects.glow(Meshes.SPHERE_LOW, at).scale(0).life(life).delay(delay);
        if (followId >= 0) {
            tail.follow(followId, Vec3.ZERO);
        }
        tail.onTick(o -> {
            org.joml.Vector3f b = new org.joml.Vector3f(0, 0, -1).rotate(body.rot);
            Vec3 back = new Vec3(b.x(), b.y(), b.z());
            for (int k = 0; k < 2; k++) {
                FxObject f = fire(body.pos.add(back.scale(size * (0.6 + R.nextDouble() * 0.6))).add(r(0.2 * size), r(0.2 * size), r(0.2 * size)),
                        size * (0.35f + (float) R.nextDouble() * 0.2f), 8, back.scale(0.05));
                if (dark) {
                    f.tint(color);
                }
            }
        });
    }

    /** The shapes riding the projectiles of the Silver Saints (see {@code CosmoProjectile}). */
    public static void silverShape(int style, int followId, Vec3 at, Vec3 vel, int color, float size, int delay) {
        Entity p = Minecraft.getInstance().level.getEntity(followId);
        double h = p != null ? p.getBbHeight() * 0.5 : 0;
        switch (style) {
            case com.cosmocraft.entity.CosmoProjectile.WIND_BLADE -> {
                // a thin crescent of compressed air standing across the flight: translucent white body, silver edge, a
                // bright thin core, and curved ghosts of wind left behind
                Vec3 v0 = vel.lengthSqr() > 1.0E-6 ? vel : new Vec3(0, 0, 1);
                FxObject blade = FxObjects.solid(Meshes.BLADE_CRESCENT, at).tint(0xE8F4FF).face(v0).scale(0.85f * size).life(200).fade(1, 4).delay(delay)
                        .follow(followId, new Vec3(0, h, 0)).edge(Meshes.BLADE_CRESCENT_EDGE, 0xC8DCEC, 0.85f);
                blade.alpha = 0.32f;
                FxObject core = FxObjects.glow(Meshes.BLADE_CRESCENT_CORE, at).tint(0xF4FFF8).face(v0).scale(0.85f * size).life(200).fade(1, 4).delay(delay)
                        .follow(followId, new Vec3(0, h, 0));
                core.bloom = false;
                core.alpha = 0.7f;
                java.util.function.Consumer<FxObject> aim = o -> {
                    Entity t = Minecraft.getInstance().level.getEntity(followId);
                    if (t != null && t.getDeltaMovement().lengthSqr() > 1.0E-4) {
                        o.face(t.getDeltaMovement());
                        o.prevRot.set(o.rot);
                    }
                };
                core.onTick(aim);
                blade.onTick(o -> {
                    aim.accept(o);
                    if (o.age % 2 == 0) {
                        FxObject ghost = FxObjects.solid(Meshes.BLADE_CRESCENT, o.pos).tint(0xDDF2E8).scale(o.scale * 0.9f).life(7).fade(0, 7);
                        ghost.rot.set(o.rot);
                        ghost.prevRot.set(o.rot);
                        ghost.alpha = 0.16f;
                    }
                });
            }
            case com.cosmocraft.entity.CosmoProjectile.FEATHER -> {
                FxObject feather = FxObjects.solid(Meshes.FEATHER, at).tint(0x1E1A26).scale(2.4f * size).life(200).fade(1, 4).delay(delay).follow(followId, new Vec3(0, h, 0))
                        .edge(Meshes.FEATHER, 0x7A4AB0, 0.35f); // a discreet violet outline
                feather.onTick(o -> {
                    Entity t = Minecraft.getInstance().level.getEntity(followId);
                    if (t != null && t.getDeltaMovement().lengthSqr() > 1.0E-4) {
                        o.face(t.getDeltaMovement());
                        o.rot.rotateZ(o.age * 0.5f);
                        o.prevRot.set(o.rot);
                    }
                });
            }
            case com.cosmocraft.entity.CosmoProjectile.CROW -> bird(followId, at, vel, 0x1A1622, 200, size * 0.8f, Vec3.ZERO, delay, false);
            default -> bird(followId, at, vel, 0xFFF0C0, 200, size * 1.3f, Vec3.ZERO, delay, true); // the eagle of light
        }
    }

    /**
     * A bird riding a projectile without fire: a crow (dark, black feathers falling behind it) or the eagle of light
     * (bright, a trail of light).
     */
    private static void bird(int followId, Vec3 at, Vec3 dir, int color, int life, float size, Vec3 vel, int delay, boolean light) {
        FxObject body = (light ? FxObjects.glow(Meshes.BIRD_BODY, at) : FxObjects.solid(Meshes.BIRD_BODY, at)).tint(color).face(dir).scale(size).life(life).fade(2, 6)
                .delay(delay);
        Entity target = Minecraft.getInstance().level.getEntity(followId);
        double h = target != null ? target.getBbHeight() * 0.5 : 0;
        body.follow(followId, new Vec3(0, h, 0));
        body.onTick(o -> {
            Entity t = Minecraft.getInstance().level.getEntity(followId);
            if (t != null && t.getDeltaMovement().lengthSqr() > 1.0E-4) {
                o.face(t.getDeltaMovement());
            }
        });
        for (int s = -1; s <= 1; s += 2) {
            final int sideSign = s;
            FxObject wing = (light ? FxObjects.glow(Meshes.WING_BACK, at) : FxObjects.solid(Meshes.WING_BACK, at)).tint(color).scale(size * (light ? 1.2f : 0.95f))
                    .life(life).fade(2, 6).delay(delay).follow(followId, Vec3.ZERO);
            if (light) {
                wing.alpha = 0.7f;
            }
            wing.onTick(o -> {
                o.pos = body.pos;
                o.prevPos = body.prevPos;
                // each bird beats its wings at its own phase (a flock never flaps in step)
                float flap = (float) Math.sin(o.age * (light ? 0.45 : 0.9) + (followId % 7) * 0.9) * (light ? 0.4f : 0.7f);
                o.rot.set(body.rot).rotateZ(sideSign > 0 ? flap : (float) Math.PI - flap).rotateX((float) Math.toRadians(90));
                o.prevRot.set(o.rot);
            });
        }
        FxObject tail = FxObjects.glow(Meshes.SPHERE_LOW, at).scale(0).life(life).delay(delay).follow(followId, Vec3.ZERO);
        tail.onTick(o -> {
            if (o.age % 2 != 0) {
                return;
            }
            org.joml.Vector3f b = new org.joml.Vector3f(0, 0, -1).rotate(body.rot);
            Vec3 back = new Vec3(b.x(), b.y(), b.z());
            Vec3 from = body.pos.add(back.scale(size * 0.7));
            if (light) {
                FxObjects.glow(Meshes.STAR, from.add(r(0.3), r(0.3), r(0.3))).tint(0xFFFFFF).scale(0.15f * size).vel(back.scale(0.04)).life(10).fade(0, 6);
            } else {
                FxObjects.solid(Meshes.FEATHER, from.add(r(0.2), r(0.2), r(0.2))).tint(0x1E1A26).scale(0.9f).vel(new Vec3(r(0.03), -0.02, r(0.03))).gravity(0.004)
                        .spin((float) r(15), (float) r(15), (float) r(15)).life(24).fade(0, 10);
            }
        });
    }

    /** A spiral column of white wind blades turning and rising (Lizard). */
    private static void windColumn(Vec3 c, double radius, double height, int life, int delay) {
        int blades = (int) (height * 2.2);
        for (int i = 0; i < blades; i++) {
            final double phase = i * 2.4, y0 = i / (double) blades * height, rr = radius * (0.45 + 0.55 * y0 / height);
            FxObject blade = FxObjects.glow(Meshes.CRESCENT, c).tint(0xF0F8FF).scale((float) rr * 0.55f).life(life).fade(3, 10).delay(delay + i / 3);
            blade.alpha = 0.55f;
            blade.onTick(o -> {
                double a = phase + o.age * 0.32;
                double y = y0 + Math.min(1, o.age / 10.0) * 0.6;
                o.pos = c.add(Math.cos(a) * rr, y, Math.sin(a) * rr);
                o.face(new Vec3(-Math.sin(a), 0.15, Math.cos(a)));
                o.rot.rotateZ((float) Math.PI / 2);
                o.prevRot.set(o.rot);
            });
        }
    }

    /** True when the entity is the player of this client looking through their own eyes. */
    private static boolean ownFirstPerson(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getId() == entityId && mc.options.getCameraType().isFirstPerson();
    }

    /** Little stars of light flying out from a point (impacts). */
    private static void starBurst(Vec3 at, int color, int count, float size) {
        for (int i = 0; i < count; i++) {
            Vec3 vel = new Vec3(r(1), r(1), r(1)).normalize().scale(0.2 + R.nextDouble() * 0.25);
            FxObjects.glow(Meshes.STAR, at).tint(i % 2 == 0 ? 0xFFFFFF : color).vel(vel).drag(0.82).spin(0, 0, 20).scale(size)
                    .growTo(0.05f, 0.12f).life(9).fade(0, 5);
        }
    }

    /** A feather of light drifting and turning slowly. */
    private static void feather(Vec3 at, int color, int life, Vec3 vel, float size) {
        FxObjects.solid(Meshes.FEATHER, at).tint(color).rotate((float) r(180), (float) r(180), (float) r(180)).vel(vel).drag(0.9).gravity(0.004)
                .spin((float) r(9), (float) r(9), (float) r(9)).scale(size * (0.8f + (float) R.nextDouble() * 0.5f)).life(life).fade(2, 10);
    }

    /** Golden bull charging along dir. */
    private static void bull(Vec3 start, Vec3 dir, int color, float size, double speed, int delay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson() && mc.gameRenderer.getMainCamera().getPosition().distanceTo(start) < 3) {
            start = start.add(dir.scale(2.5)); // a bull born inside the camera would fill the screen
        }
        FxObjects.glow(Meshes.BULL, start).tint(color).face(dir).vel(dir.scale(speed)).scale(size * 0.6f).growTo(size, 0.3f)
                .life(14).fade(2, 6).delay(delay);
    }

    /** Phoenix bird flying along a velocity, wings flapping. */
    public static void bird(Vec3 at, Vec3 dir, int color, int life, float size, Vec3 velocity) {
        FxObject body = FxObjects.glow(Meshes.BIRD_BODY, at).tint(color).face(dir).vel(velocity).scale(size).life(life).fade(3, 10);
        for (int s = -1; s <= 1; s += 2) {
            final int sideSign = s;
            FxObject wing = FxObjects.glow(Meshes.WING, at).tint(0xFFD040).scale(size).life(life).fade(3, 10);
            wing.onTick(o -> {
                o.pos = body.pos;
                float flap = (float) Math.sin(o.age * 0.6) * 0.6f;
                o.rot.set(body.rot).rotateZ(sideSign > 0 ? flap : (float) Math.PI - flap);
            });
        }
    }

    /** Chain of links from start along dir, appearing link by link. */

    // ---------------- real chains (Andromeda) ----------------

    /** Metal of the chains: the Cosmo color mixed with silver, drawn solid (lit), so it reads as metal, not light. */
    /**
     * A link (or the tip) of the Andromeda chain: translucent pink-silver matter, so what is behind stays visible, with
     * glowing pink rims (Lancamento 1 art pass). tint is the metal colour made by {@link #metal(int)}.
     */
    private static FxObject chainLink(Mesh mesh, Vec3 pos, int tint) {
        int r = Math.max(0, Math.min(255, (((tint >> 16) & 0xFF) * 100 - 0xD8 * 65) / 35));
        int g = Math.max(0, Math.min(255, (((tint >> 8) & 0xFF) * 100 - 0xD4 * 65) / 35));
        int b = Math.max(0, Math.min(255, ((tint & 0xFF) * 100 - 0xE0 * 65) / 35));
        int cosmo = (r << 16) | (g << 8) | b;
        FxObject o = FxObjects.solid(mesh, pos).tint(Mesh.lighten(tint, 0.25f));
        o.alpha = 0.5f;
        return o.edge(mesh == Meshes.CHAIN_TIP ? Meshes.CHAIN_TIP_EDGE : Meshes.CHAIN_LINK_EDGE, cosmo, 0.95f);
    }

    private static int metal(int color) {
        int r = ((color >> 16) & 0xFF) * 35 / 100 + 0xD8 * 65 / 100, g = ((color >> 8) & 0xFF) * 35 / 100 + 0xD4 * 65 / 100, b = (color & 0xFF) * 35 / 100 + 0xE0 * 65 / 100;
        return (r << 16) | (g << 8) | b;
    }

    /** The right hand of a knight (where the chain leaves from), or null. */
    private static Vec3 handOf(int entityId) {
        Entity e = entityId >= 0 ? Minecraft.getInstance().level.getEntity(entityId) : null;
        if (e == null) {
            return null;
        }
        Vec3 look = e.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        return e.getEyePosition().add(look.scale(0.5)).add(right.scale(0.35)).add(0, -0.45, 0);
    }

    /**
     * A real chain: it leaves the hand link by link (a slight curve while it flies), reaches the end point with the
     * triangle tip, holds a moment and is pulled back into the hand. With zigzag it runs like lightning.
     */
    static void chainStrike(int ownerId, Vec3 fixedStart, Vec3 end, int color, int life, boolean zigzag) {
        Vec3 start0 = handOf(ownerId) != null ? handOf(ownerId) : fixedStart;
        double length = start0.distanceTo(end);
        int links = Math.max(4, (int) (length / 0.36));
        int extend = Math.max(3, Math.min(8, (int) (length / 2.2))), retract = 6;
        int tint = metal(color);
        // where the point s (0 = hand, 1 = end) of the chain is, with the curve and the zigzag
        java.util.function.Function<Float, Vec3> startNow = age -> {
            Vec3 h = handOf(ownerId);
            return h != null ? h : fixedStart;
        };
        for (int i = 0; i <= links; i++) {
            final int index = i;
            final boolean tip = i == links;
            FxObject link = chainLink(tip ? Meshes.CHAIN_TIP : Meshes.CHAIN_LINK, start0, tint).scale(0).life(life).fade(0, 3);
            link.onTick(o -> {
                Vec3 start = startNow.apply((float) o.age);
                float f = o.age < extend ? o.age / (float) extend : o.age > life - retract ? Math.max(0, (life - o.age) / (float) retract) : 1;
                int shown = Math.round(links * f);
                if (index > shown || f <= 0) {
                    o.scale = 0;
                    o.pos = start;
                    return;
                }
                double s = tip ? shown / (double) links : index / (double) links;
                Vec3 p = point(start, end, s, f, o.age, zigzag);
                Vec3 next = point(start, end, Math.min(1, s + 1.0 / links), f, o.age, zigzag);
                o.pos = p;
                o.scale = tip ? 1.3f : 1.0f;
                o.face(next.subtract(p).lengthSqr() > 1.0E-6 ? next.subtract(p) : end.subtract(start));
                if (!tip) {
                    o.rot.rotateY((float) Math.PI / 2);
                    if (index % 2 == 0) {
                        o.rot.rotateZ((float) Math.PI / 2);
                    }
                    o.rot.rotateX((float) Math.PI / 2);
                }
                o.prevRot.set(o.rot);
                if (zigzag && tip && o.age >= extend && o.age < life - retract && o.age % 2 == 0) {
                    // magenta discharges arc between neighbouring links of the zigzag, and a few jump off the corners
                    for (int k = 0; k < 3; k++) {
                        double corner = (1 + R.nextInt(12)) / 14.0;
                        Vec3 c = point(start, end, corner, 1, o.age, true);
                        Vec3 c2 = point(start, end, corner + 1.5 / 14.0, 1, o.age, true);
                        bolt(c, c2.add(r(0.25), r(0.25), r(0.25)), 0xFF4FD0, 3, 0.18);
                    }
                    double corner = (1 + R.nextInt(13)) / 14.0;
                    Vec3 c = point(start, end, corner, 1, o.age, true);
                    bolt(c, c.add(r(0.8), r(0.8), r(0.8)), 0xFF7AD8, 2, 0.2);
                }
                if (zigzag && tip && o.age <= extend && o.age > 0) {
                    // the luminous trail of the tip while the wave runs out
                    FxObject trail = FxObjects.glow(Meshes.STREAK, p).tint(color).face(next.subtract(p).lengthSqr() > 1.0E-6 ? p.subtract(next) : start.subtract(end)).scale(0.9f)
                            .life(6).fade(0, 5);
                    trail.alpha = 0.6f;
                }
                if (tip && o.age == extend) {
                    for (int k = 0; k < 6; k++) {
                        FxObjects.glow(Meshes.STAR, end).tint(color).scale(0.25f).vel(new Vec3(r(0.3), r(0.3), r(0.3))).drag(0.8).life(10).fade(0, 6);
                    }
                }
            });
        }
    }

    /**
     * A half-moon of Excalibur flying forward: translucent amber blade with a light golden rim and a thin warm-white
     * core, leaving a translucent amber trail. roll turns it around its flight (0 = vertical cut, 90 = horizontal).
     * The server applies the damage at once, so the blade crosses its distance in a few ticks.
     */
    private static void flyingCrescent(Vec3 start, Vec3 d, float roll, float size, int delay, int travel, double distance) {
        Vec3 dir = d.normalize();
        java.util.function.Consumer<FxObject> fly = o -> {
            float k = Math.min(1f, o.age / (float) travel);
            o.pos = start.add(dir.scale(distance * (1 - (1 - k) * (1 - k))));
        };
        FxObject body = FxObjects.solid(Meshes.BLADE_CRESCENT, start).tint(BLADE_BODY).face(dir).rotate(0, 0, roll).scale(size * 0.7f).growTo(size, 0.6f)
                .life(travel + 5).fade(0, 5).delay(delay).edge(Meshes.BLADE_CRESCENT_EDGE, BLADE_RIM, 0.9f);
        body.alpha = 0.55f;
        FxObject core = FxObjects.glow(Meshes.BLADE_CRESCENT_CORE, start).tint(BLADE_CORE).face(dir).rotate(0, 0, roll).scale(size * 0.7f).growTo(size, 0.6f)
                .life(travel + 5).fade(0, 5).delay(delay);
        core.bloom = false;
        core.onTick(fly);
        body.onTick(o -> {
            fly.accept(o);
            if (o.age <= travel) {
                // the trail: ghosts of the blade left behind, fading fast
                FxObject ghost = FxObjects.solid(Meshes.BLADE_CRESCENT, o.pos).tint(BLADE_BODY).scale(o.scale * 0.96f).life(6).fade(0, 6);
                ghost.rot.set(o.rot);
                ghost.prevRot.set(o.rot);
                ghost.alpha = 0.22f;
            }
        });
    }

    /**
     * The stroke of Excalibur: blade of light on the raised arm during the windup, the fall of the blade, a crescent in
     * the air and a crack opening along the ground up to the range, with light and stones bursting out of it.
     */
    private static void excalibur(Payloads.Vfx v, double range, float size, int windup) {
        Entity e = entity(v);
        Vec3 d = flat(dir(v)), s = side(dir(v));
        Vec3 feet = e != null ? e.position() : pos(v).add(0, -1.6, 0);
        // the blade on the right arm, pointing at the sky, then falling forward
        FxObject blade = FxObjects.glow(Meshes.SWORD, feet).tint(BLADE_RIM).scale(0.4f * size).growTo(2.0f * size, 0.3f).life(windup + 5).fade(1, 3);
        blade.onTick(o -> {
            Entity owner = v.entityId() >= 0 ? Minecraft.getInstance().level.getEntity(v.entityId()) : null;
            Vec3 base = (owner != null ? owner.position() : feet).add(s.scale(0.45)).add(0, 1.55, 0);
            float t = o.age < windup ? 0 : Math.min(1, (o.age - windup + 1) / 3f);
            double angle = Math.toRadians(-90 + 125 * t); // from straight up to forward and down
            Vec3 along = d.scale(Math.cos(angle)).add(0, -Math.sin(angle), 0);
            o.pos = base;
            o.face(along);
        });
        FxObjects.glow(Meshes.STAR, feet.add(s.scale(0.45)).add(0, 3.4 * size, 0)).tint(0xFFFFFF).spin(0, 0, 14).scale(0.1f).growTo(0.5f * size, 0.4f)
                .life(windup).fade(1, 2);
        // the signature: a golden half-moon leaves the falling blade and flies along the real line of the cut
        float moon = 1.7f * size;
        flyingCrescent(feet.add(d.scale(1.0)).add(0, Math.max(1.3, moon * 0.85), 0), d, 0, moon, windup, 6, range - 1.0);
        // the crack: it runs fast along the ground, light bursting up from it, stones flying
        double ground = feet.y + 0.18; // a little above the grass: lower, the far part of the crack sinks into it
        double step = 0.75 * Math.sqrt(size); // fewer, bigger pieces for the giant stroke (the objects have a cap)
        for (double t = 1.2; t <= range; t += step) {
            int delay = windup + 1 + (int) (t / 2.2);
            double jitter = Math.sin(t * 2.3) * 0.18 + r(0.08);
            Vec3 at = new Vec3(feet.x, ground, feet.z).add(d.scale(t)).add(s.scale(jitter));
            Vec3 next = d.add(s.scale(Math.cos(t * 2.3) * 0.25));
            FxObjects.metal(Meshes.CRACK, at).tint(0xFFFFFF).face(next).scale(size * (1.5f + (float) R.nextDouble() * 0.3f)).life(60).fade(0, 20).delay(delay);
            // the ground thrown up on both lips of the crack
            for (int lip = -1; lip <= 1 && ((int) (t / step)) % (size > 1.5f ? 2 : 1) == 0; lip += 2) {
                FxObjects.metal(Meshes.STONE_CHUNK, at.add(s.scale(lip * (0.3 + R.nextDouble() * 0.15) * size))).spin(0, 0, 0)
                        .rotate((float) r(40), (float) r(180), (float) r(40)).scale((0.25f + (float) R.nextDouble() * 0.2f) * size).life(60).fade(0, 20).delay(delay);
            }
            FxObject seam = FxObjects.glow(Meshes.SWORD, at.add(0, -0.4, 0)).tint(BLADE_RIM).face(new Vec3(r(0.15), 1, r(0.15))).scale(0.5f * size)
                    .growTo((1.2f + (float) R.nextDouble() * 0.8f) * size, 0.5f).life(14).fade(0, 9).delay(delay);
            seam.alpha = 0.45f; // the crack is a complement, never the main element
            if (((int) (t / step)) % 2 == 0) {
                final Vec3 burst = at;
                final boolean[] done = {false};
                FxObjects.glow(Meshes.STAR, burst).scale(0).life(3).delay(delay).onTick(o -> {
                    if (!done[0]) {
                        done[0] = true;
                        rocks(burst, 2, 0.35 * size);
                    }
                });
            }
        }
        // at the end of the line, the cut opens in a burst
        Vec3 end = new Vec3(feet.x, ground, feet.z).add(d.scale(range));
        int endDelay = windup + 1 + (int) (range / 2.2);
        FxObject flash = FxObjects.glow(Meshes.RING_THIN, end.add(0, 0.8, 0)).tint(BLADE_RIM).face(d).scale(0.4f * size).growTo(1.8f * size, 0.5f).life(7).fade(0, 6).delay(endDelay);
        flash.bloom = false;
    }

    /** The Scorpion on a body: x across (-1..1 of the half width), y up (0..1 of the height); index 14 is Antares (heart). */
    private static final double[][] SCORPIUS = {{0.55, 0.92}, {0.3, 0.97}, {0.05, 0.93}, {0.12, 0.82}, {0.08, 0.74}, {0.02, 0.58}, {-0.06, 0.5},
            {-0.12, 0.42}, {-0.17, 0.34}, {-0.2, 0.26}, {-0.13, 0.17}, {0.0, 0.11}, {0.16, 0.12}, {0.28, 0.2}, {0.05, 0.66}};
    /** Which star each star is joined to (-1: none). The claws meet at 3; the body runs down through Antares to the stinger. */
    private static final int[] SCORPIUS_LINK = {3, 3, 3, 4, 14, 6, 7, 8, 9, 10, 11, 12, 13, -1, 5};
    private static final java.util.Map<Integer, java.util.List<FxObject>> SCARLET = new java.util.HashMap<>();

    private static void scorpionMarks(Entity target, Vec3 look, int count, boolean antares) {
        // the old drawing of this target fades out, the new one replaces it
        java.util.List<FxObject> old = SCARLET.remove(target.getId());
        if (old != null) {
            for (FxObject o : old) {
                o.life(Math.min(o.life, o.age + 2));
            }
        }
        java.util.List<FxObject> parts = new java.util.ArrayList<>();
        Vec3 toward = flat(look).scale(-1), across = side(look);
        double w = target.getBbWidth() * 0.75, h = target.getBbHeight();
        java.util.function.IntFunction<Vec3> at = i -> toward.scale(target.getBbWidth() * 0.5 + 0.06).add(across.scale(SCORPIUS[i][0] * w))
                .add(0, SCORPIUS[i][1] * h, 0);
        int life = antares ? 30 : 400;
        int shown = Math.min(14, count);
        for (int i = 0; i < 15; i++) {
            boolean lit = i < shown || (antares && i == 14);
            if (!lit) {
                continue;
            }
            boolean newest = !antares && i == shown - 1;
            boolean heart = i == 14;
            FxObject star = FxObjects.glow(Meshes.STAR, target.position().add(at.apply(i))).tint(heart ? 0xFFE0E0 : 0xFF2030).follow(target.getId(), at.apply(i))
                    .face(toward).scale(newest || heart ? 0.05f : 0.19f).growTo(heart ? 0.7f : 0.19f, 0.35f).life(life).fade(newest ? 1 : 0, 10);
            parts.add(star);
            int j = SCORPIUS_LINK[i];
            if (j >= 0 && (j < shown || (antares && j == 14)) && !(j == 14 && !antares)) {
                parts.add(scarletLine(target, at.apply(i), at.apply(j), life));
            } else if (i == 4 && !antares && shown > 5) {
                parts.add(scarletLine(target, at.apply(4), at.apply(5), life)); // without Antares the body runs straight on
            }
        }
        SCARLET.put(target.getId(), parts);
    }

    private static FxObject scarletLine(Entity target, Vec3 a, Vec3 b, int life) {
        float length = (float) a.distanceTo(b);
        Mesh line = Mesh.builder().box(-0.012f, -0.012f, 0, 0.012f, 0.012f, length, 0xFF3040).build();
        FxObject o = FxObjects.glow(line, target.position().add(a)).tint(0xFFFFFF).follow(target.getId(), a).face(b.subtract(a)).scale(1).life(life).fade(2, 10);
        o.alpha = 0.7f;
        return o;
    }

    /**
     * A rose thrown from the fingers: it leaves from in front of the hand (further out in first person, so it never fills
     * the screen) and sheds a few petals on the way.
     */
    private static FxObject flyingRose(Payloads.Vfx v, Vec3 d, int color, double speed, float size, int life, int delay) {
        Vec3 start = hand(v).add(d.scale(ownFirstPerson(v.entityId()) ? 1.6 : 0.3)).add(side(d).scale(0.2));
        FxObject rose = FxObjects.solid(Meshes.ROSE, start).tint(color).face(d).vel(d.scale(speed)).scale(size).life(life).fade(0, 4).delay(delay);
        int petalColor = color == 0xFFFFFF ? 0xF6F0F0 : color;
        for (int k = 0; k < 3; k++) {
            Vec3 at = start.add(d.scale(speed * (2 + k * 3)));
            FxObjects.solid(Meshes.PETAL, at).tint(petalColor).vel(new Vec3(r(0.04), -0.01, r(0.04))).gravity(0.004).drag(0.94)
                    .spin((float) r(18), (float) r(18), (float) r(18)).scale(1.3f).life(30).fade(0, 12).delay(delay + 2 + k * 3);
        }
        return rose;
    }

    /** Turns a chain link so it lies along the chain (every other link twisted, like a real chain). */
    private static void alongChain(FxObject o, Vec3 dir, boolean twisted) {
        o.face(dir);
        o.rot.rotateY((float) Math.PI / 2);
        if (twisted) {
            o.rot.rotateZ((float) Math.PI / 2);
        }
        o.rot.rotateX((float) Math.PI / 2);
        o.prevRot.set(o.rot);
    }

    /**
     * A jagged bolt of lightning from a to b: a bright white core inside a coloured glow, broken in a few segments
     * pushed sideways at random (jag = how far, in blocks).
     */
    static void bolt(Vec3 a, Vec3 b, int color, int life, double jag) {
        int n = Math.max(2, (int) (a.distanceTo(b) / 0.5));
        Vec3 prev = a;
        for (int i = 1; i <= n; i++) {
            Vec3 p = i == n ? b : a.add(b.subtract(a).scale(i / (double) n)).add(r(jag), r(jag), r(jag));
            Vec3 seg = p.subtract(prev);
            float len = (float) seg.length();
            if (len > 1.0E-3) {
                Mesh line = Mesh.builder().box(-0.045f, -0.045f, 0, 0.045f, 0.045f, len, color).box(-0.016f, -0.016f, 0, 0.016f, 0.016f, len, 0xFFFFFF).build();
                FxObjects.glow(line, prev).tint(0xFFFFFF).face(seg).scale(1).life(life).fade(0, Math.max(1, life / 2));
            }
            prev = p;
        }
    }

    /** A point of the chain: straight line from the hand, a sag while it flies, the zigzag of the Thunder Wave. */
    private static Vec3 point(Vec3 start, Vec3 end, double s, float reach, int age, boolean zigzag) {
        Vec3 d = end.subtract(start);
        Vec3 p = start.add(d.scale(s * reach));
        double bend = Math.sin(Math.PI * s) * (1 - reach) * 0.6 + Math.sin(age * 0.7 + s * 9) * 0.04;
        p = p.add(0, bend, 0);
        if (zigzag) {
            Vec3 dir = d.normalize();
            Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
            double tri = Math.abs(((s * 7) % 1.0) - 0.5) * 4 - 1; // -1..1 triangle wave
            p = p.add(side.scale(tri * 0.9 * Math.sin(Math.PI * s)));
        }
        return p;
    }

    private static void chainLine(Vec3 start, Vec3 dir, float length, int color, int life) {
        Vec3 d = dir.normalize();
        int links = Math.max(3, (int) (length / 0.42));
        for (int i = 0; i < links; i++) {
            Vec3 at = start.add(d.scale(i * 0.42));
            FxObject link = FxObjects.glow(Meshes.CHAIN_LINK, at).tint(color).face(d).scale(0.9f).life(life).fade(0, 5).delay(i / 3);
            link.rot.rotateY((float) Math.PI / 2);
            if (i % 2 == 0) {
                link.rot.rotateZ((float) Math.PI / 2);
            }
            link.rot.rotateX((float) Math.PI / 2);
            link.prevRot.set(link.rot);
        }
        FxObjects.glow(Meshes.CHAIN_TIP, start.add(d.scale(links * 0.42))).tint(color).face(d).scale(1.1f).life(life).fade(0, 5).delay(links / 3);
    }
}
