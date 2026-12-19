package com.brushedup.item;

import net.minecraft.world.item.ItemStack;

/**
 * Stats for each brush tier.
 *
 * extraStrokeTicks: the vanilla brush makes one stroke every 10 ticks (at tick 5 of each
 * 10-tick cycle). Each number here adds one more stroke at that point in the cycle,
 * so {0} = 2x speed, {2, 8} = 3x speed, {0, 3, 8} = 4x speed.
 *
 * luckyChance: chance of a second copy of the item you find (suspicious blocks and sifting).
 * areaBrushing: also brushes the 3x3 patch around the block you are brushing.
 * senseRange: how far Archaeologist's Sense can find suspicious blocks.
 */
public enum BrushTier {
    //         durability  extra strokes        luck   3x3    fireproof  sense range
    VANILLA(   64,         new int[]{},         0.00f, false, false,     6),
    IRON(      160,        new int[]{0},        0.05f, false, false,     8),
    GOLD(      48,         new int[]{2, 8},     0.30f, false, false,     8),
    DIAMOND(   512,        new int[]{2, 8},     0.10f, false, false,     10),
    NETHERITE( 1024,       new int[]{0, 3, 8},  0.15f, true,  true,      12);

    private final int durability;
    private final int[] extraStrokeTicks;
    private final float luckyChance;
    private final boolean areaBrushing;
    private final boolean fireResistant;
    private final int senseRange;

    BrushTier(int durability, int[] extraStrokeTicks, float luckyChance, boolean areaBrushing,
              boolean fireResistant, int senseRange) {
        this.durability = durability;
        this.extraStrokeTicks = extraStrokeTicks;
        this.luckyChance = luckyChance;
        this.areaBrushing = areaBrushing;
        this.fireResistant = fireResistant;
        this.senseRange = senseRange;
    }

    public int durability() { return durability; }
    public float luckyChance() { return luckyChance; }
    public boolean areaBrushing() { return areaBrushing; }
    public boolean fireResistant() { return fireResistant; }
    public int senseRange() { return senseRange; }

    /** How many times faster than the vanilla brush this tier works. */
    public int speed() { return 1 + extraStrokeTicks.length; }

    public boolean isExtraStroke(int cycleTick) {
        for (int t : extraStrokeTicks) {
            if (t == cycleTick) return true;
        }
        return false;
    }

    /** The tier of any brush stack; the plain vanilla brush counts as VANILLA. */
    public static BrushTier of(ItemStack stack) {
        return stack.getItem() instanceof TieredBrushItem tiered ? tiered.getTier() : VANILLA;
    }
}
