package com.cosmocraft.world;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * World-wide data of the mod, saved with the overworld: Athena statues (for fast travel and the map)
 * and named anchors (where NPCs of the campaign stand, used by quest markers).
 */
public class WorldData extends SavedData {
    private static final String NAME = "cosmocraft_world";

    /** A fast travel statue. {@code name} is a translation key. */
    public record Statue(String id, String name, GlobalPos pos) {}

    private final Map<String, Statue> statues = new LinkedHashMap<>();
    private final Map<String, GlobalPos> anchors = new LinkedHashMap<>();
    private boolean prologueBuilt = false;
    private boolean altarBuilt = false;
    private int dungeonInstances = 0;
    /** One-time fixes already applied to this world. */
    private final java.util.Set<String> flags = new java.util.HashSet<>();

    public static WorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(WorldData::new, WorldData::load, null), NAME);
    }

    public Map<String, Statue> statues() {
        return statues;
    }

    public Statue statue(String id) {
        return statues.get(id);
    }

    public void putStatue(Statue statue) {
        statues.put(statue.id(), statue);
        setDirty();
    }

    public GlobalPos anchor(String name) {
        return anchors.get(name);
    }

    public void putAnchor(String name, GlobalPos pos) {
        anchors.put(name, pos);
        setDirty();
    }

    public boolean prologueBuilt() {
        return prologueBuilt;
    }

    public void setPrologueBuilt(boolean built) {
        prologueBuilt = built;
        setDirty();
    }

    public boolean altarBuilt() {
        return altarBuilt;
    }

    public void setAltarBuilt(boolean built) {
        altarBuilt = built;
        setDirty();
    }

    /** Next free slot of the dungeon dimension (each run gets its own island). */
    public int nextDungeonInstance() {
        dungeonInstances++;
        setDirty();
        return dungeonInstances;
    }

    public boolean flag(String name) {
        return flags.contains(name);
    }

    public void setFlag(String name) {
        flags.add(name);
        setDirty();
    }

    public void clearFlag(String name) {
        flags.remove(name);
        setDirty();
    }

    // ---------------- save ----------------

    private static CompoundTag writePos(GlobalPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", pos.dimension().location().toString());
        tag.putLong("pos", pos.pos().asLong());
        return tag;
    }

    private static GlobalPos readPos(CompoundTag tag) {
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dim")));
        return GlobalPos.of(dim, BlockPos.of(tag.getLong("pos")));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag statueTag = new CompoundTag();
        statues.forEach((id, s) -> {
            CompoundTag t = writePos(s.pos());
            t.putString("name", s.name());
            statueTag.put(id, t);
        });
        tag.put("statues", statueTag);
        CompoundTag anchorTag = new CompoundTag();
        anchors.forEach((name, pos) -> anchorTag.put(name, writePos(pos)));
        tag.put("anchors", anchorTag);
        tag.putBoolean("prologueBuilt", prologueBuilt);
        tag.putBoolean("altarBuilt", altarBuilt);
        tag.putInt("dungeonInstances", dungeonInstances);
        net.minecraft.nbt.ListTag flagTag = new net.minecraft.nbt.ListTag();
        flags.forEach(f -> flagTag.add(net.minecraft.nbt.StringTag.valueOf(f)));
        tag.put("flags", flagTag);
        return tag;
    }

    private static WorldData load(CompoundTag tag, HolderLookup.Provider provider) {
        WorldData data = new WorldData();
        CompoundTag statueTag = tag.getCompound("statues");
        for (String id : statueTag.getAllKeys()) {
            CompoundTag t = statueTag.getCompound(id);
            data.statues.put(id, new Statue(id, t.getString("name"), readPos(t)));
        }
        CompoundTag anchorTag = tag.getCompound("anchors");
        for (String name : anchorTag.getAllKeys()) {
            data.anchors.put(name, readPos(anchorTag.getCompound(name)));
        }
        data.prologueBuilt = tag.getBoolean("prologueBuilt");
        data.altarBuilt = tag.getBoolean("altarBuilt");
        data.dungeonInstances = tag.getInt("dungeonInstances");
        tag.getList("flags", 8).forEach(t -> data.flags.add(t.getAsString()));
        return data;
    }
}
