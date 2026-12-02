package com.cosmocraft.social;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Orders (guilds) of the server and the PvP ranking points, saved with the overworld. Membership lives here and
 * not on the player, so a member can be removed while offline.
 */
public class OrderData extends SavedData {
    private static final String NAME = "cosmocraft_orders";

    /** Role inside an Order, from the highest. */
    public enum Role {
        LEADER, VICE, VETERAN, MEMBER;

        public String key() {
            return "order.cosmocraft.role." + name().toLowerCase();
        }
    }

    public static final class Order {
        public final String id;
        public String name;
        /** Index of the colour in {@link Orders#COLORS}. */
        public int color;
        public final Map<UUID, Role> members = new LinkedHashMap<>();
        /** Names of the members, to list them while they are offline. */
        public final Map<UUID, String> names = new HashMap<>();

        Order(String id, String name, int color) {
            this.id = id;
            this.name = name;
            this.color = color;
        }

        public UUID leader() {
            for (var e : members.entrySet()) {
                if (e.getValue() == Role.LEADER) {
                    return e.getKey();
                }
            }
            return null;
        }
    }

    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final Map<UUID, String> memberOf = new HashMap<>();
    private final Map<UUID, Integer> pvpPoints = new HashMap<>();
    /** Name and level of every player seen, for the level board of the hub. */
    public record LevelEntry(String name, int level) {}
    private final Map<UUID, LevelEntry> levels = new HashMap<>();

    public static OrderData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(OrderData::new, OrderData::load, null), NAME);
    }

    public static String idOf(String name) {
        return name.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public Map<String, Order> orders() {
        return orders;
    }

    public Order byName(String name) {
        return orders.get(idOf(name));
    }

    public Order of(UUID player) {
        String id = memberOf.get(player);
        return id != null ? orders.get(id) : null;
    }

    public Order create(String name, int color, UUID leader, String leaderName) {
        Order order = new Order(idOf(name), name.trim(), color);
        orders.put(order.id, order);
        join(order, leader, leaderName, Role.LEADER);
        return order;
    }

    public void join(Order order, UUID player, String playerName, Role role) {
        order.members.put(player, role);
        order.names.put(player, playerName);
        memberOf.put(player, order.id);
        setDirty();
    }

    public void leave(UUID player) {
        Order order = of(player);
        memberOf.remove(player);
        if (order != null) {
            order.members.remove(player);
            order.names.remove(player);
        }
        setDirty();
    }

    public void disband(Order order) {
        for (UUID member : order.members.keySet()) {
            memberOf.remove(member);
        }
        orders.remove(order.id);
        setDirty();
    }

    public Map<UUID, LevelEntry> levels() {
        return levels;
    }

    public void noteLevel(UUID player, String name, int level) {
        LevelEntry old = levels.get(player);
        if (old == null || old.level() != level || !old.name().equals(name)) {
            levels.put(player, new LevelEntry(name, level));
            setDirty();
        }
    }

    public Map<UUID, Integer> pvpRanking() {
        return pvpPoints;
    }

    public int pvpPoints(UUID player) {
        return pvpPoints.getOrDefault(player, 0);
    }

    public void addPvpPoints(UUID player, int points) {
        pvpPoints.merge(player, points, Integer::sum);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Order order : orders.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("name", order.name);
            t.putInt("color", order.color);
            ListTag members = new ListTag();
            order.members.forEach((id, role) -> {
                CompoundTag m = new CompoundTag();
                m.putUUID("id", id);
                m.putString("role", role.name());
                m.putString("name", order.names.getOrDefault(id, "?"));
                members.add(m);
            });
            t.put("members", members);
            list.add(t);
        }
        tag.put("orders", list);
        CompoundTag points = new CompoundTag();
        pvpPoints.forEach((id, p) -> points.putInt(id.toString(), p));
        tag.put("pvpPoints", points);
        CompoundTag lv = new CompoundTag();
        levels.forEach((id, e) -> {
            CompoundTag t = new CompoundTag();
            t.putString("name", e.name());
            t.putInt("level", e.level());
            lv.put(id.toString(), t);
        });
        tag.put("levels", lv);
        return tag;
    }

    private static OrderData load(CompoundTag tag, HolderLookup.Provider provider) {
        OrderData data = new OrderData();
        for (Tag raw : tag.getList("orders", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            Order order = new Order(idOf(t.getString("name")), t.getString("name"), t.getInt("color"));
            data.orders.put(order.id, order);
            for (Tag rawMember : t.getList("members", Tag.TAG_COMPOUND)) {
                CompoundTag m = (CompoundTag) rawMember;
                UUID id = m.getUUID("id");
                Role role;
                try {
                    role = Role.valueOf(m.getString("role"));
                } catch (IllegalArgumentException e) {
                    role = Role.MEMBER;
                }
                order.members.put(id, role);
                order.names.put(id, m.getString("name"));
                data.memberOf.put(id, order.id);
            }
        }
        CompoundTag points = tag.getCompound("pvpPoints");
        for (String key : points.getAllKeys()) {
            try {
                data.pvpPoints.put(UUID.fromString(key), points.getInt(key));
            } catch (IllegalArgumentException ignored) {
                // a broken entry is skipped
            }
        }
        CompoundTag lv = tag.getCompound("levels");
        for (String key : lv.getAllKeys()) {
            try {
                CompoundTag t = lv.getCompound(key);
                data.levels.put(UUID.fromString(key), new LevelEntry(t.getString("name"), t.getInt("level")));
            } catch (IllegalArgumentException ignored) {
                // a broken entry is skipped
            }
        }
        return data;
    }
}
