package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.world.dungeon.DungeonManager;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Leader of the Black Knights, boss of the Death Queen Island. Three phases by health:
 * 1) Black Meteor and Shadow Rush; 2) Dark Phoenix Bird and calls Black Knights; 3) enraged: everything faster
 * and the Black Phoenix Flames, a slam with a shockwave. Shows a boss bar to the players of the run.
 */
public class BlackLeader extends Monster {
    public static final int COLOR = 0x9A3CFF;
    private static final double BASE_HEALTH = 260;
    private static final double BASE_MELEE = 5;

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.translatable("entity.cosmocraft.black_leader"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private int meteorCooldown = 60, rushCooldown = 120, birdCooldown = 80, summonCooldown = 0, slamCooldown = 100;
    private int casting = 0, castType = 0, castLength = 0;
    private int phase = 1;
    /** Set by the dungeon from its mode. */
    public float damageScale = 1f;
    public float destinyChance = 0.25f;
    /** The leader at the camp of Act 1 (outside the dungeon): no dungeon core. */
    public boolean campaign = false;

    public BlackLeader(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var item = switch (slot) {
                case HEAD -> ModRegistries.CLOTH_HELMET.get();
                case CHEST -> ModRegistries.CLOTH_CHESTPLATE.get();
                case LEGS -> ModRegistries.CLOTH_LEGGINGS.get();
                default -> ModRegistries.CLOTH_BOOTS.get();
            };
            ItemStack stack = new ItemStack(item);
            stack.set(ModRegistries.ARMOR_ID.get(), BlackKnight.CLOTH);
            setItemSlot(slot, stack);
            setDropChance(slot, 0);
        }
        xpReward = 200;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, BASE_MELEE)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85);
    }

    public ServerBossEvent bossBar() {
        return bossBar;
    }

    /** Damage of the techniques and of the punches, from the mode of the dungeon. */
    public void setDamageScale(float scale) {
        damageScale = scale;
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BASE_MELEE * scale);
    }

    /** Multiplies the current max health (mode of the dungeon). */
    public void scaleHealth(double multiplier) {
        double health = getAttribute(Attributes.MAX_HEALTH).getBaseValue() * multiplier;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth((float) health);
    }

    /** More health for bigger groups. */
    public void scaleForPlayers(int players) {
        double health = com.cosmocraft.core.CosmoConfig.DUNGEON_BOSS_HEALTH.get()
                * (1 + com.cosmocraft.core.CosmoConfig.DUNGEON_BOSS_HEALTH_PER_PLAYER.get() * Math.max(0, players - 1));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth((float) health);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        updatePhase();
        meteorCooldown--;
        rushCooldown--;
        birdCooldown--;
        summonCooldown--;
        slamCooldown--;
        LivingEntity target = getTarget();
        if (casting > 0) {
            casting--;
            if (target != null && target.isAlive()) {
                getLookControl().setLookAt(target, 60, 60);
                runTechnique(target, castLength - casting);
            }
            return;
        }
        if (target == null || !target.isAlive()) {
            return;
        }
        double distance = distanceTo(target);
        float speed = phase == 3 ? 0.6f : 1f;
        if (phase >= 2 && summonCooldown <= 0) {
            start(4, 20);
            summonCooldown = (int) (500 * speed);
        } else if (phase == 3 && slamCooldown <= 0 && distance < 7) {
            start(5, 24);
            slamCooldown = 160;
        } else if (phase >= 2 && birdCooldown <= 0 && distance < 20 && hasLineOfSight(target)) {
            start(3, 28);
            birdCooldown = (int) (220 * speed);
        } else if (meteorCooldown <= 0 && distance < 16 && hasLineOfSight(target)) {
            start(1, 30);
            meteorCooldown = (int) (130 * speed);
        } else if (rushCooldown <= 0 && distance > 4 && distance < 14) {
            start(2, 18);
            rushCooldown = (int) (150 * speed);
        }
    }

    private void updatePhase() {
        float ratio = getHealth() / getMaxHealth();
        int next = ratio > 0.66f ? 1 : ratio > 0.33f ? 2 : 3;
        if (next > phase) {
            phase = next;
            ServerLevel level = (ServerLevel) level();
            VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(COLOR).scale(3).send(level);
            VfxSender.of(VfxType.AURA).entity(this).color(COLOR).duration(phase == 3 ? 2400 : 60).scale(1.4f).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.ULTIMATE_STING.get(), SoundSource.HOSTILE, 1.8f, 0.6f);
            for (ServerPlayer p : bossBar.getPlayers()) {
                p.displayClientMessage(Component.translatable("message.cosmocraft.black_leader_phase_" + phase).withStyle(net.minecraft.ChatFormatting.DARK_PURPLE), true);
            }
            if (phase == 3) {
                getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
                bossBar.setColor(BossEvent.BossBarColor.RED);
                bossBar.setDarkenScreen(true);
            }
        }
    }

    private void start(int type, int ticks) {
        castType = type;
        castLength = ticks;
        casting = ticks;
        getNavigation().stop();
        ServerLevel level = (ServerLevel) level();
        VfxSender.of(VfxType.CHARGE).entity(this).color(COLOR).duration(12).scale(1.4f).text(type == 3 ? "phoenix" : "pegasus").send(level);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.4f, 0.6f);
    }

    /** {@code elapsed} counts from 1; the first 12 ticks are the preparation. */
    private void runTechnique(LivingEntity target, int elapsed) {
        if (elapsed < 12) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        switch (castType) {
            case 1 -> {
                // Black Meteor: a storm of dark fists
                if (elapsed == 12) {
                    MobCombat.object(this, "pegasus_meteor", COLOR, 34);
                }
                swing(elapsed % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                MobCombat.shoot(this, target, CosmoProjectile.METEOR, COLOR, 0.55f, 2.1, 1.8f, 0.2);
                if (elapsed % 2 == 0) {
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.METEOR_SHOT.get(), SoundSource.HOSTILE, 0.7f, 1.0f);
                }
            }
            case 2 -> {
                // Shadow Rush
                Vec3 dir = target.position().subtract(position());
                dir = new Vec3(dir.x, 0, dir.z).normalize();
                if (elapsed == 12) {
                    MobCombat.object(this, "pegasus_rush", COLOR, 10);
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.DASH.get(), SoundSource.HOSTILE, 1.2f, 0.7f);
                }
                setDeltaMovement(dir.scale(1.4).add(0, 0.05, 0));
                hurtMarked = true;
                if (distanceTo(target) < 2.0) {
                    MobCombat.hit(this, target, 6, position(), 1.4, 2.0f, COLOR);
                    casting = 0;
                }
            }
            case 3 -> {
                // Dark Phoenix Bird: a black fire bird
                if (elapsed == 12) {
                    MobCombat.object(this, "phoenix_phoenix_wing", COLOR, 24);
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.FIRE.get(), SoundSource.HOSTILE, 1.6f, 0.6f);
                }
                if (elapsed == 18) {
                    MobCombat.shoot(this, target, CosmoProjectile.FIRE_BIRD, COLOR, 1.4f, 1.3, 8f, 0.0);
                }
            }
            case 4 -> {
                // calls two Black Knights from the shadows
                if (elapsed == 12) {
                    for (int i = 0; i < 2; i++) {
                        Mob knight = ModRegistries.BLACK_KNIGHT.get().create(level);
                        if (knight == null) {
                            continue;
                        }
                        net.minecraft.core.BlockPos at = DungeonManager.safeSpot(level, blockPosition(), 5);
                        knight.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
                        knight.finalizeSpawn(level, level.getCurrentDifficultyAt(knight.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                        knight.setTarget(target);
                        level.addFreshEntity(knight);
                        DungeonManager.trackSummon(this, knight);
                        VfxSender.of(VfxType.TELEPORT).pos(knight.position().add(0, 1, 0)).color(COLOR).send(level);
                    }
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.5f, 0.6f);
                }
            }
            case 5 -> {
                // Black Phoenix Flames: leaps and slams the ground
                if (elapsed == 12) {
                    setDeltaMovement(0, 0.9, 0);
                    hurtMarked = true;
                    MobCombat.object(this, "phoenix_phoenix_flames", COLOR, 20);
                } else if (elapsed == 22) {
                    setDeltaMovement(0, -1.6, 0);
                    hurtMarked = true;
                } else if (elapsed == 24) {
                    VfxSender.of(VfxType.SHOCKWAVE).pos(position()).color(COLOR).scale(9).send(level);
                    VfxSender.of(VfxType.SHAKE).pos(position()).scale(1.2f).duration(14).send(level);
                    level.playSound(null, getX(), getY(), getZ(), ModSounds.IMPACT_HEAVY.get(), SoundSource.HOSTILE, 2.0f, 0.6f);
                    for (LivingEntity e : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(7))) {
                        if (MobCombat.canHit(this, e)) {
                            MobCombat.hit(this, e, 7, position(), 1.6, 2.2f, COLOR);
                        }
                    }
                }
            }
            default -> {}
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!campaign) {
            spawnAtLocation(new ItemStack(ModRegistries.DUNGEON_CORE.get()));
        }
        spawnAtLocation(new ItemStack(ModRegistries.SHADOW_FRAGMENT.get(), 4 + random.nextInt(3)));
        spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 2));
        if (random.nextFloat() < destinyChance) {
            spawnAtLocation(new ItemStack(ModRegistries.DESTINY_STONE.get()));
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(COLOR).scale(5).send(level);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(0xFFE8A0).duration(50).send(level);
        }
        bossBar.removeAllPlayers();
        com.cosmocraft.world.act1.Act1.onLeaderDeath(this);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bossBar.removeAllPlayers();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Campaign", campaign);
        tag.putFloat("DamageScale", damageScale);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        campaign = tag.getBoolean("Campaign");
        if (tag.contains("DamageScale")) {
            setDamageScale(tag.getFloat("DamageScale"));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_EQUIP_NETHERITE.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }
}
