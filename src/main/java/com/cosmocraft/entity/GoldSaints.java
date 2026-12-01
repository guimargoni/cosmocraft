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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.cosmocraft.entity.CosmoProjectile;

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
        protected boolean helmet() {
            return false;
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
        protected boolean helmet() {
            return false;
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

    // ============================== CANCER ==============================

    /**
     * Death Mask of Cancer: throws will-o'-wisps and, every few seconds, points at a spot (a shrinking ring of the
     * underworld marks it). Whoever is still inside when it closes has the soul torn out and falls on the hill of
     * Yomotsu, beside the temple, and must climb back. Each soul he sends there heals him a little.
     */
    public static class DeathMask extends GoldSaintBoss {
        public static final int SOUL = 0x5BE0B0;
        private int waves = 120, wisps = 50, charging = 0;
        private Vec3 waveAt;
        /** Where the souls land on the hill of Yomotsu (set by the House; null = no Yomotsu, plain damage). */
        public net.minecraft.core.BlockPos yomotsu;

        public DeathMask(EntityType<? extends Monster> type, Level level) {
            super(type, level, "cancer", "entity.cosmocraft.gold_cancer");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            wisps--;
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (charging % 4 == 0) {
                    float r = 1.2f + 3.0f * charging / 40f;
                    VfxSender.of(VfxType.SHOCKWAVE).pos(waveAt).color(SOUL).scale(r).send(level);
                }
                if (charging == 0) {
                    underworldWaves(level);
                }
                return;
            }
            if (target == null) {
                return;
            }
            if (--waves <= 0) {
                waves = 190 + random.nextInt(60);
                waveAt = target.position();
                charging = 40;
                VfxSender.of(VfxType.CHARGE).entity(this).color(SOUL).duration(40).scale(1.4f).text("cancer").send(level);
                VfxSender.of(VfxType.LINGER).pos(waveAt).color(SOUL).scale(4.2f).duration(40).text("phantom").send(level);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 2f, 0.5f);
                tell(this, "message.cosmocraft.deathmask_waves", ChatFormatting.DARK_AQUA);
            } else if (wisps <= 0 && hasLineOfSight(target)) {
                wisps = 70 + random.nextInt(30);
                MobCombat.object(this, "cancer_soul_fire", SOUL, 20);
                for (int i = 0; i < 5; i++) {
                    MobCombat.shoot(this, target, CosmoProjectile.FIRE_BIRD, SOUL, 0.5f, 0.9, 2.4f, 0.35);
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.4f, 0.8f);
            }
        }

        private void underworldWaves(ServerLevel level) {
            swing(InteractionHand.MAIN_HAND);
            MobCombat.object(this, "cancer_underworld_waves", SOUL, 20);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.EXPLOSION_COSMIC.get(), SoundSource.HOSTILE, 1.5f, 0.6f);
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(waveAt, waveAt).inflate(3.6, 3, 3.6))) {
                if (!MobCombat.canHit(this, p) || p.position().subtract(waveAt).horizontalDistance() > 3.6) {
                    continue;
                }
                VfxSender.of(VfxType.OBJECT).entity(p).pos(p.position()).color(SOUL).duration(30).text("soul_torn").send(level);
                if (yomotsu != null && p instanceof ServerPlayer sp) {
                    MobCombat.hit(this, p, 4, waveAt, 0, 0.5f, SOUL);
                    com.cosmocraft.world.dungeon.DungeonManager.sendTo(sp, yomotsu, level);
                    sp.sendSystemMessage(Component.translatable("message.cosmocraft.deathmask_yomotsu").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
                    VfxSender.of(VfxType.ULTIMATE_TITLE).entity(sp).color(SOUL).duration(50).text("message.cosmocraft.yomotsu_title").sendTo(sp);
                    heal(getMaxHealth() * 0.04f);
                } else {
                    MobCombat.hit(this, p, 12, waveAt, 1.5, 2.4f, SOUL);
                }
            }
        }
    }

    // ============================== LEO ==============================

    /**
     * Aiolia of Leo, under the Demon Emperor Fist of the Grand Master: the Lightning Plasma is announced by a fan of
     * red lines; stand between them. At half health the evil mark awakens: Aiolia feels nothing and three dark
     * crystals of the Demon Fist appear. Break them all to free him; free, he is stunned and wide open.
     */
    public static class Aiolia extends GoldSaintBoss {
        private static final int CONTROL = 0x9A3CFF;
        private static final int LINES = 7;
        private static final double SPREAD = 13, RANGE = 13;
        private int plasma = 70, bolt = 40, charging = 0, stunned = 0;
        private Vec3 fanDir;
        /** 0 = himself, 1 = controlled (crystals up), 2 = freed. */
        public int control = 0;
        /** Set when the crystals must appear (the House spawns them). */
        public boolean wantsCrystals = false;

        public Aiolia(EntityType<? extends Monster> type, Level level) {
            super(type, level, "leo", "entity.cosmocraft.gold_leo");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            if (control == 1 && tickCount % 30 == 0) {
                VfxSender.of(VfxType.AURA).entity(this).color(CONTROL).duration(32).scale(1.3f).send(level);
            }
            if (stunned > 0) {
                stunned--;
                getNavigation().stop();
                return;
            }
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (charging % 5 == 0) {
                    for (int l = 0; l < LINES; l++) {
                        Vec3 d = lineDir(l);
                        for (int k = 2; k <= RANGE; k += 3) {
                            VfxSender.of(VfxType.SHOCKWAVE).pos(position().add(d.scale(k))).color(0xFF5050).scale(0.7f).send(level);
                        }
                    }
                }
                if (charging == 0) {
                    lightningPlasma(level);
                }
                return;
            }
            if (target == null) {
                return;
            }
            Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
            if (--plasma <= 0 && to.length() < RANGE) {
                plasma = (control == 1 ? 90 : 150) + random.nextInt(40);
                fanDir = to.normalize();
                charging = control == 1 ? 18 : 26;
                VfxSender.of(VfxType.CHARGE).entity(this).color(GOLD).duration(charging).scale(1.4f).text("leo").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.5f, 1.3f);
                tell(this, "message.cosmocraft.aiolia_plasma", ChatFormatting.RED);
            } else if (--bolt <= 0 && hasLineOfSight(target)) {
                bolt = 60 + random.nextInt(30);
                MobCombat.object(this, "leo_lightning_bolt", GOLD, 12);
                MobCombat.shoot(this, target, CosmoProjectile.LIGHTNING, GOLD, 0.8f, 2.2, 3.5f, 0.05);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1f, 1.6f);
            }
        }

        private Vec3 lineDir(int l) {
            double a = Math.toRadians((l - (LINES - 1) / 2.0) * SPREAD);
            return new Vec3(fanDir.x * Math.cos(a) - fanDir.z * Math.sin(a), 0, fanDir.x * Math.sin(a) + fanDir.z * Math.cos(a));
        }

        private void lightningPlasma(ServerLevel level) {
            swing(InteractionHand.MAIN_HAND);
            MobCombat.object(this, "leo_lightning_plasma", GOLD, 14);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.2f, 1.6f);
            for (int l = 0; l < LINES; l++) {
                VfxSender.of(VfxType.BEAM).pos(getEyePosition().add(0, -0.4, 0)).dir(lineDir(l).scale(RANGE)).color(GOLD).scale(0.5f).duration(6).text("horn").send(level);
            }
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(RANGE))) {
                Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
                if (to.length() > RANGE || !MobCombat.canHit(this, p)) {
                    continue;
                }
                for (int l = 0; l < LINES; l++) {
                    Vec3 d = lineDir(l);
                    double along = to.dot(d);
                    double off = to.subtract(d.scale(along)).length();
                    if (along > 0 && off < 0.9) {
                        MobCombat.hit(this, p, 10, position(), 1.2, 2.2f, GOLD);
                        break;
                    }
                }
            }
        }

        /** The House: all crystals of the Demon Fist are broken. */
        public void free() {
            control = 2;
            stunned = 100;
            if (level() instanceof ServerLevel level) {
                VfxSender.of(VfxType.EXPLOSION).pos(getEyePosition()).color(CONTROL).scale(2f).send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.SHATTER.get(), SoundSource.HOSTILE, 2f, 0.6f);
                tell(this, "message.cosmocraft.aiolia_freed", ChatFormatting.GOLD);
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (level().isClientSide) {
                return super.hurt(source, amount);
            }
            if (control == 1) {
                if (tickCount % 20 == 0) {
                    tell(this, "message.cosmocraft.aiolia_controlled_hint", ChatFormatting.LIGHT_PURPLE);
                }
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.6f, 0.7f);
                return false;
            }
            if (control == 0 && getHealth() - amount < getMaxHealth() * 0.5f) {
                // the evil mark awakens
                boolean hit = super.hurt(source, Math.max(0, getHealth() - getMaxHealth() * 0.5f));
                setHealth(Math.max(getHealth(), getMaxHealth() * 0.5f));
                control = 1;
                wantsCrystals = true;
                tell(this, "message.cosmocraft.aiolia_controlled", ChatFormatting.DARK_PURPLE);
                if (level() instanceof ServerLevel level) {
                    VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(CONTROL).duration(40).send(level);
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 1.5f, 0.6f);
                }
                return hit;
            }
            return super.hurt(source, stunned > 0 ? amount * 1.5f : amount);
        }
    }

    // ============================== VIRGO ==============================

    /**
     * Shaka of Virgo, the man closest to God, eyes always closed. At 75%, 50% and 25% health he takes one sense:
     * first the hearing (no sound), then the sight (blind, only his glow shows), then the touch (no HUD) together
     * with the Treasure of Heaven. The Demon Subjugation blasts the front; the Kahn makes him almost untouchable
     * for a few seconds (a golden sphere: wait for it to fall).
     */
    public static class Shaka extends GoldSaintBoss {
        private static final int LIGHT = 0xFFF4C0;
        private int phase = 0, blast = 70, khanCooldown = 160, khan = 0, treasure = 0;

        public Shaka(EntityType<? extends Monster> type, Level level) {
            super(type, level, "virgo", "entity.cosmocraft.gold_virgo");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            float frac = getHealth() / getMaxHealth();
            int want = frac < 0.25f ? 3 : frac < 0.5f ? 2 : frac < 0.75f ? 1 : 0;
            if (want > phase) {
                // one sense after the other, even after a huge hit
                phase++;
                takeSense(level, phase);
            }
            if (khan > 0) {
                khan--;
            }
            if (treasure > 0) {
                treasure--;
                getNavigation().stop();
                if (treasure == 0) {
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.EXPLOSION_COSMIC.get(), SoundSource.HOSTILE, 1.8f, 0.9f);
                    VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(LIGHT).scale(5).send(level);
                    for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(11))) {
                        if (MobCombat.canHit(this, p)) {
                            MobCombat.hit(this, p, 9, position(), 1.6, 3f, LIGHT);
                        }
                    }
                }
                return;
            }
            if (target == null) {
                return;
            }
            if (--khanCooldown <= 0) {
                khanCooldown = 280 + random.nextInt(60);
                khan = 70;
                MobCombat.object(this, "virgo_khan", LIGHT, 70);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.COSMO_BURST.get(), SoundSource.HOSTILE, 1.4f, 1.2f);
                tell(this, "message.cosmocraft.shaka_khan", ChatFormatting.YELLOW);
            } else if (--blast <= 0 && distanceTo(target) < 10 && hasLineOfSight(target)) {
                blast = 80 + random.nextInt(30);
                swing(InteractionHand.MAIN_HAND);
                MobCombat.object(this, "virgo_demon_subjugation", LIGHT, 14);
                VfxSender.of(VfxType.BEAM).pos(getEyePosition().add(0, -0.4, 0)).dir(getLookAngle().multiply(1, 0, 1).normalize().scale(10)).color(LIGHT)
                        .scale(1.6f).duration(8).text("horn").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.BEAM_BIG.get(), SoundSource.HOSTILE, 1.2f, 1.4f);
                Vec3 look = getLookAngle().multiply(1, 0, 1).normalize();
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(10))) {
                    Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
                    if (to.length() < 10 && to.normalize().dot(look) > 0.8 && MobCombat.canHit(this, p)) {
                        MobCombat.hit(this, p, 10, position(), 2.0, 2.4f, LIGHT);
                    }
                }
            }
        }

        private void takeSense(ServerLevel level, int phase) {
            String key = phase == 1 ? "message.cosmocraft.shaka_hearing" : phase == 2 ? "message.cosmocraft.shaka_sight" : "message.cosmocraft.shaka_touch";
            level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 2f, 1.2f);
            for (ServerPlayer p : bossBar().getPlayers()) {
                p.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(LIGHT).duration(60).text(key + "_title").sendTo(p);
                if (phase == 1) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new com.cosmocraft.network.Payloads.Senses(1, 20 * 20));
                } else if (phase == 2) {
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 15, 0));
                    addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 15, 0));
                } else {
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new com.cosmocraft.network.Payloads.Senses(2, 20 * 20));
                }
            }
            if (phase == 3) {
                treasure = 50;
                VfxSender.of(VfxType.OBJECT).entity(this).pos(position()).dir(getLookAngle()).color(LIGHT).duration(50).scale(11).text("treasure_of_heaven").send(level);
                tell(this, "message.cosmocraft.shaka_treasure", ChatFormatting.RED);
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (!level().isClientSide && khan > 0) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1f, 1.5f);
                return super.hurt(source, amount * 0.15f);
            }
            return super.hurt(source, amount);
        }
    }

    // ============================== SCORPIO ==============================

    /**
     * Milo of Scorpio: the Scarlet Needle (the finger glows red, then a thin red line) leaves a mark on whoever it
     * hits; marks fade slowly. At 15 marks comes Antares, announced two seconds before: a Cosmo Burst (hold G) clears
     * every mark in time. Dashing through the needle avoids it. The Restriction slows the target for a moment.
     */
    public static class Milo extends GoldSaintBoss {
        public static final int RED = 0xFF2030;
        private static final java.util.Map<java.util.UUID, int[]> MARKS = new java.util.HashMap<>();
        private final java.util.Map<java.util.UUID, Integer> antares = new java.util.HashMap<>();
        private int needle = 30, aiming = 0, restriction = 220;

        public Milo(EntityType<? extends Monster> type, Level level) {
            super(type, level, "scorpio", "entity.cosmocraft.gold_scorpio");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        public static int marks(Player player) {
            int[] m = MARKS.get(player.getUUID());
            return m == null ? 0 : m[0];
        }

        /** A Cosmo Burst clears the marks of the Scarlet Needle. */
        public static void clearMarks(ServerPlayer player) {
            int[] m = MARKS.remove(player.getUUID());
            if (m != null && m[0] > 0) {
                player.displayClientMessage(Component.translatable("message.cosmocraft.milo_marks_cleared").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
            }
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            // the marks fade slowly when no needle hits
            for (ServerPlayer p : bossBar().getPlayers()) {
                int[] m = MARKS.get(p.getUUID());
                if (m != null && m[0] > 0 && tickCount - m[1] > 160 && !antares.containsKey(p.getUUID())) {
                    m[0]--;
                    m[1] = tickCount;
                    showMarks(p, m[0]);
                }
            }
            // Antares on whoever reached 15 marks
            var it = antares.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                if (p == null || !p.isAlive() || marks(p) < 15) {
                    it.remove();
                    continue;
                }
                int left = e.getValue() - 1;
                e.setValue(left);
                if (left % 8 == 0) {
                    VfxSender.of(VfxType.SHOCKWAVE).pos(p.position()).color(RED).scale(1.5f).send(level);
                }
                if (left <= 0) {
                    it.remove();
                    MARKS.remove(p.getUUID());
                    swing(InteractionHand.MAIN_HAND);
                    VfxSender.of(VfxType.OBJECT).entity(p).pos(p.position()).color(RED).duration(30).scale(2f).text("antares_hit").send(level);
                    VfxSender.of(VfxType.SHAKE).pos(p.position()).scale(1f).duration(12).send(level);
                    level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.EXPLOSION_COSMIC.get(), SoundSource.HOSTILE, 1.8f, 1.3f);
                    p.invulnerableTime = 0;
                    p.hurt(damageSources().mobAttack(this), p.getMaxHealth() * 0.45f);
                }
            }
            if (target == null) {
                return;
            }
            if (aiming > 0) {
                aiming--;
                getNavigation().stop();
                getLookControl().setLookAt(target, 60, 60);
                if (aiming == 0) {
                    scarletNeedle(level, target);
                }
                return;
            }
            if (--restriction <= 0 && distanceTo(target) < 10 && hasLineOfSight(target)) {
                restriction = 260 + random.nextInt(60);
                VfxSender.of(VfxType.OBJECT).entity(target).pos(target.position()).color(RED).duration(30).text("restriction").send(level);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.2f, 1.6f);
                tell(this, "message.cosmocraft.milo_restriction", ChatFormatting.RED);
            } else if (--needle <= 0 && distanceTo(target) < 18 && hasLineOfSight(target)) {
                needle = 24 + random.nextInt(14);
                aiming = 9;
                VfxSender.of(VfxType.CHARGE).entity(this).color(RED).duration(9).scale(0.6f).text("scorpio").send(level);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.2f, 1.8f);
            }
        }

        private void scarletNeedle(ServerLevel level, LivingEntity target) {
            swing(InteractionHand.MAIN_HAND);
            Vec3 from = getEyePosition().add(0, -0.3, 0);
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0);
            VfxSender.of(VfxType.BEAM).pos(from).dir(to.subtract(from)).color(RED).scale(0.25f).duration(5).text("horn").send(level);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1f, 2f);
            if (MobCombat.hit(this, target, 3.5f, position(), 0.2, 1.0f, RED) && target instanceof ServerPlayer p) {
                int[] m = MARKS.computeIfAbsent(p.getUUID(), k -> new int[2]);
                m[0] = Math.min(15, m[0] + 1);
                m[1] = tickCount;
                VfxSender.of(VfxType.OBJECT).entity(p).pos(p.position()).color(RED).duration(40).text("scarlet_mark").send(level);
                showMarks(p, m[0]);
                if (m[0] >= 15 && !antares.containsKey(p.getUUID())) {
                    antares.put(p.getUUID(), 44);
                    p.sendSystemMessage(Component.translatable("message.cosmocraft.milo_antares").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(RED).duration(44).text("technique.cosmocraft.scorpio_antares").sendTo(p);
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 1.6f, 1.4f);
                }
            }
        }

        private static void showMarks(ServerPlayer p, int marks) {
            p.displayClientMessage(Component.translatable("message.cosmocraft.milo_marks", marks).withStyle(marks >= 10 ? ChatFormatting.RED : ChatFormatting.GOLD), true);
        }
    }

    // ============================== SAGITTARIUS ==============================

    /** The spirit of Aiolos at the end of the House of Sagittarius: it does not fight, it only appears and leaves its message. */
    public static class AiolosSpirit extends GoldSaintBoss {
        public AiolosSpirit(EntityType<? extends Monster> type, Level level) {
            super(type, level, "sagittarius", "entity.cosmocraft.gold_sagittarius");
            setNoAi(true);
            setInvulnerable(true);
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {}

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide && tickCount > 240) {
                discard();
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {}
    }

    // ============================== CAPRICORN ==============================

    /**
     * Shura of Capricorn, the most loyal: Excalibur is announced by a line of red marks across the whole arena and
     * then cuts along it; step off the line. Below half health he cuts two lines in an X. Up close, the Jumping Stone
     * throws the attacker into the air.
     */
    public static class Shura extends GoldSaintBoss {
        private static final int BLADE = 0xE8F4FF;
        private static final double RANGE = 22;
        private int excalibur = 60, charging = 0, stone = 120;
        private Vec3 from;
        private final java.util.List<Vec3> lines = new java.util.ArrayList<>();

        public Shura(EntityType<? extends Monster> type, Level level) {
            super(type, level, "capricorn", "entity.cosmocraft.gold_capricorn");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (charging % 5 == 0) {
                    for (Vec3 d : lines) {
                        for (int k = 2; k <= RANGE; k += 2) {
                            VfxSender.of(VfxType.SHOCKWAVE).pos(from.add(d.scale(k))).color(0xFF5050).scale(0.6f).send(level);
                        }
                    }
                }
                if (charging == 0) {
                    cut(level);
                }
                return;
            }
            if (target == null) {
                return;
            }
            if (--excalibur <= 0) {
                excalibur = 110 + random.nextInt(40);
                from = position();
                lines.clear();
                Vec3 to = target.position().subtract(from).multiply(1, 0, 1).normalize();
                if (getHealth() < getMaxHealth() * 0.5f) {
                    for (int k = -1; k <= 1; k += 2) {
                        double a = Math.toRadians(k * 30);
                        lines.add(new Vec3(to.x * Math.cos(a) - to.z * Math.sin(a), 0, to.x * Math.sin(a) + to.z * Math.cos(a)));
                    }
                } else {
                    lines.add(to);
                }
                charging = 24;
                VfxSender.of(VfxType.CHARGE).entity(this).color(BLADE).duration(24).scale(1.2f).text("capricorn").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.4f, 1.5f);
                tell(this, "message.cosmocraft.shura_excalibur", ChatFormatting.RED);
            } else if (--stone <= 0 && distanceTo(target) < 3.5) {
                stone = 140 + random.nextInt(40);
                swing(InteractionHand.MAIN_HAND);
                MobCombat.hit(this, target, 6, position(), 0.2, 1.8f, BLADE);
                target.setDeltaMovement(target.getDeltaMovement().add(0, 1.3, 0));
                target.hurtMarked = true;
                tell(this, "message.cosmocraft.shura_jumping_stone", ChatFormatting.GOLD);
            }
        }

        private void cut(ServerLevel level) {
            swing(InteractionHand.MAIN_HAND);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2f, 0.5f);
            for (Vec3 d : lines) {
                MobCombat.object(this, "capricorn_excalibur", BLADE, 10);
                VfxSender.of(VfxType.BEAM).pos(from.add(0, 1.2, 0)).dir(d.scale(RANGE)).color(BLADE).scale(0.6f).duration(8).text("horn").send(level);
            }
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(from, from).inflate(RANGE))) {
                Vec3 to = p.position().subtract(from).multiply(1, 0, 1);
                for (Vec3 d : lines) {
                    double along = to.dot(d);
                    if (along > 0 && along < RANGE && to.subtract(d.scale(along)).length() < 1.0 && MobCombat.canHit(this, p)) {
                        MobCombat.hit(this, p, 14, from, 1.0, 2.6f, BLADE);
                        break;
                    }
                }
            }
        }
    }

    // ============================== AQUARIUS ==============================

    /**
     * Camus of Aquarius, the master of ice: the floor of his House freezes whoever stands still (frost builds up
     * every second without moving; at the third, an ice coffin holds the player). The Diamond Dust freezes the front;
     * the Aurora Execution is announced by the jar over his hands: get out of the line.
     */
    public static class Camus extends GoldSaintBoss {
        private static final int ICE = 0x9FE8FF;
        private int dust = 80, aurora = 200, charging = 0;
        private Vec3 auroraDir;
        private final java.util.Map<java.util.UUID, Vec3> lastPos = new java.util.HashMap<>();
        private final java.util.Map<java.util.UUID, Integer> frost = new java.util.HashMap<>();

        public Camus(EntityType<? extends Monster> type, Level level) {
            super(type, level, "aquarius", "entity.cosmocraft.gold_aquarius");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            // the frozen floor: standing still freezes
            if (tickCount % 20 == 0) {
                for (ServerPlayer p : bossBar().getPlayers()) {
                    if (!p.isAlive() || p.isCreative()) {
                        continue;
                    }
                    Vec3 last = lastPos.put(p.getUUID(), p.position());
                    boolean still = last != null && last.distanceTo(p.position()) < 1.0;
                    int f = still ? frost.getOrDefault(p.getUUID(), 0) + 1 : 0;
                    frost.put(p.getUUID(), f);
                    if (f > 0) {
                        p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + 60));
                        p.displayClientMessage(Component.translatable("message.cosmocraft.camus_frost", f).withStyle(ChatFormatting.AQUA), true);
                    }
                    if (f >= 3) {
                        frost.put(p.getUUID(), 0);
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 10));
                        VfxSender.of(VfxType.ICE_PRISON).entity(p).pos(p.position()).color(ICE).duration(50).send(level);
                        p.invulnerableTime = 0;
                        p.hurt(damageSources().freeze(), p.getMaxHealth() * 0.08f);
                        p.sendSystemMessage(Component.translatable("message.cosmocraft.camus_frozen").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.ICE.get(), SoundSource.HOSTILE, 1.5f, 0.6f);
                    }
                }
            }
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (charging % 5 == 0) {
                    for (int k = 2; k <= 18; k += 2) {
                        VfxSender.of(VfxType.SHOCKWAVE).pos(position().add(auroraDir.scale(k))).color(0xFF5050).scale(1.2f).send(level);
                    }
                }
                if (charging == 0) {
                    MobCombat.object(this, "aquarius_aurora_execution", ICE, 20);
                    VfxSender.of(VfxType.BEAM).pos(getEyePosition().add(0, 0.6, 0)).dir(auroraDir.scale(18)).color(ICE).scale(2.4f).duration(14).text("execution").send(level);
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.BEAM_BIG.get(), SoundSource.HOSTILE, 2f, 0.8f);
                    for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(18))) {
                        Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
                        double along = to.dot(auroraDir);
                        if (along > 0 && along < 18 && to.subtract(auroraDir.scale(along)).length() < 2.0 && MobCombat.canHit(this, p)) {
                            MobCombat.hit(this, p, 16, position(), 1.6, 3.0f, ICE);
                            p.setTicksFrozen(p.getTicksRequiredToFreeze() + 80);
                        }
                    }
                }
                return;
            }
            if (target == null) {
                return;
            }
            if (--aurora <= 0) {
                aurora = 240 + random.nextInt(60);
                auroraDir = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                charging = 34;
                VfxSender.of(VfxType.CHARGE).entity(this).color(ICE).duration(34).scale(1.6f).text("aquarius").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 1.5f, 1.2f);
                tell(this, "message.cosmocraft.camus_aurora", ChatFormatting.RED);
            } else if (--dust <= 0 && distanceTo(target) < 10 && hasLineOfSight(target)) {
                dust = 90 + random.nextInt(30);
                MobCombat.object(this, "aquarius_diamond_dust", ICE, 14);
                Vec3 look = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(10))) {
                    Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
                    if (to.length() < 10 && to.normalize().dot(look) > 0.8 && MobCombat.canHit(this, p)) {
                        MobCombat.hit(this, p, 8, position(), 0.8, 1.8f, ICE);
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    }
                }
                level.playSound(null, getX(), getY(), getZ(), ModSounds.ICE.get(), SoundSource.HOSTILE, 1.4f, 1.2f);
            }
        }
    }

    // ============================== PISCES ==============================

    /**
     * Aphrodite of Pisces, the most beautiful: four bushes of bloody roses around the arena protect and heal him
     * (he barely feels hits while one stands); the floor is a garden of poisonous roses. The Royal Demon Roses fly in
     * fans; below a quarter of health, the Bloody Rose sticks in the heart of a player and drinks its life.
     */
    public static class Aphrodite extends GoldSaintBoss {
        public static final int ROSE = 0xD01830;
        private int roses = 50, bloody = 0;
        public boolean wantsCrystals = true;
        public boolean gardenUp = true;

        public Aphrodite(EntityType<? extends Monster> type, Level level) {
            super(type, level, "pisces", "entity.cosmocraft.gold_pisces");
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        /** The House: every rose bush is destroyed. */
        public void breakGarden() {
            gardenUp = false;
            if (level() instanceof ServerLevel level) {
                VfxSender.of(VfxType.EXPLOSION).pos(getEyePosition()).color(ROSE).scale(2f).send(level);
                tell(this, "message.cosmocraft.aphrodite_garden_broken", ChatFormatting.GOLD);
            }
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            if (gardenUp && tickCount % 40 == 0 && getHealth() < getMaxHealth()) {
                heal(getMaxHealth() * 0.01f);
                VfxSender.of(VfxType.AURA).entity(this).color(ROSE).duration(30).send(level);
            }
            // the poison of the roses on the floor
            if (tickCount % 20 == 0) {
                for (ServerPlayer p : bossBar().getPlayers()) {
                    var below = level.getBlockState(p.blockPosition());
                    if (p.isAlive() && !p.isCreative() && (below.is(net.minecraft.world.level.block.Blocks.WITHER_ROSE) || below.is(net.minecraft.world.level.block.Blocks.POPPY))) {
                        p.invulnerableTime = 0;
                        p.hurt(damageSources().magic(), p.getMaxHealth() * 0.02f);
                        p.displayClientMessage(Component.translatable("message.cosmocraft.aphrodite_poison").withStyle(ChatFormatting.DARK_RED), true);
                    }
                }
            }
            if (target == null) {
                return;
            }
            if (--roses <= 0 && hasLineOfSight(target)) {
                roses = 60 + random.nextInt(25);
                MobCombat.object(this, "pisces_royal_demon_rose", ROSE, 16);
                for (int i = 0; i < 4; i++) {
                    MobCombat.shoot(this, target, CosmoProjectile.STAR, ROSE, 0.4f, 1.3, 3.0f, 0.3);
                }
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.HOSTILE, 1.4f, 1.3f);
            }
            if (getHealth() < getMaxHealth() * 0.25f && --bloody <= 0 && hasLineOfSight(target) && target instanceof ServerPlayer p) {
                bloody = 260;
                VfxSender.of(VfxType.OBJECT).entity(p).pos(p.position()).color(0xFFFFFF).duration(80).text("bloody_rose").send(level);
                p.sendSystemMessage(Component.translatable("message.cosmocraft.aphrodite_bloody_rose").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                p.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 2));
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (!level().isClientSide && gardenUp) {
                if (tickCount % 20 == 0) {
                    tell(this, "message.cosmocraft.aphrodite_protected", ChatFormatting.LIGHT_PURPLE);
                }
                return super.hurt(source, amount * 0.2f);
            }
            return super.hurt(source, amount);
        }
    }

    // ============================== THE GRAND MASTER ==============================

    /**
     * The Grand Master, final boss of the 12 Houses. Phase 1, masked in his robe: the Demon Emperor Fist and dark
     * shots. At 60% the mask breaks: he was Saga of Gemini, in the Gemini cloth, with the grey hair of his dark side:
     * Galaxian Explosion (a growing circle) and Another Dimension (a portal that pulls; whoever is swallowed falls
     * back at the entrance of the Hall). At 20% only the light of the shield of Athena can stop him: strike the
     * shield of the statue; the light purifies Saga, who is stunned and wide open.
     */
    public static class GrandMaster extends GoldSaintBoss {
        private static final int DARK = 0x9A3CFF;
        /** 0 = masked, 1 = Saga revealed, 2 = shielded (only Athena), 3 = purified. */
        public int phase = 0;
        public boolean wantsShield = false;
        /** Where the swallowed fall back (set by the House). */
        public net.minecraft.core.BlockPos exile;
        private int fist = 60, shot = 40, galaxian = 140, dimension = 220, charging = 0, portal = 0, stunned = 0;
        private Vec3 blastAt, portalAt;

        public GrandMaster(EntityType<? extends Monster> type, Level level) {
            super(type, level, "gemini", "entity.cosmocraft.grand_master_boss");
            setSkin("pope");
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }

        @Override
        protected boolean helmet() {
            return false;
        }

        private void unmask(ServerLevel level) {
            phase = 1;
            setSkin("gemini_dark");
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var item = switch (slot) {
                    case CHEST -> com.cosmocraft.core.ModRegistries.CLOTH_CHESTPLATE.get();
                    case LEGS -> com.cosmocraft.core.ModRegistries.CLOTH_LEGGINGS.get();
                    default -> com.cosmocraft.core.ModRegistries.CLOTH_BOOTS.get();
                };
                var stack = new net.minecraft.world.item.ItemStack(item);
                stack.set(com.cosmocraft.core.ModRegistries.ARMOR_ID.get(), "gemini");
                setItemSlot(slot, stack);
            }
            bossBar().setName(Component.translatable("entity.cosmocraft.grand_master_saga"));
            bossBar().setColor(net.minecraft.world.BossEvent.BossBarColor.PURPLE);
            VfxSender.of(VfxType.EXPLOSION).pos(getEyePosition()).color(DARK).scale(4).send(level);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(DARK).duration(60).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.SHATTER.get(), SoundSource.HOSTILE, 2f, 0.6f);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 2f, 0.5f);
            for (ServerPlayer p : bossBar().getPlayers()) {
                p.sendSystemMessage(Component.translatable("message.cosmocraft.grand_master_unmasked").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(DARK).duration(80).text("entity.cosmocraft.grand_master_saga").sendTo(p);
            }
        }

        /** The House: the shield of Athena was struck, its light purifies Saga. */
        public void purify() {
            phase = 3;
            stunned = 120;
            setSkin("gemini");
            if (level() instanceof ServerLevel level) {
                VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(0xFFF6D0).duration(80).send(level);
                VfxSender.of(VfxType.EXPLOSION).pos(getEyePosition()).color(0xFFF6D0).scale(3).send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.GOLD_FANFARE.get(), SoundSource.HOSTILE, 2f, 1.2f);
                for (ServerPlayer p : bossBar().getPlayers()) {
                    p.sendSystemMessage(Component.translatable("message.cosmocraft.grand_master_purified").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    VfxSender.of(VfxType.ULTIMATE_TITLE).entity(p).color(GOLD).duration(70).text("message.cosmocraft.athena_light_title").sendTo(p);
                }
            }
            bossBar().setName(Component.translatable("entity.cosmocraft.gold_gemini_true"));
            bossBar().setColor(net.minecraft.world.BossEvent.BossBarColor.YELLOW);
        }

        @Override
        protected void fight(ServerLevel level, LivingEntity target) {
            if (phase == 2 && tickCount % 30 == 0) {
                VfxSender.of(VfxType.AURA).entity(this).color(DARK).duration(32).scale(1.6f).send(level);
            }
            if (stunned > 0) {
                stunned--;
                getNavigation().stop();
                return;
            }
            // Another Dimension: the portal pulls, whoever is swallowed falls back at the entrance
            if (portal > 0) {
                portal--;
                if (portal % 5 == 0) {
                    VfxSender.of(VfxType.SHOCKWAVE).pos(portalAt).color(DARK).scale(1.5f + portal / 12f).send(level);
                }
                for (Player p : level.getEntitiesOfClass(Player.class, new AABB(portalAt, portalAt).inflate(7))) {
                    Vec3 pull = portalAt.subtract(p.position()).multiply(1, 0, 1);
                    if (pull.length() > 0.3 && MobCombat.canHit(this, p)) {
                        p.setDeltaMovement(p.getDeltaMovement().add(pull.normalize().scale(0.07)));
                        p.hurtMarked = true;
                    }
                }
                if (portal == 0) {
                    for (Player p : level.getEntitiesOfClass(Player.class, new AABB(portalAt, portalAt).inflate(2))) {
                        if (p instanceof ServerPlayer sp && MobCombat.canHit(this, p) && p.position().distanceTo(portalAt) < 2 && exile != null) {
                            VfxSender.of(VfxType.OBJECT).entity(sp).pos(sp.position()).color(DARK).duration(26).text("dimension_portal").send(level);
                            com.cosmocraft.world.dungeon.DungeonManager.sendTo(sp, exile, level);
                            sp.invulnerableTime = 0;
                            sp.hurt(damageSources().magic(), sp.getMaxHealth() * 0.15f);
                            sp.sendSystemMessage(Component.translatable("message.cosmocraft.grand_master_dimension_hit").withStyle(ChatFormatting.DARK_PURPLE));
                        }
                    }
                }
            }
            if (charging > 0) {
                charging--;
                getNavigation().stop();
                if (charging % 5 == 0) {
                    VfxSender.of(VfxType.SHOCKWAVE).pos(blastAt).color(0xFF6060).scale(5f).send(level);
                }
                if (charging == 0) {
                    MobCombat.object(this, "gemini_galaxian_explosion", DARK, 30);
                    VfxSender.of(VfxType.EXPLOSION).pos(blastAt.add(0, 1, 0)).color(DARK).scale(5).send(level);
                    level.playSound(null, blastAt.x, blastAt.y, blastAt.z, ModSounds.EXPLOSION_COSMIC.get(), SoundSource.HOSTILE, 2f, 0.6f);
                    for (Player p : level.getEntitiesOfClass(Player.class, new AABB(blastAt, blastAt).inflate(5, 3, 5))) {
                        if (MobCombat.canHit(this, p) && p.position().subtract(blastAt).horizontalDistance() < 5) {
                            MobCombat.hit(this, p, 16, blastAt, 1.8, 3f, DARK);
                        }
                    }
                }
                return;
            }
            if (target == null || phase == 2) {
                return;
            }
            if (phase >= 1 && --galaxian <= 0) {
                galaxian = 200 + random.nextInt(60);
                blastAt = target.position();
                charging = 35;
                VfxSender.of(VfxType.CHARGE).entity(this).color(DARK).duration(35).scale(1.8f).text("gemini").send(level);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE_ULTIMATE.get(), SoundSource.HOSTILE, 1.5f, 0.8f);
                tell(this, "message.cosmocraft.saga_galaxian", ChatFormatting.RED);
            } else if (phase >= 1 && --dimension <= 0) {
                dimension = 260 + random.nextInt(60);
                portalAt = target.position();
                portal = 50;
                VfxSender.of(VfxType.OBJECT).pos(portalAt.add(0, 1, 0)).dir(new Vec3(0, 1, 0)).color(DARK).duration(50).text("dimension_portal").send(level);
                level.playSound(null, portalAt.x, portalAt.y, portalAt.z, ModSounds.TELEPORT.get(), SoundSource.HOSTILE, 2f, 0.5f);
                tell(this, "message.cosmocraft.grand_master_dimension", ChatFormatting.DARK_PURPLE);
            } else if (--fist <= 0 && distanceTo(target) < 10 && hasLineOfSight(target)) {
                fist = 160 + random.nextInt(60);
                MobCombat.object(this, "gemini_demon_emperor_fist", DARK, 20);
                MobCombat.hit(this, target, 5, position(), 0, 1.2f, DARK);
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
            } else if (--shot <= 0 && hasLineOfSight(target)) {
                shot = 50 + random.nextInt(20);
                MobCombat.shoot(this, target, CosmoProjectile.GALAXY, DARK, 0.7f, 1.2, 4f, 0.1);
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (level().isClientSide) {
                return super.hurt(source, amount);
            }
            ServerLevel level = (ServerLevel) level();
            if (phase == 2) {
                if (tickCount % 20 == 0) {
                    tell(this, "message.cosmocraft.grand_master_shield_hint", ChatFormatting.GOLD);
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.6f, 0.6f);
                return false;
            }
            float after = getHealth() - amount / toughness;
            if (phase == 0 && after < getMaxHealth() * 0.6f) {
                unmask(level);
            }
            if (phase <= 1 && after < getMaxHealth() * 0.2f) {
                boolean hit = super.hurt(source, Math.max(0, (getHealth() - getMaxHealth() * 0.2f)) * toughness);
                setHealth(Math.max(getHealth(), getMaxHealth() * 0.2f));
                if (phase == 0) {
                    unmask(level);
                }
                phase = 2;
                wantsShield = true;
                for (ServerPlayer p : bossBar().getPlayers()) {
                    p.sendSystemMessage(Component.translatable("message.cosmocraft.grand_master_shielded").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                }
                return hit;
            }
            return super.hurt(source, phase == 3 ? amount * 2 : amount);
        }
    }
}
