package com.cosmocraft.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ArmorManager;
import com.cosmocraft.armor.ArmorTier;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.armor.Roulette;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueManager;
import com.cosmocraft.technique.TechniqueRegistry;
import com.cosmocraft.technique.impl.PhoenixRebirth;
import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated checks run by {@code gradlew runGameTestServer}: every technique of every armor is cast against
 * a dummy, then the roulette, the reroll and the Phoenix rebirth are exercised.
 */
@GameTestHolder(Cosmocraft.MODID)
@PrefixGameTestTemplate(false)
public final class SelfTests {
    private static final String TEMPLATE = "empty";
    private static final int GAP = 110;

    private SelfTests() {}

    private static FakePlayer player(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        return FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
    }

    /**
     * Every technique of a cloth against the contract of its function ({@link TechniqueContracts}, audit Q02): attacks
     * must hurt, controls must hold or slow, defenses must reduce or stop damage, buffs must change what they promise,
     * movements must move. The dummy wears a helmet (no sunlight burning: a technique gets no damage it did not do).
     * The client movement of the player is emulated (a FakePlayer does not move by itself). Any broken contract, a
     * missing contract line or a scheduler error fails the test. The damage line in the log is a reading, not a check.
     */
    private static void armorTest(GameTestHelper helper, CosmoArmor armor) {
        ServerLevel level = helper.getLevel();
        FakePlayer fp = player(helper, "cosmo_" + armor.id());
        BlockPos base = helper.absolutePos(new BlockPos(3, 8, 3));
        Vec3 at = Vec3.atBottomCenterOf(base);
        fp.moveTo(at.x, at.y, at.z, 0, 0); // facing +Z

        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(armor.id());
        ArmorManager.switchArmor(fp, armor, true);
        for (int slot = 0; slot < 5; slot++) {
            data.unlock(armor.id(), slot);
        }
        if (!data.armorEquipped()) {
            helper.fail("armor not equipped: " + armor.id());
            return;
        }

        Zombie dummy = EntityType.ZOMBIE.create(level);
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        dummy.setHealth(1000);
        dummy.setNoAi(true);
        dummy.setNoGravity(true);
        dummy.setSilent(true);
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
        dummy.moveTo(at.x, at.y, at.z + 2.5, 180, 0);
        level.addFreshEntity(dummy);

        int errorsBefore = ServerScheduler.errors();
        Map<String, Float> damage = new LinkedHashMap<>();
        java.util.List<String> failures = new java.util.ArrayList<>();
        // every step is scheduled here, up front: scheduling from inside a running step breaks the GameTest ticker
        for (int slot = 0; slot < 5; slot++) {
            int s = slot, t0 = 1 + slot * GAP;
            Technique technique = TechniqueRegistry.of(armor, s);
            var expect = TechniqueContracts.of(technique.id());
            ContractProbe probe = new ContractProbe();
            helper.runAfterDelay(t0, () -> {
                fp.moveTo(at.x, at.y, at.z, 0, 0);
                fp.setDeltaMovement(Vec3.ZERO);
                fp.removeAllEffects();
                data.buffs.clear();
                PlayerProgress.applyModifiers(fp);
                dummy.moveTo(at.x, at.y, at.z + 2.5, 180, 0);
                dummy.setDeltaMovement(Vec3.ZERO);
                dummy.removeAllEffects();
                dummy.setHealth(1000);
                dummy.clearFire();
                data.setCosmo(PlayerProgress.maxCosmo(data));
                if (expect == null) {
                    failures.add(technique.id() + ": no contract line");
                    probe.skip = true;
                    return;
                }
                if (expect.contains(TechniqueContracts.Expect.PASSIVE)) {
                    if (!technique.isPassive()) {
                        failures.add(technique.id() + ": PASSIVE but castable");
                    }
                    probe.skip = true; // the revive itself: GameTest phoenixRebirth
                    return;
                }
                dummy.setTarget(expect.contains(TechniqueContracts.Expect.TURN) ? fp : null);
                probe.marks0 = com.cosmocraft.technique.impl.ScarletMarks.count(dummy);
                probe.mult0 = TechniqueManager.buffDamageMultiplier(fp, data);
                probe.incoming0 = incomingFactor(fp, dummy);
                TechniqueManager.tryUse(fp, s);
                probe.cast = data.cooldownEnd(technique.id()) > level.getGameTime();
            });
            for (int k = 1; k < GAP - 5; k++) {
                int tick = k;
                helper.runAfterDelay(t0 + k, () -> {
                    if (!probe.skip) {
                        probe.tick(fp, dummy, at, tick, technique.windup());
                    }
                });
            }
            helper.runAfterDelay(t0 + technique.windup() + 4, () -> {
                if (!probe.skip) {
                    probe.buffChecks(fp, data, dummy, expect);
                }
            });
            helper.runAfterDelay(t0 + GAP - 5, () -> {
                if (!probe.skip) {
                    float dealt = 1000 - dummy.getHealth();
                    damage.put(technique.id(), dealt);
                    probe.turned = dummy.getTarget() != fp;
                    probe.finish(technique.id(), dealt, com.cosmocraft.technique.impl.ScarletMarks.count(dummy), expect, failures);
                }
            });
        }
        helper.runAfterDelay(5 * GAP + 5, () -> {
            StringBuilder report = new StringBuilder("[SelfTest] ").append(armor.id()).append(" (damage read, not checked):");
            damage.forEach((id, d) -> report.append(' ').append(id).append('=').append(String.format(java.util.Locale.ROOT, "%.1f", d)));
            Cosmocraft.LOGGER.info(report.toString());
            Cosmocraft.LOGGER.info("[SelfTest] {} contracts: {}", armor.id(), failures.isEmpty() ? "all kept" : failures);
            dummy.discard();
            if (ServerScheduler.errors() > errorsBefore) {
                helper.fail("technique task errors for " + armor.id());
            } else if (!failures.isEmpty()) {
                helper.fail("broken contracts for " + armor.id() + ": " + failures);
            } else {
                helper.succeed();
            }
        });
    }

    /** Share of 10 damage from a monster hit that reaches the player, through the real damage event of the mod (0 = stopped). */
    static float incomingFactor(FakePlayer fp, net.minecraft.world.entity.LivingEntity attacker) {
        var event = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(fp,
                new net.neoforged.neoforge.common.damagesource.DamageContainer(fp.damageSources().mobAttack(attacker), 10f));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event.isCanceled() ? 0 : event.getAmount() / 10f;
    }

