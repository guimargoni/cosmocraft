package com.cosmocraft.entity;

import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.world.dungeon.RuinsManager;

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
import net.minecraft.world.phys.Vec3;

/**
 * Misty, Silver Saint of the Lizard: boss of the Silver Ruins. Wind blades from afar, the Marble Tripper (a circle
 * warns on the ground, then a column of wind throws up who stayed on it), and twice a wind barrier that makes him
 * immune until the four wind crystals around the arena are broken (then he is stunned and takes more damage).
 */
public class SilverSaintBoss extends Monster {
    public static final int COLOR = 0xC8FFE8;
    public static final String CLOTH = "lizard";
    private static final double BASE_HEALTH = 420;

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.translatable("entity.cosmocraft.silver_saint_lizard"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10);
    public float damageScale = 1f;
    public float destinyChance = 0.35f;
    private int bladeCooldown = 60, tripperCooldown = 100;
    private int tripperTimer = 0;
    private Vec3 tripperAt;
    private int barriersDone = 0;
    private boolean barrier = false;
    private int stunned = 0;
    private boolean summoned = false;
    /** The duel of Act 2 (outside the Ruins): wounded, Misty flees instead of dying. */
    public boolean campaign = false;

    public SilverSaintBoss(EntityType<? extends Monster> type, Level level) {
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
        xpReward = 300;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    public ServerBossEvent bossBar() {
        return bossBar;
    }

    public boolean hasBarrier() {
        return barrier;
    }

    public void scale(int players, double healthMult, float damage) {
        double health = BASE_HEALTH * (1 + 0.6 * Math.max(0, players - 1)) * healthMult;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth((float) health);
        damageScale = damage;
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6 * damage);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (barrier) {
            if (source.getEntity() instanceof ServerPlayer p && tickCount % 10 == 0) {
                p.displayClientMessage(Component.translatable("message.cosmocraft.lizard_barrier_hit").withStyle(ChatFormatting.AQUA), true);
            }
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8f, 1.4f);
            return false;
        }
        return super.hurt(source, stunned > 0 ? amount * 1.5f : amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        bossBar.setProgress(getHealth() / getMaxHealth());
        float ratio = getHealth() / getMaxHealth();
        if (campaign && ratio < 0.15f) {
            VfxSender.of(VfxType.TELEPORT).pos(position().add(0, 1, 0)).color(COLOR).send(level);
            VfxSender.of(VfxType.SHOCKWAVE).pos(position()).color(COLOR).scale(6).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.WIND.get(), SoundSource.HOSTILE, 2f, 1.4f);
            com.cosmocraft.world.act2.Act2.onLizardFled(this);
            discard();
            return;
        }
        // wind barrier at 2/3 and 1/3
        if (!barrier && (barriersDone == 0 && ratio < 0.66f || barriersDone == 1 && ratio < 0.33f)) {
            barrier = true;
            barriersDone++;
            getNavigation().stop();
            RuinsManager.onBarrier(this);
            VfxSender.of(VfxType.AURA).entity(this).color(COLOR).duration(100000).scale(2f).send(level);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.WIND.get(), SoundSource.HOSTILE, 2f, 0.6f);
        }
        if (!summoned && ratio < 0.5f) {
            summoned = true;
            RuinsManager.summonGuards(this, 2);
        }
        if (stunned > 0) {
            stunned--;
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        bladeCooldown--;
        tripperCooldown--;
        LivingEntity target = getTarget();
        // the Marble Tripper in two steps: warning circle, then the column of wind
        if (tripperTimer > 0) {
            tripperTimer--;
            if (tripperTimer % 5 == 0) {
                VfxSender.of(VfxType.SHOCKWAVE).pos(tripperAt).color(0xFF6060).scale(2.5f).send(level);
            }
            if (tripperTimer == 0) {
                VfxSender.of(VfxType.VORTEX).pos(tripperAt).color(COLOR).scale(1.5f).duration(20).send(level);
                VfxSender.of(VfxType.OBJECT).pos(tripperAt).dir(new Vec3(0, 1, 0)).color(COLOR).duration(20).text("cygnus_ice_hurricane").send(level);
                level.playSound(null, tripperAt.x, tripperAt.y, tripperAt.z, ModSounds.WIND.get(), SoundSource.HOSTILE, 2f, 0.8f);
                for (Player p : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(tripperAt, tripperAt).inflate(2.5, 3, 2.5))) {
                    if (MobCombat.canHit(this, p)) {
                        MobCombat.hit(this, p, 8, tripperAt.add(0, -1, 0), 0.2, 1.8f, COLOR);
                        p.setDeltaMovement(p.getDeltaMovement().add(0, 1.3, 0));
                        p.hurtMarked = true;
                    }
                }
            }
        }
        if (target == null || !target.isAlive() || barrier) {
            return;
        }
        double distance = distanceTo(target);
        if (tripperCooldown <= 0 && tripperTimer == 0 && distance < 18) {
            tripperAt = target.position();
            tripperTimer = 25;
            tripperCooldown = 140 + random.nextInt(40);
            VfxSender.of(VfxType.CHARGE).entity(this).color(COLOR).duration(14).scale(1.2f).text("cygnus").send(level);
            if (target instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.cosmocraft.lizard_tripper").withStyle(ChatFormatting.RED), true);
            }
        } else if (bladeCooldown <= 0 && distance > 4 && distance < 18 && hasLineOfSight(target)) {
            bladeCooldown = 70 + random.nextInt(30);
            MobCombat.object(this, "pegasus_rush", COLOR, 10);
            for (int i = -1; i <= 1; i++) {
                MobCombat.shoot(this, target, CosmoProjectile.STAR, COLOR, 0.6f, 1.6, 4f, 0.25 * Math.abs(i) + 0.02);
            }
            level.playSound(null, getX(), getY(), getZ(), ModSounds.WIND.get(), SoundSource.HOSTILE, 1.4f, 1.4f);
        }
    }

    /** All crystals broken: the barrier falls and the Saint is stunned for a moment. */
    public void breakBarrier() {
        barrier = false;
        stunned = 80;
        VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(COLOR).scale(3).send((ServerLevel) level());
        VfxSender.of(VfxType.AURA).entity(this).color(0xFFFFFF).duration(1).send((ServerLevel) level());
        level().playSound(null, getX(), getY(), getZ(), ModSounds.SHATTER.get(), SoundSource.HOSTILE, 2f, 0.8f);
        for (ServerPlayer p : bossBar.getPlayers()) {
            p.displayClientMessage(Component.translatable("message.cosmocraft.lizard_stunned").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(new ItemStack(ModRegistries.SHADOW_FRAGMENT.get(), 6 + random.nextInt(4)));
        if (!campaign) {
            spawnAtLocation(new ItemStack(ModRegistries.SILVER_CORE.get()));
        }
        spawnAtLocation(com.cosmocraft.economy.GearManager.random(random, 3));
        if (random.nextFloat() < destinyChance) {
            spawnAtLocation(new ItemStack(ModRegistries.DESTINY_STONE.get()));
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            VfxSender.of(VfxType.EXPLOSION).pos(position().add(0, 1, 0)).color(COLOR).scale(5).send(level);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(position()).color(0xFFFFFF).duration(50).send(level);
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
        return SoundEvents.ARMOR_EQUIP_IRON.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }
}
