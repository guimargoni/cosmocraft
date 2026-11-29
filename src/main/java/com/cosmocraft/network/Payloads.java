package com.cosmocraft.network;

import com.cosmocraft.Cosmocraft;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Every payload of the mod. They are registered in {@link ModNetwork}. */
public final class Payloads {
    private Payloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
        return new CustomPacketPayload.Type<>(Cosmocraft.id(name));
    }

    // ================= server -> client =================

    /** Full copy of the player data, sent when it changes. */
    public record SyncData(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<SyncData> TYPE = typeOf("sync_data");
        public static final StreamCodec<ByteBuf, SyncData> CODEC = ByteBufCodecs.COMPOUND_TAG.map(SyncData::new, SyncData::tag);

        @Override
        public Type<SyncData> type() {
            return TYPE;
        }
    }

    /** A visual effect. See {@link VfxType}. */
    public record Vfx(int kind, int entityId, double x, double y, double z, float dx, float dy, float dz,
                      int color, float scale, int duration, String text) implements CustomPacketPayload {
        public static final Type<Vfx> TYPE = typeOf("vfx");
        public static final StreamCodec<FriendlyByteBuf, Vfx> CODEC = StreamCodec.of((buf, v) -> {
            buf.writeVarInt(v.kind);
            buf.writeVarInt(v.entityId + 1);
            buf.writeDouble(v.x);
            buf.writeDouble(v.y);
            buf.writeDouble(v.z);
            buf.writeFloat(v.dx);
            buf.writeFloat(v.dy);
            buf.writeFloat(v.dz);
            buf.writeInt(v.color);
            buf.writeFloat(v.scale);
            buf.writeVarInt(v.duration);
            buf.writeUtf(v.text, 256);
        }, buf -> new Vfx(buf.readVarInt(), buf.readVarInt() - 1, buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readFloat(), buf.readVarInt(), buf.readUtf(256)));

        public VfxType vfxType() {
            VfxType[] values = VfxType.values();
            return kind >= 0 && kind < values.length ? values[kind] : VfxType.IMPACT;
        }

        @Override
        public Type<Vfx> type() {
            return TYPE;
        }
    }

    /** Opens the Grand Master dialog. */
    public record OpenMaster(int entityId, boolean hasArmor) implements CustomPacketPayload {
        public static final Type<OpenMaster> TYPE = typeOf("open_master");
        public static final StreamCodec<ByteBuf, OpenMaster> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OpenMaster::entityId, ByteBufCodecs.BOOL, OpenMaster::hasArmor, OpenMaster::new);

        @Override
        public Type<OpenMaster> type() {
            return TYPE;
        }
    }

    /**
     * Result of a roulette spin, already decided by the server.
     *
     * @param reroll  true when it came from a Destiny Stone (the player must choose)
     * @param current armor kept if the player refuses the new one
     */
    public record RouletteResult(String armorId, boolean reroll, String current, boolean pity) implements CustomPacketPayload {
        public static final Type<RouletteResult> TYPE = typeOf("roulette_result");
        public static final StreamCodec<ByteBuf, RouletteResult> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, RouletteResult::armorId, ByteBufCodecs.BOOL, RouletteResult::reroll,
                ByteBufCodecs.STRING_UTF8, RouletteResult::current, ByteBufCodecs.BOOL, RouletteResult::pity, RouletteResult::new);

        @Override
        public Type<RouletteResult> type() {
            return TYPE;
        }
    }

    // ================= client -> server =================

    /** Technique key pressed (slot 0..4). */
    public record UseTechnique(int slot) implements CustomPacketPayload {
        public static final Type<UseTechnique> TYPE = typeOf("use_technique");
        public static final StreamCodec<ByteBuf, UseTechnique> CODEC = ByteBufCodecs.VAR_INT.map(UseTechnique::new, UseTechnique::slot);

        @Override
        public Type<UseTechnique> type() {
            return TYPE;
        }
    }

    /** Universal movement request. action 0 = dash, 1 = Cosmo jump. (dx, dz) = wanted horizontal direction. */
    public record Movement(int action, float dx, float dz) implements CustomPacketPayload {
        public static final int DASH = 0;
        public static final int COSMO_JUMP = 1;
        public static final Type<Movement> TYPE = typeOf("movement");
        public static final StreamCodec<ByteBuf, Movement> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Movement::action, ByteBufCodecs.FLOAT, Movement::dx, ByteBufCodecs.FLOAT, Movement::dz, Movement::new);

        @Override
        public Type<Movement> type() {
            return TYPE;
        }
    }

    /** Spend one point in an attribute. */
    public record SpendPoint(int attribute) implements CustomPacketPayload {
        public static final Type<SpendPoint> TYPE = typeOf("spend_point");
        public static final StreamCodec<ByteBuf, SpendPoint> CODEC = ByteBufCodecs.VAR_INT.map(SpendPoint::new, SpendPoint::attribute);

        @Override
        public Type<SpendPoint> type() {
            return TYPE;
        }
    }

    /** Unlock a technique slot of the current armor. */
    public record UnlockTechnique(int slot) implements CustomPacketPayload {
        public static final Type<UnlockTechnique> TYPE = typeOf("unlock_technique");
        public static final StreamCodec<ByteBuf, UnlockTechnique> CODEC = ByteBufCodecs.VAR_INT.map(UnlockTechnique::new, UnlockTechnique::slot);

        @Override
        public Type<UnlockTechnique> type() {
            return TYPE;
        }
    }

    /** Put on or store the armor (R key). */
    public record ToggleArmor() implements CustomPacketPayload {
        public static final ToggleArmor INSTANCE = new ToggleArmor();
        public static final Type<ToggleArmor> TYPE = typeOf("toggle_armor");
        public static final StreamCodec<ByteBuf, ToggleArmor> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<ToggleArmor> type() {
            return TYPE;
        }
    }

    /** "Yes, awaken my Cosmo" in the Grand Master dialog. */
    public record Awaken(int masterId) implements CustomPacketPayload {
        public static final Type<Awaken> TYPE = typeOf("awaken");
        public static final StreamCodec<ByteBuf, Awaken> CODEC = ByteBufCodecs.VAR_INT.map(Awaken::new, Awaken::masterId);

        @Override
        public Type<Awaken> type() {
            return TYPE;
        }
    }

    /** Choice after a reroll: keep the new armor or the current one. */
    public record RerollChoice(boolean keepNew) implements CustomPacketPayload {
        public static final Type<RerollChoice> TYPE = typeOf("reroll_choice");
        public static final StreamCodec<ByteBuf, RerollChoice> CODEC = ByteBufCodecs.BOOL.map(RerollChoice::new, RerollChoice::keepNew);

        @Override
        public Type<RerollChoice> type() {
            return TYPE;
        }
    }
}
