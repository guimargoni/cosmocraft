package com.cosmocraft.technique;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.entity.MasterEntity;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shared combat helpers for techniques: target queries, Cosmo damage, knockback, hit-stop and locks. */
public final class Combat {
    private Combat() {}

    // ---------------- damage ----------------

    public static DamageSource cosmoSource(ServerLevel level, Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ModRegistries.COSMO_DAMAGE), attacker, attacker);
    }

    /** Whether a technique of {@code attacker} may hit {@code target}. */
    public static boolean canHit(Entity attacker, Entity target) {
        if (!(target instanceof LivingEntity living) || target == attacker || !living.isAlive() || living.isSpectator()) {
            return false;
        }
        if (target.getTags().contains("cosmocraft_rodorio")) {
            return false; // the cats, chickens and sheep of Rodorio
        }
        if (target instanceof com.cosmocraft.entity.NpcBase || target instanceof ArmorStand || !living.isAttackable() || living.isInvulnerable()) {
            return false;
        }
        if (target instanceof Player targetPlayer) {
            if (targetPlayer.isCreative()) {
                return false;
            }
            if (attacker instanceof ServerPlayer a && targetPlayer instanceof ServerPlayer b && !com.cosmocraft.social.Pvp.allowed(a, b)) {
                return false; // PvP zones, PvP mode, duels, same Order
            }
            if (attacker instanceof Player attackerPlayer && (!attackerPlayer.canHarmPlayer(targetPlayer)
                    || attacker.level().getServer() != null && !attacker.level().getServer().isPvpAllowed())) {
                return false;
            }
        }
        if (attacker != null && target.isAlliedTo(attacker)) {
            return false;
        }
        return !(target instanceof net.minecraft.world.entity.TamableAnimal tame && attacker instanceof Player p && tame.isOwnedBy(p));
    }

    /**
     * Deals Cosmo damage with knockback, impact effect and hit-stop.
     *
     * @param knock    horizontal knockback strength along {@code from -> target}
     * @param lift     vertical velocity added
     * @param strength impact strength (shake and particles). 1 = medium, 2 = strong, 3+ = ultimate
     * @return true if the damage was applied
     */
    public static boolean hit(TechniqueContext ctx, LivingEntity target, float damage, Vec3 from, double knock, double lift, float strength) {
        if (!canHit(ctx.player(), target)) {
            return false;
        }
        target.invulnerableTime = 0;
        boolean hurt = target.hurt(cosmoSource(ctx.level(), ctx.player()), damage);
        if (!hurt) {
            return false;
        }
        Vec3 push = target.position().subtract(from);
        push = new Vec3(push.x, 0, push.z);
        push = push.lengthSqr() < 1.0E-4 ? Vec3.ZERO : push.normalize().scale(knock);
        double resist = 1 - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        Vec3 velocity = new Vec3(push.x * resist, lift * Math.max(0.3, resist), push.z * resist);

        int stop = strength >= 1.5f ? CosmoConfig.HIT_STOP_TICKS.get() : 0;
        if (stop > 0) {
            Vec3 pos = target.position();
            ServerScheduler.repeat(0, 1, stop, i -> {
                if (target.isAlive()) {
                    target.setDeltaMovement(Vec3.ZERO);
                    target.teleportTo(pos.x, pos.y, pos.z);
                }
            });
            ServerScheduler.later(stop, () -> applyVelocity(target, velocity));
        } else {
            applyVelocity(target, velocity);
        }
        VfxSender.of(VfxType.IMPACT).pos(target.position().add(0, target.getBbHeight() * 0.5, 0))
                .color(ctx.color()).scale(strength).send(ctx.level());
        // impact layer sound: heavy for strong hits, light (and quieter) for volleys
        var sound = strength >= 1.5f ? com.cosmocraft.core.ModSounds.IMPACT_HEAVY : com.cosmocraft.core.ModSounds.IMPACT_LIGHT;
        ctx.level().playSound(null, target.getX(), target.getY(), target.getZ(), sound.get(), net.minecraft.sounds.SoundSource.PLAYERS,
                Math.min(1.5f, 0.35f + strength * 0.3f), 0.9f + target.getRandom().nextFloat() * 0.25f);
        return true;
    }

    public static void applyVelocity(Entity target, Vec3 velocity) {
        if (velocity.lengthSqr() < 1.0E-6 || !target.isAlive()) {
            return;
        }
        target.setDeltaMovement(target.getDeltaMovement().scale(0.3).add(velocity));
        target.hurtMarked = true;
        if (target instanceof ServerPlayer) {
            target.hasImpulse = true;
        }
    }

    // ---------------- queries ----------------

    public static List<LivingEntity> inRadius(TechniqueContext ctx, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        double r2 = radius * radius;
        return ctx.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> canHit(ctx.player(), e) && e.position().add(0, e.getBbHeight() * 0.5, 0).distanceToSqr(center) <= r2);
    }

    /** Entities inside a cone in front of the player. */
    public static List<LivingEntity> inCone(TechniqueContext ctx, double range, double halfAngleDeg) {
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity e : inRadius(ctx, eye, range)) {
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            if (to.lengthSqr() < 1.0E-4 || to.normalize().dot(look) >= cos) {
                result.add(e);
            }
        }
        return result;
    }

    /** Entities near the segment {@code start -> start + dir * length}, ordered by distance. */
    public static List<LivingEntity> alongLine(TechniqueContext ctx, Vec3 start, Vec3 dir, double length, double radius) {
        Vec3 end = start.add(dir.normalize().scale(length));
        AABB box = new AABB(start, end).inflate(radius + 1);
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity e : ctx.level().getEntitiesOfClass(LivingEntity.class, box, e -> canHit(ctx.player(), e))) {
            AABB bb = e.getBoundingBox().inflate(radius);
            if (bb.contains(start) || bb.clip(start, end).isPresent()) {
                result.add(e);
            }
        }
        result.sort(Comparator.comparingDouble(e -> e.distanceToSqr(start)));
        return result;
    }

    /** Distance the player can see along the look direction before a block, up to {@code range}. */
    public static double clearDistance(TechniqueContext ctx, double range) {
        Vec3 eye = ctx.eye();
        Vec3 end = eye.add(ctx.look().scale(range));
        HitResult hit = ctx.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ctx.player()));
        return hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye);
    }

    /** First valid target in front of the player (aim assist of {@code radius}). */
    public static LivingEntity firstInSight(TechniqueContext ctx, double range, double radius) {
        double clear = clearDistance(ctx, range);
        List<LivingEntity> line = alongLine(ctx, ctx.eye(), ctx.look(), clear, radius);
        return line.isEmpty() ? null : line.get(0);
    }

    /** Point the player is looking at (block or max range). */
    public static Vec3 lookPoint(TechniqueContext ctx, double range) {
        return ctx.eye().add(ctx.look().scale(clearDistance(ctx, range)));
    }

    // ---------------- control ----------------

    /** Holds an entity in place for some ticks (ice coffin, chains, crystal net). */
    public static void lock(LivingEntity target, int ticks) {
        Vec3 pos = target.position();
        ServerScheduler.repeat(0, 1, ticks, i -> {
            if (!target.isAlive()) {
                return;
            }
            target.setDeltaMovement(Vec3.ZERO);
            if (target.position().distanceToSqr(pos) > 0.01) {
                target.teleportTo(pos.x, pos.y, pos.z);
            }
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        });
    }

    /** Real slow motion for ultimates, singleplayer only (it would slow everyone on a server). */
    public static void slowMotion(TechniqueContext ctx) {
        var server = ctx.level().getServer();
        if (!CosmoConfig.ULTIMATE_SLOW_MOTION.get() || !server.isSingleplayer() || server.getPlayerCount() > 1) {
            return;
        }
        var rate = server.tickRateManager();
        float previous = rate.tickrate();
        if (previous < 20) {
            return; // already slowed, by us or by /tick
        }
        rate.setTickRate(CosmoConfig.SLOW_MOTION_TICK_RATE.get().floatValue());
        ServerScheduler.later(CosmoConfig.SLOW_MOTION_TICKS.get(), () -> rate.setTickRate(previous));
    }
}
