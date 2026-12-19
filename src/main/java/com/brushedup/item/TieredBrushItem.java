package com.brushedup.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * An upgraded brush. On top of everything the vanilla brush does, it adds:
 *  1. Faster brushing (extra brush strokes, depending on the tier)
 *  2. Lucky Find: a chance to get a second copy of the item you dig up
 *  3. Area brushing (netherite only): brushes the 3x3 patch around the block
 * Moss cleaning, sifting, pet grooming and Archaeologist's Sense live in BrushEvents,
 * so they also work with the vanilla brush.
 */
public class TieredBrushItem extends BrushItem {
    /** Vanilla makes its brush stroke on tick 5 of every 10-tick cycle. */
    private static final int VANILLA_STROKE_TICK = 5;

    private final BrushTier tier;

    public TieredBrushItem(BrushTier tier, Item.Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public BrushTier getTier() {
        return tier;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        int useTick = this.getUseDuration(stack, entity) - remainingUseDuration + 1;
        int cycleTick = useTick % 10;
        boolean vanillaStroke = cycleTick == VANILLA_STROKE_TICK;

        ServerLevel serverLevel = level instanceof ServerLevel sl ? sl : null;
        Player player = entity instanceof Player p ? p : null;
        BlockHitResult hit = player != null ? lookTarget(player) : null;

        // Before the vanilla stroke: clear the block's cooldown (our extra strokes would block it
        // otherwise) and remember what item is inside, for Lucky Find.
        ItemStack vanillaLoot = ItemStack.EMPTY;
        if (serverLevel != null && hit != null && vanillaStroke
                && serverLevel.getBlockEntity(hit.getBlockPos()) instanceof BrushableBlockEntity be) {
            BrushHelper.resetCooldown(be);
            vanillaLoot = be.getItem().copy();
        }

        // Normal vanilla brushing: animation, particles, sound and one stroke every 10 ticks.
        super.onUseTick(level, entity, stack, remainingUseDuration);

        // Everything below only runs on the server, while the player is still brushing.
        if (serverLevel == null || player == null || hit == null || stack.isEmpty() || !entity.isUsingItem()) {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();

        if (vanillaStroke) {
            if (!vanillaLoot.isEmpty() && isFinished(serverLevel, pos)) {
                rollLuckyFind(serverLevel, pos, face, vanillaLoot);
            }
            if (tier.areaBrushing()) {
                brushArea(serverLevel, player, stack, pos, face);
            }
        } else if (tier.isExtraStroke(cycleTick)) {
            boolean stroked = strokeBlock(serverLevel, player, stack, pos, face, true);
            if (stroked && tier.areaBrushing()) {
                brushArea(serverLevel, player, stack, pos, face);
            }
        }
    }

    /** Brushes one suspicious block once. Returns false if the block is not brushable. */
    private boolean strokeBlock(ServerLevel level, Player player, ItemStack stack, BlockPos pos, Direction face, boolean withEffects) {
        if (!(level.getBlockEntity(pos) instanceof BrushableBlockEntity be)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (withEffects) {
            SoundEvent sound = state.getBlock() instanceof BrushableBlock brushable
                    ? brushable.getBrushSound()
                    : SoundEvents.BRUSH_GENERIC;
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        spawnDust(level, pos, face, state, withEffects ? 4 : 2);

        BrushHelper.resetCooldown(be);
        ItemStack loot = be.getItem().copy();
        be.brush(level.getGameTime(), level, player, face, stack);

        if (isFinished(level, pos)) {
            rollLuckyFind(level, pos, face, loot);
            damageBrush(player, stack);
        }
        return true;
    }

    /** Netherite brush: also brushes the 8 blocks around the target, on the same flat side. */
    private void brushArea(ServerLevel level, Player player, ItemStack stack, BlockPos center, Direction face) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                BlockPos neighbor = switch (face.getAxis()) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                };
                if (stack.isEmpty()) return; // brush broke
                strokeBlock(level, player, stack, neighbor, face, false);
            }
        }
    }

    /** Lucky Find: a chance to drop a second copy of the item that was dug up. */
    private void rollLuckyFind(ServerLevel level, BlockPos pos, Direction face, ItemStack loot) {
        if (loot.isEmpty() || level.getRandom().nextFloat() >= tier.luckyChance()) {
            return;
        }
        Block.popResourceFromFace(level, pos, face, loot.copy());
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5 + face.getStepX() * 0.6,
                pos.getY() + 0.5 + face.getStepY() * 0.6,
                pos.getZ() + 0.5 + face.getStepZ() * 0.6,
                8, 0.3, 0.3, 0.3, 0.0);
    }

    private static void spawnDust(ServerLevel level, BlockPos pos, Direction face, BlockState state, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                pos.getX() + 0.5 + face.getStepX() * 0.55,
                pos.getY() + 0.5 + face.getStepY() * 0.55,
                pos.getZ() + 0.5 + face.getStepZ() * 0.55,
                count, 0.25, 0.25, 0.25, 0.05);
    }

    private static boolean isFinished(ServerLevel level, BlockPos pos) {
        return !(level.getBlockState(pos).getBlock() instanceof BrushableBlock);
    }

    static void damageBrush(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, player.getUsedItemHand());
        }
    }

    private static BlockHitResult lookTarget(Player player) {
        HitResult result = player.pick(player.blockInteractionRange(), 0.0F, false);
        if (result instanceof BlockHitResult blockHit && result.getType() == HitResult.Type.BLOCK) {
            return blockHit;
        }
        return null;
    }
}
