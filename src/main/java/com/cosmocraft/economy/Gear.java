package com.cosmocraft.economy;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * A Cosmo item (DESIGN: "Elementos de RPG"): amulet, bracelet or relic with a rarity and rolled bonuses.
 * Stored as a data component on the item and inside the player data when equipped.
 */
public record Gear(int slot, int rarity, List<Stat> stats, int lore) {

    public enum Slot { AMULET, BRACELET, RELIC }

    public enum Rarity {
        COMMON(ChatFormatting.WHITE, 0xFFFFFF), RARE(ChatFormatting.BLUE, 0x5A8CFF), EPIC(ChatFormatting.DARK_PURPLE, 0xB45AFF),
        LEGENDARY(ChatFormatting.GOLD, 0xFFC93C);

        public final ChatFormatting formatting;
        public final int color;

        Rarity(ChatFormatting formatting, int color) {
            this.formatting = formatting;
            this.color = color;
        }

        public Component displayName() {
            return Component.translatable("rarity.cosmocraft." + name().toLowerCase()).withStyle(formatting);
        }
    }

    public enum StatType {
        MAX_COSMO(8, false), COSMO_REGEN(0.4f, false), COOLDOWN(0.03f, true), COSMO_DAMAGE(0.04f, true),
        HEALTH(1.5f, false), DEFENSE(0.8f, false), SPEED(0.015f, true);

        /** Base value of one roll for a common item. */
        public final float base;
        public final boolean percent;

        StatType(float base, boolean percent) {
            this.base = base;
            this.percent = percent;
        }
    }

    public record Stat(int type, float value) {
        public static final Codec<Stat> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("type").forGetter(Stat::type),
                Codec.FLOAT.fieldOf("value").forGetter(Stat::value)).apply(i, Stat::new));
        public static final StreamCodec<ByteBuf, Stat> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Stat::type, ByteBufCodecs.FLOAT, Stat::value, Stat::new);

        public StatType statType() {
            StatType[] values = StatType.values();
            return values[Math.max(0, Math.min(values.length - 1, type))];
        }

        public net.minecraft.network.chat.MutableComponent describe() {
            StatType t = statType();
            String number = t.percent ? String.format("+%.0f%%", value * 100) : value < 2 ? String.format("+%.1f", value) : String.format("+%.0f", value);
            return Component.literal(number + " ").append(Component.translatable("stat.cosmocraft." + t.name().toLowerCase()));
        }
    }

    public static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("slot").forGetter(Gear::slot),
            Codec.INT.fieldOf("rarity").forGetter(Gear::rarity),
            Stat.CODEC.listOf().fieldOf("stats").forGetter(Gear::stats),
            Codec.INT.fieldOf("lore").forGetter(Gear::lore)).apply(i, Gear::new));

    public static final StreamCodec<ByteBuf, Gear> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Gear::slot, ByteBufCodecs.VAR_INT, Gear::rarity,
            Stat.STREAM_CODEC.apply(ByteBufCodecs.list()), Gear::stats, ByteBufCodecs.VAR_INT, Gear::lore, Gear::new);

    public Slot slotType() {
        return Slot.values()[Math.max(0, Math.min(2, slot))];
    }

    public Rarity rarityType() {
        return Rarity.values()[Math.max(0, Math.min(3, rarity))];
    }

    /** Sum of one stat on this item. */
    public float get(StatType type) {
        float sum = 0;
        for (Stat s : stats) {
            if (s.statType() == type) {
                sum += s.value;
            }
        }
        return sum;
    }

    /** Rolls a new item: more and stronger bonuses with the rarity. */
    public static Gear roll(Slot slot, Rarity rarity, RandomSource random) {
        int count = rarity.ordinal() + 1;
        float power = 1 + rarity.ordinal() * 0.6f;
        List<StatType> pool = new ArrayList<>(List.of(StatType.values()));
        List<Stat> stats = new ArrayList<>();
        for (int i = 0; i < count && !pool.isEmpty(); i++) {
            StatType type = pool.remove(random.nextInt(pool.size()));
            float value = type.base * power * (0.8f + random.nextFloat() * 0.6f);
            stats.add(new Stat(type.ordinal(), value));
        }
        return new Gear(slot.ordinal(), rarity.ordinal(), List.copyOf(stats), random.nextInt(6));
    }

    /** Rarity by weights (common 60, rare 28, epic 10, legendary 2), shifted up by luck (0..3). */
    public static Rarity rollRarity(RandomSource random, int luck) {
        int r = random.nextInt(100) + luck * 12;
        return r >= 98 ? Rarity.LEGENDARY : r >= 88 ? Rarity.EPIC : r >= 60 ? Rarity.RARE : Rarity.COMMON;
    }

    public Component name() {
        return Component.translatable("item.cosmocraft.cosmo_" + slotType().name().toLowerCase() + ".gear." + lore).withStyle(rarityType().formatting);
    }
}
