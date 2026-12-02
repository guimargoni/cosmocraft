package com.cosmocraft.entity;

import java.util.List;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.world.dungeon.DungeonManager;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Levels of the monsters by region (DESIGN: "Regiões por arco e nível dos mobs"). The world is split in rings
 * around the spawn, one per arc, each with a range of levels; health, damage and XP grow with the level.
 * Dungeons set the level of their own monsters. The level is saved on the mob and sent to the clients.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID)
public final class MobLevels {
    private static final ResourceLocation HEALTH_ID = Cosmocraft.id("mob_level_health");
    private static final ResourceLocation DAMAGE_ID = Cosmocraft.id("mob_level_damage");

    private MobLevels() {}

    /** One region: distance from the spawn (min inclusive, max exclusive) and its range of levels. */
    public record Region(int minDistance, int maxDistance, int minLevel, int maxLevel) {
        static Region parse(String text) {
            String[] p = text.split(",");
            return new Region(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()));
        }
    }

    public static List<Region> regions() {
        return CosmoConfig.MOB_REGIONS.get().stream().map(Region::parse).toList();
    }

    /** Level of a monster born at {@code pos}: grows with the distance inside its region, plus a small random spread. */
    public static int levelAt(ServerLevel level, Vec3 pos) {
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return CosmoConfig.MOB_LEVEL_OTHER_DIMENSIONS.get();
        }
        var spawn = level.getSharedSpawnPos();
        double distance = Math.sqrt(Math.pow(pos.x - spawn.getX(), 2) + Math.pow(pos.z - spawn.getZ(), 2));
        List<Region> regions = regions();
        int max = 1;
        for (Region r : regions) {
            max = Math.max(max, r.maxLevel());
            if (distance >= r.minDistance() && distance < r.maxDistance()) {
                double t = (distance - r.minDistance()) / Math.max(1, r.maxDistance() - r.minDistance());
                int base = (int) Math.round(r.minLevel() + t * (r.maxLevel() - r.minLevel()));
                return clamp(base + level.random.nextInt(3) - 1, r.minLevel(), r.maxLevel());
            }
        }
        return max;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static int level(Entity entity) {
        return entity.hasData(ModRegistries.MOB_LEVEL) ? entity.getData(ModRegistries.MOB_LEVEL) : 1;
    }

    /** Damage of techniques and attacks of this mob, multiplied by its level. */
    public static float damageMultiplier(Entity entity) {
        if (entity instanceof GoldSaintBoss gold) {
            return gold.damageScale;
        }
        if (entity instanceof KrakenBoss kraken) {
            return kraken.damageScale;
        }
        if (entity instanceof SilverSaintBoss lizard) {
            return lizard.damageScale;
        }
        if (entity instanceof BlackLeader boss) {
            return boss.damageScale; // bosses take their numbers from the dungeon mode
        }
        return (float) (1 + CosmoConfig.MOB_DAMAGE_PER_LEVEL.get() * (level(entity) - 1));
    }

    /** Extra XP for killing a mob of this level. */
    public static double xpMultiplier(Entity entity) {
        return 1 + CosmoConfig.MOB_XP_PER_LEVEL.get() * (level(entity) - 1);
    }

    /** Sets the level of a mob: stronger health and melee damage, full health, and tells the clients. */
    public static void apply(Mob mob, int level) {
        level = Math.max(1, level);
        mob.setData(ModRegistries.MOB_LEVEL, level);
        modifier(mob.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, CosmoConfig.MOB_HEALTH_PER_LEVEL.get() * (level - 1));
        modifier(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_ID, CosmoConfig.MOB_DAMAGE_PER_LEVEL.get() * (level - 1));
        mob.setHealth(mob.getMaxHealth());
        if (mob.level() instanceof ServerLevel) {
            PacketDistributor.sendToPlayersTrackingEntity(mob, new Payloads.MobLevel(mob.getId(), level));
        }
    }

    /** Only the level shown (bosses keep their own health and damage from the config). */
    public static void mark(Mob mob, int level) {
        mob.setData(ModRegistries.MOB_LEVEL, Math.max(1, level));
    }

    private static void modifier(AttributeInstance attribute, ResourceLocation id, double amount) {
        if (attribute == null) {
            return;
        }
        attribute.removeModifier(id);
        if (amount > 0) {
            attribute.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static boolean leveled(Entity entity) {
        return entity instanceof Mob && entity instanceof Enemy && !(entity instanceof NpcBase) && !(entity instanceof KrakenBoss)
                && !entity.getTags().contains(com.cosmocraft.world.SanctuaryHub.DUMMY_TAG); // the world boss has its own numbers
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !leveled(event.getEntity()) || event.getEntity().hasData(ModRegistries.MOB_LEVEL)) {
            return;
        }
        if (level.dimension().equals(DungeonManager.DIMENSION)) {
            return; // the dungeon sets the levels of its monsters
        }
        Mob mob = (Mob) event.getEntity();
        apply(mob, levelAt(level, mob.position()));
    }

    @SubscribeEvent
    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof LivingEntity target && target.hasData(ModRegistries.MOB_LEVEL)) {
            PacketDistributor.sendToPlayer(player, new Payloads.MobLevel(target.getId(), target.getData(ModRegistries.MOB_LEVEL)));
        }
    }
}
