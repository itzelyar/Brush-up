package com.brushedup.item;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What you can find when you sift plain gravel, sand or red sand with a brush. */
final class SiftingFinds {
    private SiftingFinds() {}

    private record Find(Item item, int weight) {}

    private static Find[] gravel;
    private static Find[] sand;
    private static Find[] redSand;

    static boolean canSift(Block block) {
        return block == Blocks.GRAVEL || block == Blocks.SAND || block == Blocks.RED_SAND;
    }

    static ItemStack roll(Block block, RandomSource random) {
        if (gravel == null) {
            gravel = new Find[]{
                    new Find(Items.FLINT, 45),
                    new Find(Items.IRON_NUGGET, 20),
                    new Find(Items.BONE_MEAL, 15),
                    new Find(Items.GOLD_NUGGET, 10),
                    new Find(Items.STRING, 8),
                    new Find(Items.EMERALD, 2)};
            sand = new Find[]{
                    new Find(Items.CLAY_BALL, 35),
                    new Find(Items.BONE_MEAL, 25),
                    new Find(Items.GOLD_NUGGET, 15),
                    new Find(Items.DEAD_BUSH, 12),
                    new Find(Items.NAUTILUS_SHELL, 1)};
            redSand = new Find[]{
                    new Find(Items.GOLD_NUGGET, 30),
                    new Find(Items.BONE_MEAL, 25),
                    new Find(Items.DEAD_BUSH, 15),
                    new Find(Items.CLAY_BALL, 15),
                    new Find(Items.RAW_GOLD, 3)};
        }
        Find[] table = block == Blocks.GRAVEL ? gravel : block == Blocks.SAND ? sand : redSand;
        int total = 0;
        for (Find f : table) total += f.weight();
        int pick = random.nextInt(total);
        for (Find f : table) {
            pick -= f.weight();
            if (pick < 0) return new ItemStack(f.item());
        }
        return ItemStack.EMPTY;
    }
}
