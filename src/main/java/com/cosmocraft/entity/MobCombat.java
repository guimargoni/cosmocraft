package com.cosmocraft.entity;

import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Attacks of the Cosmocraft monsters (Cosmo projectiles, effects) — the mob side of {@link com.cosmocraft.technique.Combat}. */
public final class MobCombat {
    private MobCombat() {}

    /** Test dummies with this tag take hits like a player (hurt time respected), for balance measurements. */
    public static final String PLAYER_LIKE_TAG = "cosmocraft_player_like";

    /** Only players and whatever the mob is fighting can be hit by its Cosmo. */
    public static boolean canHit(Mob mob, LivingEntity target) {
        return target != mob && target.isAlive() && (target instanceof Player p && !p.isCreative() && !p.isSpectator() || target == mob.getTarget());
    }

    public static boolean hit(Mob mob, LivingEntity target, float damage, Vec3 from, double knock, float strength, int color) {
        if (!canHit(mob, target)) {
            return false;
        }
        if (!(target instanceof Player) && !target.getTags().contains(PLAYER_LIKE_TAG)) {
            target.invulnerableTime = 0;
        }
        damage *= MobLevels.damageMultiplier(mob);
        if (target.hurt(mob.damageSources().mobAttack(mob), damage)) {
            Vec3 push = target.position().subtract(from);
            push = new Vec3(push.x, 0, push.z);
            if (push.lengthSqr() > 1.0E-4 && knock > 0) {
                target.setDeltaMovement(target.getDeltaMovement().add(push.normalize().scale(knock)).add(0, knock * 0.3, 0));
                target.hurtMarked = true;
            }
            VfxSender.of(VfxType.IMPACT).pos(target.position().add(0, target.getBbHeight() * 0.5, 0)).color(color).scale(strength)
                    .send((ServerLevel) mob.level());
            return true;
        }
        return false;
    }

    /** Fires a Cosmo projectile from the mob at its target. */
    public static void shoot(Mob mob, LivingEntity target, int style, int color, float size, double speed, float damage, double spread) {
        Vec3 from = mob.getEyePosition().add(mob.getLookAngle().scale(0.6)).add(0, -0.2, 0);
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(from).normalize();
        aim = aim.add((mob.getRandom().nextDouble() - 0.5) * spread, (mob.getRandom().nextDouble() - 0.5) * spread, (mob.getRandom().nextDouble() - 0.5) * spread).normalize();
        CosmoProjectile p = CosmoProjectile.create(mob.level(), mob, from, aim.scale(speed), style, color, size, 40, new CosmoProjectile.Behavior() {
            @Override
            public boolean onHitEntity(CosmoProjectile projectile, LivingEntity hitTarget) {
                if (!canHit(mob, hitTarget)) {
                    return true; // passes through allies
                }
                hit(mob, hitTarget, damage, projectile.position().subtract(projectile.getDeltaMovement()), 0.2, 0.8f, color);
                return false;
            }

            @Override
            public void onEnd(CosmoProjectile projectile, Vec3 pos) {}
        });
        mob.level().addFreshEntity(p);
    }

    /** Plays an object script (3D effect) for a mob technique. */
    public static void object(Mob mob, String script, int color, int ticks) {
        VfxSender.of(VfxType.OBJECT).entity(mob).pos(mob.getEyePosition()).dir(mob.getLookAngle()).color(color).duration(ticks).text(script)
                .send((ServerLevel) mob.level());
    }
}
