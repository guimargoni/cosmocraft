package com.cosmocraft.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.world.WorldBoss;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Isaak, Marina General of the Kraken: the world boss (DESIGN: "World bosses"). Comes out of the sea every so often
 * near the players, foreshadowing Poseidon. Three attacks, all readable:
 * <ul>
 * <li>Aurora Borealis: after a short charge, a freezing beam of northern lights sweeps slowly towards the target.</li>
 * <li>Kraken tentacles: red circles appear under the players, then tentacles of ice burst out of the ground there.</li>
 * <li>Ring of ice: when surrounded, a ring of frost bursts around him, pushing back and slowing.</li>
 * </ul>
 * Under half health he gets angry: faster, more tentacles. Everyone who hurt him gets the reward when he falls.
 */
public class KrakenBoss extends Monster {
    public static final int COLOR = 0x7FE0FF;
    public static final String CLOTH = "kraken";
    private static final double BASE_HEALTH = 900;

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.translatable("entity.cosmocraft.marina_kraken"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    public float damageScale = 1f;
    /** Health above the cap of 1024 becomes toughness: incoming damage is divided by this. */
    public float toughness = 1f;
    /** Players who hurt him: all of them are rewarded. */
    private final Set<UUID> fighters = new HashSet<>();
    private int beamCooldown = 80, tentacleCooldown = 120, ringCooldown = 60;
    private int beamCharge = 0, beamTime = 0;
    private Vec3 beamDir = Vec3.ZERO;
    private int tentacleTimer = 0;
    private final List<Vec3> tentacleAt = new ArrayList<>();
    private boolean enraged = false;
    /** Ticks left before he goes back to the sea (set by the spawner). */
    public int lifeLeft = 20 * 60 * 10;
    private int alone = 0;

    public KrakenBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var item = switch (slot) {
                case HEAD -> ModRegistries.CLOTH_HELMET.get();
                case CHEST -> ModRegistries.CLOTH_CHESTPLATE.get();
                case LEGS -> ModRegistries.CLOTH_LEGGINGS.get();
                default -> ModRegistries.CLOTH_BOOTS.get();
            };
            ItemStack stack = new ItemStack(item);
            stack.set(ModRegistries.ARMOR_ID.get(), CLOTH);
            setItemSlot(slot, stack);
            setDropChance(slot, 0);
        }
        xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 16)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public ServerBossEvent bossBar() {
        return bossBar;
    }

    /** More health for every player around; numbers from the config. */
    public void scale(int players) {
        double health = BASE_HEALTH * (1 + CosmoConfig.WORLD_BOSS_HEALTH_PER_PLAYER.get() * Math.max(0, players - 1)) * CosmoConfig.WORLD_BOSS_HEALTH.get();
        toughness = (float) Math.max(1, health / 1024);
        health = Math.min(health, 1024);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth((float) health);
        damageScale = CosmoConfig.WORLD_BOSS_DAMAGE.get().floatValue();
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7 * damageScale);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
        }
        return super.hurt(source, amount / toughness);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Toughness", toughness);
        tag.putFloat("DamageScale", damageScale);
        tag.putInt("LifeLeft", lifeLeft);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        toughness = tag.contains("Toughness") ? Math.max(1, tag.getFloat("Toughness")) : 1f;
        damageScale = tag.contains("DamageScale") ? tag.getFloat("DamageScale") : 1f;
        lifeLeft = tag.contains("LifeLeft") ? tag.getInt("LifeLeft") : lifeLeft;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        float ratio = getHealth() / getMaxHealth();
        bossBar.setProgress(ratio);
        if (tickCount % 20 == 0) {
            updateBossBar(level);
        }
        // back to the sea when the time is up or nobody is around
        lifeLeft--;
        alone = bossBar.getPlayers().isEmpty() ? alone + 1 : 0;
        if (lifeLeft <= 0 || alone > 20 * 60) {
            leave(level);
            return;
        }
        if (!enraged && ratio < 0.5f) {
            enraged = true;
            VfxSender.of(VfxType.SHOCKWAVE).pos(position()).color(COLOR).scale(8).send(level);
            VfxSender.of(VfxType.AURA).entity(this).color(COLOR).duration(100000).scale(1.6f).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.FROST_WIND.get(), SoundSource.HOSTILE, 2.5f, 0.6f);
            for (ServerPlayer p : bossBar.getPlayers()) {
                p.displayClientMessage(Component.translatable("message.cosmocraft.kraken_enraged").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
            }
        }
        int speed = enraged && tickCount % 2 == 0 ? 2 : 1; // angry: one and a half times faster
        beamCooldown -= speed;
        tentacleCooldown -= speed;
        ringCooldown -= speed;
        tickTentacles(level);
        if (tickBeam(level)) {
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        double distance = distanceTo(target);
        int close = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(4), p -> MobCombat.canHit(this, p)).size();
        if (ringCooldown <= 0 && close > 0 && (close >= 2 || random.nextInt(3) == 0)) {
            iceRing(level);
        } else if (tentacleCooldown <= 0 && tentacleTimer == 0 && distance < 28) {
            startTentacles(level);
        } else if (beamCooldown <= 0 && distance > 3 && distance < 20 && hasLineOfSight(target)) {
            beamCharge = 16;
            beamCooldown = 140 + random.nextInt(40);
            getNavigation().stop();
            VfxSender.of(VfxType.CHARGE).entity(this).color(COLOR).duration(16).scale(1.4f).text("cygnus").send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.CHARGE.get(), SoundSource.HOSTILE, 1.6f, 0.8f);
            beamDir = target.getEyePosition().subtract(getEyePosition()).normalize();
        }
    }

    /** The Aurora Borealis: charge, then a freezing beam that sweeps slowly towards the target. True while busy. */
    private boolean tickBeam(ServerLevel level) {
        LivingEntity target = getTarget();
        if (beamCharge > 0) {
            beamCharge--;
            getNavigation().stop();
            if (target != null) {
                getLookControl().setLookAt(target, 30, 30);
            }
            if (beamCharge == 0) {
                beamTime = 36;
                if (target != null) {
                    beamDir = target.getEyePosition().subtract(getEyePosition()).normalize();
                }
                aimAt(beamDir);
                MobCombat.object(this, "cygnus_aurora_thunder", COLOR, 44);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.BEAM_BIG.get(), SoundSource.HOSTILE, 2f, 0.8f);
            }
            return true;
        }
        if (beamTime <= 0) {
            return false;
        }
        beamTime--;
        getNavigation().stop();
        if (target != null) {
            // turns slowly: running sideways gets out of it
            Vec3 want = target.getEyePosition().subtract(getEyePosition()).normalize();
            beamDir = beamDir.add(want.subtract(beamDir).scale(0.06)).normalize();
        }
        aimAt(beamDir);
        if (beamTime % 6 == 0) {
            Vec3 eye = getEyePosition();
            Vec3 end = eye.add(beamDir.scale(18));
            if (tickCount % 12 == 0) {
                level.playSound(null, getX(), getY(), getZ(), ModSounds.FREEZE.get(), SoundSource.HOSTILE, 1.2f, 1.2f);
            }
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(eye, end).inflate(1.5))) {
                Vec3 c = p.position().add(0, p.getBbHeight() * 0.5, 0);
                double t = Math.max(0, Math.min(18, c.subtract(eye).dot(beamDir)));
                if (c.distanceTo(eye.add(beamDir.scale(t))) < 1.3 && MobCombat.hit(this, p, 4, eye, 0.15, 0.8f, COLOR)) {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                }
            }
        }
        return true;
    }

    /** For the visual autotest: 0 = Aurora Borealis, 1 = tentacles, 2 = ring of ice, 3 = angry. */
    public void forceAttack(int which) {
        ServerLevel level = (ServerLevel) level();
        switch (which) {
            case 0 -> {
                beamCharge = 16;
                LivingEntity target = getTarget();
                if (target != null) {
                    beamDir = target.getEyePosition().subtract(getEyePosition()).normalize();
                }
                VfxSender.of(VfxType.CHARGE).entity(this).color(COLOR).duration(16).scale(1.4f).text("cygnus").send(level);
            }
            case 1 -> startTentacles(level);
            case 2 -> iceRing(level);
            default -> setHealth(getMaxHealth() * 0.45f);
        }
    }

    private void aimAt(Vec3 dir) {
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1, Math.min(1, dir.y))));
        setYRot(yaw);
        yHeadRot = yaw;
        yBodyRot = yaw;
        setXRot(pitch);
    }

    /** Red circles under the players: the tentacles come out there a moment later. */
    private void startTentacles(ServerLevel level) {
        tentacleAt.clear();
        for (ServerPlayer p : bossBar.getPlayers()) {
            if (MobCombat.canHit(this, p) && p.distanceTo(this) < 28) {
                tentacleAt.add(p.position());
                if (enraged) {
                    Vec3 extra = p.position().add(random.nextDouble() * 6 - 3, 0, random.nextDouble() * 6 - 3);
                    tentacleAt.add(new Vec3(extra.x, p.getY(), extra.z));
                }
            }
        }
        if (tentacleAt.isEmpty()) {
            return;
        }
        tentacleTimer = enraged ? 20 : 28;
        tentacleCooldown = 160 + random.nextInt(40);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.ICE.get(), SoundSource.HOSTILE, 1.6f, 0.6f);
        for (ServerPlayer p : bossBar.getPlayers()) {
            if (p.distanceTo(this) < 28) {
                p.displayClientMessage(Component.translatable("message.cosmocraft.kraken_tentacles").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    private void tickTentacles(ServerLevel level) {
        if (tentacleTimer <= 0) {
            return;
        }
        tentacleTimer--;
        if (tentacleTimer % 5 == 0 && tentacleTimer > 0) {
            for (Vec3 at : tentacleAt) {
                VfxSender.of(VfxType.SHOCKWAVE).pos(at).color(0xFF5050).scale(2.2f).send(level);
            }
        }
        if (tentacleTimer > 0) {
            return;
        }
        for (Vec3 at : tentacleAt) {
            VfxSender.of(VfxType.OBJECT).pos(at).dir(new Vec3(0, 1, 0)).color(COLOR).duration(30).text("kraken_tentacle").send(level);
            level.playSound(null, at.x, at.y, at.z, ModSounds.SHATTER.get(), SoundSource.HOSTILE, 1.6f, 0.7f);
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(at, at).inflate(2.2, 3, 2.2))) {
                if (MobCombat.hit(this, p, 9, at.add(0, -1, 0), 0.3, 1.6f, COLOR)) {
                    p.setDeltaMovement(p.getDeltaMovement().add(0, 1.1, 0));
                    p.hurtMarked = true;
                }
            }
        }
        tentacleAt.clear();
    }

    /** A ring of ice bursts around him: pushes back and slows whoever stood close. */
    private void iceRing(ServerLevel level) {
        ringCooldown = 120 + random.nextInt(40);
        VfxSender.of(VfxType.OBJECT).pos(position()).color(COLOR).duration(30).scale(5).text("ice_ring").send(level);
        VfxSender.of(VfxType.SHOCKWAVE).pos(position()).color(COLOR).scale(6).send(level);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.FROST_WIND.get(), SoundSource.HOSTILE, 2f, 0.9f);
        for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(5.5, 2, 5.5))) {
            if (MobCombat.hit(this, p, 7, position(), 1.4, 1.2f, COLOR)) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }
        }
    }

    private void updateBossBar(ServerLevel level) {
        double range = 48;
        for (ServerPlayer p : level.players()) {
            boolean near = p.distanceToSqr(this) < range * range && p.isAlive();
            if (near) {
                bossBar.addPlayer(p);
            } else {
                bossBar.removePlayer(p);
            }
        }
    }

    /** Goes back to the sea without a fight. */
    private void leave(ServerLevel level) {
        VfxSender.of(VfxType.TELEPORT).pos(position().add(0, 1, 0)).color(COLOR).send(level);
        VfxSender.of(VfxType.SHOCKWAVE).pos(position()).color(COLOR).scale(6).send(level);
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.cosmocraft.world_boss_left",
                Component.translatable("entity.cosmocraft.marina_kraken")).withStyle(ChatFormatting.GRAY), false);
        bossBar.removeAllPlayers();
        discard();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 3));
        spawnAtLocation(new ItemStack(ModRegistries.SHADOW_FRAGMENT.get(), 4 + random.nextInt(4)));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(COLOR).scale(6).send(level);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(COLOR).duration(60).send(level);
            if (source.getEntity() instanceof ServerPlayer p) {
                fighters.add(p.getUUID());
            }
            WorldBoss.reward(level, this, fighters);
        }
        bossBar.removeAllPlayers();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bossBar.removeAllPlayers();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_EQUIP_GOLD.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }
}
