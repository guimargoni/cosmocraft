package com.cosmocraft.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.DungeonAltarEntity;
import com.cosmocraft.entity.VillagerNpc;
import com.cosmocraft.social.OrderData;
import com.cosmocraft.world.act1.Act1Builder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Sanctuary as the hub (DESIGN: "Hub: o Santuário"), built around the plaza of the Sanctuary statue: paths go
 * out to eight places, each with its brazier, a floating name and the person who runs it. The Temple of the Master
 * has the regional gacha, a giant statue of Athena inside the ring of the twelve flames of the Fire Clock, where the
 * Oracle spins the roulette with a Destiny Stone. The stairway of the 12 Houses climbs behind the temple. Live boards
 * show the highest levels, the Orders and the best duelists. Built once per world (also in older worlds).
 */
@EventBusSubscriber(modid = Cosmocraft.MODID)
public final class SanctuaryHub {
    public static final String FLAG = "sanctuary_hub";
    public static final String DUMMY_TAG = "cosmocraft_dummy";
    /** The id of the giant Athena statue of the Temple of the Fire Clock. */
    public static final String COLOSSUS = "colossus";
    private static final String BOARD_TAG = "cosmocraft_board";
    private static final int R = 33;

    /** The places around the plaza: id, angle (degrees from +X towards +Z), colour of its brazier and name. */
    public record Area(String id, double angle, int color) {
        public BlockPos center(BlockPos c) {
            double a = Math.toRadians(angle);
            return c.offset((int) Math.round(Math.cos(a) * R), 0, (int) Math.round(Math.sin(a) * R));
        }

        /** Unit vector from the plaza out to this place. */
        public Vec3 out() {
            double a = Math.toRadians(angle);
            return new Vec3(Math.cos(a), 0, Math.sin(a));
        }
    }

    public static final Area MASTER = new Area("master", -45, 0xFFD54A), ORDERS = new Area("orders", -100, 0x4A8CFF),
            FORGE = new Area("forge", -145, 0xFF7A2A), DUNGEONS = new Area("dungeons", 145, 0xB070FF), MARKET = new Area("market", 105, 0x4ACF6A),
            TRAINING = new Area("training", 72, 0xE0E0E0), ARENA = new Area("arena", 38, 0xFF4A4A);
    public static final Area[] AREAS = {MASTER, ORDERS, FORGE, DUNGEONS, MARKET, TRAINING, ARENA};

    private SanctuaryHub() {}

    public static BlockPos center(MinecraftServer server) {
        WorldData.Statue s = WorldData.get(server).statue(PrologueSetup.SANCTUARY);
        if (s == null) {
            return null;
        }
        return s.pos().pos(); // the statue stands on the plaza floor: the same point the hub was built around
    }

