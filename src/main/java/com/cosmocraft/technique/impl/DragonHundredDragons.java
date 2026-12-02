package com.cosmocraft.technique.impl;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Dragon T5 — Cem Dragões (Rozan Hyaku Ryū Ha): waves of green dragons in front, chain explosions. */
public class DragonHundredDragons extends Technique {
    private static final int WAVES = 5;
    private static final int PER_WAVE = 7;

    public DragonHundredDragons() {
        super("dragon_hundred_dragons", 16, true);
    }

    @Override
    public void execute(TechniqueContext ctx) {
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.DRAGON_ROAR.get(), 1.4f, 0.9f);
        Fx.sound(ctx, net.minecraft.sounds.SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.9f, 0.8f); // the waterfall of Rozan rushing
        ServerScheduler.repeat(0, 4, WAVES, wave -> {
            var player = ctx.player();
            if (!player.isAlive()) {
                return;
            }
            Vec3 look = ctx.look();
            for (int i = 0; i < PER_WAVE; i++) {
                final boolean bigBurst = (i + wave) % 2 == 0;
                double yaw = Math.toRadians(-30 + 60.0 * i / (PER_WAVE - 1) + (player.getRandom().nextDouble() - 0.5) * 8);
                double pitch = Math.toRadians((player.getRandom().nextDouble() - 0.5) * 14);
                Vec3 dir = look.yRot((float) yaw).xRot((float) pitch).normalize();
                CosmoProjectile p = CosmoProjectile.create(ctx.level(), player, ctx.handPos(), dir.scale(1.5), CosmoProjectile.DRAGON,
                        ctx.color(), 0.9f, 22, new CosmoProjectile.Behavior() {
                            @Override
                            public boolean onHitEntity(CosmoProjectile projectile, LivingEntity target) {
                                Combat.hit(ctx, target, ctx.damage(), player.position(), 0.9, 0.5, 2.2f);
                                return true; // dragons pierce
                            }

                            @Override
                            public void onEnd(CosmoProjectile projectile, Vec3 pos) {
                                // half of the dragons burst, and smaller: dozens of full explosions at once only turned the screen white
                                if (bigBurst) {
                                    Fx.explosion(ctx, pos, 1.1f);
                                }
                                for (LivingEntity target : Combat.inRadius(ctx, pos, 2.0)) {
                                    Combat.hit(ctx, target, ctx.damage(0.4), pos, 0.6, 0.3, 1.2f);
                                }
                            }
                        });
                ctx.level().addFreshEntity(p);
            }
            Fx.sound(ctx, com.cosmocraft.core.ModSounds.COSMO_BURST.get(), 0.7f, 1.2f + wave * 0.05f);
        });
    }
}
