package com.cosmocraft.player;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * Everything the mod stores per player. Lives in a data attachment, survives death and is synced
 * to the owning client as NBT. Only the server changes it.
 */
public class PlayerData implements INBTSerializable<CompoundTag> {
    // Resources
    private float cosmo = 0;
    private float stamina = 100;

    // Progression
    private int level = 1;
    private long xp = 0;
    private int points = 0;
    private final int[] attributes = new int[CosmoAttribute.VALUES.length];

    // Armor
    private String armorId = "";
    private boolean armorEquipped = false;
    /** Unlocked technique slots (bitmask) per armor id, so they are kept when switching armors. */
    private final Map<String, Integer> unlocked = new HashMap<>();
    /** Per dungeon: how many modes were cleared (0 none, 1 Normal, 2 Hard, 3 Nightmare). */
    private final Map<String, Integer> dungeonClears = new HashMap<>();
    /** Collection of armors the player owns (album). */
    private final Set<String> collection = new HashSet<>();

    // Techniques
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<String, Integer> masteryUses = new HashMap<>();

    // Reroll and gacha
    private int rerollsWithoutGold = 0;
    private String pendingReroll = "";

    // Flags
    private boolean greeted = false;
    /** One-time refund of the points spent on techniques before they unlocked by level. */
    private boolean techniqueRefundDone = false;
    /** Game time when the Celestial Feather flight ends (0 = not flying). */
    private long flightUntil = 0;
    /** Cosmo Aura on (special mode). */
    private boolean auraOn = false;
    /** Seventh Sense awakened (after defeating the first Gold Saint). */
    private boolean seventhSense = false;
    /** 12 Houses: how many Houses in a row this player has cleared (the climb continues from the next one). */
    private int housesProgress = 0;
    /** Last Athena statue activated or used: where the player comes back after dying (without a bed). */
    private String lastStatue = "";

    // Economy
    private long dracmas = 0;
    private final com.cosmocraft.economy.Gear[] gear = new com.cosmocraft.economy.Gear[3];

    // World: activated Athena statues, fast travel and quests
    private final Set<String> statues = new HashSet<>();
    private long travelCooldownEnd = 0;
    public final com.cosmocraft.quest.QuestState quests = new com.cosmocraft.quest.QuestState(this::markChangedPublic);

    // Runtime only (not saved, not synced)
    /** Game time until which a dash dodges attacks. */
    public transient long dodgeUntil = 0;
    /** Game time when the guard started, or -1 when not guarding. */
    public transient long guardStart = -1;
    /** Cosmo landing in progress (damage on touching the ground). */
    public transient boolean landing = false;
    public final transient Map<Buff, Long> buffs = new EnumMap<>(Buff.class);
    public transient int staminaDelay = 0;
    public transient boolean airJumpUsed = false;
    public transient boolean dirty = true;
    public transient float lastSentCosmo = -1;
    /** Set by changes the client must see right away (not regen). */
    public transient boolean urgent = true;

    private void markChanged() {
        dirty = true;
        urgent = true;
    }

    public void markChangedPublic() {
        markChanged();
    }

    // ---------------- getters / setters ----------------

    public com.cosmocraft.economy.Gear gear(int slot) {
        return slot >= 0 && slot < gear.length ? gear[slot] : null;
    }

    public void setGear(int slot, com.cosmocraft.economy.Gear value) {
        if (slot >= 0 && slot < gear.length) {
            gear[slot] = value;
            markChanged();
        }
    }

    public long dracmas() {
        return dracmas;
    }

    public void setDracmas(long value) {
        dracmas = Math.max(0, value);
        markChanged();
    }

    public Set<String> statues() {
        return statues;
    }

    public boolean activateStatue(String id) {
        boolean added = statues.add(id);
        if (added) {
            markChanged();
        }
        return added;
    }

    public long travelCooldownEnd() {
        return travelCooldownEnd;
    }

    public void setTravelCooldownEnd(long time) {
        travelCooldownEnd = time;
        markChanged();
    }

    public boolean isGuarding() {
        return guardStart >= 0;
    }

    public float cosmo() {
        return cosmo;
    }

    public void setCosmo(float value) {
        if (value != cosmo) {
            cosmo = value;
            dirty = true;
        }
    }

    public float stamina() {
        return stamina;
    }

    public void setStamina(float value) {
        if (value != stamina) {
            stamina = value;
            dirty = true;
        }
    }

