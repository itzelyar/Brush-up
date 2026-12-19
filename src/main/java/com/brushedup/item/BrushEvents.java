package com.brushedup.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.LogicalSide;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * Features that work with EVERY brush, including the vanilla one:
 *  - Moss cleaning: brush mossy stone bricks / mossy cobblestone clean
 *  - Sifting: brush plain gravel, sand or red sand to sift it for small finds
 *  - Pet grooming: brush your tamed pets to heal them; brush chickens for feathers
 *  - Archaeologist's Sense: sneak with a brush and sparkles point to buried suspicious blocks
 * Better brushes do all of this faster, further and luckier.
 */
public final class BrushEvents {
    /** Ticks of brushing (with the vanilla brush) before a mossy block is clean. */
    private static final int CLEAN_TICKS = 30;
    /** Ticks of brushing (with the vanilla brush) before a sand/gravel block is sifted. */
    private static final int SIFT_TICKS = 40;
    private static final float MOSS_DROP_CHANCE = 0.3f;
    private static final float FEATHER_CHANCE = 0.35f;
    private static final int GROOM_COOLDOWN = 20;

    /** Which block each player is brushing right now, and for how long. */
    private static final Map<Player, Progress> PROGRESS = new WeakHashMap<>();

    private static final class Progress {
        BlockPos pos;
        int ticks;
    }

    private BrushEvents() {}

    public static void register() {
        LivingEntityUseItemEvent.Tick.BUS.addListener(BrushEvents::onUseTick);
        TickEvent.PlayerTickEvent.Post.BUS.addListener(BrushEvents::onPlayerTick);
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(
                (Predicate<PlayerInteractEvent.EntityInteractSpecific>) BrushEvents::onEntityInteract);
    }

    // ---------------------------------------------------------------------------------
    // Moss cleaning + sifting (runs every tick while a brush is being used)
    // ---------------------------------------------------------------------------------

    private static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        ItemStack stack = event.getItem();
        if (!(stack.getItem() instanceof BrushItem)
                || !(event.getEntity() instanceof Player player)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockHitResult hit = lookTarget(player);
        if (hit == null) {
            PROGRESS.remove(player);
            return;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        boolean mossy = MossCleaning.cleanVersionOf(block) != null;
        boolean siftable = SiftingFinds.canSift(block);
        if (!mossy && !siftable) {
            PROGRESS.remove(player);
            return;
        }

        // Count how long the player has been brushing this exact block
        Progress progress = PROGRESS.computeIfAbsent(player, p -> new Progress());
        if (!pos.equals(progress.pos)) {
            progress.pos = pos.immutable();
            progress.ticks = 0;
        }
        progress.ticks++;

        BrushTier tier = BrushTier.of(stack);
        int needed = (mossy ? CLEAN_TICKS : SIFT_TICKS) / tier.speed();
        if (progress.ticks < needed) {
            return;
        }
        progress.ticks = 0;

        if (mossy) {
            cleanMoss(level, player, stack, pos, hit.getDirection(), state);
        } else {
            sift(level, player, stack, tier, pos, hit.getDirection(), state);
        }
    }

    private static void cleanMoss(ServerLevel level, Player player, ItemStack stack, BlockPos pos, Direction face, BlockState oldState) {
        Block clean = MossCleaning.cleanVersionOf(oldState.getBlock());
        level.setBlock(pos, clean.withPropertiesOf(oldState), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1.0F, 0.8F);
        dust(level, pos, face, oldState, 12);
        if (level.getRandom().nextFloat() < MOSS_DROP_CHANCE) {
            Block.popResourceFromFace(level, pos, face, new ItemStack(Items.MOSS_CARPET));
        }
        TieredBrushItem.damageBrush(player, stack);
    }

    private static void sift(ServerLevel level, Player player, ItemStack stack, BrushTier tier, BlockPos pos, Direction face, BlockState state) {
        Block block = state.getBlock();
        level.destroyBlock(pos, false);
        Block.popResourceFromFace(level, pos, face, SiftingFinds.roll(block, level.getRandom()));
        // Lucky Find works for sifting too
        if (level.getRandom().nextFloat() < tier.luckyChance()) {
            Block.popResourceFromFace(level, pos, face, SiftingFinds.roll(block, level.getRandom()));
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        level.playSound(null, pos,
                block == Blocks.GRAVEL ? SoundEvents.BRUSH_GRAVEL_COMPLETED : SoundEvents.BRUSH_SAND_COMPLETED,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        TieredBrushItem.damageBrush(player, stack);
    }

    // ---------------------------------------------------------------------------------
    // Pet grooming + chicken feathers (right-click an animal with a brush)
    // Returning true cancels the normal interaction (so your dog doesn't sit down instead).
    // ---------------------------------------------------------------------------------

    private static boolean onEntityInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        Entity target = event.getTarget();
        if (!(stack.getItem() instanceof BrushItem) || !(target instanceof LivingEntity animal)) {
            return false;
        }

        boolean isMyPet = target instanceof OwnableEntity pet && pet.getOwner() == player;
        boolean isChicken = target.getType() == EntityTypes.CHICKEN;
        if (!isMyPet && !isChicken) {
            return false;
        }

        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player.getCooldowns().isOnCooldown(stack) || !(player.level() instanceof ServerLevel level)) {
            return true;
        }
        player.getCooldowns().addCooldown(stack, GROOM_COOLDOWN);
        level.playSound(null, target.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 1.0F, 1.2F);

        if (isMyPet) {
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight() + 0.3, target.getZ(),
                    3, 0.3, 0.2, 0.3, 0.0);
            if (animal.getHealth() < animal.getMaxHealth()) {
                animal.heal(2.0F + BrushTier.of(stack).speed()); // better brushes heal more
                TieredBrushItem.damageBrush(player, stack);
            }
        } else if (level.getRandom().nextFloat() < FEATHER_CHANCE) {
            target.spawnAtLocation(level, new ItemStack(Items.FEATHER));
            TieredBrushItem.damageBrush(player, stack);
        }
        return true;
    }

