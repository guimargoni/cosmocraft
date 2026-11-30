package com.cosmocraft.entity;

import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Gold Saints of the first three Houses, each with its own mechanic (DESIGN: "Chefes com mecânicas"). */
public final class GoldSaints {
    private GoldSaints() {}

    private static void tell(GoldSaintBoss boss, String key, ChatFormatting color) {
        for (ServerPlayer p : boss.bossBar().getPlayers()) {
            p.displayClientMessage(Component.translatable(key).withStyle(color, ChatFormatting.BOLD), true);
        }
    }

    // ============================== ARIES ==============================

    /**
     * Mu of Aries: blinks around the arena, throws the Stardust Revolution and raises the Crystal Wall in front of
     * him: while it stands, hits from the front are reflected back to the attacker. Go around him.
     */
    public static class Mu extends GoldSaintBoss {
        private static final int COLOR = 0xE6D2FF;
        private int blink = 120, stardust = 60, wall = 200, wallLeft = 0;

        public Mu(EntityType<? extends Monster> type, Level level) {
            super(type, level, "aries", "entity.cosmocraft.gold_aries");
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            blink--;
            stardust--;
            wall--;
            if (wallLeft > 0 && --wallLeft % 10 == 0) {
                VfxSender.of(VfxType.AURA).entity(this).color(COLOR).duration(12).text("crystal").send(level);
            }
            if (target == null) {
                return;
            }
            if (wall <= 0) {
                wall = 240;
                wallLeft = 90;
                getNavigation().stop();
                VfxSender.of(VfxType.OBJECT).entity(this).pos(getEyePosition()).dir(getLookAngle()).color(COLOR).duration(90).text("aries_crystal_wall").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.ICE.get(), SoundSource.HOSTILE, 1.5f, 1.4f);
                tell(this, "message.cosmocraft.mu_wall", ChatFormatting.LIGHT_PURPLE);
            } else if (blink <= 0) {
                blink = 160 + random.nextInt(60);
                Vec3 around = target.position().add(new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5).normalize().scale(5));
                VfxSender.of(VfxType.TELEPORT).pos(position().add(0, 1, 0)).color(COLOR).send(level);
                teleportTo(around.x, target.getY(), around.z);
                VfxSender.of(VfxType.TELEPORT).pos(position().add(0, 1, 0)).color(COLOR).send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.TELEPORT.get(), SoundSource.HOSTILE, 1f, 1.2f);
            } else if (stardust <= 0 && hasLineOfSight(target)) {
                stardust = 80 + random.nextInt(30);
                MobCombat.object(this, "aries_stardust_revolution", GOLD, 30);
                for (int i = 0; i < 8; i++) {
                    MobCombat.shoot(this, target, CosmoProjectile.STAR, GOLD, 0.45f, 1.5, 2.2f, 0.3);
                }
                level.playSound(null, getX(), getY(), getZ(), ModSounds.STAR_TWINKLE.get(), SoundSource.HOSTILE, 1.4f, 1f);
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (wallLeft > 0 && fromFront(source) && !level().isClientSide) {
                // the Crystal Wall sends it back
                if (source.getEntity() instanceof LivingEntity attacker && attacker != this) {
                    attacker.hurt(damageSources().magic(), amount * 0.3f);
                }
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.2f, 1.2f);
                return false;
            }
            return super.hurt(source, amount);
        }
    }

    // ============================== TAURUS ==============================

    /**
     * Aldebaran of Taurus: arms crossed, he barely feels hits from the front. The Great Horn is announced (golden
     * fan on the ground) and blasts forward; right after it he is open for a moment. Three openings break the horn
     * of his helmet and the guard is gone.
     */
    public static class Aldebaran extends GoldSaintBoss {
        private int horn = 80, charging = 0, open = 0, openings = 0;
        private boolean hornBroken = false;

        public Aldebaran(EntityType<? extends Monster> type, Level level) {
            super(type, level, "taurus", "entity.cosmocraft.gold_taurus");
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            if (open > 0) {
                open--;
                getNavigation().stop();
                return;
            }
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (target != null) {
                    getLookControl().setLookAt(target, 30, 30);
                }
                if (charging % 6 == 0) {
                    VfxSender.of(VfxType.SHOCKWAVE).pos(position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(3))).color(0xFF6060).scale(3).send(level);
                }
                if (charging == 0) {
                    greatHorn(level);
                }
                return;
            }
            if (--horn <= 0 && target != null && distanceTo(target) < 12) {
                horn = 130 + random.nextInt(40);
                charging = 26;
                VfxSender.of(VfxType.CHARGE).entity(this).color(GOLD).duration(26).scale(1.5f).text("taurus").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.5f, 0.6f);
                tell(this, "message.cosmocraft.aldebaran_horn", ChatFormatting.RED);
            }
        }

        private void greatHorn(ServerLevel level) {
            Vec3 dir = getLookAngle().multiply(1, 0, 1).normalize();
            swing(InteractionHand.MAIN_HAND);
            MobCombat.object(this, "taurus_great_horn", GOLD, 20);
            VfxSender.of(VfxType.SHAKE).pos(position()).scale(0.9f).duration(10).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.IMPACT_HEAVY.get(), SoundSource.HOSTILE, 2f, 0.6f);
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(position(), position()).inflate(10))) {
                Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
                if (to.length() < 10 && to.normalize().dot(dir) > 0.6 && MobCombat.canHit(this, p)) {
                    MobCombat.hit(this, p, 11, position(), 2.2, 2.4f, GOLD);
                }
            }
            open = 60;
            tell(this, "message.cosmocraft.aldebaran_open", ChatFormatting.GOLD);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (level().isClientSide) {
                return super.hurt(source, amount);
            }
            if (open > 0) {
                boolean hit = super.hurt(source, amount * 1.5f);
                if (hit && !hornBroken && open == 59) {
                    // counted once per opening
                }
                return hit;
            }
            if (!hornBroken && fromFront(source)) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.5f, 1.6f);
                return super.hurt(source, amount * 0.3f);
            }
            return super.hurt(source, amount);
        }

        @Override
        protected void customServerAiStep() {
            int before = open;
            super.customServerAiStep();
            if (before == 1 && open == 0 && !hornBroken && ++openings >= 3) {
                hornBroken = true;
                ServerLevel level = (ServerLevel) level();
                VfxSender.of(VfxType.EXPLOSION).pos(getEyePosition()).color(GOLD).scale(1.5f).send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.SHATTER.get(), SoundSource.HOSTILE, 2f, 0.7f);
                tell(this, "message.cosmocraft.aldebaran_broken", ChatFormatting.GOLD);
            }
        }
    }

    // ============================== GEMINI ==============================

    /**
     * Saga of Gemini, two bodies (the good Saga and the dark Saga). When one falls, the other must fall within a few
     * seconds, or the first rises again with full health. The Galaxian Explosion is announced by a growing galaxy;
     * the Demon Emperor Fist confuses the mind.
     */
    public static class Saga extends GoldSaintBoss {
        private int galaxian = 160, fist = 100, charging = 0;
        private Vec3 blastAt;
        /** 0 = good Saga (gold), 1 = dark Saga. */
        public int side;

        public Saga(EntityType<? extends Monster> type, Level level) {
            super(type, level, "gemini", "entity.cosmocraft.gold_gemini");
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            fist--;
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (charging % 5 == 0) {
                    VfxSender.of(VfxType.SHOCKWAVE).pos(blastAt).color(0xFF6060).scale(4.5f).send(level);
                }
                if (charging == 0) {
                    MobCombat.object(this, "gemini_galaxian_explosion", side == 0 ? GOLD : 0x9A3CFF, 30);
                    VfxSender.of(VfxType.EXPLOSION).pos(blastAt.add(0, 1, 0)).color(side == 0 ? GOLD : 0x9A3CFF).scale(4).send(level);
                    level.playSound(null, blastAt.x, blastAt.y, blastAt.z, ModSounds.EXPLOSION_COSMIC.get(), SoundSource.HOSTILE, 2f, 0.7f);
                    for (Player p : level.getEntitiesOfClass(Player.class, new AABB(blastAt, blastAt).inflate(4.5, 3, 4.5))) {
                        if (MobCombat.canHit(this, p)) {
                            MobCombat.hit(this, p, 12, blastAt, 1.6, 2.6f, GOLD);
                        }
                    }
                }
                return;
            }
            if (target == null) {
                return;
            }
            if (--galaxian <= 0) {
                galaxian = 220 + random.nextInt(60);
                blastAt = target.position();
                charging = 35;
                VfxSender.of(VfxType.CHARGE).entity(this).color(GOLD).duration(35).scale(1.6f).text("gemini").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 1.5f, 0.8f);
                tell(this, "message.cosmocraft.saga_galaxian", ChatFormatting.RED);
            } else if (fist <= 0 && distanceTo(target) < 10 && hasLineOfSight(target)) {
                fist = 180 + random.nextInt(60);
                MobCombat.object(this, "gemini_demon_emperor_fist", 0x9A3CFF, 20);
                MobCombat.hit(this, target, 4, position(), 0, 1.2f, 0x9A3CFF);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            }
        }
    }
}