    public int level() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
        markChanged();
    }

    public long xp() {
        return xp;
    }

    public void setXp(long xp) {
        this.xp = xp;
        markChanged();
    }

    public int points() {
        return points;
    }

    public void setPoints(int points) {
        this.points = Math.max(0, points);
        markChanged();
    }

    public int attribute(CosmoAttribute attribute) {
        return attributes[attribute.ordinal()];
    }

    public void setAttribute(CosmoAttribute attribute, int value) {
        attributes[attribute.ordinal()] = Math.max(0, value);
        markChanged();
    }

    public int spentAttributePoints() {
        int sum = 0;
        for (int v : attributes) {
            sum += v;
        }
        return sum;
    }

    public String armorId() {
        return armorId;
    }

    /** @return the current armor or {@code null} if the player has not awakened the Cosmo yet. */
    public CosmoArmor armor() {
        return CosmoArmors.get(armorId);
    }

    /** @return the armor only while it is worn. */
    public CosmoArmor equippedArmor() {
        return armorEquipped ? armor() : null;
    }

    public boolean hasArmor() {
        return armor() != null;
    }

    public void setArmorId(String armorId) {
        this.armorId = armorId == null ? "" : armorId;
        if (!this.armorId.isEmpty()) {
            collection.add(this.armorId);
        }
        markChanged();
    }

    public boolean armorEquipped() {
        return armorEquipped;
    }

    public void setArmorEquipped(boolean armorEquipped) {
        this.armorEquipped = armorEquipped;
        markChanged();
    }

    public Set<String> collection() {
        return collection;
    }

    /** Techniques unlock for free at a level (config), or by command for tests. */
    public boolean isUnlocked(String armor, int slot) {
        return level >= com.cosmocraft.core.CosmoConfig.unlockLevel(slot) || (unlocked.getOrDefault(armor, 0) & (1 << slot)) != 0;
    }

    public String lastStatue() {
        return lastStatue;
    }

    public void setLastStatue(String id) {
        lastStatue = id;
        markChanged();
    }

    public boolean seventhSense() {
        return seventhSense;
    }

    public void setSeventhSense(boolean on) {
        seventhSense = on;
        markChanged();
    }

    public int housesProgress() {
        return housesProgress;
    }

    public void setHousesProgress(int houses) {
        housesProgress = houses;
        markChanged();
    }

    public boolean auraOn() {
        return auraOn;
    }

    public void setAuraOn(boolean on) {
        auraOn = on;
        markChanged();
    }

    public long flightUntil() {
        return flightUntil;
    }

    public void setFlightUntil(long until) {
        flightUntil = until;
        markChanged();
    }

    public boolean techniqueRefundDone() {
        return techniqueRefundDone;
    }

    public void setTechniqueRefundDone(boolean done) {
        techniqueRefundDone = done;
        markChanged();
    }

    public void unlock(String armor, int slot) {
        unlocked.merge(armor, 1 << slot, (a, b) -> a | b);
        markChanged();
    }

    public void resetUnlocks(String armor) {
        unlocked.put(armor, 1); // T1 always free
        markChanged();
    }

    /** Highest mode the player may choose in a dungeon (0 Normal, 1 Hard, 2 Nightmare). */
    public int dungeonModeUnlocked(String dungeon) {
        return Math.min(2, dungeonClears.getOrDefault(dungeon, 0));
    }

    public void recordDungeonClear(String dungeon, int mode) {
        dungeonClears.merge(dungeon, mode + 1, Math::max);
        markChanged();
    }

    public int unlockedMask(String armor) {
        return unlocked.getOrDefault(armor, 0);
    }

    public long cooldownEnd(String technique) {
        return cooldowns.getOrDefault(technique, 0L);
    }

    public void setCooldownEnd(String technique, long gameTime) {
        cooldowns.put(technique, gameTime);
        markChanged();
    }

    public void clearCooldowns() {
        cooldowns.clear();
        markChanged();
    }

    public int masteryUses(String technique) {
        return masteryUses.getOrDefault(technique, 0);
    }

    public void addMasteryUse(String technique) {
        masteryUses.merge(technique, 1, Integer::sum);
        markChanged();
    }

    public int rerollsWithoutGold() {
        return rerollsWithoutGold;
    }

    public void setRerollsWithoutGold(int value) {
        rerollsWithoutGold = value;
        markChanged();
    }

    public String pendingReroll() {
        return pendingReroll;
    }

    public void setPendingReroll(String armor) {
        pendingReroll = armor == null ? "" : armor;
        markChanged();
    }

    public boolean greeted() {
        return greeted;
    }

    public void setGreeted(boolean greeted) {
        this.greeted = greeted;
        markChanged();
    }

    public boolean hasBuff(Buff buff, long gameTime) {
        Long end = buffs.get(buff);
        return end != null && end > gameTime;
    }

    /** Resets the player to a fresh state (admin command). */
    public void reset() {
        CompoundTag empty = new PlayerData().serializeNBT(null);
        deserializeNBT(null, empty);
        buffs.clear();
        markChanged();
    }

    // ---------------- NBT ----------------

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("cosmo", cosmo);
        tag.putFloat("stamina", stamina);
        tag.putInt("level", level);
        tag.putLong("xp", xp);
        tag.putInt("points", points);
        tag.putIntArray("attributes", attributes.clone());
        tag.putString("armor", armorId);
        tag.putBoolean("equipped", armorEquipped);
        CompoundTag unlockedTag = new CompoundTag();
        unlocked.forEach(unlockedTag::putInt);
        tag.put("unlocked", unlockedTag);
        CompoundTag clearsTag = new CompoundTag();
        dungeonClears.forEach(clearsTag::putInt);
        tag.put("dungeonClears", clearsTag);
        CompoundTag collectionTag = new CompoundTag();
        collection.forEach(id -> collectionTag.putBoolean(id, true));
        tag.put("collection", collectionTag);
        CompoundTag cooldownTag = new CompoundTag();
        cooldowns.forEach(cooldownTag::putLong);
        tag.put("cooldowns", cooldownTag);
        CompoundTag masteryTag = new CompoundTag();
        masteryUses.forEach(masteryTag::putInt);
        tag.put("mastery", masteryTag);
        tag.putInt("rerollsWithoutGold", rerollsWithoutGold);
        tag.putString("pendingReroll", pendingReroll);
        tag.putBoolean("greeted", greeted);
        tag.putBoolean("techniqueRefundDone", techniqueRefundDone);
        tag.putLong("flightUntil", flightUntil);
        tag.putBoolean("auraOn", auraOn);
        tag.putBoolean("seventhSense", seventhSense);
        tag.putInt("housesProgress", housesProgress);
        tag.putString("lastStatue", lastStatue);
        tag.putLong("dracmas", dracmas);
        CompoundTag gearTag = new CompoundTag();
        for (int i = 0; i < gear.length; i++) {
            if (gear[i] != null) {
                final int slot = i;
                com.cosmocraft.economy.Gear.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, gear[i]).result().ifPresent(t -> gearTag.put(String.valueOf(slot), t));
            }
        }
        tag.put("gear", gearTag);
        CompoundTag statueTag = new CompoundTag();
        statues.forEach(id -> statueTag.putBoolean(id, true));
        tag.put("statues", statueTag);
        tag.putLong("travelCooldown", travelCooldownEnd);
        tag.put("quests", quests.save());
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        cosmo = tag.getFloat("cosmo");
        stamina = tag.contains("stamina") ? tag.getFloat("stamina") : 100;
        level = Math.max(1, tag.getInt("level"));
        xp = tag.getLong("xp");
        points = tag.getInt("points");
        java.util.Arrays.fill(attributes, 0);
        if (tag.get("attributes") instanceof IntArrayTag arrayTag) {
            int[] values = arrayTag.getAsIntArray();
            System.arraycopy(values, 0, attributes, 0, Math.min(values.length, attributes.length));
        }
        armorId = tag.getString("armor");
        armorEquipped = tag.getBoolean("equipped");
        unlocked.clear();
        CompoundTag unlockedTag = tag.getCompound("unlocked");
        for (String key : unlockedTag.getAllKeys()) {
            unlocked.put(key, unlockedTag.getInt(key));
        }
        dungeonClears.clear();
        CompoundTag clearsTag = tag.getCompound("dungeonClears");
        for (String key : clearsTag.getAllKeys()) {
            dungeonClears.put(key, clearsTag.getInt(key));
        }
        collection.clear();
        collection.addAll(tag.getCompound("collection").getAllKeys());
        cooldowns.clear();
        CompoundTag cooldownTag = tag.getCompound("cooldowns");
        for (String key : cooldownTag.getAllKeys()) {
            cooldowns.put(key, cooldownTag.getLong(key));
        }
        masteryUses.clear();
        CompoundTag masteryTag = tag.getCompound("mastery");
        for (String key : masteryTag.getAllKeys()) {
            if (masteryTag.contains(key, Tag.TAG_INT)) {
                masteryUses.put(key, masteryTag.getInt(key));
            }
        }
        rerollsWithoutGold = tag.getInt("rerollsWithoutGold");
        pendingReroll = tag.getString("pendingReroll");
        greeted = tag.getBoolean("greeted");
        techniqueRefundDone = tag.getBoolean("techniqueRefundDone");
        flightUntil = tag.getLong("flightUntil");
        auraOn = tag.getBoolean("auraOn");
        seventhSense = tag.getBoolean("seventhSense");
        housesProgress = tag.getInt("housesProgress");
        lastStatue = tag.getString("lastStatue");
        dracmas = tag.getLong("dracmas");
        CompoundTag gearTag = tag.getCompound("gear");
        for (int i = 0; i < gear.length; i++) {
            gear[i] = gearTag.contains(String.valueOf(i))
                    ? com.cosmocraft.economy.Gear.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, gearTag.get(String.valueOf(i))).result().orElse(null) : null;
        }
        statues.clear();
        statues.addAll(tag.getCompound("statues").getAllKeys());
        travelCooldownEnd = tag.getLong("travelCooldown");
        quests.load(tag.getCompound("quests"));
        markChanged();
    }
}
