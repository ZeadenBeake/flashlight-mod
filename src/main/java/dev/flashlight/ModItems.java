package dev.flashlight;

import dev.flashlight.energy.FlashlightEnergy;
import dev.flashlight.item.BatteryItem;
import dev.flashlight.item.FlareItem;
import dev.flashlight.item.FlarrowItem;
import dev.flashlight.item.FlashlightItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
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

    public static final DeferredItem<FlareItem> FLARE =
            ITEMS.registerItem("flare", FlareItem::new, new Item.Properties());

    public static final DeferredItem<FlarrowItem> FLARROW =
            ITEMS.registerItem("flarrow", FlarrowItem::new, new Item.Properties());

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.flashlight"))
            .icon(ModItems::chargedFlashlight)
            .displayItems((params, output) -> {
                output.accept(FLASHLIGHT.get());
                output.accept(chargedFlashlight());
                output.accept(chargedBattery());
                output.accept(FLARE.get());
                for (DyeColor dye : DyeColor.values()) {
                    output.accept(dyedFlare(dye));
                }
                output.accept(FLARROW.get());
                for (DyeColor dye : DyeColor.values()) {
                    output.accept(dyed(FLARROW.get(), dye));
                }
            })
            .build());

    public static ItemStack chargedFlashlight() {
        ItemStack stack = new ItemStack(FLASHLIGHT.get());
        stack.set(ModComponents.ENERGY.get(), FlashlightEnergy.internalCapacity());
        return stack;
    }

    public static ItemStack dyedFlare(DyeColor dye) {
        return dyed(FLARE.get(), dye);
    }

    private static ItemStack dyed(Item item, DyeColor dye) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(FlareColors.RGB.get(dye), false));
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
