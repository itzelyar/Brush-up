package com.brushedup.item;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;

/** Which mossy blocks can be brushed clean, and what they turn into. */
final class MossCleaning {
    private static Map<Block, Block> cleanVersions;

    private MossCleaning() {}

    static Block cleanVersionOf(Block block) {
        if (cleanVersions == null) {
            // Built lazily so the blocks are registered by the time we read them
            cleanVersions = Map.of(
                    Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS,
                    Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.STONE_BRICK_STAIRS,
                    Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.STONE_BRICK_SLAB,
                    Blocks.MOSSY_STONE_BRICK_WALL, Blocks.STONE_BRICK_WALL,
                    Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE,
                    Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.COBBLESTONE_STAIRS,
                    Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.COBBLESTONE_SLAB,
                    Blocks.MOSSY_COBBLESTONE_WALL, Blocks.COBBLESTONE_WALL
            );
        }
        return cleanVersions.get(block);
    }
}
