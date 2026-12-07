package com.cosmocraft.core;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ArmorManager;
import com.cosmocraft.armor.ClothArmorItem;
import com.cosmocraft.cosmo.CosmoTicker;
import com.cosmocraft.entity.MasterEntity;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;
import com.cosmocraft.player.Buff;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.TechniqueManager;
import com.cosmocraft.technique.impl.PhoenixRebirth;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Game events of the mod (server logic). */
@EventBusSubscriber(modid = Cosmocraft.MODID)
public final class CommonEvents {
    private CommonEvents() {}

    // ---------------- ticks ----------------

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        ServerScheduler.tick();
        com.cosmocraft.world.AreaLoader.tick();
        com.cosmocraft.world.dungeon.DungeonManager.tick(event.getServer());
        com.cosmocraft.world.dungeon.RuinsManager.tick(event.getServer());
        com.cosmocraft.world.dungeon.HousesManager.tick(event.getServer());
        com.cosmocraft.world.WorldBoss.tick(event.getServer());
    }

    /**
     * A new world gets its campaign home (Rodorio, the road, the camp) before anyone joins, so the first player is
     * born on the finished plaza instead of being moved far away and then buried by the building.
     */
    @SubscribeEvent
    static void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        if (CosmoConfig.SPAWN_MASTER_ON_FIRST_JOIN.get()) {
            com.cosmocraft.world.PrologueSetup.ensure(event.getServer());
        }
    }

    @SubscribeEvent
    static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        com.cosmocraft.world.AreaLoader.cancelAll();
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        ServerScheduler.clear();
        com.cosmocraft.world.AreaLoader.clear();
        com.cosmocraft.world.TravelLoading.clear();
        com.cosmocraft.world.Encounters.clear();
        com.cosmocraft.world.WorldBoss.clear();
        com.cosmocraft.social.Orders.clear();
        com.cosmocraft.social.Pvp.clear();
        com.cosmocraft.world.act1.Act1.clear();
        com.cosmocraft.world.Rodorio.clear();
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CosmoTicker.tick(player);
            com.cosmocraft.world.FastTravel.rescueFromVoid(player);
            com.cosmocraft.player.CelestialFeatherItem.tick(player);
            com.cosmocraft.cosmo.CosmoModes.tick(player);
            if (player.tickCount % 20 == 0) {
                com.cosmocraft.world.act1.Act1.tick(player);
                com.cosmocraft.world.act2.Act2.tick(player);
                com.cosmocraft.world.PrologueBuilder.tick(player);
                com.cosmocraft.world.Encounters.tick(player);
            }
            if (player.tickCount % 10 == 0) {
                ArmorManager.validate(player);
            }
        }
    }

    // ---------------- login, respawn ----------------

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerData data = PlayerProgress.data(player);
        PlayerProgress.applyModifiers(player);
        PlayerProgress.sync(player);
        com.cosmocraft.world.dungeon.DungeonManager.onLogin(player);
        PlayerProgress.refundOldTechniquePoints(player);
        data.setAuraOn(false);
        PlayerProgress.applyModifiers(player);
        // players who finished the training hunt before Act 1 existed get it now
        if (data.quests.isDone(com.cosmocraft.quest.Quests.HUNT.id()) && !data.quests.isActive(com.cosmocraft.quest.Quests.ACT1_JOURNEY.id())
                && !data.quests.isDone(com.cosmocraft.quest.Quests.ACT1_JOURNEY.id())) {
            ServerScheduler.later(40, () -> com.cosmocraft.quest.QuestManager.start(player, com.cosmocraft.quest.Quests.ACT1_JOURNEY));
        }
        // players who finished Act 1 before Act 2 existed get it now
        if (data.quests.isDone(com.cosmocraft.quest.Quests.ACT1_RETURN.id()) && !data.quests.isActive(com.cosmocraft.quest.Quests.ACT2_ISLAND.id())
                && !data.quests.isDone(com.cosmocraft.quest.Quests.ACT2_ISLAND.id())) {
            ServerScheduler.later(60, () -> com.cosmocraft.quest.QuestManager.start(player, com.cosmocraft.quest.Quests.ACT2_ISLAND));
        }
        if (data.quests.isDone(com.cosmocraft.quest.Quests.ACT2_RUINS.id()) && !data.quests.isActive(com.cosmocraft.quest.Quests.ACT3_HOUSES.id())
                && !data.quests.isDone(com.cosmocraft.quest.Quests.ACT3_HOUSES.id())) {
            ServerScheduler.later(80, () -> com.cosmocraft.quest.QuestManager.start(player, com.cosmocraft.quest.Quests.ACT3_HOUSES));
        }
        com.cosmocraft.world.PrologueSetup.ensureAltar(player.server);
        com.cosmocraft.world.PrologueSetup.ensureRuinsAltar(player.server);
        com.cosmocraft.world.PrologueSetup.ensureHousesAltar(player.server);
        com.cosmocraft.world.PrologueBuilder.ensure(player.server);
        com.cosmocraft.world.PrologueBuilder.fixGuide(player.server);
        com.cosmocraft.world.PrologueBuilder.ensureRodorio(player.server);
        com.cosmocraft.world.PrologueBuilder.ensureBlendedEdges(player.server);
        com.cosmocraft.world.SanctuaryDecor.ensure(player.server);
        com.cosmocraft.world.SanctuaryHub.ensure(player.server);
        com.cosmocraft.world.Rodorio.ensurePeople(player.server);
        com.cosmocraft.world.act1.Act1.repair(player.server, com.cosmocraft.world.WorldData.get(player.server));
        if (!data.greeted()) {
            data.setGreeted(true);
            data.setCosmo(PlayerProgress.maxCosmo(data));
            player.sendSystemMessage(Component.translatable("message.cosmocraft.welcome").withStyle(ChatFormatting.GOLD));
            // a food pack for the journey
            for (net.minecraft.world.item.ItemStack food : new net.minecraft.world.item.ItemStack[] {new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 16), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 8),
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE, 6)}) {
                if (!player.getInventory().add(food)) {
                    player.drop(food, false);
                }
            }
            player.sendSystemMessage(Component.translatable("message.cosmocraft.food_pack").withStyle(ChatFormatting.YELLOW));
            // the first look is at the guide on the plaza
            var guide = com.cosmocraft.world.WorldData.get(player.server).anchor("guide");
            if (guide != null && guide.dimension().equals(player.level().dimension()) && guide.pos().distSqr(player.blockPosition()) < 40 * 40) {
                double gx = guide.pos().getX() + 0.5 - player.getX(), gz = guide.pos().getZ() + 0.5 - player.getZ();
                float yaw = (float) Math.toDegrees(Math.atan2(-gx, gz));
                player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), yaw, 0);
                player.setYHeadRot(yaw);
            }
            if (!data.hasArmor()) {
                if (CosmoConfig.SPAWN_MASTER_ON_FIRST_JOIN.get()) {
                    // prologue: guide, Rodorio statue, Sanctuary statue and the Grand Master
                    com.cosmocraft.world.PrologueSetup.ensure(player.server);
                    com.cosmocraft.world.PrologueSetup.unbury(player);
                    player.sendSystemMessage(Component.translatable("message.cosmocraft.welcome_guide").withStyle(ChatFormatting.YELLOW));
                    ServerScheduler.later(20, () -> com.cosmocraft.quest.QuestManager.startCampaign(player));
                } else {
                    player.sendSystemMessage(Component.translatable("message.cosmocraft.welcome_master").withStyle(ChatFormatting.YELLOW));
                }
            }
        }
        // players who awakened before the campaign existed get the first free quest
        if (data.hasArmor() && data.quests.active().isEmpty() && !data.quests.isDone(com.cosmocraft.quest.Quests.HUNT.id())) {
            ServerScheduler.later(20, () -> com.cosmocraft.quest.QuestManager.start(player, com.cosmocraft.quest.Quests.HUNT));
        }
    }

    /** Places the Grand Master in front of the player if there is none around. */
    public static void spawnMasterNear(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.getEntitiesOfClass(MasterEntity.class, player.getBoundingBox().inflate(48)).isEmpty()) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 at = player.position().add(flat.scale(4));
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
        MasterEntity master = ModRegistries.MASTER.get().spawn(level, BlockPos.containing(at.x, y, at.z), MobSpawnType.EVENT);
        if (master != null) {
            master.lookAt(player, 180, 180);
            VfxSender.of(VfxType.LIGHT_PILLAR).pos(master.position()).color(0xFFD54A).duration(40).send(level);
            VfxSender.of(VfxType.TELEPORT).pos(master.position().add(0, 1, 0)).color(0xFFD54A).send(level);
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerData data = PlayerProgress.data(player);
            data.setAuraOn(false);
            data.setArmorEquipped(false);
            data.setCosmo(PlayerProgress.maxCosmo(data) * 0.5f);
            if (data.hasArmor()) {
                // the cloth pieces vanish with the body: a Saint always comes back wearing the cloth (user request,
                // 02/12/2026), checked again a little later in case a trip or a dungeon got in the way
                ServerScheduler.later(2, () -> com.cosmocraft.armor.ArmorManager.equip(player));
                ServerScheduler.later(40, () -> {
                    if (player.isAlive() && !(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof ClothArmorItem)) {
                        com.cosmocraft.armor.ArmorManager.equip(player);
                    }
                });
            }
            com.cosmocraft.world.TravelLoading.protect(player, 4);
            PlayerProgress.applyModifiers(player);
            player.setHealth(player.getMaxHealth());
            PlayerProgress.sync(player);
            com.cosmocraft.world.dungeon.DungeonManager.onRespawn(player);
            com.cosmocraft.world.dungeon.RuinsManager.onRespawn(player);
            com.cosmocraft.world.dungeon.HousesManager.onRespawn(player);
            if (com.cosmocraft.world.dungeon.DungeonManager.runOf(player) == null && !com.cosmocraft.world.dungeon.RuinsManager.inRun(player)
                    && !com.cosmocraft.world.dungeon.HousesManager.inRun(player) && !event.isEndConquered()) {
                com.cosmocraft.world.FastTravel.respawnAtStatue(player);
            }
        }
    }

    @SubscribeEvent
    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerProgress.applyModifiers(player);
            PlayerProgress.sync(player);
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TechniqueManager.clear(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) {
            com.cosmocraft.world.dungeon.DungeonManager.onLogout(player);
            com.cosmocraft.world.dungeon.RuinsManager.onLogout(player);
            com.cosmocraft.world.dungeon.HousesManager.onLogout(player);
            com.cosmocraft.world.act1.Act1.onLogout(player);
            com.cosmocraft.world.act2.Act2.onLogout(player);
        }
    }

    // ---------------- dungeons: nothing is broken or placed ----------------

    @SubscribeEvent
    static void onBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && !event.getPlayer().isCreative() && com.cosmocraft.world.dungeon.DungeonManager.isInDungeon(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onPlace(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && !player.isCreative() && com.cosmocraft.world.dungeon.DungeonManager.isInDungeon(player)) {
            event.setCanceled(true);
        }
    }

    // ---------------- death, XP, drops ----------------

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) {
            return;
        }
        if (dead instanceof ServerPlayer player && PhoenixRebirth.tryRevive(player)) {
            event.setCanceled(true);
            return;
        }
        if (dead instanceof ServerPlayer player) {
            com.cosmocraft.world.dungeon.DungeonManager.onPlayerDeath(player);
            com.cosmocraft.world.dungeon.RuinsManager.onPlayerDeath(player);
            com.cosmocraft.world.dungeon.HousesManager.onPlayerDeath(player);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer && !(dead instanceof Player) && killer != dead) {
            com.cosmocraft.quest.QuestManager.onKill(killer, dead);
            com.cosmocraft.economy.Economy.onKill(killer, dead);
            long xp = xpFor(dead);
            if (CosmoConfig.XP_AS_POTIONS.get()) {
                com.cosmocraft.player.XpPotionItem.dropFor(dead, xp);
            } else {
                PlayerProgress.addXp(killer, xp);
                killer.displayClientMessage(Component.translatable("message.cosmocraft.xp_gain", xp).withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    public static long xpFor(LivingEntity entity) {
        double xp = entity.getMaxHealth() * CosmoConfig.XP_PER_MOB_HEALTH.get();
        if (Cosmocraft.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace())) {
            xp *= CosmoConfig.XP_MOD_MOB_MULTIPLIER.get();
        }
        if (entity.getType().is(Tags.EntityTypes.BOSSES)) {
            xp *= CosmoConfig.XP_BOSS_MULTIPLIER.get();
        }
        xp *= com.cosmocraft.entity.MobLevels.xpMultiplier(entity);
        return Math.max(CosmoConfig.XP_MIN_PER_KILL.get(), Math.round(xp));
    }

    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(item -> item.getItem().getItem() instanceof ClothArmorItem);
    }

    // ---------------- damage ----------------

    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (target instanceof ServerPlayer traveller && com.cosmocraft.world.TravelLoading.isProtected(traveller)
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true); // still on the travel loading screen
            return;
        }
        boolean cosmo = source.is(ModRegistries.COSMO_DAMAGE);
        if (target instanceof ServerPlayer sensed && PlayerProgress.data(sensed).hasBuff(Buff.SEVENTH_SENSE, target.level().getGameTime())) {
            event.setAmount(event.getAmount() * 0.5f);
        }
        float blessing = com.cosmocraft.world.dungeon.DungeonManager.blessingMultiplier(target, source.getEntity());
        if (blessing != 1f) {
            event.setAmount(event.getAmount() * blessing);
        }

        // attacker buffs apply to melee and other damage (techniques already include them)
        if (!cosmo && source.getEntity() instanceof ServerPlayer attacker && source.getDirectEntity() == attacker) {
            event.setAmount((float) (event.getAmount() * TechniqueManager.buffDamageMultiplier(attacker, PlayerProgress.data(attacker))));
        }

        if (target instanceof ServerPlayer player) {
            PlayerData data = PlayerProgress.data(player);
            long now = player.level().getGameTime();
            if (source.getEntity() != null && source.getEntity() != player && defend(event, player, data, now)) {
                return;
            }
            float amount = event.getAmount();
            if (cosmo) {
                amount *= (float) (1 - PlayerProgress.cosmoResistance(data));
            }
            if (data.hasBuff(Buff.REFLECT_SHIELD, now)) {
                amount *= 0.4f;
                VfxSender.of(VfxType.OBJECT).entity(player).pos(player.getEyePosition()).color(data.armor().color()).duration(8).text("shield_block").send(player.serverLevel());
            }
            if (data.hasBuff(Buff.BULL_STANCE, now)) {
                amount *= 0.5f;
            }
            if (data.hasBuff(Buff.ROSE_THORNS, now) && source.getEntity() instanceof LivingEntity thorned && thorned != player) {
                thorned.hurt(player.damageSources().thorns(player), event.getAmount() * 0.4f);
                thorned.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 60, 1));
            }
            if (data.hasBuff(Buff.KHAN, now)) {
                amount *= 0.3f;
            }
            if (data.hasBuff(Buff.DRAGON_AWAKENING, now)) {
                amount *= player.getHealth() < player.getMaxHealth() * 0.5f ? 0.7f : 0.9f;
            }
            event.setAmount(amount);
        }
    }

    /** Dodge (dash) and guard / counter. @return true if the damage was fully cancelled. */
    private static boolean defend(LivingIncomingDamageEvent event, ServerPlayer player, PlayerData data, long now) {
        int color = com.cosmocraft.cosmo.MovementHandler.cosmoColor(data);
        if (data.dodgeUntil > now) {
            event.setCanceled(true);
            data.dodgeUntil = 0;
            data.setCosmo((float) Math.min(PlayerProgress.maxCosmo(data), data.cosmo() + CosmoConfig.PERFECT_DODGE_COSMO.get()));
            VfxSender.of(VfxType.TELEPORT).pos(player.position().add(0, 1, 0)).color(color).send(player.serverLevel());
            player.displayClientMessage(Component.translatable("message.cosmocraft.perfect_dodge").withStyle(ChatFormatting.AQUA), true);
            player.playNotifySound(com.cosmocraft.core.ModSounds.DODGE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
            return true;
        }
        if (!data.isGuarding()) {
            return false;
        }
        boolean perfect = data.level() >= CosmoConfig.COUNTER_LEVEL.get() && now - data.guardStart <= CosmoConfig.PERFECT_GUARD_TICKS.get();
        if (perfect) {
            event.setCanceled(true);
            if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                attacker.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 10));
                attacker.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 60, 2));
                com.cosmocraft.technique.Combat.applyVelocity(attacker, attacker.position().subtract(player.position()).normalize().scale(1.0).add(0, 0.3, 0));
                VfxSender.of(VfxType.IMPACT).pos(attacker.position().add(0, attacker.getBbHeight() * 0.6, 0)).color(color).scale(2.5f).send(player.serverLevel());
            }
            player.displayClientMessage(Component.translatable("message.cosmocraft.counter").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.COUNTER.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.0f);
            data.guardStart = now - 100; // only one counter per guard
            return true;
        }
        float blocked = (float) (event.getAmount() * CosmoConfig.GUARD_REDUCTION.get());
        event.setAmount(event.getAmount() - blocked);
        data.setStamina((float) Math.max(0, data.stamina() - blocked * CosmoConfig.GUARD_STAMINA_PER_DAMAGE.get()));
        data.staminaDelay = 20;
        VfxSender.of(VfxType.IMPACT).pos(player.position().add(player.getLookAngle().scale(0.7)).add(0, 1.2, 0)).color(color).scale(0.8f).send(player.serverLevel());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), com.cosmocraft.core.ModSounds.GUARD_BLOCK.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
        if (data.stamina() <= 0) {
            data.guardStart = -1;
            player.displayClientMessage(Component.translatable("message.cosmocraft.guard_broken").withStyle(ChatFormatting.RED), true);
        }
        return false;
    }

    @SubscribeEvent
    static void onFall(net.neoforged.neoforge.event.entity.living.LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && PlayerProgress.data(player).landing) {
            event.setCanceled(true);
            return;
        }
        // a Saint jumps high: falls hurt only from a bigger height
        if (event.getEntity() instanceof ServerPlayer player && PlayerProgress.data(player).hasArmor()) {
            event.setDistance(Math.max(0, event.getDistance() - CosmoConfig.SAFE_FALL_EXTRA.get().floatValue()));
        }
    }

    @SubscribeEvent
    static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Projectile projectile = event.getProjectile();
        PlayerData data = PlayerProgress.data(player);
        long now = player.level().getGameTime();
        if (data.hasBuff(Buff.REFLECT_SHIELD, now)) {
            event.setCanceled(true);
            projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-1.2));
            projectile.setOwner(player);
            projectile.hurtMarked = true;
            VfxSender.of(VfxType.OBJECT).entity(player).pos(player.getEyePosition()).color(data.armor().color()).duration(8).text("shield_block").send(player.serverLevel());
            VfxSender.of(VfxType.IMPACT).pos(projectile.position()).color(PlayerProgress.data(player).armor().color()).scale(0.8f).send(player.serverLevel());
        } else if (data.hasBuff(Buff.ROLLING_DEFENSE, now)) {
            event.setCanceled(true);
            VfxSender.of(VfxType.IMPACT).pos(projectile.position()).color(PlayerProgress.data(player).armor().color()).scale(0.6f).send(player.serverLevel());
            VfxSender.of(VfxType.OBJECT).entity(player).pos(projectile.position()).color(data.armor().color()).duration(8).text("chain_spark").send(player.serverLevel());
            player.level().playSound(null, projectile.getX(), projectile.getY(), projectile.getZ(), net.minecraft.sounds.SoundEvents.CHAIN_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.4f);
            projectile.discard();
        }
    }

    // ---------------- commands ----------------

    @SubscribeEvent
    static void onCommands(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
        com.cosmocraft.social.Orders.register(event.getDispatcher());
        com.cosmocraft.social.Pvp.register(event.getDispatcher());
        com.cosmocraft.economy.Market.register(event.getDispatcher());
    }
}
