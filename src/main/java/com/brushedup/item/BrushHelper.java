package com.brushedup.item;

import com.brushedup.BrushedUp;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;

import java.lang.reflect.Field;

/**
 * Vanilla suspicious blocks only accept one brush stroke every 10 ticks.
 * Faster brushes need to clear that cooldown, which is a private field,
 * so we reach it with reflection. If the field is ever renamed, the mod
 * still works; the brushes are then only as fast as the vanilla brush.
 */
final class BrushHelper {
    private static final Field COOLDOWN = findCooldownField();

    private BrushHelper() {}

    private static Field findCooldownField() {
        try {
            Field field = BrushableBlockEntity.class.getDeclaredField("coolDownEndsAtTick");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException e) {
            BrushedUp.LOGGER.warn("Brushed Up: could not find the brush cooldown field, faster brushing is disabled", e);
            return null;
        }
    }

    static void resetCooldown(BrushableBlockEntity blockEntity) {
        if (COOLDOWN == null) return;
        try {
            COOLDOWN.setLong(blockEntity, 0L);
        } catch (IllegalAccessException | RuntimeException e) {
            // Ignore: brushing just stays at vanilla speed
        }
    }
}
