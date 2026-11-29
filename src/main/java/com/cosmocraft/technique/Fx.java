package com.cosmocraft.technique;

import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Short-hands for the visual and sound layers of techniques. */
public final class Fx {
    private Fx() {}

    public static void impact(TechniqueContext ctx, Vec3 pos, float strength) {
        VfxSender.of(VfxType.IMPACT).pos(pos).color(ctx.color()).scale(strength).send(ctx.level());
    }

    public static void explosion(TechniqueContext ctx, Vec3 pos, float radius) {
        VfxSender.of(VfxType.EXPLOSION).pos(pos).color(ctx.color()).scale(radius).send(ctx.level());
    }

    public static void explosion(TechniqueContext ctx, Vec3 pos, float radius, int color) {
        VfxSender.of(VfxType.EXPLOSION).pos(pos).color(color).scale(radius).send(ctx.level());
    }

    public static void shockwave(TechniqueContext ctx, Vec3 pos, float radius) {
        VfxSender.of(VfxType.SHOCKWAVE).pos(pos).color(ctx.color()).scale(radius).send(ctx.level());
    }

    public static void linger(TechniqueContext ctx, Vec3 pos, float radius, int ticks, String style) {
        VfxSender.of(VfxType.LINGER).pos(pos).color(ctx.color()).scale(radius).duration(ticks).text(style).send(ctx.level());
    }

    public static void beam(TechniqueContext ctx, Vec3 from, Vec3 dir, double length, float width, int ticks, String style) {
        VfxSender.of(VfxType.BEAM).pos(from).dir(dir.normalize().scale(length)).color(ctx.color()).scale(width).duration(ticks).text(style).send(ctx.level());
    }

    public static void chain(TechniqueContext ctx, Vec3 from, Vec3 to) {
        VfxSender.of(VfxType.CHAIN).pos(from).dir(to.subtract(from)).color(ctx.color()).duration(8).send(ctx.level());
    }

    public static void vortex(TechniqueContext ctx, Vec3 pos, float radius, int ticks, String style) {
        VfxSender.of(VfxType.VORTEX).pos(pos).color(ctx.color()).scale(radius).duration(ticks).text(style).send(ctx.level());
    }

    public static void aura(TechniqueContext ctx, Entity entity, int ticks, String style) {
        VfxSender.of(VfxType.AURA).entity(entity).color(ctx.color()).duration(ticks).text(style).send(ctx.level());
    }

    public static void dash(TechniqueContext ctx, int ticks, String style) {
        VfxSender.of(VfxType.DASH).entity(ctx.player()).color(ctx.color()).duration(ticks).text(style).send(ctx.level());
    }

    public static void teleport(TechniqueContext ctx, Vec3 pos) {
        VfxSender.of(VfxType.TELEPORT).pos(pos).color(ctx.color()).send(ctx.level());
    }

    public static void root(TechniqueContext ctx, Entity entity, int ticks, String style) {
        VfxSender.of(VfxType.ROOT).entity(entity).color(ctx.color()).duration(ticks).text(style).send(ctx.level());
    }

    public static void icePrison(TechniqueContext ctx, Entity entity, int ticks) {
        VfxSender.of(VfxType.ICE_PRISON).entity(entity).color(ctx.color()).duration(ticks).send(ctx.level());
    }

    public static void dragonRise(TechniqueContext ctx, Vec3 pos) {
        VfxSender.of(VfxType.DRAGON_RISE).pos(pos).color(ctx.color()).duration(20).send(ctx.level());
    }

    public static void spiral(TechniqueContext ctx, Entity entity, int ticks) {
        VfxSender.of(VfxType.SPIRAL).entity(entity).color(ctx.color()).duration(ticks).send(ctx.level());
    }

    /** Plays an object script on the clients (see ObjectScripts). */
    public static void object(TechniqueContext ctx, String script, Entity entity, Vec3 pos, Vec3 dir, int ticks, float scale) {
        VfxSender sender = VfxSender.of(VfxType.OBJECT);
        if (entity != null) {
            sender.entity(entity);
        }
        sender.pos(pos).dir(dir).color(ctx.color()).duration(ticks).scale(scale).text(script).send(ctx.level());
    }

    public static void sound(TechniqueContext ctx, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        ctx.level().playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void sound(TechniqueContext ctx, SoundEvent sound, float volume, float pitch) {
        sound(ctx, ctx.player().position(), sound, volume, pitch);
    }
}
