package com.cosmocraft.technique;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.player.PlayerData;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Everything a technique needs while running.
 *
 * @param power multiplier for damage (attributes, tier, mastery, buffs)
 */
public record TechniqueContext(ServerPlayer player, ServerLevel level, PlayerData data, CosmoArmor armor,
                               Technique technique, double power) {

    public int color() {
        return armor.color();
    }

    public int accent() {
        return armor.accent();
    }

    /** Base damage of the technique scaled by the power multiplier. */
    public float damage() {
        return (float) (technique.baseDamage() * power);
    }

    public float damage(double factor) {
        return (float) (technique.baseDamage() * power * factor);
    }

    public Vec3 eye() {
        return player.getEyePosition();
    }

    public Vec3 look() {
        return player.getLookAngle();
    }

    /** Point in front of the chest, where projectiles leave from. */
    public Vec3 handPos() {
        Vec3 look = look();
        return player.getEyePosition().add(look.scale(0.6)).add(0, -0.25, 0);
    }

    public long time() {
        return level.getGameTime();
    }
}