    // ---------------------------------------------------------------------------------
    // Archaeologist's Sense: sneak while holding a brush and a sparkle trail points
    // toward the nearest suspicious sand or gravel. It pulses faster when you're close.
    // ---------------------------------------------------------------------------------

    private static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (event.side() != LogicalSide.SERVER || !player.isShiftKeyDown()
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack brush = player.getMainHandItem().getItem() instanceof BrushItem ? player.getMainHandItem()
                : player.getOffhandItem().getItem() instanceof BrushItem ? player.getOffhandItem() : ItemStack.EMPTY;
        if (brush.isEmpty() || player.tickCount % 10 != 0) {
            return;
        }

        int range = BrushTier.of(brush).senseRange();
        BlockPos origin = player.blockPosition();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-range, -range, -range), origin.offset(range, range, range))) {
            if (level.getBlockState(p).getBlock() instanceof BrushableBlock) {
                double d = p.distSqr(origin);
                if (d < nearestDist) {
                    nearestDist = d;
                    nearest = p.immutable();
                }
            }
        }
        if (nearest == null) {
            return;
        }
        // Far away: pulse every second. Within 4 blocks: twice a second.
        boolean close = nearestDist <= 16;
        if (!close && player.tickCount % 20 != 0) {
            return;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 dir = Vec3.atCenterOf(nearest).subtract(eye).normalize();
        for (double step = 1.0; step <= 2.6; step += 0.4) {
            Vec3 p = eye.add(dir.scale(step)).add(0, -0.3, 0);
            level.sendParticles(close ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    // ---------------------------------------------------------------------------------

    private static void dust(ServerLevel level, BlockPos pos, Direction face, BlockState state, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                pos.getX() + 0.5 + face.getStepX() * 0.55,
                pos.getY() + 0.5 + face.getStepY() * 0.55,
                pos.getZ() + 0.5 + face.getStepZ() * 0.55,
                count, 0.25, 0.25, 0.25, 0.05);
    }

    private static BlockHitResult lookTarget(Player player) {
        HitResult result = player.pick(player.blockInteractionRange(), 0.0F, false);
        return result instanceof BlockHitResult blockHit && result.getType() == HitResult.Type.BLOCK ? blockHit : null;
    }
}
