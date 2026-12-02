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

    /** Server -> client: Order, rank, level and PvP mode of every player online, for the plates over the heads. */
    public record PlayerTags(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<PlayerTags> TYPE = typeOf("player_tags");
        public static final StreamCodec<ByteBuf, PlayerTags> CODEC = ByteBufCodecs.COMPOUND_TAG.map(PlayerTags::new, PlayerTags::tag);

        @Override
        public Type<PlayerTags> type() {
            return TYPE;
        }
    }

    /** Server -> client: the whole player Market and the mailbox of the player. */
    public record MarketPage(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<MarketPage> TYPE = typeOf("market_page");
        public static final StreamCodec<ByteBuf, MarketPage> CODEC = ByteBufCodecs.COMPOUND_TAG.map(MarketPage::new, MarketPage::tag);

        @Override
        public Type<MarketPage> type() {
            return TYPE;
        }
    }

    /** Client -> server: send me the Market (the screen opened). */
    public record MarketQuery() implements CustomPacketPayload {
        public static final MarketQuery INSTANCE = new MarketQuery();
        public static final Type<MarketQuery> TYPE = typeOf("market_query");
        public static final StreamCodec<ByteBuf, MarketQuery> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<MarketQuery> type() {
            return TYPE;
        }
    }

    /** Client -> server: buy, cancel, list (inventory slot, count, price) or collect from the mailbox. See {@link com.cosmocraft.economy.Market}. */
    public record MarketAction(int action, long id, int slot, int count, long price) implements CustomPacketPayload {
        public static final Type<MarketAction> TYPE = typeOf("market_action");
        public static final StreamCodec<ByteBuf, MarketAction> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, MarketAction::action, ByteBufCodecs.VAR_LONG, MarketAction::id, ByteBufCodecs.VAR_INT, MarketAction::slot,
                ByteBufCodecs.VAR_INT, MarketAction::count, ByteBufCodecs.VAR_LONG, MarketAction::price, MarketAction::new);

        @Override
        public Type<MarketAction> type() {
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
        public static final int WALL_RUN = 2;
        public static final int LANDING = 3;
        public static final int OPEN_MAP = 4;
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

    /** Server -> client: open the altar screen. {@code unlocked} = highest mode open; party = names, one per line. */
    public record OpenAltar(int unlocked, boolean hasKey, String party, int recNormal, int recHard, int recNightmare) implements CustomPacketPayload {
        public static final Type<OpenAltar> TYPE = typeOf("open_altar");
        public static final StreamCodec<ByteBuf, OpenAltar> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OpenAltar::unlocked, ByteBufCodecs.BOOL, OpenAltar::hasKey, ByteBufCodecs.STRING_UTF8, OpenAltar::party,
                ByteBufCodecs.VAR_INT, OpenAltar::recNormal, ByteBufCodecs.VAR_INT, OpenAltar::recHard, ByteBufCodecs.VAR_INT, OpenAltar::recNightmare,
                OpenAltar::new);

        public int[] recommended() {
            return new int[] {recNormal, recHard, recNightmare};
        }

        @Override
        public Type<OpenAltar> type() {
            return TYPE;
        }
    }

    /** Client -> server: enter the dungeon of the nearby altar in a mode. */
    public record EnterDungeon(int mode) implements CustomPacketPayload {
        public static final Type<EnterDungeon> TYPE = typeOf("enter_dungeon");
        public static final StreamCodec<ByteBuf, EnterDungeon> CODEC = ByteBufCodecs.VAR_INT.map(EnterDungeon::new, EnterDungeon::mode);

        @Override
        public Type<EnterDungeon> type() {
            return TYPE;
        }
    }

    /** Server -> client: Shaka takes a sense for a while (1 = hearing: no sound, 2 = touch: no HUD). */
    public record Senses(int sense, int ticks) implements CustomPacketPayload {
        public static final Type<Senses> TYPE = typeOf("senses");
        public static final StreamCodec<ByteBuf, Senses> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Senses::sense, ByteBufCodecs.VAR_INT, Senses::ticks, Senses::new);

        @Override
        public Type<Senses> type() {
            return TYPE;
        }
    }

    /** Server -> client: the Fire Clock of the 12 Houses (start = Long.MIN_VALUE hides it). */
    public record FireClock(long start, int flameSeconds, int houses) implements CustomPacketPayload {
        public static final Type<FireClock> TYPE = typeOf("fire_clock");
        public static final StreamCodec<ByteBuf, FireClock> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, FireClock::start, ByteBufCodecs.VAR_INT, FireClock::flameSeconds, ByteBufCodecs.VAR_INT, FireClock::houses, FireClock::new);

        @Override
        public Type<FireClock> type() {
            return TYPE;
        }
    }

    /** Client -> server: special modes (0 = toggle the Cosmo Aura, 1 = Cosmo Burst, 2 = Seventh Sense). */
    public record CosmoMode(int action) implements CustomPacketPayload {
        public static final Type<CosmoMode> TYPE = typeOf("cosmo_mode");
        public static final StreamCodec<ByteBuf, CosmoMode> CODEC = ByteBufCodecs.VAR_INT.map(CosmoMode::new, CosmoMode::action);

        @Override
        public Type<CosmoMode> type() {
            return TYPE;
        }
    }

    /**
     * Server -> client: show the travel loading screen (tips and a little fight) until the destination is ready.
     * {@code destination} = translation key of the place; x/z = where the player lands; {@code dimension} = its id.
     */
    public record TravelLoading(String destination, String dimension, int x, int z) implements CustomPacketPayload {
        public static final Type<TravelLoading> TYPE = typeOf("travel_loading");
        public static final StreamCodec<ByteBuf, TravelLoading> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, TravelLoading::destination, ByteBufCodecs.STRING_UTF8, TravelLoading::dimension,
                ByteBufCodecs.VAR_INT, TravelLoading::x, ByteBufCodecs.VAR_INT, TravelLoading::z, TravelLoading::new);

        @Override
        public Type<TravelLoading> type() {
            return TYPE;
        }
    }

    /** Server -> client: the player died in a dungeon, ask whether to stay or give up. */
    public record DungeonDeath() implements CustomPacketPayload {
        public static final DungeonDeath INSTANCE = new DungeonDeath();
        public static final Type<DungeonDeath> TYPE = typeOf("dungeon_death");
        public static final StreamCodec<ByteBuf, DungeonDeath> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<DungeonDeath> type() {
            return TYPE;
        }
    }

    /** Client -> server: give up the dungeon and go home. */
    public record DungeonGiveUp() implements CustomPacketPayload {
        public static final DungeonGiveUp INSTANCE = new DungeonGiveUp();
        public static final Type<DungeonGiveUp> TYPE = typeOf("dungeon_give_up");
        public static final StreamCodec<ByteBuf, DungeonGiveUp> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<DungeonGiveUp> type() {
            return TYPE;
        }
    }

    /** Client -> server: wear a cloth of the collection (album). The server checks ownership and place. */
    public record WearCollected(String armorId) implements CustomPacketPayload {
        public static final Type<WearCollected> TYPE = typeOf("wear_collected");
        public static final StreamCodec<ByteBuf, WearCollected> CODEC = ByteBufCodecs.STRING_UTF8.map(WearCollected::new, WearCollected::armorId);

        @Override
        public Type<WearCollected> type() {
            return TYPE;
        }
    }

    /** Client -> server: the player closed the dialog of an NPC (the host starts the fight only then). */
    /** A button of the hub people: "reroll" at the Oracle of the Fire Clock. */
    public record HubAction(String action) implements CustomPacketPayload {
        public static final Type<HubAction> TYPE = typeOf("hub_action");
        public static final StreamCodec<ByteBuf, HubAction> CODEC = ByteBufCodecs.STRING_UTF8.map(HubAction::new, HubAction::action);

        @Override
        public Type<HubAction> type() {
            return TYPE;
        }
    }

    public record DialogClosed(String npc) implements CustomPacketPayload {
        public static final Type<DialogClosed> TYPE = typeOf("dialog_closed");
        public static final StreamCodec<ByteBuf, DialogClosed> CODEC = ByteBufCodecs.STRING_UTF8.map(DialogClosed::new, DialogClosed::npc);

        @Override
        public Type<DialogClosed> type() {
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

    // ================= Phase 3 =================

    /** NPC dialog with one line of text (translation key). */
    public record OpenDialog(int entityId, String npc, String textKey) implements CustomPacketPayload {
        public static final Type<OpenDialog> TYPE = typeOf("open_dialog");
        public static final StreamCodec<ByteBuf, OpenDialog> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OpenDialog::entityId, ByteBufCodecs.STRING_UTF8, OpenDialog::npc,
                ByteBufCodecs.STRING_UTF8, OpenDialog::textKey, OpenDialog::new);

        @Override
        public Type<OpenDialog> type() {
            return TYPE;
        }
    }

    /** Opens the fast travel map. {@code fromStatue} = id of the statue used ("" = opened with the key). */
    public record OpenMap(String fromStatue) implements CustomPacketPayload {
        public static final Type<OpenMap> TYPE = typeOf("open_map");
        public static final StreamCodec<ByteBuf, OpenMap> CODEC = ByteBufCodecs.STRING_UTF8.map(OpenMap::new, OpenMap::fromStatue);

        @Override
        public Type<OpenMap> type() {
            return TYPE;
        }
    }

    /** Travel to an activated statue. */
    public record Travel(String statueId) implements CustomPacketPayload {
        public static final Type<Travel> TYPE = typeOf("travel");
        public static final StreamCodec<ByteBuf, Travel> CODEC = ByteBufCodecs.STRING_UTF8.map(Travel::new, Travel::statueId);

        @Override
        public Type<Travel> type() {
            return TYPE;
        }
    }

    /** Guard started (true) or released (false). */
    public record Guard(boolean active) implements CustomPacketPayload {
        public static final Type<Guard> TYPE = typeOf("guard");
        public static final StreamCodec<ByteBuf, Guard> CODEC = ByteBufCodecs.BOOL.map(Guard::new, Guard::active);

        @Override
        public Type<Guard> type() {
            return TYPE;
        }
    }

    /** Choose the quest shown in the tracker. */
    public record TrackQuest(String questId) implements CustomPacketPayload {
        public static final Type<TrackQuest> TYPE = typeOf("track_quest");
        public static final StreamCodec<ByteBuf, TrackQuest> CODEC = ByteBufCodecs.STRING_UTF8.map(TrackQuest::new, TrackQuest::questId);

        @Override
        public Type<TrackQuest> type() {
            return TYPE;
        }
    }

    // ================= Economy =================

    /** Buy or sell in the Shop. quantity -1 = sell all. */
    public record ShopTrade(String item, int category, int quantity, boolean buy) implements CustomPacketPayload {
        public static final Type<ShopTrade> TYPE = typeOf("shop_trade");
        public static final StreamCodec<ByteBuf, ShopTrade> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ShopTrade::item, ByteBufCodecs.VAR_INT, ShopTrade::category,
                ByteBufCodecs.INT, ShopTrade::quantity, ByteBufCodecs.BOOL, ShopTrade::buy, ShopTrade::new);

        @Override
        public Type<ShopTrade> type() {
            return TYPE;
        }
    }

    /** Craft a recipe of the mod's crafting menu. */
    public record Craft(String recipe) implements CustomPacketPayload {
        public static final Type<Craft> TYPE = typeOf("craft");
        public static final StreamCodec<ByteBuf, Craft> CODEC = ByteBufCodecs.STRING_UTF8.map(Craft::new, Craft::recipe);

        @Override
        public Type<Craft> type() {
            return TYPE;
        }
    }

    /** Take off the Cosmo item of a slot (0 amulet, 1 bracelet, 2 relic). */
    /** Server -> client: level of a monster, shown on its health bar. */
    public record MobLevel(int entityId, int level) implements CustomPacketPayload {
        public static final Type<MobLevel> TYPE = typeOf("mob_level");
        public static final StreamCodec<ByteBuf, MobLevel> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, MobLevel::entityId, ByteBufCodecs.VAR_INT, MobLevel::level, MobLevel::new);

        @Override
        public Type<MobLevel> type() {
            return TYPE;
        }
    }

    public record UnequipGear(int slot) implements CustomPacketPayload {
        public static final Type<UnequipGear> TYPE = typeOf("unequip_gear");
        public static final StreamCodec<ByteBuf, UnequipGear> CODEC = ByteBufCodecs.VAR_INT.map(UnequipGear::new, UnequipGear::slot);

        @Override
        public Type<UnequipGear> type() {
            return TYPE;
        }
    }
}