    /** Builds the hub once, after the Sanctuary entrance exists. */
    public static void ensure(MinecraftServer server) {
        WorldData data = WorldData.get(server);
        if (data.flag(FLAG) || !data.flag(SanctuaryDecor.FLAG) || data.statue(PrologueSetup.SANCTUARY) == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos s = data.statue(PrologueSetup.SANCTUARY).pos().pos();
        // the plaza floor is one block under the statue's feet
        BlockPos c = new BlockPos(s.getX(), s.getY(), s.getZ());
        // the ground is generated in the background first, so the game does not freeze
        AreaLoader.whenLoaded(FLAG, level, () -> {
            if (WorldData.get(server).flag(FLAG)) {
                return;
            }
            build(level, c, level.random);
            WorldData.get(server).setFlag(FLAG);
            Cosmocraft.LOGGER.info("Sanctuary hub built around {}", c);
        }, 96, c);
    }

    public static void build(ServerLevel level, BlockPos c, RandomSource random) {
        for (Display.TextDisplay old : level.getEntitiesOfClass(Display.TextDisplay.class, new AABB(c).inflate(80, 60, 80),
                d -> d.getTags().contains(BOARD_TAG))) {
            old.discard();
        }
        ground(level, c);
        for (Area area : AREAS) {
            path(level, c, area);
        }
        stairway(level, c);
        templeOfTheMaster(level, MASTER.center(c), c);
        hallOfOrders(level, ORDERS.center(c), c);
        forge(level, FORGE.center(c), c);
        dungeonGate(level, DUNGEONS.center(c), c);
        market(level, MARKET.center(c), c);
        training(level, TRAINING.center(c), c);
        arena(level, ARENA.center(c), c);
        for (Area area : AREAS) {
            label(level, Vec3.atBottomCenterOf(area.center(c).offset(0, 0, 0)).subtract(area.out().scale(7)).add(0, 3.2, 0),
                    Component.translatable("hub.cosmocraft.area." + area.id()).withStyle(Style.EMPTY.withColor(area.color()).withBold(true)), "area");
        }
        people(level, c);
        updateBoards(level, c);
    }

    // ---------------- ground and paths ----------------

    /** A wide lawn around the plaza, flat at the plaza height, sloping back to the land at the edge. */
    private static void ground(ServerLevel level, BlockPos c) {
        int inner = 19, outer = 46;
        for (int x = -outer; x <= outer; x++) {
            for (int z = -outer; z <= outer; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < inner || d > outer) {
                    continue;
                }
                double angle = Math.toDegrees(Math.atan2(z, x));
                if (Math.abs(angle) < 11 || Math.abs(Math.abs(angle) - 180) < 13) {
                    continue; // the temple with the stairway, and the road from Rodorio, keep their ground
                }
                BlockPos col = c.offset(x, 0, z);
                level.getChunk(col.getX() >> 4, col.getZ() >> 4);
                for (int y = -8; y < -1; y++) {
                    BlockPos p = col.offset(0, y, 0);
                    BlockState st = level.getBlockState(p);
                    if (st.isAir() || st.canBeReplaced() || !level.getFluidState(p).isEmpty()) {
                        set(level, p, Blocks.DIRT.defaultBlockState());
                    }
                }
                set(level, col.offset(0, -1, 0), Blocks.GRASS_BLOCK.defaultBlockState());
                for (int y = 0; y <= 22; y++) {
                    if (!level.getBlockState(col.offset(0, y, 0)).isAir()) {
                        set(level, col.offset(0, y, 0), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        Act1Builder.blendEdge(level, c, outer, 8);
        // flowers and short grass on the lawn
        RandomSource random = level.random;
        for (int i = 0; i < 160; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = inner + random.nextDouble() * (outer - inner - 2);
            BlockPos p = c.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
            if (level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK) && level.getBlockState(p).isAir()) {
                BlockState plant = switch (random.nextInt(6)) {
                    case 0 -> Blocks.POPPY.defaultBlockState();
                    case 1 -> Blocks.OXEYE_DAISY.defaultBlockState();
                    case 2 -> Blocks.CORNFLOWER.defaultBlockState();
                    default -> Blocks.SHORT_GRASS.defaultBlockState();
                };
                set(level, p, plant);
            }
        }
    }

    /** A marble path from the plaza ring to a place, with lamps on the way. */
    private static void path(ServerLevel level, BlockPos c, Area area) {
        Vec3 out = area.out(), side = new Vec3(-out.z, 0, out.x);
        for (double t = 12; t <= R - 6; t += 0.5) {
            for (double w = -1.5; w <= 1.5; w += 0.5) {
                Vec3 p = Vec3.atBottomCenterOf(c).add(out.scale(t)).add(side.scale(w));
                BlockPos b = BlockPos.containing(p.x, c.getY() - 1, p.z);
                boolean edge = Math.abs(w) > 1.2;
                set(level, b, edge ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : (b.getX() + b.getZ()) % 2 == 0 ? Blocks.POLISHED_DIORITE.defaultBlockState()
                        : Blocks.QUARTZ_BRICKS.defaultBlockState());
                for (int y = 0; y <= 3; y++) {
                    BlockState above = level.getBlockState(b.above(1 + y));
                    if (!above.isAir() && !above.is(Blocks.QUARTZ_PILLAR) && !above.is(Blocks.CHISELED_QUARTZ_BLOCK) && !above.is(Blocks.SOUL_LANTERN)) {
                        set(level, b.above(1 + y), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        for (double t = 20; t <= R - 8; t += 6) {
            for (int s = -1; s <= 1; s += 2) {
                Vec3 p = Vec3.atBottomCenterOf(c).add(out.scale(t)).add(side.scale(s * 2.6));
                BlockPos b = BlockPos.containing(p.x, c.getY(), p.z);
                set(level, b, Blocks.QUARTZ_PILLAR.defaultBlockState());
                set(level, b.above(), Blocks.QUARTZ_PILLAR.defaultBlockState());
                set(level, b.above(2), Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    /** The stairway of the 12 Houses, climbing the hill behind the temple: seen from every corner of the hub. */
    private static void stairway(ServerLevel level, BlockPos c) {
        int x0 = 18, length = 44; // starts right behind the temple front, whose top is 3 blocks up
        for (int i = 0; i < length; i++) {
            int x = x0 + i, rise = 3 + i / 2;
            for (int z = -3; z <= 3; z++) {
                BlockPos top = c.offset(x, rise, z);
                boolean edge = Math.abs(z) == 3;
                BlockState step = edge ? Blocks.QUARTZ_BRICKS.defaultBlockState()
                        : i % 2 == 0 ? Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST) : Blocks.SMOOTH_QUARTZ.defaultBlockState();
                set(level, top, step);
                for (int y = rise - 1; y >= rise - 12; y--) {
                    BlockPos p = c.offset(x, y, z);
                    if (!level.getBlockState(p).isAir() && !level.getBlockState(p).canBeReplaced()) {
                        break;
                    }
                    set(level, p, Blocks.QUARTZ_BLOCK.defaultBlockState());
                }
                for (int y = 1; y <= 5; y++) {
                    set(level, top.above(y), Blocks.AIR.defaultBlockState());
                }
                if (edge && i % 6 == 3) {
                    set(level, top.above(), Blocks.QUARTZ_PILLAR.defaultBlockState());
                    set(level, top.above(2), Blocks.QUARTZ_PILLAR.defaultBlockState());
                    set(level, top.above(3), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
                }
            }
        }
        // the first House (Aries) waiting at the top: a small golden-roofed temple
        BlockPos t = c.offset(x0 + length, 3 + length / 2, 0);
        for (int x = 0; x <= 8; x++) {
            for (int z = -5; z <= 5; z++) {
                set(level, t.offset(x, -1, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                for (int y = -2; y >= -10; y--) {
                    if (!level.getBlockState(t.offset(x, y, z)).isAir() && !level.getBlockState(t.offset(x, y, z)).canBeReplaced()) {
                        break;
                    }
                    set(level, t.offset(x, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
                }
                for (int y = 0; y <= 8; y++) {
                    set(level, t.offset(x, y, z), Blocks.AIR.defaultBlockState());
                }
                boolean column = (x == 0 || x == 8) && Math.abs(z) % 2 == 1;
                if (column) {
                    for (int y = 0; y < 6; y++) {
                        set(level, t.offset(x, y, z), Blocks.QUARTZ_PILLAR.defaultBlockState());
                    }
                }
                set(level, t.offset(x, 6, z), Blocks.QUARTZ_BRICKS.defaultBlockState());
            }
        }
        for (int k = 0; k <= 5; k++) {
            for (int z = -(5 - k); z <= 5 - k; z++) {
                for (int x = 0; x <= 8; x++) {
                    set(level, t.offset(x, 7 + k, z), k == 5 || Math.abs(z) == 5 - k ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState());
                }
            }
        }
        label(level, Vec3.atBottomCenterOf(t).add(-1, 4.5, 0), Component.translatable("hub.cosmocraft.area.houses").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), "area");
    }

    // ---------------- the places ----------------

    private static void disc(ServerLevel level, BlockPos a, int radius, BlockState inside, BlockState rim) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d2 = x * x + z * z;
                if (d2 <= radius * radius) {
                    set(level, a.offset(x, -1, z), d2 > (radius - 1) * (radius - 1) ? rim : inside);
                }
            }
        }
    }

    private static void brazier(ServerLevel level, BlockPos p, boolean soul) {
        set(level, p, Blocks.QUARTZ_PILLAR.defaultBlockState());
        set(level, p.above(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        set(level, p.above(2), (soul ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE).defaultBlockState().setValue(CampfireBlock.LIT, true));
    }

    /** The regional gacha: a giant statue of Athena inside the twelve flames of the Fire Clock. */
    private static void templeOfTheMaster(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 9, Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState());
        for (int i = 0; i < 12; i++) {
            double ang = i * Math.PI * 2 / 12;
            brazier(level, a.offset((int) Math.round(Math.cos(ang) * 7), 0, (int) Math.round(Math.sin(ang) * 7)), false);
        }
        // the colossus: the golden Athena of the statues, five times bigger, looking at the plaza
        for (com.cosmocraft.entity.AthenaStatueEntity old : level.getEntitiesOfClass(com.cosmocraft.entity.AthenaStatueEntity.class, new AABB(a).inflate(6),
                st -> st.statueId().equals(COLOSSUS))) {
            old.discard();
        }
        com.cosmocraft.entity.AthenaStatueEntity colossus = ModRegistries.ATHENA_STATUE.get().create(level);
        if (colossus != null) {
            Vec3 out = MASTER.out();
            float yaw = (float) Math.toDegrees(Math.atan2(out.x, -out.z));
            colossus.setStatueId(COLOSSUS);
            colossus.moveTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5, yaw, 0);
            colossus.setYBodyRot(yaw);
            colossus.setYHeadRot(yaw);
            colossus.setPersistenceRequired();
            level.addFreshEntity(colossus);
        }
        label(level, Vec3.atBottomCenterOf(a).add(0, 17.8, 0), Component.translatable("hub.cosmocraft.gacha").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), "area");
    }

    private static void hallOfOrders(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 8, Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
                set(level, a.offset(x, -1, z), (x + z) % 2 == 0 ? Blocks.QUARTZ_BLOCK.defaultBlockState() : Blocks.LAPIS_BLOCK.defaultBlockState());
                boolean corner = Math.abs(x) == 5 && Math.abs(z) % 4 == 0;
                if (corner || (Math.abs(z) == 4 && Math.abs(x) % 5 == 0)) {
                    for (int y = 0; y < 6; y++) {
                        set(level, a.offset(x, y, z), Blocks.QUARTZ_PILLAR.defaultBlockState());
                    }
                }
                set(level, a.offset(x, 6, z), Math.abs(x) == 5 || Math.abs(z) == 4 ? Blocks.QUARTZ_BRICKS.defaultBlockState() : Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
            }
        }
        // the banners of the Orders along the back wall
        Vec3 out = ORDERS.out();
        Direction facing = Direction.getNearest(-out.x, 0, -out.z);
        BlockState[] banners = {Blocks.BLUE_BANNER.defaultBlockState(), Blocks.RED_BANNER.defaultBlockState(), Blocks.GREEN_BANNER.defaultBlockState(),
                Blocks.YELLOW_BANNER.defaultBlockState(), Blocks.PURPLE_BANNER.defaultBlockState(), Blocks.CYAN_BANNER.defaultBlockState()};
        for (int i = 0; i < banners.length; i++) {
            BlockPos p = a.offset(-5 + i * 2, 0, 0).offset(facing.getOpposite().getStepX() * 3, 0, facing.getOpposite().getStepZ() * 3);
            set(level, p, banners[i].setValue(net.minecraft.world.level.block.BannerBlock.ROTATION,
                    net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(facing)));
        }
        brazier(level, a.offset(-6, 0, 5), false);
        brazier(level, a.offset(6, 0, 5), false);
    }

    private static void forge(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 7, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState());
        set(level, a.offset(-2, 0, -2), Blocks.ANVIL.defaultBlockState());
        set(level, a.offset(2, 0, -2), Blocks.SMITHING_TABLE.defaultBlockState());
        set(level, a.offset(-3, 0, 2), Blocks.BLAST_FURNACE.defaultBlockState());
        set(level, a.offset(3, 0, 2), Blocks.LAVA_CAULDRON.defaultBlockState());
        set(level, a.offset(0, 0, 3), Blocks.GRINDSTONE.defaultBlockState());
        // chimney with smoke
        for (int y = 0; y <= 7; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos p = a.offset(x + 4, y, z - 4);
                    set(level, p, x == 0 && z == 0 && y > 0 ? Blocks.AIR.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
                }
            }
        }
        set(level, a.offset(4, 0, -4), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true));
        set(level, a.offset(4, 1, -4), Blocks.AIR.defaultBlockState());
        brazier(level, a.offset(-5, 0, 4), false);
    }

    private static void dungeonGate(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 8, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.GILDED_BLACKSTONE.defaultBlockState());
        Vec3 out = DUNGEONS.out(), side = new Vec3(-out.z, 0, out.x);
        for (int s = -1; s <= 1; s += 2) {
            BlockPos p = BlockPos.containing(Vec3.atBottomCenterOf(a).add(side.scale(s * 3.5)).add(out.scale(2)));
            for (int y = 0; y < 9; y++) {
                set(level, p.offset(0, y, 0), y % 4 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            }
            brazier(level, BlockPos.containing(Vec3.atBottomCenterOf(a).add(side.scale(s * 6)).subtract(out.scale(2))), true);
        }
        for (double w = -3.5; w <= 3.5; w += 0.5) {
            BlockPos p = BlockPos.containing(Vec3.atBottomCenterOf(a).add(side.scale(w)).add(out.scale(2)).add(0, 9, 0));
            set(level, p, Math.abs(w) < 0.6 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        // the dungeon altars come here, one on each side of the gate (and the quests follow them)
        MinecraftServer server = level.getServer();
        WorldData data = WorldData.get(server);
        moveAltar(level, data, "dungeon_altar", BlockPos.containing(Vec3.atBottomCenterOf(a).add(side.scale(-2)).subtract(out.scale(1))));
        moveAltar(level, data, "ruins_altar", BlockPos.containing(Vec3.atBottomCenterOf(a).add(side.scale(2)).subtract(out.scale(1))));
    }

    private static void moveAltar(ServerLevel level, WorldData data, String anchor, BlockPos to) {
        GlobalPos at = data.anchor(anchor);
        if (at == null) {
            return;
        }
        for (DungeonAltarEntity altar : level.getEntitiesOfClass(DungeonAltarEntity.class, new AABB(at.pos()).inflate(2))) {
            altar.moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, altar.getYRot(), 0);
        }
        data.putAnchor(anchor, GlobalPos.of(level.dimension(), to));
    }

    private static void market(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 8, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState());
        BlockState[] awnings = {Blocks.GREEN_WOOL.defaultBlockState(), Blocks.YELLOW_WOOL.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState()};
        int[][] stalls = {{-4, -3}, {4, -3}, {0, 4}};
        for (int i = 0; i < stalls.length; i++) {
            BlockPos s = a.offset(stalls[i][0], 0, stalls[i][1]);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) == 1 && Math.abs(z) == 1) {
                        set(level, s.offset(x, 0, z), Blocks.OAK_FENCE.defaultBlockState());
                        set(level, s.offset(x, 1, z), Blocks.OAK_FENCE.defaultBlockState());
                    }
                    set(level, s.offset(x, 2, z), (x + z) % 2 == 0 ? awnings[i] : Blocks.WHITE_WOOL.defaultBlockState());
                }
            }
            set(level, s.offset(0, 0, 0), i == 2 ? Blocks.BARREL.defaultBlockState() : Blocks.CHEST.defaultBlockState());
        }
        set(level, a.offset(-2, 0, 1), Blocks.BARREL.defaultBlockState());
        set(level, a.offset(2, 0, 1), Blocks.HAY_BLOCK.defaultBlockState());
        brazier(level, a.offset(-6, 0, 4), false);
        brazier(level, a.offset(6, 0, 4), false);
    }

    private static void training(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 7, Blocks.COARSE_DIRT.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        set(level, a.offset(-5, 0, -3), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, a.offset(-5, 1, -3), Blocks.TARGET.defaultBlockState());
        set(level, a.offset(5, 0, -3), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, a.offset(5, 1, -3), Blocks.TARGET.defaultBlockState());
        brazier(level, a.offset(0, 0, -6), false);
    }

    private static void arena(ServerLevel level, BlockPos a, BlockPos c) {
        disc(level, a, 8, Blocks.SAND.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int i = 0; i < 40; i++) {
            double ang = i * Math.PI * 2 / 40;
            BlockPos p = a.offset((int) Math.round(Math.cos(ang) * 8), 0, (int) Math.round(Math.sin(ang) * 8));
            Vec3 toCenter = Vec3.atCenterOf(c).subtract(Vec3.atCenterOf(p)).normalize();
            Vec3 radial = new Vec3(Math.cos(ang), 0, Math.sin(ang));
            if (radial.dot(toCenter) > 0.85) {
                continue; // the gate towards the plaza
            }
            set(level, p, Blocks.QUARTZ_BRICKS.defaultBlockState());
        }
        for (int i = 0; i < 4; i++) {
            double ang = Math.PI / 4 + i * Math.PI / 2;
            brazier(level, a.offset((int) Math.round(Math.cos(ang) * 9), 0, (int) Math.round(Math.sin(ang) * 9)), false);
        }
    }

    // ---------------- people ----------------

    private record Person(String role, Area area, double forward, double sideways) {}

    private static final Person[] PEOPLE = {
            new Person("oracle", MASTER, -9.5, 0), new Person("herald", ORDERS, -5, -1.5), new Person("forgemaster", FORGE, -3, 0),
            new Person("gatekeeper", DUNGEONS, -4, 0), new Person("merchant", MARKET, -4, -2), new Person("broker", MARKET, -4, 2),
            new Person("trainer", TRAINING, -5, 0), new Person("arena_master", ARENA, -9.5, 2.5)};

    private static void people(ServerLevel level, BlockPos c) {
        for (VillagerNpc old : level.getEntitiesOfClass(VillagerNpc.class, new AABB(c).inflate(R + 12, 20, R + 12), v -> v.role().startsWith("hub_"))) {
            old.discard();
        }
        for (Person p : PEOPLE) {
            VillagerNpc npc = ModRegistries.VILLAGER.get().create(level);
            if (npc == null) {
                continue;
            }
            Vec3 out = p.area().out(), side = new Vec3(-out.z, 0, out.x);
            Vec3 at = Vec3.atBottomCenterOf(p.area().center(c)).add(out.scale(p.forward())).add(side.scale(p.sideways()));
            BlockPos work = BlockPos.containing(at.x, c.getY(), at.z);
            npc.setup("hub_" + p.role(), work, work, 1, true);
            float yaw = (float) Math.toDegrees(Math.atan2(out.x, -out.z));
            npc.moveTo(work.getX() + 0.5, work.getY(), work.getZ() + 0.5, yaw, 0);
            npc.setCustomName(Component.translatable("npc.cosmocraft.villager_" + npc.look()));
            npc.setCustomNameVisible(true);
            level.addFreshEntity(npc);
        }
        dummies(level, c);
    }

    /** Training dummies: they take every hit and never fall. Put back when missing (peaceful removes them). */
    private static void dummies(ServerLevel level, BlockPos c) {
        for (Husk old : level.getEntitiesOfClass(Husk.class, new AABB(TRAINING.center(c)).inflate(12), h -> h.getTags().contains(DUMMY_TAG))) {
            old.discard();
        }
        Vec3 out = TRAINING.out(), side = new Vec3(-out.z, 0, out.x);
        for (int i = -1; i <= 1; i++) {
            Husk dummy = EntityType.HUSK.create(level);
            if (dummy == null) {
                continue;
            }
            Vec3 at = Vec3.atBottomCenterOf(TRAINING.center(c)).add(out.scale(2)).add(side.scale(i * 3));
            dummy.moveTo(at.x, c.getY(), at.z, (float) Math.toDegrees(Math.atan2(out.x, -out.z)), 0);
            dummy.setNoAi(true);
            dummy.addTag(DUMMY_TAG); // before joining the world, so it gets no monster level
            dummy.setSilent(true);
            dummy.setPersistenceRequired();
            dummy.addTag(DUMMY_TAG);
            dummy.setCustomName(Component.translatable("hub.cosmocraft.dummy"));
            dummy.setCustomNameVisible(true);
            dummy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
            dummy.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                dummy.setDropChance(slot, 0);
            }
            dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            dummy.setHealth(1000);
            level.addFreshEntity(dummy);
        }
    }

    @SubscribeEvent
    static void onDummyDeath(LivingDeathEvent event) {
        if (event.getEntity().getTags().contains(DUMMY_TAG)) {
            event.setCanceled(true);
            event.getEntity().setHealth(event.getEntity().getMaxHealth());
        }
    }

    // ---------------- floating names and live boards ----------------

    /** A floating text (a text display entity), always facing the viewer. */
    private static void label(ServerLevel level, Vec3 pos, Component text, String kind) {
        label(level, pos, text, kind, 1.6f);
    }

    private static void label(ServerLevel level, Vec3 pos, Component text, String kind, float scale) {
        Display.TextDisplay display = EntityType.TEXT_DISPLAY.create(level);
        if (display == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putInt("background", 0x60000000);
        tag.putInt("line_width", 220);
        tag.putFloat("view_range", 2.5f);
        tag.putString("alignment", "center");
        CompoundTag tr = new CompoundTag();
        tr.put("left_rotation", floats(0, 0, 0, 1));
        tr.put("right_rotation", floats(0, 0, 0, 1));
        tr.put("translation", floats(0, 0, 0));
        tr.put("scale", floats(scale, scale, scale));
        tag.put("transformation", tr);
        display.load(tag);
        display.moveTo(pos.x, pos.y, pos.z, 0, 0);
        display.addTag(BOARD_TAG);
        display.addTag(BOARD_TAG + "_" + kind);
        level.addFreshEntity(display);
    }

    private static net.minecraft.nbt.ListTag floats(float... values) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (float v : values) {
            list.add(net.minecraft.nbt.FloatTag.valueOf(v));
        }
        return list;
    }

    /** The boards on the plaza: highest levels, biggest Orders and best duelists, refreshed every minute. */
    public static void updateBoards(ServerLevel level, BlockPos c) {
        for (Display.TextDisplay old : level.getEntitiesOfClass(Display.TextDisplay.class, new AABB(c).inflate(20, 12, 20),
                d -> d.getTags().contains(BOARD_TAG + "_board"))) {
            old.discard();
        }
        OrderData data = OrderData.get(level.getServer());
        // levels
        MutableComponent levels = Component.translatable("hub.cosmocraft.board.levels").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        List<Map.Entry<java.util.UUID, OrderData.LevelEntry>> best = new ArrayList<>(data.levels().entrySet());
        best.sort(Comparator.comparingInt((Map.Entry<java.util.UUID, OrderData.LevelEntry> e) -> e.getValue().level()).reversed());
        for (int i = 0; i < Math.min(5, best.size()); i++) {
            levels.append(Component.literal("\n" + (i + 1) + ". " + best.get(i).getValue().name() + "  ").withStyle(ChatFormatting.WHITE))
                    .append(Component.translatable("plate.cosmocraft.level", best.get(i).getValue().level()).withStyle(ChatFormatting.AQUA));
        }
        // Orders by members
        MutableComponent orders = Component.translatable("hub.cosmocraft.board.orders").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD);
        List<OrderData.Order> list = new ArrayList<>(data.orders().values());
        list.sort(Comparator.comparingInt((OrderData.Order o) -> o.members.size()).reversed());
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            OrderData.Order o = list.get(i);
            orders.append(Component.literal("\n" + (i + 1) + ". ").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(o.name).withStyle(Style.EMPTY.withColor(com.cosmocraft.social.Orders.COLORS[o.color].rgb())))
                    .append(Component.translatable("hub.cosmocraft.board.members", o.members.size()).withStyle(ChatFormatting.GRAY));
        }
        // duelists
        MutableComponent duels = Component.translatable("hub.cosmocraft.board.pvp").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        List<Map.Entry<java.util.UUID, Integer>> top = new ArrayList<>(data.pvpRanking().entrySet());
        top.sort(Map.Entry.<java.util.UUID, Integer>comparingByValue().reversed());
        for (int i = 0; i < Math.min(5, top.size()); i++) {
            OrderData.LevelEntry who = data.levels().get(top.get(i).getKey());
            duels.append(Component.literal("\n" + (i + 1) + ". " + (who != null ? who.name() : "?") + "  ").withStyle(ChatFormatting.WHITE))
                    .append(Component.translatable("hub.cosmocraft.board.wins", top.get(i).getValue()).withStyle(ChatFormatting.YELLOW));
        }
        if (best.isEmpty()) {
            levels.append(Component.translatable("hub.cosmocraft.board.empty").withStyle(ChatFormatting.GRAY));
        }
        if (list.isEmpty()) {
            orders.append(Component.translatable("hub.cosmocraft.board.no_orders").withStyle(ChatFormatting.GRAY));
        }
        if (top.isEmpty()) {
            duels.append(Component.translatable("hub.cosmocraft.board.empty").withStyle(ChatFormatting.GRAY));
        }
        // at the edge of the plaza, in the gaps between the paths
        label(level, board(c, -75), levels, "board", 1.1f);
        label(level, board(c, -128), orders, "board", 1.1f);
        label(level, board(c, 89), duels, "board", 1.1f);
    }

    private static Vec3 board(BlockPos c, double angle) {
        double a = Math.toRadians(angle);
        return Vec3.atBottomCenterOf(c).add(Math.cos(a) * 13.5, 2.6, Math.sin(a) * 13.5);
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 1200 != 600 || !WorldData.get(server).flag(FLAG)) {
            return;
        }
        BlockPos c = center(server);
        ServerLevel level = server.overworld();
        if (c != null && level.isLoaded(c) && !level.players().isEmpty()) {
            updateBoards(level, c);
        }
        // the dummies heal between two training sessions, and come back if they were removed
        if (c != null && level.isLoaded(TRAINING.center(c))) {
            List<Husk> dummies = level.getEntitiesOfClass(Husk.class, new AABB(TRAINING.center(c)).inflate(12), h -> h.getTags().contains(DUMMY_TAG));
            for (Husk dummy : dummies) {
                dummy.setHealth(dummy.getMaxHealth());
            }
            if (dummies.size() < 3 && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
                dummies(level, c);
            }
        }
    }

