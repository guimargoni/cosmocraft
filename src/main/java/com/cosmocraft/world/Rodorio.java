package com.cosmocraft.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.economy.Economy;
import com.cosmocraft.entity.VillagerNpc;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.quest.Quest;
import com.cosmocraft.quest.QuestManager;
import com.cosmocraft.quest.Quests;
import com.cosmocraft.world.act1.Act1Builder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The people of Rodorio (user feedback of 01/12/2026: "the game is poor in NPCs"): who they are, where they work
 * and live, what they say, and their small side quests. The places match {@link RodorioBuilder}.
 */
public final class Rodorio {
    public static final String FLAG = "rodorio_people";

    /** A person: where it works by day and sleeps at night (x, z from the statue), how far it strolls. */
    private record Person(String role, int workX, int workY, int workZ, int homeX, int homeY, int homeZ, int wander, boolean nightOwl, String anchor) {}

    private static final Person[] PEOPLE = {
            new Person("smith", 12, 0, -12, 12, 0, -12, 1, false, "smith"),
            new Person("baker", 17, 0, -6, 22, 0, -12, 0, false, "baker"),
            new Person("fishmonger", 27, 0, -6, 31, 0, -12, 0, false, null),
            new Person("tailor", 13, 0, 11, 13, 0, 16, 2, false, "tailor"),
            new Person("innkeeper", -20, 0, -2, -20, 0, -2, 0, true, "innkeeper"),
            new Person("elder", -6, 0, -3, -14, 0, -14, 1, false, null),
            new Person("priestess", 0, 1, -17, 0, 1, -17, 1, true, null),
            new Person("guard_east1", 39, 0, 1, 39, 0, 1, 0, true, null),
            new Person("guard_east2", 39, 0, 7, 39, 0, 7, 0, true, null),
            new Person("boy", 2, 0, 4, 0, 0, 17, 6, false, null),
            new Person("girl", -2, 0, -1, 23, 0, 17, 6, false, null),
    };

    /** How many small talk lines each look has. */
    private static final Map<String, Integer> CHAT = Map.ofEntries(Map.entry("smith", 3), Map.entry("baker", 3), Map.entry("fishmonger", 3),
            Map.entry("tailor", 3), Map.entry("innkeeper", 4), Map.entry("elder", 6), Map.entry("priestess", 3), Map.entry("guard", 3),
            Map.entry("boy", 3), Map.entry("girl", 3), Map.entry("sentry", 3), Map.entry("spectator", 5),
            Map.entry("hub_oracle", 3), Map.entry("hub_herald", 3), Map.entry("hub_forgemaster", 3), Map.entry("hub_gatekeeper", 3),
            Map.entry("hub_merchant", 2), Map.entry("hub_broker", 3), Map.entry("hub_trainer", 3), Map.entry("hub_arena_master", 3));

    /** Player -> last line heard from each look, so the same line does not come twice in a row (the old man tells his stories in order). */
    private static final Map<UUID, Map<String, Integer>> HEARD = new HashMap<>();

    private Rodorio() {}

    /** Places the people once the new village exists (also in older worlds). */
    public static void ensurePeople(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        WorldData.Statue statue = data.statue(PrologueSetup.RODORIO);
        if (data.flag(FLAG) || !data.flag(RodorioBuilder.FLAG) || statue == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos c = statue.pos().pos();
        c = new BlockPos(c.getX(), Act1Builder.ground(level, c.getX(), c.getZ()), c.getZ());
        for (VillagerNpc old : level.getEntitiesOfClass(VillagerNpc.class, new AABB(c).inflate(60, 30, 60))) {
            old.discard();
        }
        for (Person p : PEOPLE) {
            VillagerNpc npc = ModRegistries.VILLAGER.get().create(level);
            if (npc == null) {
                continue;
            }
            BlockPos work = c.offset(p.workX(), p.workY(), p.workZ()), home = c.offset(p.homeX(), p.homeY(), p.homeZ());
            npc.setup(p.role(), work, home, p.wander(), p.nightOwl());
            npc.moveTo(work.getX() + 0.5, work.getY(), work.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            npc.setCustomName(Component.translatable("npc.cosmocraft.villager_" + npc.look()));
            npc.setCustomNameVisible(false);
            level.addFreshEntity(npc);
            if (p.anchor() != null) {
                data.putAnchor(p.anchor(), GlobalPos.of(level.dimension(), work));
            }
        }
        data.setFlag(FLAG);
        Cosmocraft.LOGGER.info("Rodorio people placed around {}", c);
    }

    // ---------------- talking ----------------

    /** Which side quest each person gives. */
    private static Quest questOf(String role) {
        return Quests.givenBy(role);
    }

    public static void talk(ServerPlayer player, VillagerNpc npc) {
        String look = npc.voice(), role = npc.role();
        String prefix = "dialog.cosmocraft.villager." + look + ".";
        PlayerData data = PlayerProgress.data(player);
        String line = null;
        // the step of a side quest that ends by talking to this person
        for (String id : java.util.List.copyOf(data.quests.active())) {
            Quest quest = Quests.get(id);
            int stage = data.quests.stage(id);
            if (quest != null && quest.act() < 0 && stage < quest.objectives().size()
                    && quest.objectives().get(stage).type() == Quest.Type.TALK && quest.objectives().get(stage).target().equals(role)) {
                line = prefix + (quest == questOf(role) ? "thanks" : "delivery");
                QuestManager.onTalk(player, role);
                break;
            }
        }
        Quest own = questOf(role);
        if (line == null && own != null) {
            boolean needsArmor = own != Quests.SIDE_TAILOR;
            if (data.quests.isActive(own.id())) {
                line = prefix + "remind";
            } else if (!data.quests.isDone(own.id()) && (!needsArmor || data.hasArmor())) {
                line = prefix + "offer";
                QuestManager.start(player, own);
                QuestManager.track(player, own.id()); // the new errand is followed at once, in silver
            }
        }
        if (line == null) {
            line = prefix + nextChat(player, look);
        }
        PacketDistributor.sendToPlayer(player, new Payloads.OpenDialog(npc.getId(), "villager_" + look, line));
    }

    private static int nextChat(ServerPlayer player, String look) {
        int count = CHAT.getOrDefault(look, 1);
        Map<String, Integer> heard = HEARD.computeIfAbsent(player.getUUID(), u -> new HashMap<>());
        int last = heard.getOrDefault(look, -1);
        int next = look.equals("elder") ? (last + 1) % count : count <= 1 ? 0 : (last + 1 + player.getRandom().nextInt(count - 1)) % count;
        heard.put(look, next);
        return next;
    }

    // ---------------- rewards ----------------

    public static void onQuestDone(ServerPlayer player, Quest quest) {
        if (quest == Quests.SIDE_SMITH) {
            Economy.give(player, 80);
            give(player, new ItemStack(ModRegistries.XP_POTIONS.get(0).get(), 2));
        } else if (quest == Quests.SIDE_BAKER) {
            Economy.give(player, 40);
            give(player, new ItemStack(Items.BREAD, 12));
            give(player, new ItemStack(ModRegistries.HEALING_HERB.get(), 2));
        } else if (quest == Quests.SIDE_TAILOR) {
            Economy.give(player, 50);
        } else {
            return;
        }
        player.sendSystemMessage(Component.translatable("message.cosmocraft.side_reward." + quest.id()).withStyle(ChatFormatting.GOLD));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static void clear() {
        HEARD.clear();
    }
}
