package dev.flashlight.item;

import dev.flashlight.FlashlightConfig;
import dev.flashlight.ModComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * The built-in battery, so the mod works on its own: crafted fully charged, <b>not</b> rechargeable, and used up when
 * empty. Players with tech mods don't need it: any item with an FE item capability (Mekanism energy tablets, ...)
 * can be installed in a flashlight too.
 */
public class BatteryItem extends Item {
    public BatteryItem(Properties properties) {
        super(properties);
    }

    private static int stored(ItemStack stack) {
        return Math.min(stack.getOrDefault(ModComponents.ENERGY.get(), 0), FlashlightConfig.batteryCapacity());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stored(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * stored(stack) / FlashlightConfig.batteryCapacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return FlashlightItem.BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.flashlight.energy", stored(stack), FlashlightConfig.batteryCapacity())
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.flashlight.disposable").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
