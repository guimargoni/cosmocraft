package com.cosmocraft.economy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The player Market and the mailboxes, saved with the overworld (DESIGN: "Moeda e lojas"). A listing holds the
 * item itself until it is bought, cancelled or expires; the mailbox holds what a player has to collect (unsold
 * items, bought items that did not fit, Dracmas of sales made while offline).
 */
public class MarketData extends SavedData {
    private static final String NAME = "cosmocraft_market";

    public record Listing(long id, UUID seller, String sellerName, ItemStack stack, long price, long created) {}

    /** Something waiting in a mailbox: an item, or Dracmas (empty stack), with the reason as a translation key. */
    public record Mail(long id, ItemStack stack, long dracmas, String reason, String other, long created) {}

    private final Map<Long, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, List<Mail>> mail = new HashMap<>();
    private long nextId = 1;

    public static MarketData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(MarketData::new, MarketData::load, null), NAME);
    }

    public Map<Long, Listing> listings() {
        return listings;
    }

    public Listing add(UUID seller, String sellerName, ItemStack stack, long price, long now) {
        Listing listing = new Listing(nextId++, seller, sellerName, stack, price, now);
        listings.put(listing.id(), listing);
        setDirty();
        return listing;
    }

    public Listing remove(long id) {
        Listing listing = listings.remove(id);
        setDirty();
        return listing;
    }

    public List<Mail> mailOf(UUID player) {
        return mail.getOrDefault(player, List.of());
    }

    public void send(UUID player, ItemStack stack, long dracmas, String reason, String other, long now) {
        mail.computeIfAbsent(player, k -> new ArrayList<>()).add(new Mail(nextId++, stack, dracmas, reason, other, now));
        setDirty();
    }

    public Mail take(UUID player, long id) {
        List<Mail> box = mail.get(player);
        if (box == null) {
            return null;
        }
        for (int i = 0; i < box.size(); i++) {
            if (box.get(i).id() == id) {
                Mail m = box.remove(i);
                setDirty();
                return m;
            }
        }
        return null;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putLong("nextId", nextId);
        ListTag list = new ListTag();
        for (Listing l : listings.values()) {
            CompoundTag t = new CompoundTag();
            t.putLong("id", l.id());
            t.putUUID("seller", l.seller());
            t.putString("sellerName", l.sellerName());
            t.put("stack", l.stack().save(provider));
            t.putLong("price", l.price());
            t.putLong("created", l.created());
            list.add(t);
        }
        tag.put("listings", list);
        CompoundTag boxes = new CompoundTag();
        mail.forEach((player, box) -> {
            ListTag b = new ListTag();
            for (Mail m : box) {
                CompoundTag t = new CompoundTag();
                t.putLong("id", m.id());
                if (!m.stack().isEmpty()) {
                    t.put("stack", m.stack().save(provider));
                }
                t.putLong("dracmas", m.dracmas());
                t.putString("reason", m.reason());
                t.putString("other", m.other());
                t.putLong("created", m.created());
                b.add(t);
            }
            boxes.put(player.toString(), b);
        });
        tag.put("mail", boxes);
        return tag;
    }

    private static MarketData load(CompoundTag tag, HolderLookup.Provider provider) {
        MarketData data = new MarketData();
        data.nextId = Math.max(1, tag.getLong("nextId"));
        for (Tag raw : tag.getList("listings", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            ItemStack stack = ItemStack.parseOptional(provider, t.getCompound("stack"));
            if (stack.isEmpty()) {
                continue;
            }
            Listing l = new Listing(t.getLong("id"), t.getUUID("seller"), t.getString("sellerName"), stack, t.getLong("price"), t.getLong("created"));
            data.listings.put(l.id(), l);
        }
        CompoundTag boxes = tag.getCompound("mail");
        for (String key : boxes.getAllKeys()) {
            UUID player;
            try {
                player = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            List<Mail> box = new ArrayList<>();
            for (Tag raw : boxes.getList(key, Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) raw;
                ItemStack stack = t.contains("stack") ? ItemStack.parseOptional(provider, t.getCompound("stack")) : ItemStack.EMPTY;
                box.add(new Mail(t.getLong("id"), stack, t.getLong("dracmas"), t.getString("reason"), t.getString("other"), t.getLong("created")));
            }
            data.mail.put(player, box);
        }
        return data;
    }
}
