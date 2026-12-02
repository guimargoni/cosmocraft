package com.cosmocraft.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * The plate over the head of the other players (DESIGN: "Placa de nome"): Order, Sanctuary rank, name, level and a
 * red swords mark when the PvP mode is on. The server sends the tags of everyone when something changes.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class NamePlates {
    public record Tags(String order, int color, int rank, int level, boolean pvp) {}

    private static final Map<UUID, Tags> TAGS = new HashMap<>();
    private static final int[] RANK_COLORS = {0xA8A8A8, 0xD08A4A, 0xD8E0EA, 0xFFD54A};
    private static final String[] RANK_KEYS = {"rank.cosmocraft.aspirant", "rank.cosmocraft.bronze", "rank.cosmocraft.silver", "rank.cosmocraft.gold"};

    private NamePlates() {}

    public static void receive(CompoundTag root) {
        TAGS.clear();
        for (Tag raw : root.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            TAGS.put(t.getUUID("id"), new Tags(t.getString("order"), t.getInt("color"), t.getInt("rank"), t.getInt("level"), t.getBoolean("pvp")));
        }
    }

    public static Tags of(UUID player) {
        return TAGS.get(player);
    }

    @SubscribeEvent
    static void onNameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Tags tags = TAGS.get(player.getUUID());
        if (tags == null) {
            return;
        }
        MutableComponent plate = Component.empty();
        if (!tags.order().isEmpty()) {
            plate.append(Component.literal("[" + tags.order() + "] ").withStyle(Style.EMPTY.withColor(tags.color())));
        }
        int rank = Math.max(0, Math.min(RANK_KEYS.length - 1, tags.rank()));
        plate.append(Component.literal("[").append(Component.translatable(RANK_KEYS[rank])).append("] ").withStyle(Style.EMPTY.withColor(RANK_COLORS[rank])));
        plate.append(Component.literal(player.getGameProfile().getName()).withStyle(ChatFormatting.WHITE));
        plate.append(Component.translatable("plate.cosmocraft.level", tags.level()).withStyle(ChatFormatting.AQUA));
        if (tags.pvp()) {
            plate.append(Component.literal(" ⚔").withStyle(ChatFormatting.RED));
        }
        event.setContent(plate);
    }

    public static void clear() {
        TAGS.clear();
    }
}
