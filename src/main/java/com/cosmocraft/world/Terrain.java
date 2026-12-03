package com.cosmocraft.world;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/**
 * What the world generator made (stone, dirt, sand, plants, trees, snow, water), as opposed to blocks placed by the
 * builders of the mod (marble, quartz, bricks...). Lets the builders reshape the land without cutting a building.
 */
public final class Terrain {
    private Terrain() {}

    /** Solid ground made by the generator (not plants, not trees). */
    public static boolean isNaturalGround(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Tags.Blocks.GRAVELS)
                || s.is(Tags.Blocks.ORES) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE)
                || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CLAY) || s.is(Blocks.CALCITE)
                || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.OBSIDIAN)
                || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MUD)
                || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.PACKED_MUD) || s.is(Blocks.INFESTED_STONE) || s.is(Blocks.INFESTED_DEEPSLATE);
    }

    /** Anything the generator made, including plants, trees and fluids. */
    public static boolean isNatural(BlockState s) {
        return isNaturalGround(s) || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(BlockTags.REPLACEABLE)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.VINE) || s.is(Blocks.CACTUS)
                || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BAMBOO) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON)
                || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.BEE_NEST) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.BROWN_MUSHROOM_BLOCK)
                || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.COCOA) || s.is(Blocks.GLOW_LICHEN)
                || s.is(Blocks.SNOW) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.WATER) || s.is(Blocks.LAVA) || s.is(Blocks.BIG_DRIPLEAF)
                || s.is(Blocks.BIG_DRIPLEAF_STEM) || s.is(Blocks.SMALL_DRIPLEAF) || s.is(Blocks.HANGING_ROOTS) || s.is(Blocks.ROOTED_DIRT)
                || s.is(Blocks.AMETHYST_CLUSTER) || s.is(Blocks.LARGE_AMETHYST_BUD) || s.is(Blocks.MEDIUM_AMETHYST_BUD) || s.is(Blocks.SMALL_AMETHYST_BUD)
                || s.is(Blocks.COBWEB) || s.is(Blocks.SPORE_BLOSSOM) || s.is(Blocks.CAVE_VINES) || s.is(Blocks.CAVE_VINES_PLANT) || s.is(Blocks.AZALEA)
                || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT) || s.is(Blocks.SEAGRASS) || s.is(Blocks.TALL_SEAGRASS)
                || s.is(Blocks.LILY_PAD) || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }
}