    /** True when an arrow hitting the player is cancelled (blocked or sent back) by the real projectile event of the mod. */
    static boolean projectileStopped(FakePlayer fp, net.minecraft.world.entity.LivingEntity shooter) {
        var arrow = new net.minecraft.world.entity.projectile.Arrow(fp.level(), shooter, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
        arrow.setPos(fp.getX(), fp.getEyeY(), fp.getZ() + 1.5);
        arrow.setDeltaMovement(0, 0, -1.5);
        var event = new net.neoforged.neoforge.event.entity.ProjectileImpactEvent(arrow, new net.minecraft.world.phys.EntityHitResult(fp));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        arrow.discard();
        return event.isCanceled();
    }

    /** What one cast did, gathered tick by tick. */
    private static final class ContractProbe {
        boolean skip, turned, cast, control, empowered, reduced, blocked, thorns, mobility;
        int marks0;
        double mult0, maxMove;
        float incoming0;
        Vec3 nudgedFrom;

        void tick(FakePlayer fp, Zombie dummy, Vec3 start, int k, int windup) {
            // the client of a real player moves it by its velocity: emulate it (with some drag)
            Vec3 v = fp.getDeltaMovement();
            if (v.lengthSqr() > 0.01) {
                fp.setPos(fp.position().add(v));
                fp.setDeltaMovement(v.scale(0.6));
            }
            maxMove = Math.max(maxMove, fp.position().distanceTo(start));
            if (dummy.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) || dummy.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                    || dummy.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION) || dummy.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS)
                    || dummy.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)) {
                control = true;
            }
            // held in place? push the dummy a little and see whether it is put back on the next tick
            if (k > windup && k % 4 == 0) {
                nudgedFrom = dummy.position();
                dummy.setPos(nudgedFrom.add(0.5, 0, 0));
            } else if (nudgedFrom != null) {
                if (dummy.position().distanceTo(nudgedFrom) < 0.15) {
                    control = true;
                } else {
                    dummy.setPos(dummy.position().add(-0.5, 0, 0));
                }
                nudgedFrom = null;
            }
        }

        void buffChecks(FakePlayer fp, PlayerData data, Zombie dummy, java.util.Set<TechniqueContracts.Expect> expect) {
            empowered = TechniqueManager.buffDamageMultiplier(fp, data) > mult0 + 0.01;
            if (expect.contains(TechniqueContracts.Expect.REDUCE)) {
                reduced = incomingFactor(fp, dummy) < incoming0 * 0.95f;
            }
            if (expect.contains(TechniqueContracts.Expect.BLOCK_PROJECTILE)) {
                blocked = projectileStopped(fp, dummy);
            }
            if (expect.contains(TechniqueContracts.Expect.THORNS)) {
                float before = dummy.getHealth();
                incomingFactor(fp, dummy);
                thorns = dummy.getHealth() < before;
            }
            mobility = fp.hasEffect(net.minecraft.world.effect.MobEffects.JUMP) && fp.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
        }

        void finish(String id, float dealt, int marks, java.util.Set<TechniqueContracts.Expect> expect, java.util.List<String> failures) {
            java.util.List<String> broken = new java.util.ArrayList<>();
            if (!cast) {
                broken.add("not cast");
            }
            for (TechniqueContracts.Expect e : expect) {
                boolean ok = switch (e) {
                    case DAMAGE -> dealt >= 1.0f;
                    case CONTROL -> control;
                    case MOVE -> maxMove >= 2.5;
                    case REDUCE -> reduced;
                    case BLOCK_PROJECTILE -> blocked;
                    case EMPOWER -> empowered;
                    case THORNS -> thorns;
                    case MOBILITY -> mobility;
                    case MARKS -> marks > marks0;
                    case TURN -> turned;
                    case PASSIVE -> true;
                };
                if (!ok) {
                    broken.add(e.name() + (e == TechniqueContracts.Expect.DAMAGE ? " (" + String.format(java.util.Locale.ROOT, "%.1f", dealt) + ")"
                            : e == TechniqueContracts.Expect.MOVE ? " (" + String.format(java.util.Locale.ROOT, "%.1f", maxMove) + ")" : ""));
                }
            }
            if (!broken.isEmpty()) {
                failures.add(id + ": " + broken);
            }
        }
    }

    /** Pegasus Meteor hits an enemy pressed against the player (closer than where the punches appear; user report 02/12/2026). */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void meteorPointBlank(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer fp = player(helper, "cosmo_point_blank");
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 8, 3)));
        fp.moveTo(at.x, at.y, at.z, 0, 0);
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(CosmoArmors.PEGASUS.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        data.unlock(CosmoArmors.PEGASUS.id(), 0);
        Zombie dummy = EntityType.ZOMBIE.create(level);
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        dummy.setHealth(1000);
        dummy.setNoAi(true);
        dummy.setNoGravity(true);
        dummy.setSilent(true);
        dummy.moveTo(at.x, at.y, at.z + 0.65, 180, 0);
        level.addFreshEntity(dummy);
        helper.runAfterDelay(1, () -> {
            data.setCosmo(PlayerProgress.maxCosmo(data));
            TechniqueManager.tryUse(fp, 0);
        });
        helper.runAfterDelay(60, () -> {
            float dealt = 1000 - dummy.getHealth();
            Cosmocraft.LOGGER.info("[SelfTest] meteor point-blank damage={}", dealt);
            dummy.discard();
            if (dealt > 0) {
                helper.succeed();
            } else {
                helper.fail("Pegasus Meteor did not hit a target pressed against the player");
            }
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void pegasus(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.PEGASUS);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void dragon(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.DRAGON);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void cygnus(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.CYGNUS);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void andromeda(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.ANDROMEDA);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void phoenix(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.PHOENIX);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void cancer(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.CANCER);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void leo(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.LEO);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void virgo(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.VIRGO);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void libra(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.LIBRA);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void scorpio(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.SCORPIO);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void sagittarius(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.SAGITTARIUS);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void capricorn(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.CAPRICORN);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void aquarius(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.AQUARIUS);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void pisces(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.PISCES);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void lizard(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.LIZARD);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void eagle(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.EAGLE);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void crow(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.CROW);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void aries(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.ARIES);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void taurus(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.TAURUS);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void gemini(GameTestHelper helper) {
        armorTest(helper, CosmoArmors.GEMINI);
    }

    /** Roulette weights: about 70% Bronze / 5% Gold with the default config (Silver has no armor yet, so it is skipped). */
    @GameTest(template = TEMPLATE)
    public static void rouletteOdds(GameTestHelper helper) {
        // the expected share of each tier comes from the config weights in force (tiers without armors are skipped),
        // so a change of balance does not break the test and a broken draw does (audit Q02)
        java.util.Map<ArmorTier, Integer> weights = new java.util.EnumMap<>(ArmorTier.class);
        weights.put(ArmorTier.BRONZE, CosmoConfig.ROULETTE_BRONZE_WEIGHT.get());
        weights.put(ArmorTier.SILVER, CosmoConfig.ROULETTE_SILVER_WEIGHT.get());
        weights.put(ArmorTier.GOLD, CosmoConfig.ROULETTE_GOLD_WEIGHT.get());
        int weightSum = 0;
        for (ArmorTier tier : ArmorTier.values()) {
            if (CosmoArmors.ofTier(tier).isEmpty()) {
                weights.put(tier, 0);
            }
            weightSum += weights.get(tier);
        }
        RandomSource random = RandomSource.create(42);
        int total = 20000;
        java.util.Map<ArmorTier, Integer> drawn = new java.util.EnumMap<>(ArmorTier.class);
        for (int i = 0; i < total; i++) {
            drawn.merge(Roulette.roll(random, false).tier(), 1, Integer::sum);
        }
        for (ArmorTier tier : ArmorTier.values()) {
            double expected = weightSum == 0 ? (tier == ArmorTier.BRONZE ? 1 : 0) : weights.get(tier) / (double) weightSum;
            double rate = drawn.getOrDefault(tier, 0) / (double) total;
            double tolerance = 5 * Math.sqrt(Math.max(expected * (1 - expected), 1e-6) / total) + 0.002; // 5 sigma
            Cosmocraft.LOGGER.info("[SelfTest] roulette {} rate = {} (expected {} from the config)", tier, rate, expected);
            helper.assertTrue(Math.abs(rate - expected) <= tolerance, "unexpected " + tier + " rate " + rate + ", expected " + expected);
        }
        helper.assertTrue(Roulette.roll(random, true).tier() == ArmorTier.GOLD, "pity must give Gold");
        helper.succeed();
    }

    /** Reroll: level kept, points refunded, new armor starts with T1 only. */
    @GameTest(template = TEMPLATE)
    public static void rerollKeepsLevel(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_reroll");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(CosmoArmors.PEGASUS.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        PlayerProgress.setLevel(fp, 10, false);
        int points = data.points();
        PlayerProgress.spendPoint(fp, 0);
        PlayerProgress.unlockTechnique(fp, 1);
        helper.assertTrue(data.points() < points, "points were not spent");

        helper.assertTrue(Roulette.reroll(fp), "reroll refused");
        CosmoArmor rolled = CosmoArmors.get(data.pendingReroll());
        helper.assertTrue(rolled != null, "no pending reroll");
        Roulette.choose(fp, true);
        if (rolled != CosmoArmors.PEGASUS) {
            helper.assertTrue(data.armor() == rolled, "armor not switched");
            helper.assertTrue(data.points() == points, "points not refunded: " + data.points() + " vs " + points);
            helper.assertTrue(data.isUnlocked(rolled.id(), 0) && data.isUnlocked(rolled.id(), 2) && !data.isUnlocked(rolled.id(), 3), "unlocks by level wrong");
        }
        helper.assertTrue(data.level() == 10, "level changed");
        helper.assertTrue(data.pendingReroll().isEmpty(), "pending not cleared");
        helper.succeed();
    }

    /**
     * Lancamento 1: changing or taking off the cloth keeps Vida and Cosmo as the same fraction of the maximum (no loss
     * from the lower maximum in between) and ends the buffs of the old cloth (no shield carried to the next one).
     */
    @GameTest(template = TEMPLATE)
    public static void armorSwapKeepsVitals(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_swap");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        PlayerProgress.setLevel(fp, 20, false);
        CosmoArmor gold = CosmoArmors.get("leo");
        fp.setHealth(fp.getMaxHealth() * 0.8f);
        data.setCosmo(PlayerProgress.maxCosmo(data) * 0.6f);
        long now = fp.level().getGameTime();
        data.buffs.put(com.cosmocraft.player.Buff.REFLECT_SHIELD, now + 400);
        data.buffs.put(com.cosmocraft.player.Buff.SEVENTH_SENSE, now + 400);
        ArmorManager.switchArmor(fp, gold, true);
        float hp = fp.getHealth() / fp.getMaxHealth(), cosmo = data.cosmo() / PlayerProgress.maxCosmo(data);
        helper.assertTrue(Math.abs(hp - 0.8f) < 0.02f, "Vida fraction changed on the swap: " + hp);
        helper.assertTrue(Math.abs(cosmo - 0.6f) < 0.02f, "Cosmo fraction changed on the swap: " + cosmo);
        helper.assertTrue(!data.hasBuff(com.cosmocraft.player.Buff.REFLECT_SHIELD, now), "buff of the old cloth carried over");
        helper.assertTrue(data.hasBuff(com.cosmocraft.player.Buff.SEVENTH_SENSE, now), "Seventh Sense is not a cloth buff");
        // off and on again: back to the same fraction, never more
        ArmorManager.unequip(fp, false);
        ArmorManager.equip(fp);
        hp = fp.getHealth() / fp.getMaxHealth();
        helper.assertTrue(Math.abs(hp - 0.8f) < 0.02f, "Vida fraction changed taking the cloth off and on: " + hp);
        helper.succeed();
    }

    /**
     * Q01, collection: a cloth won earlier can be worn again without a Destiny Stone; level, points, attributes, mastery
     * and ownership are kept; a cloth not owned is refused; outside the Sanctuary the request is refused; the choice
     * survives a save/load of the player data (relog).
     */
    @GameTest(template = TEMPLATE)
    public static void collectionWear(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_collection");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(CosmoArmors.PEGASUS.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        PlayerProgress.setLevel(fp, 12, false);
        PlayerProgress.spendPoint(fp, 0);
        PlayerProgress.spendPoint(fp, 2);
        data.addMasteryUse("pegasus_meteor");
        data.addMasteryUse("pegasus_meteor");
        CosmoArmor gold = CosmoArmors.get("leo");
        helper.assertTrue(gold != null, "no Leo cloth");
        int points = data.points(), spent = data.spentAttributePoints();

        // not owned: refused, nothing changes
        helper.assertTrue(com.cosmocraft.armor.ArmorCollection.requestAnywhere(fp, gold.id()) == com.cosmocraft.armor.ArmorCollection.Result.NOT_OWNED, "not owned must be refused");
        helper.assertTrue(data.armor() == CosmoArmors.PEGASUS, "armor changed without owning");
        helper.assertTrue(com.cosmocraft.armor.ArmorCollection.requestAnywhere(fp, "nope") == com.cosmocraft.armor.ArmorCollection.Result.UNKNOWN, "unknown id must be refused");

        // won in the Houses (same path as HousesManager.giveCloth)
        data.collection().add(gold.id());
        if (!com.cosmocraft.armor.ArmorCollection.inSanctuary(fp)) {
            helper.assertTrue(com.cosmocraft.armor.ArmorCollection.request(fp, gold.id()) == com.cosmocraft.armor.ArmorCollection.Result.NOT_IN_SANCTUARY, "outside the Sanctuary must be refused");
            helper.assertTrue(data.armor() == CosmoArmors.PEGASUS, "armor changed outside the Sanctuary");
        }
        // an open roulette choice blocks the swap
        data.setPendingReroll(CosmoArmors.CYGNUS.id());
        helper.assertTrue(com.cosmocraft.armor.ArmorCollection.requestAnywhere(fp, gold.id()) == com.cosmocraft.armor.ArmorCollection.Result.CHOICE_OPEN, "open choice must block");
        data.setPendingReroll("");

        helper.assertTrue(com.cosmocraft.armor.ArmorCollection.requestAnywhere(fp, gold.id()) == com.cosmocraft.armor.ArmorCollection.Result.OK, "owned cloth refused");
        helper.assertTrue(data.armor() == gold && data.armorEquipped(), "Gold cloth not worn");
        helper.assertTrue(data.level() == 12 && data.points() == points && data.spentAttributePoints() == spent, "progression changed on the swap");
        helper.assertTrue(data.masteryUses("pegasus_meteor") == 2, "mastery lost");
        helper.assertTrue(data.isUnlocked(gold.id(), 0) && data.isUnlocked(gold.id(), 2), "techniques by level not available");
        helper.assertTrue(com.cosmocraft.armor.ArmorCollection.requestAnywhere(fp, gold.id()) == com.cosmocraft.armor.ArmorCollection.Result.ALREADY_WORN, "same cloth twice");

        // back to the previous one, then relog (save + load of the attachment)
        helper.assertTrue(com.cosmocraft.armor.ArmorCollection.requestAnywhere(fp, CosmoArmors.PEGASUS.id()) == com.cosmocraft.armor.ArmorCollection.Result.OK, "back to Pegasus refused");
        helper.assertTrue(data.armor() == CosmoArmors.PEGASUS && data.collection().contains(gold.id()), "ownership lost after going back");
        var saved = data.serializeNBT(helper.getLevel().registryAccess());
        PlayerData loaded = new PlayerData();
        loaded.deserializeNBT(helper.getLevel().registryAccess(), saved);
        helper.assertTrue(loaded.collection().contains(gold.id()) && loaded.collection().contains(CosmoArmors.PEGASUS.id()), "collection not saved");
        helper.assertTrue(loaded.level() == 12 && loaded.masteryUses("pegasus_meteor") == 2 && loaded.armorId().equals(CosmoArmors.PEGASUS.id()), "progression not saved");
        helper.succeed();
    }

    /** Phoenix T5: the death is cancelled once, then the cooldown blocks it. */
    @GameTest(template = TEMPLATE)
    public static void phoenixRebirth(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_phoenix_rebirth");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(CosmoArmors.PHOENIX.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PHOENIX, true);
        helper.assertFalse(PhoenixRebirth.tryRevive(fp), "revived without unlocking T5");
        data.unlock(CosmoArmors.PHOENIX.id(), PhoenixRebirth.SLOT);
        fp.setHealth(1);
        helper.assertTrue(PhoenixRebirth.tryRevive(fp), "did not revive");
        helper.assertTrue(fp.getHealth() > 1, "health not restored");
        helper.assertFalse(PhoenixRebirth.tryRevive(fp), "revived twice");
        helper.succeed();
    }

    /** Prologue: guide -> Rodorio statue -> travel to the Sanctuary -> Grand Master -> awaken -> first technique -> training. */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void prologueFlow(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        com.cosmocraft.world.PrologueSetup.ensure(server);
        var world = com.cosmocraft.world.WorldData.get(server);
        helper.assertTrue(world.statue("rodorio") != null && world.statue("sanctuary") != null, "statues not placed");
        helper.assertTrue(world.anchor("guide") != null && world.anchor("master") != null, "anchors not placed");

        FakePlayer fp = player(helper, "cosmo_prologue");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        com.cosmocraft.quest.QuestManager.startCampaign(fp);
        helper.assertTrue(data.quests.isActive("prologue_arrival"), "arrival not started");
        helper.assertTrue(com.cosmocraft.quest.QuestManager.marker(fp) != null, "no marker for the guide");

        com.cosmocraft.quest.QuestManager.onTalk(fp, "guide");
        helper.assertTrue(data.quests.isActive("prologue_statue"), "statue quest not started");
        helper.assertTrue(data.statues().contains("sanctuary"), "sanctuary statue not linked");

        com.cosmocraft.world.FastTravel.activate(fp, "rodorio");
        helper.assertTrue(data.quests.stage("prologue_statue") == 1, "rodorio activation not counted");
        data.setTravelCooldownEnd(0);
        com.cosmocraft.world.FastTravel.travel(fp, "sanctuary");
        helper.assertTrue(data.quests.isActive("prologue_master"), "travel not counted");
        // (fake players ignore teleports: the position itself is checked in the client autotest)

        com.cosmocraft.quest.QuestManager.onTalk(fp, "master");
        data.resetUnlocks(CosmoArmors.PEGASUS.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        com.cosmocraft.quest.QuestManager.onAwaken(fp);
        helper.assertTrue(data.quests.isActive("prologue_technique"), "awaken not counted");
        com.cosmocraft.quest.QuestManager.onTechnique(fp);
        helper.assertTrue(data.quests.isActive("training_hunt"), "training not started");
        helper.assertTrue(data.quests.done().size() == 4, "expected 4 finished quests, got " + data.quests.done().size());
        helper.succeed();
    }

    /** The monsters spawn, have their gear and the Black Knight uses its dark techniques on a target. */
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void monsters(GameTestHelper helper) {
        var soldier = helper.spawn(ModRegistries.RENEGADE_SOLDIER.get(), new BlockPos(1, 2, 1));
        var hunter = helper.spawn(ModRegistries.APPRENTICE_HUNTER.get(), new BlockPos(3, 2, 1));
        var knight = helper.spawn(ModRegistries.BLACK_KNIGHT.get(), new BlockPos(5, 2, 1));
        helper.assertTrue(!soldier.getMainHandItem().isEmpty(), "soldier without sword");
        helper.assertTrue(knight.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).get(ModRegistries.ARMOR_ID.get()) != null, "knight without cloth");
        Zombie dummy = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        dummy.setHealth(500);
        dummy.setNoAi(true);
        knight.setTarget(dummy);
        hunter.setTarget(dummy);
        int errors = ServerScheduler.errors();
        helper.runAfterDelay(260, () -> {
            Cosmocraft.LOGGER.info("[SelfTest] monsters: dummy took {} damage", 500 - dummy.getHealth());
            helper.assertTrue(dummy.getHealth() < 500, "the monsters did not hurt their target");
            helper.assertTrue(ServerScheduler.errors() == errors, "errors in monster attacks");
            helper.succeed();
        });
    }

    /** Shop and crafting: sell, buy, not enough money, fusion of 9 Star Fragments into the key. */
    @GameTest(template = TEMPLATE)
    public static void economy(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_economy");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        fp.getInventory().clearContent();
        fp.getInventory().add(new net.minecraft.world.item.ItemStack(ModRegistries.STAR_FRAGMENT.get(), 12));

        // sell 3 fragments
        com.cosmocraft.economy.Economy.trade(fp, "cosmocraft:star_fragment", com.cosmocraft.economy.ShopCatalog.Category.DROPS.ordinal(), 3, false);
        long earned = data.dracmas();
        helper.assertTrue(earned == 3L * CosmoConfig.SHOP_PRICES.get("cosmocraft_star_fragment").sell().get(), "wrong sell value " + earned);
        helper.assertTrue(com.cosmocraft.economy.Economy.count(fp.getInventory(), ModRegistries.STAR_FRAGMENT.get()) == 9, "fragments not removed");

        // buy 2 breads
        com.cosmocraft.economy.Economy.trade(fp, "minecraft:bread", com.cosmocraft.economy.ShopCatalog.Category.FOOD.ordinal(), 2, true);
        helper.assertTrue(com.cosmocraft.economy.Economy.count(fp.getInventory(), net.minecraft.world.item.Items.BREAD) == 2, "bread not bought");
        helper.assertTrue(data.dracmas() == earned - 2L * CosmoConfig.SHOP_PRICES.get("minecraft_bread").buy().get(), "wrong buy value");

        // cannot buy a diamond with little money
        long before = data.dracmas();
        com.cosmocraft.economy.Economy.trade(fp, "minecraft:diamond", com.cosmocraft.economy.ShopCatalog.Category.MATERIALS.ordinal(), 64, true);
        helper.assertTrue(data.dracmas() == before, "bought without money");

        // fusion: 9 fragments -> key
        helper.assertTrue(com.cosmocraft.economy.Economy.fuseStarFragments(fp), "fusion failed");
        helper.assertTrue(com.cosmocraft.economy.Economy.count(fp.getInventory(), ModRegistries.DEATH_QUEEN_KEY.get()) == 1, "no key");
        helper.assertTrue(com.cosmocraft.economy.Economy.count(fp.getInventory(), ModRegistries.STAR_FRAGMENT.get()) == 0, "fragments left");
        helper.assertFalse(com.cosmocraft.economy.Economy.craft(fp, "death_queen_key"), "crafted without materials");
        helper.succeed();
    }

    /** Cosmo items: equipping applies the bonus, swapping returns the old one, removing takes it off. */
    @GameTest(template = TEMPLATE)
    public static void cosmoItems(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_gear");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        fp.getInventory().clearContent();
        float base = PlayerProgress.maxCosmo(data);
        var gear = new com.cosmocraft.economy.Gear(0, 3, java.util.List.of(new com.cosmocraft.economy.Gear.Stat(com.cosmocraft.economy.Gear.StatType.MAX_COSMO.ordinal(), 40)), 0);
        var stack = com.cosmocraft.economy.GearManager.stackOf(gear);
        com.cosmocraft.economy.GearManager.equip(fp, stack);
        helper.assertTrue(stack.isEmpty(), "item not consumed");
        helper.assertTrue(Math.abs(PlayerProgress.maxCosmo(data) - base - 40) < 0.01, "bonus not applied");
        var other = com.cosmocraft.economy.GearManager.stackOf(com.cosmocraft.economy.Gear.roll(com.cosmocraft.economy.Gear.Slot.AMULET,
                com.cosmocraft.economy.Gear.Rarity.COMMON, RandomSource.create(3)));
        com.cosmocraft.economy.GearManager.equip(fp, other);
        helper.assertTrue(com.cosmocraft.economy.Economy.count(fp.getInventory(), ModRegistries.COSMO_AMULET.get()) == 1, "old amulet not returned");
        com.cosmocraft.economy.GearManager.unequip(fp, 0);
        helper.assertTrue(data.gear(0) == null, "not removed");
        helper.assertTrue(Math.abs(PlayerProgress.maxCosmo(data) - base) < 0.01, "bonus stayed after removing");
        helper.succeed();
    }

    /** XP curve and level up points. */
    @GameTest(template = TEMPLATE)
    public static void leveling(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_leveling");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        long need = PlayerProgress.xpForNextLevel(1) + PlayerProgress.xpForNextLevel(2);
        PlayerProgress.addXp(fp, need);
        helper.assertTrue(data.level() == 3, "expected level 3, got " + data.level());
        helper.assertTrue(data.points() == 2 * CosmoConfig.POINTS_PER_LEVEL.get(), "wrong points " + data.points());
        helper.succeed();
    }

    /** The Death Queen Island is built in the dungeon dimension, its gates close and open and the treasure door opens. */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void dungeonIsland(GameTestHelper helper) {
        ServerLevel dungeon = helper.getLevel().getServer().getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION);
        if (dungeon == null) {
            // the gametest server only creates the overworld; the builder is checked there
            Cosmocraft.LOGGER.info("[SelfTest] dungeonIsland: no dungeon dimension in the test server, building in the overworld");
            dungeon = helper.getLevel();
        }
        BlockPos origin = new BlockPos(-40000, 90, 0);
        com.cosmocraft.world.dungeon.IslandBuilder.build(dungeon, origin, RandomSource.create(1));
        helper.assertTrue(dungeon.getBlockState(origin.offset(0, 1, com.cosmocraft.world.dungeon.IslandBuilder.GATE_1_Z)).is(net.minecraft.world.level.block.Blocks.IRON_BARS), "gate 1 not closed");
        helper.assertTrue(!dungeon.getBlockState(origin.offset(com.cosmocraft.world.dungeon.IslandBuilder.ENTRANCE).below()).isAir(), "no floor at the entrance");
        helper.assertTrue(!dungeon.getBlockState(origin.offset(com.cosmocraft.world.dungeon.IslandBuilder.BOSS).below()).isAir(), "no floor in the boss arena");
        com.cosmocraft.world.dungeon.IslandBuilder.gate(dungeon, origin, com.cosmocraft.world.dungeon.IslandBuilder.GATE_1_Z, false);
        helper.assertTrue(dungeon.getBlockState(origin.offset(0, 1, com.cosmocraft.world.dungeon.IslandBuilder.GATE_1_Z)).isAir(), "gate 1 not open");
        BlockPos door = origin.offset(com.cosmocraft.world.dungeon.IslandBuilder.TREASURE_DOOR_X, 1, com.cosmocraft.world.dungeon.IslandBuilder.TREASURE.getZ());
        helper.assertTrue(dungeon.getBlockState(door).is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN), "treasure not sealed");
        com.cosmocraft.world.dungeon.IslandBuilder.openTreasure(dungeon, origin);
        for (int i = 0; i < 20; i++) {
            BlockPos spot = com.cosmocraft.world.dungeon.DungeonManager.safeSpot(dungeon, origin.offset(com.cosmocraft.world.dungeon.IslandBuilder.BOSS), 9);
            helper.assertTrue(dungeon.getBlockState(spot).isAir() && dungeon.getBlockState(spot.above()).isAir(), "boss spot inside a block at " + spot);
            helper.assertTrue(dungeon.getFluidState(spot.below()).isEmpty() && !dungeon.getBlockState(spot.below()).isAir(), "boss spot without solid floor at " + spot);
        }
        helper.assertTrue(dungeon.getBlockState(origin.offset(0, 10, com.cosmocraft.world.dungeon.IslandBuilder.GATE_2_Z)).is(net.minecraft.world.level.block.Blocks.BARRIER), "no barrier above the gate");
        helper.assertTrue(dungeon.getBlockState(origin.offset(28, 0, com.cosmocraft.world.dungeon.IslandBuilder.GATE_2_Z)).is(net.minecraft.world.level.block.Blocks.BARRIER), "no barrier around the wall");
        helper.assertTrue(dungeon.getBlockState(door).isAir(), "treasure door not open");
        helper.succeed();
    }

    /**
     * Audit E01: rebuilding the Sanctuary (/cosmocraft hub confirm) replaces the hub area but never a block with contents:
     * chests on the plaza floor, the plaza and a stair step keep their blocks and items.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void hubRebuildKeepsContainers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos c = new BlockPos(40000, 80, 0);
        BlockPos[] spots = {c.below(), c.offset(3, 0, 2), c.offset(18, 4, 0)};
        for (BlockPos p : spots) {
            level.setBlock(p, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 2);
            if (level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                chest.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
            }
        }
        int kept = com.cosmocraft.world.SanctuaryHub.buildKeepingContents(level, c);
        helper.assertTrue(kept > 0, "the rebuild did not reach any of the chests");
        for (BlockPos p : spots) {
            helper.assertTrue(level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.CHEST), "chest replaced at " + p);
            helper.assertTrue(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                    && chest.getItem(0).getCount() == 7, "chest emptied at " + p);
        }
        helper.succeed();
    }

    /** The boss scales with the group, goes through its phases and hurts its target without errors. */
    @GameTest(template = TEMPLATE, timeoutTicks = 500)
    public static void blackLeader(GameTestHelper helper) {
        var boss = helper.spawn(ModRegistries.BLACK_LEADER.get(), new BlockPos(2, 2, 2));
        boss.scaleForPlayers(2);
        helper.assertTrue(boss.getMaxHealth() > 300, "boss health did not scale: " + boss.getMaxHealth());
        Zombie dummy = helper.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 6));
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        dummy.setHealth(1000);
        dummy.setNoAi(true);
        boss.setTarget(dummy);
        boss.setHealth(boss.getMaxHealth() * 0.25f);
        int errors = ServerScheduler.errors();
        helper.runAfterDelay(420, () -> {
            Cosmocraft.LOGGER.info("[SelfTest] blackLeader: dummy took {} damage", 1000 - dummy.getHealth());
            helper.assertTrue(dummy.getHealth() < 1000, "the boss did not hurt its target");
            helper.assertTrue(ServerScheduler.errors() == errors, "errors in boss attacks");
            helper.succeed();
        });
    }

    /** Experience potions: a click drinks one at once, kills become potions worth about the same XP. */
    @GameTest(template = TEMPLATE)
    public static void xpPotions(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_xp_potions");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        var potion = ModRegistries.XP_POTIONS.get(1).get();
        fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(potion, 3));
        potion.use(helper.getLevel(), fp, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(fp.getMainHandItem().getCount() == 2, "potion not consumed");
        helper.assertTrue(data.xp() + (data.level() > 1 ? 1 : 0) > 0, "no XP from the potion");
        Zombie dead = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        com.cosmocraft.player.XpPotionItem.dropFor(dead, 1260);
        long total = 0;
        for (var item : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, dead.getBoundingBox().inflate(3))) {
            if (item.getItem().getItem() instanceof com.cosmocraft.player.XpPotionItem p) {
                total += com.cosmocraft.player.XpPotionItem.xpOf(p.tier()) * item.getItem().getCount();
            }
        }
        helper.assertTrue(total >= 1250 && total <= 1270, "potions worth " + total + " instead of 1260");
        helper.succeed();
    }

    /** Monster levels: rings around the spawn give the right level, and the level makes the mob stronger. */
    @GameTest(template = TEMPLATE)
    public static void mobLevels(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var spawn = level.getSharedSpawnPos();
        int near = com.cosmocraft.entity.MobLevels.levelAt(level, new Vec3(spawn.getX() + 10, 0, spawn.getZ()));
        int mid = com.cosmocraft.entity.MobLevels.levelAt(level, new Vec3(spawn.getX() + 1000, 0, spawn.getZ()));
        int far = com.cosmocraft.entity.MobLevels.levelAt(level, new Vec3(spawn.getX() + 100000, 0, spawn.getZ()));
        helper.assertTrue(near >= 1 && near <= 2, "near spawn level " + near);
        helper.assertTrue(mid >= 15 && mid <= 28, "middle ring level " + mid);
        helper.assertTrue(far == 50, "far level " + far);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        com.cosmocraft.entity.MobLevels.apply(zombie, 11);
        helper.assertTrue(com.cosmocraft.entity.MobLevels.level(zombie) == 11, "level not saved");
        helper.assertTrue(Math.abs(zombie.getMaxHealth() - 20 * 1.8f) < 0.01f, "health not scaled: " + zombie.getMaxHealth());
        helper.assertTrue(Math.abs(zombie.getHealth() - zombie.getMaxHealth()) < 0.01f, "not healed");
        helper.assertTrue(Math.abs(com.cosmocraft.entity.MobLevels.damageMultiplier(zombie) - 1.5f) < 0.01f, "damage not scaled");
        helper.succeed();
    }

    /** The creative tabs build without errors (every item in a tab must have a count of 1). */
    @GameTest(template = TEMPLATE)
    public static void creativeTab(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
        helper.assertTrue(!ModRegistries.TAB.get().getDisplayItems().isEmpty(), "Cosmocraft tab is empty");
        helper.succeed();
    }

    /** Techniques unlock by level, and points paid for them before the change come back once. */
    @GameTest(template = TEMPLATE)
    public static void unlockByLevel(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_unlock_level");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(CosmoArmors.PEGASUS.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        helper.assertTrue(data.isUnlocked("pegasus", 0) && !data.isUnlocked("pegasus", 1), "level 1 must have only T1");
        PlayerProgress.setLevel(fp, CosmoConfig.unlockLevel(3), false);
        helper.assertTrue(data.isUnlocked("pegasus", 3) && !data.isUnlocked("pegasus", 4), "T4 must unlock at its level");
        // old save: T2 and T3 paid with points (2 + 3)
        data.setTechniqueRefundDone(false);
        data.unlock("pegasus", 1);
        data.unlock("pegasus", 2);
        int before = data.points();
        PlayerProgress.refundOldTechniquePoints(fp);
        helper.assertTrue(data.points() == before + 5, "refund wrong: " + (data.points() - before));
        PlayerProgress.refundOldTechniquePoints(fp);
        helper.assertTrue(data.points() == before + 5, "refunded twice");
        helper.succeed();
    }

    /** A typical player at the recommended level of the Island (Normal): Pegasus, T1-T3, points spread like a real player. */
    private static FakePlayer balancePlayer(GameTestHelper helper, String name) {
        return balancePlayer(helper, name, com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL.recommendedLevel());
    }

    private static FakePlayer balancePlayer(GameTestHelper helper, String name, int level) {
        FakePlayer fp = player(helper, name);
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        data.resetUnlocks(CosmoArmors.PEGASUS.id());
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        PlayerProgress.setLevel(fp, level, false);
        int points = data.points();
        data.setAttribute(com.cosmocraft.player.CosmoAttribute.COSMO_DAMAGE, points * 4 / 10);
        data.setAttribute(com.cosmocraft.player.CosmoAttribute.HEALTH, points * 3 / 10);
        data.setAttribute(com.cosmocraft.player.CosmoAttribute.MAX_COSMO, points * 15 / 100);
        data.setAttribute(com.cosmocraft.player.CosmoAttribute.COSMO_REGEN, points * 15 / 100);
        data.setPoints(0);
        PlayerProgress.applyModifiers((net.minecraft.server.level.ServerPlayer) fp);
        data.setCosmo(PlayerProgress.maxCosmo(data));
        return fp;
    }

    private static com.cosmocraft.entity.BlackLeader islandBoss(GameTestHelper helper, Vec3 at) {
        var boss = ModRegistries.BLACK_LEADER.get().create(helper.getLevel());
        com.cosmocraft.entity.MobLevels.mark(boss, 1);
        boss.moveTo(at.x, at.y, at.z, 180, 0);
        boss.scaleForPlayers(1);
        boss.scaleHealth(com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL.bossHealth());
        boss.setDamageScale((float) com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL.bossDamage());
        helper.getLevel().addFreshEntity(boss);
        return boss;
    }

    /** Balance: how long a typical player at the recommended level takes to kill the Island boss (Normal, solo). */
    @GameTest(template = TEMPLATE, timeoutTicks = 1400)
    public static void balanceIslandBossKill(GameTestHelper helper) {
        FakePlayer fp = balancePlayer(helper, "cosmo_balance_dps");
        PlayerData data = PlayerProgress.data(fp);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        var boss = islandBoss(helper, at.add(0, 0, 4));
        boss.setNoAi(true);
        float max = boss.getMaxHealth();
        long[] killedAt = {-1};
        float regen = PlayerProgress.cosmoRegenPerSecond(data);
        for (int t = 1; t <= 1200; t++) {
            int tick = t;
            helper.runAfterDelay(t, () -> {
                if (killedAt[0] >= 0) {
                    return;
                }
                if (!boss.isAlive()) {
                    killedAt[0] = tick;
                    return;
                }
                fp.moveTo(at.x, at.y, at.z, 0, 0);
                boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
                boss.setDeltaMovement(Vec3.ZERO);
                if (tick % 20 == 0) {
                    data.setCosmo(Math.min(PlayerProgress.maxCosmo(data), data.cosmo() + regen));
                }
                for (int slot = 0; slot < 5; slot++) {
                    TechniqueManager.tryUse(fp, slot);
                }
            });
        }
        helper.runAfterDelay(1210, () -> {
            float dealt = boss.isAlive() ? max - boss.getHealth() : max;
            double seconds = killedAt[0] >= 0 ? killedAt[0] / 20.0 : 60.0 * max / Math.max(1, dealt);
            Cosmocraft.LOGGER.info("[Balance] Island boss Normal solo: player lv {} dealt {} of {} in 60s -> time to kill {}s",
                    data.level(), String.format("%.0f", dealt), String.format("%.0f", max), String.format("%.0f", seconds));
            boss.discard();
            helper.assertTrue(seconds >= 20 && seconds <= 150, "time to kill out of range: " + seconds + "s");
            helper.succeed();
        });
    }

    /** Cosmo Aura gives armor and drains Cosmo; Cosmo Burst hurts and pushes enemies around, then recharges. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void cosmoModes(GameTestHelper helper) {
        FakePlayer fp = player(helper, "cosmo_modes");
        PlayerData data = PlayerProgress.data(fp);
        data.reset();
        ArmorManager.switchArmor(fp, CosmoArmors.PEGASUS, true);
        PlayerProgress.setLevel(fp, 20, false);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        fp.moveTo(at.x, at.y, at.z, 0, 0);
        double armorBefore = fp.getAttributeValue(Attributes.ARMOR);
        data.setCosmo(PlayerProgress.maxCosmo(data));
        com.cosmocraft.cosmo.CosmoModes.toggleAura(fp);
        helper.assertTrue(data.auraOn(), "aura not on");
        helper.assertTrue(fp.getAttributeValue(Attributes.ARMOR) > armorBefore, "aura gave no armor");
        float cosmo = data.cosmo();
        for (int i = 0; i < 20; i++) {
            com.cosmocraft.cosmo.CosmoModes.tick(fp);
        }
        helper.assertTrue(data.cosmo() < cosmo, "aura did not drain Cosmo");
        com.cosmocraft.cosmo.CosmoModes.toggleAura(fp);
        helper.assertTrue(!data.auraOn() && Math.abs(fp.getAttributeValue(Attributes.ARMOR) - armorBefore) < 0.01, "aura off did not remove the armor");

        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        com.cosmocraft.entity.MobLevels.mark(zombie, 1);
        zombie.moveTo(at.x, at.y, at.z + 3, 0, 0);
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        float health = zombie.getHealth();
        data.setCosmo(PlayerProgress.maxCosmo(data));
        com.cosmocraft.cosmo.CosmoModes.burst(fp);
        helper.assertTrue(zombie.getHealth() < health, "burst did no damage");
        helper.assertTrue(zombie.getDeltaMovement().z > 0, "burst did not push");
        float after = data.cosmo();
        com.cosmocraft.cosmo.CosmoModes.burst(fp);
        helper.assertTrue(data.cosmo() == after, "burst ignored its cooldown");
        zombie.discard();
        helper.succeed();
    }

    /** Balance: time for a typical player at the recommended level of the Silver Ruins to kill Misty (Normal, solo). */
    @GameTest(template = TEMPLATE, timeoutTicks = 1400)
    public static void balanceRuinsBossKill(GameTestHelper helper) {
        FakePlayer fp = balancePlayer(helper, "cosmo_balance_ruins", CosmoConfig.RUINS_RECOMMENDED_LEVEL[0].get());
        PlayerData data = PlayerProgress.data(fp);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        var boss = ModRegistries.SILVER_SAINT_LIZARD.get().create(helper.getLevel());
        com.cosmocraft.entity.MobLevels.mark(boss, 1);
        boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
        boss.scale(1, com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL.bossHealth(), 1f);
        boss.setNoAi(true);
        helper.getLevel().addFreshEntity(boss);
        float max = boss.getMaxHealth();
        long[] killedAt = {-1};
        float regen = PlayerProgress.cosmoRegenPerSecond(data);
        for (int t = 1; t <= 1200; t++) {
            int tick = t;
            helper.runAfterDelay(t, () -> {
                if (killedAt[0] >= 0) {
                    return;
                }
                if (!boss.isAlive()) {
                    killedAt[0] = tick;
                    return;
                }
                fp.moveTo(at.x, at.y, at.z, 0, 0);
                boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
                if (tick % 20 == 0) {
                    data.setCosmo(Math.min(PlayerProgress.maxCosmo(data), data.cosmo() + regen));
                }
                for (int slot = 0; slot < 5; slot++) {
                    TechniqueManager.tryUse(fp, slot);
                }
            });
        }
        helper.runAfterDelay(1210, () -> {
            float dealt = boss.isAlive() ? max - boss.getHealth() : max;
            double seconds = killedAt[0] >= 0 ? killedAt[0] / 20.0 : 60.0 * max / Math.max(1, dealt);
            Cosmocraft.LOGGER.info("[Balance] Ruins boss Normal solo: player lv {} dealt {} of {} -> time to kill {}s",
                    data.level(), String.format("%.0f", dealt), String.format("%.0f", max), String.format("%.0f", seconds));
            boss.discard();
            helper.assertTrue(seconds >= 30 && seconds <= 180, "time to kill out of range: " + seconds + "s");
            helper.succeed();
        });
    }

    /** Balance: time for a typical level 25 player to beat the world boss alone (he is made for groups: slow on purpose). */
    @GameTest(template = TEMPLATE, timeoutTicks = 2600)
    public static void balanceWorldBossKill(GameTestHelper helper) {
        FakePlayer fp = balancePlayer(helper, "cosmo_balance_kraken", 25);
        PlayerData data = PlayerProgress.data(fp);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        var boss = ModRegistries.MARINA_KRAKEN.get().create(helper.getLevel());
        boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
        boss.scale(1);
        boss.setNoAi(true);
        helper.getLevel().addFreshEntity(boss);
        float max = boss.getMaxHealth();
        long[] killedAt = {-1};
        float regen = PlayerProgress.cosmoRegenPerSecond(data);
        for (int t = 1; t <= 2400; t++) {
            int tick = t;
            helper.runAfterDelay(t, () -> {
                if (killedAt[0] >= 0) {
                    return;
                }
                if (!boss.isAlive()) {
                    killedAt[0] = tick;
                    return;
                }
                fp.moveTo(at.x, at.y, at.z, 0, 0);
                boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
                if (tick % 20 == 0) {
                    data.setCosmo(Math.min(PlayerProgress.maxCosmo(data), data.cosmo() + regen));
                }
                for (int slot = 0; slot < 5; slot++) {
                    TechniqueManager.tryUse(fp, slot);
                }
            });
        }
        helper.runAfterDelay(2410, () -> {
            float dealt = boss.isAlive() ? max - boss.getHealth() : max;
            double seconds = killedAt[0] >= 0 ? killedAt[0] / 20.0 : 120.0 * max / Math.max(1, dealt);
            Cosmocraft.LOGGER.info("[Balance] World boss solo: player lv {} dealt {} of {} -> time to kill {}s",
                    data.level(), String.format("%.0f", dealt), String.format("%.0f", max), String.format("%.0f", seconds));
            boss.discard();
            helper.assertTrue(seconds >= 60 && seconds <= 360, "time to kill out of range: " + seconds + "s");
            helper.succeed();
        });
    }

    /** Market: the buyer pays the price, gets the item, the seller (offline) finds the price minus 5% in the mailbox. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void marketSale(GameTestHelper helper) {
        FakePlayer buyer = player(helper, "cosmo_market_buyer");
        UUID seller = UUID.nameUUIDFromBytes("cosmo_market_seller".getBytes());
        var server = helper.getLevel().getServer();
        PlayerData data = PlayerProgress.data(buyer);
        data.setDracmas(1000);
        buyer.getInventory().clearContent();
        var listing = com.cosmocraft.economy.Market.listForTest(server, seller, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3), 400);
        com.cosmocraft.economy.Market.handle(buyer, new com.cosmocraft.network.Payloads.MarketAction(com.cosmocraft.economy.Market.BUY, listing.id(), 0, 0, 0));
        helper.assertTrue(data.dracmas() == 600, "buyer pays 400, has " + data.dracmas());
        helper.assertTrue(buyer.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 3, "buyer gets the 3 diamonds");
        var mail = com.cosmocraft.economy.MarketData.get(server).mailOf(seller);
        helper.assertTrue(!mail.isEmpty() && mail.get(mail.size() - 1).dracmas() == 380, "seller gets 380 by mail");
        helper.assertFalse(com.cosmocraft.economy.Market.sellable(new net.minecraft.world.item.ItemStack(ModRegistries.DESTINY_STONE.get())), "no Destiny Stone on the Market");
        com.cosmocraft.economy.MarketData.get(server).take(seller, mail.get(mail.size() - 1).id());
        helper.succeed();
    }

    /** PvP rules: off by default, on only when both turned it on, never inside an Order, duels only between the two. */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void pvpRules(GameTestHelper helper) {
        FakePlayer a = player(helper, "cosmo_pvp_a"), b = player(helper, "cosmo_pvp_b"), c = player(helper, "cosmo_pvp_c");
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        for (FakePlayer f : new FakePlayer[] {a, b, c}) {
            f.moveTo(at.x, at.y, at.z, 0, 0);
        }
        com.cosmocraft.social.Pvp.clear();
        helper.assertFalse(com.cosmocraft.social.Pvp.allowed(a, b), "PvP must be off by default");
        com.cosmocraft.social.Pvp.enable(a);
        helper.assertFalse(com.cosmocraft.social.Pvp.allowed(a, b), "PvP needs both players");
        com.cosmocraft.social.Pvp.enable(b);
        boolean safe = com.cosmocraft.social.Pvp.safeZone(a);
        helper.assertTrue(com.cosmocraft.social.Pvp.allowed(a, b) == !safe, "both on: PvP outside the safe zones");
        var orders = com.cosmocraft.social.OrderData.get(helper.getLevel().getServer());
        var order = orders.create("Teste PvP " + a.getRandom().nextInt(100000), 0, a.getUUID(), "a");
        orders.join(order, b.getUUID(), "b", com.cosmocraft.social.OrderData.Role.MEMBER);
        helper.assertFalse(com.cosmocraft.social.Pvp.allowed(a, b), "same Order: no PvP");
        orders.disband(order);
        com.cosmocraft.social.Pvp.startDuel(a, c);
        helper.assertFalse(com.cosmocraft.social.Pvp.allowed(a, c), "no hits during the countdown");
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(com.cosmocraft.social.Pvp.allowed(a, c) && com.cosmocraft.social.Pvp.allowed(c, a), "duel: the two fight");
            helper.assertFalse(com.cosmocraft.social.Pvp.allowed(b, a), "nobody steps into a duel");
            var death = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(c, a.damageSources().playerAttack(a));
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(death);
            helper.assertTrue(death.isCanceled(), "nobody dies in a duel");
            helper.assertFalse(com.cosmocraft.social.Pvp.inDuel(a), "the duel ends when one falls");
            com.cosmocraft.social.Pvp.clear();
            helper.succeed();
        });
    }

    /** Balance: time for a typical player at the recommended level of the Houses to kill Mu of Aries (Normal, solo). */
    @GameTest(template = TEMPLATE, timeoutTicks = 1400)
    public static void balanceHousesMuKill(GameTestHelper helper) {
        FakePlayer fp = balancePlayer(helper, "cosmo_balance_houses", CosmoConfig.HOUSES_RECOMMENDED_LEVEL[0].get());
        PlayerData data = PlayerProgress.data(fp);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        var boss = ModRegistries.GOLD_ARIES.get().create(helper.getLevel());
        com.cosmocraft.entity.MobLevels.mark(boss, 1);
        boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
        boss.scale(CosmoConfig.HOUSES_BOSS_HEALTH[0].get(), 1f);
        boss.setNoAi(true);
        helper.getLevel().addFreshEntity(boss);
        float max = boss.getMaxHealth();
        long[] killedAt = {-1};
        float regen = PlayerProgress.cosmoRegenPerSecond(data);
        for (int t = 1; t <= 1200; t++) {
            int tick = t;
            helper.runAfterDelay(t, () -> {
                if (killedAt[0] >= 0) {
                    return;
                }
                if (!boss.isAlive()) {
                    killedAt[0] = tick;
                    return;
                }
                fp.moveTo(at.x, at.y, at.z, 0, 0);
                boss.moveTo(at.x, at.y, at.z + 4, 180, 0);
                if (tick % 20 == 0) {
                    data.setCosmo(Math.min(PlayerProgress.maxCosmo(data), data.cosmo() + regen));
                }
                for (int slot = 0; slot < 5; slot++) {
                    TechniqueManager.tryUse(fp, slot);
                }
            });
        }
        helper.runAfterDelay(1210, () -> {
            float dealt = boss.isAlive() ? max - boss.getHealth() : max;
            double seconds = killedAt[0] >= 0 ? killedAt[0] / 20.0 : 60.0 * max / Math.max(1, dealt);
            Cosmocraft.LOGGER.info("[Balance] Mu of Aries Normal solo: player lv {} dealt {} of {} -> time to kill {}s",
                    data.level(), String.format("%.0f", dealt), String.format("%.0f", max), String.format("%.0f", seconds));
            boss.discard();
            helper.assertTrue(seconds >= 40 && seconds <= 200, "time to kill out of range: " + seconds + "s");
            helper.succeed();
        });
    }
}
