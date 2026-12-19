package dev.flashlight;

import dev.flashlight.energy.FlashlightEnergy;
import dev.flashlight.item.BatteryItem;
import dev.flashlight.item.FlashlightItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FlashlightMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FlashlightMod.MOD_ID);

    public static final DeferredItem<FlashlightItem> FLASHLIGHT =
            ITEMS.registerItem("flashlight", FlashlightItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BatteryItem> BATTERY =
            ITEMS.registerItem("battery", BatteryItem::new, new Item.Properties().stacksTo(1));

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.flashlight"))
            .icon(ModItems::chargedFlashlight)
            .displayItems((params, output) -> {
                output.accept(FLASHLIGHT.get());
                output.accept(chargedFlashlight());
                output.accept(chargedBattery());
            })
            .build());

    public static ItemStack chargedFlashlight() {
        ItemStack stack = new ItemStack(FLASHLIGHT.get());
        stack.set(ModComponents.ENERGY.get(), FlashlightEnergy.internalCapacity());
        return stack;
    }

    public static ItemStack chargedBattery() {
        ItemStack stack = new ItemStack(BATTERY.get());
        stack.set(ModComponents.ENERGY.get(), FlashlightConfig.batteryCapacity());
        return stack;
    }

    private ModItems() {
    }
}
