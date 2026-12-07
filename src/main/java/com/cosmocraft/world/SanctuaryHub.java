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
        relight(level, c, SLOPE_END); // inside the area AreaLoader keeps loaded (96)
    }

    /**
     * Lights the reshaped land again (audit Q13): after tens of thousands of blocks are carved in one go, the light
     * engine left faces under open sky with sky light 0 (black hillsides behind the stairway). Every chunk of the hub is
     * lit from its sources again, then sent again to the players who already see it.
     */
    private static void relight(ServerLevel level, BlockPos c, int radius) {
        var engine = level.getChunkSource().getLightEngine();
        for (int cx = (c.getX() - radius) >> 4; cx <= (c.getX() + radius) >> 4; cx++) {
            for (int cz = (c.getZ() - radius) >> 4; cz <= (c.getZ() + radius) >> 4; cz++) {
                net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(cx, cz);
                engine.lightChunk(chunk, false).thenRunAsync(() -> {
                    for (var player : level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) {
                        player.connection.send(new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, engine, null, null));
                    }
                }, level.getServer());
            }
        }
    }

    // ---------------- ground and paths ----------------

    /** Radius of the flat lawn at the plaza height; beyond it the land slopes back at most one block per block. */
    /** ENTRANCE: radius of the marble entrance flattened by {@code PrologueBuilder.sanctuaryEntrance} (18). */
    static final int LAWN = 46, SLOPE_END = 90, ENTRANCE = 18;

    /**
     * The land of the hub as one planned place (audit Q13, 02/12/2026): a plateau at the plaza height out to
     * {@link #LAWN}, filled down to solid ground (no floating lawn), cleared up to the sky (no floating rock), then a
     * slope of at most one block per block back to the natural land (no walls of dirt, no cliffs), out to
     * {@link #SLOPE_END}. Only what the world generator made is removed or covered: marble, quartz and every other
     * built block stays, so the entrance of the Sanctuary (and an existing hub, if rebuilt by command) is never cut.
     * The road from Rodorio is laid again on the new ground.
     */
    private static void ground(ServerLevel level, BlockPos c) {
        long start = System.currentTimeMillis();
        int cy = c.getY(), changed = 0;
        Map<String, Integer> kept = new java.util.TreeMap<>();
        for (int x = -SLOPE_END; x <= SLOPE_END; x++) {
            for (int z = -SLOPE_END; z <= SLOPE_END; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > SLOPE_END) {
                    continue;
                }
                int wx = c.getX() + x, wz = c.getZ() + z;
                level.getChunk(wx >> 4, wz >> 4);
                changed += d <= ENTRANCE ? entranceColumn(level, wx, wz, cy) : landColumn(level, wx, wz, cy, d <= LAWN ? 0 : (int) Math.floor(d - LAWN), kept);
            }
        }
        Cosmocraft.LOGGER.info("Sanctuary hub ground: {} columns reshaped in {} ms; columns kept for built blocks: {}", changed, System.currentTimeMillis() - start, kept);
        PrologueBuilder.relayRoadEnd(level, c, SLOPE_END);
        int inner = ENTRANCE, outer = LAWN;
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

    /** Road furniture of the first build (lamp posts, path blocks): taken away where the land is reshaped. */
    private static boolean roadBlock(BlockState s) {
        return s.is(Blocks.SPRUCE_FENCE) || s.is(Blocks.LANTERN) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.SPRUCE_PLANKS);
    }

    /** Inside the marble entrance (already flat up to 14 blocks): only rock left higher up goes, and holes under it are filled. */
    private static int entranceColumn(ServerLevel level, int x, int z, int cy) {
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
        int changed = 0;
        for (int y = cy + 12; y < top; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if (Terrain.isNaturalGround(s) || s.is(net.minecraft.tags.BlockTags.LOGS) && y >= cy + 10 || s.is(net.minecraft.tags.BlockTags.LEAVES)
                    && !s.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT) || s.is(Blocks.DIRT_PATH)) {
                set(level, p, Blocks.AIR.defaultBlockState());
                changed = 1;
            }
        }
        return changed + fillUnder(level, x, z, cy - 1);
    }

    /** Fills air and water under a floor block with dirt (stone deeper) down to solid ground. */
    private static int fillUnder(ServerLevel level, int x, int z, int floorY) {
        int changed = 0;
        for (int y = floorY - 1; y > floorY - 64 && y > level.getMinBuildHeight(); y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && !s.canBeReplaced() && level.getFluidState(p).isEmpty()) {
                break;
            }
            set(level, p, floorY - y > 4 ? Blocks.STONE.defaultBlockState() : Blocks.DIRT.defaultBlockState());
            changed = 1;
        }
        return changed;
    }

    /**
     * Closes the hollows (air or plants, not water) under the surface of a natural column, from just under
     * {@code surfaceY} down to {@code bottomY}: seen from the side they are rock hanging in the air.
     */
    private static int fillPockets(ServerLevel level, int x, int z, int surfaceY, int bottomY) {
        int changed = 0;
        for (int y = surfaceY - 1; y >= bottomY; y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if ((s.isAir() || s.canBeReplaced()) && level.getFluidState(p).isEmpty()) {
                set(level, p, surfaceY - y > 3 ? Blocks.STONE.defaultBlockState() : Blocks.DIRT.defaultBlockState());
                changed = 1;
            } else if (!Terrain.isNatural(s)) {
                break; // something built under the ground (a cellar, a tunnel of the mod): leave it
            }
        }
        return changed;
    }

    /**
     * One column of the lawn or of the slope: the ground ends at the plaza height give or take {@code allowed} blocks.
     * Built blocks are never touched; a column with a building over its ground is left as it is.
     */
    private static int landColumn(ServerLevel level, int x, int z, int cy, int allowed, Map<String, Integer> kept) {
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
        // natural ground height: first ground block from the top, skipping plants, trees, water and old road furniture
        int ground = Integer.MIN_VALUE;
        for (int y = top - 1; y > cy - 72; y--) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (s.isAir() || roadBlock(s)) {
                continue;
            }
            if (Terrain.isNaturalGround(s)) {
                ground = y + 1;
                break;
            }
            if (!Terrain.isNatural(s)) {
                kept.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1, Integer::sum);
                if (allowed > 0) {
                    return 0; // something built stands on the slope: leave the column alone
                }
                // on the lawn, next to the entrance: the building stays, the rock left over it and around it goes
                int removed = 0;
                for (int yy = cy; yy < top; yy++) {
                    BlockPos p = new BlockPos(x, yy, z);
                    BlockState b = level.getBlockState(p);
                    if (Terrain.isNaturalGround(b) || b.is(net.minecraft.tags.BlockTags.LEAVES) && !b.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)
                            || b.is(Blocks.DIRT_PATH)) {
                        set(level, p, Blocks.AIR.defaultBlockState());
                        removed = 1;
                    }
                }
                return removed;
            }
        }
        if (ground == Integer.MIN_VALUE) {
            ground = cy - 72;
        }
        int target = cy + Math.max(-allowed, Math.min(allowed, ground - cy));
        if (target == ground && allowed > 0) {
            // the natural land is already within the slope: only close the hollows under its surface (overhangs, cave mouths)
            return fillPockets(level, x, z, ground - 1, cy - 4);
        }
        // everything natural (and old road furniture) above the new floor goes
        for (int y = target; y < Math.max(top, target + 1); y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && (Terrain.isNatural(s) || roadBlock(s))) {
                set(level, p, Blocks.AIR.defaultBlockState());
            }
        }
        BlockPos floor = new BlockPos(x, target - 1, z);
        BlockState f = level.getBlockState(floor);
        if (f.isAir() || f.canBeReplaced() || Terrain.isNaturalGround(f) || roadBlock(f)) {
            set(level, floor, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        fillUnder(level, x, z, target - 1);
        fillPockets(level, x, z, target - 1, cy - 4);
        BlockState under = level.getBlockState(floor.below());
        if (under.is(Blocks.GRASS_BLOCK)) {
            set(level, floor.below(), Blocks.DIRT.defaultBlockState());
        }
        return 1;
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
                for (int y = rise - 1; y >= -64; y--) { // down to the ground: the stairway never hangs in the air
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
                for (int y = -2; y >= -64; y--) {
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

    /** While rebuilding an existing hub: blocks that hold contents (chests, barrels, furnaces, signs...) are never replaced. */
    private static boolean keepContents;
    private static int keptContents;

    /**
     * Rebuilds the hub where it stands (admin command after confirmation, and autotest). Replaces the blocks of the hub
     * area (about 80 blocks around the plaza) but never a block with contents; returns how many were kept, or -1 when
     * this world has no Sanctuary yet.
     */
    public static int rebuild(MinecraftServer server) {
        BlockPos s = WorldData.get(server).statue(PrologueSetup.SANCTUARY) != null ? WorldData.get(server).statue(PrologueSetup.SANCTUARY).pos().pos() : null;
        if (s == null) {
            return -1;
        }
        int kept = buildKeepingContents(server.overworld(), s);
        WorldData.get(server).setFlag(FLAG);
        Cosmocraft.LOGGER.info("Sanctuary hub rebuilt around {} ({} blocks with contents kept)", s, kept);
        return kept;
    }

    /** Builds the hub around c without replacing any block with contents; returns how many were kept. */
    public static int buildKeepingContents(ServerLevel level, BlockPos c) {
        keepContents = true;
        keptContents = 0;
        try {
            build(level, c, level.random);
        } finally {
            keepContents = false;
        }
        return keptContents;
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
        if (keepContents && level.getBlockEntity(p) != null) {
            keptContents++;
            return;
        }
        level.setBlock(p, s, 2);
    }
}
