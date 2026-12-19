package dev.flashlight.item;

import dev.flashlight.ModComponents;
import dev.flashlight.energy.FlashlightEnergy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The flashlight. Right-click toggles it. While on, it drains FE (see {@code ServerEvents}); the actual light is a
 * Veil spot light created on the client (see {@code FlashlightClient}).
 * <p>
 * Batteries are installed like bundle contents: right-click a battery onto the flashlight (or the flashlight onto a
 * battery) in an inventory screen, and right-click the flashlight with an empty cursor to take it back out.
 */
public class FlashlightItem extends Item {
    public static final int BAR_COLOR = 0xFFB000;

    public FlashlightItem(Properties properties) {
        super(properties);
    }

    // ---- state helpers ------------------------------------------------------------------------------------------

    /** Switched on <em>and</em> has power. */
    public static boolean isOn(ItemStack stack) {
        return stack.getOrDefault(ModComponents.ACTIVE.get(), false) && FlashlightEnergy.stored(stack) > 0;
    }

    /** The hand whose flashlight is currently lit (main hand wins), or null. */
    @Nullable
    public static InteractionHand getEmittingHand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof FlashlightItem && isOn(stack)) {
                return hand;
            }
        }
        return null;
    }

    // ---- toggling -----------------------------------------------------------------------------------------------

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean wasActive = stack.getOrDefault(ModComponents.ACTIVE.get(), false);
        if (!level.isClientSide) {
            if (!wasActive && FlashlightEnergy.stored(stack) <= 0) {
                player.displayClientMessage(Component.translatable("message.flashlight.no_power")
                        .withStyle(ChatFormatting.RED), true);
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5f, 1.4f);
            } else {
                stack.set(ModComponents.ACTIVE.get(), !wasActive);
                level.playSound(null, player.blockPosition(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS,
                        0.6f, wasActive ? 0.5f : 0.6f);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    // ---- battery slot (bundle-style) ----------------------------------------------------------------------------

    /** The flashlight is the carried item and was right-clicked onto {@code slot}. */
    @Override
    public boolean overrideStackedOnOther(ItemStack flashlight, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) {
            return ejectInto(flashlight, player, ejected -> slot.mayPlace(ejected) ? slot.safeInsert(ejected) : ejected);
        }
        if (FlashlightEnergy.isValidBattery(inSlot)) {
            return install(flashlight, slot.remove(1), player);
        }
        return false;
    }

    /** The flashlight is in the clicked slot and {@code carried} was right-clicked onto it. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack flashlight, ItemStack carried, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (carried.isEmpty()) {
            return ejectInto(flashlight, player, ejected -> {
                access.set(ejected);
                return ItemStack.EMPTY;
            });
        }
        if (FlashlightEnergy.isValidBattery(carried)) {
            return install(flashlight, carried.split(1), player);
        }
        return false;
    }

    private static boolean install(ItemStack flashlight, ItemStack battery, Player player) {
        if (battery.isEmpty()) {
            return false;
        }
        ItemStack installed = FlashlightEnergy.getBattery(flashlight);
        if (!installed.isEmpty()) {
            // Occupied: hand the battery back to the player instead of swallowing it.
            if (!player.getInventory().add(battery)) {
                player.drop(battery, false);
            }
            player.playSound(SoundEvents.DISPENSER_FAIL, 0.5f, 1.4f);
            return true;
        }
        FlashlightEnergy.setBattery(flashlight, battery);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f + player.level().getRandom().nextFloat() * 0.4f);
        return true;
    }

    private static boolean ejectInto(ItemStack flashlight, Player player, java.util.function.UnaryOperator<ItemStack> sink) {
        ItemStack battery = FlashlightEnergy.getBattery(flashlight);
        if (battery.isEmpty()) {
            return false;
        }
        ItemStack leftover = sink.apply(battery.copy());
        if (leftover.getCount() == battery.getCount()) {
            return false; // nowhere to put it
        }
        FlashlightEnergy.setBattery(flashlight, leftover);
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 0.8f + player.level().getRandom().nextFloat() * 0.4f);
        return true;
    }

    // ---- display ------------------------------------------------------------------------------------------------

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return FlashlightEnergy.stored(stack) < FlashlightEnergy.capacity(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int capacity = FlashlightEnergy.capacity(stack);
        return capacity <= 0 ? 0 : Math.round(13f * FlashlightEnergy.stored(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.flashlight.energy",
                FlashlightEnergy.stored(stack), FlashlightEnergy.capacity(stack)).withStyle(ChatFormatting.GRAY));
        ItemStack battery = FlashlightEnergy.getBattery(stack);
        if (battery.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.flashlight.no_battery").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.flashlight.battery", battery.getHoverName(),
                    FlashlightEnergy.batteryStored(battery), FlashlightEnergy.batteryCapacity(battery))
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.add(Component.translatable("tooltip.flashlight.usage").withStyle(ChatFormatting.DARK_GRAY));
    }

    // Draining/toggling changes components all the time; don't replay the "item swapped" hand animation for that.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
