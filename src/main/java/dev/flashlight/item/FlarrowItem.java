package dev.flashlight.item;

import dev.flashlight.entity.FlarrowEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** A flare on an arrow. Accepted by any bow or crossbow through the {@code minecraft:arrows} item tag. */
public class FlarrowItem extends ArrowItem {
    public FlarrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        return new FlarrowEntity(level, shooter, ammo, weapon);
    }

    @Override
    public AbstractArrow asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        FlarrowEntity arrow = new FlarrowEntity(level, pos.x(), pos.y(), pos.z(), stack);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        return arrow;
    }
}