    /** Rebuilds the hub where it stands (command and autotest). */
    public static void rebuild(MinecraftServer server) {
        BlockPos s = WorldData.get(server).statue(PrologueSetup.SANCTUARY) != null ? WorldData.get(server).statue(PrologueSetup.SANCTUARY).pos().pos() : null;
        if (s != null) {
            build(server.overworld(), s, server.overworld().random);
            WorldData.get(server).setFlag(FLAG);
        }
    }

    /** A beam of gold over the colossus, seen from the whole hub, when anyone draws a Gold cloth. */
    public static void goldBeam(MinecraftServer server) {
        BlockPos c = center(server);
        if (c == null || !WorldData.get(server).flag(FLAG)) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(MASTER.center(c));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersInDimension(server.overworld(),
                com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.LIGHT_PILLAR).pos(at).color(0xFFD54A).duration(200).build());
    }

    /** A click on the colossus: the Oracle at its feet answers. */
    public static void colossusClicked(net.minecraft.server.level.ServerPlayer player) {
        List<VillagerNpc> oracles = player.serverLevel().getEntitiesOfClass(VillagerNpc.class, player.getBoundingBox().inflate(24),
                v -> v.role().equals("hub_oracle"));
        if (!oracles.isEmpty()) {
            Rodorio.talk(player, oracles.get(0));
        }
    }

    /** The buttons of the hub people, checked on the server: the player must stand next to that person. */
    public static void action(net.minecraft.server.level.ServerPlayer player, String action) {
        if (!action.equals("reroll")) {
            return;
        }
        boolean near = !player.serverLevel().getEntitiesOfClass(VillagerNpc.class, player.getBoundingBox().inflate(24),
                v -> v.role().equals("hub_oracle")).isEmpty();
        if (!near) {
            return;
        }
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        int slot = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModRegistries.DESTINY_STONE.get())) {
                slot = i;
                break;
            }
        }
        if (slot < 0 && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("hub.cosmocraft.oracle.no_stone").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (com.cosmocraft.armor.Roulette.reroll(player)) {
            if (slot >= 0 && !player.isCreative()) {
                inv.getItem(slot).shrink(1);
            }
            BlockPos c = center(player.server);
            if (c != null) {
                // the twelve flames of the Fire Clock answer the spin
                Vec3 at = Vec3.atBottomCenterOf(MASTER.center(c));
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersInDimension(player.serverLevel(),
                        com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.LIGHT_PILLAR).pos(at).color(0xFFD54A).duration(80).build());
                com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.SHOCKWAVE).pos(at).color(0xFFB030).scale(7).send(player.serverLevel());
            }
        }
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }
}
