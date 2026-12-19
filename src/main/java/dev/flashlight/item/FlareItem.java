package dev.flashlight.item;

import dev.flashlight.entity.FlareEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;

/**
 * A disposable, throwable flare. Dyeing it (via the crafting recipe) sets {@code minecraft:dyed_color}, which tints
 * the item and colours the light.
 */
public class FlareItem extends Item implements ProjectileItem {
    private static final int COOLDOWN_TICKS = 6;

    public FlareItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.4f, 1.2f + level.getRandom().nextFloat() * 0.2f);
        if (!level.isClientSide) {
            FlareEntity flare = new FlareEntity(level, player);
            flare.setColorFrom(stack);
            flare.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.0f, 1.0f);
            level.addFreshEntity(flare);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Lets dispensers fire flares. */
    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        FlareEntity flare = new FlareEntity(level, pos.x(), pos.y(), pos.z());
        flare.setColorFrom(stack);
        return flare;
    }
}
