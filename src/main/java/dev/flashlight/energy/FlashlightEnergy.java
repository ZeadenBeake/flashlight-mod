package dev.flashlight.energy;

import dev.flashlight.FlashlightConfig;
import dev.flashlight.ModComponents;
import dev.flashlight.item.BatteryItem;
import dev.flashlight.item.FlashlightItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * All of the flashlight's power bookkeeping. A flashlight has two sources of FE:
 * <ol>
 *   <li>its own internal buffer (the {@code flashlight:energy} component), which is used first, and</li>
 *   <li>an optional installed battery: any item exposing the standard FE item capability.</li>
 * </ol>
 */
public final class FlashlightEnergy {
    private FlashlightEnergy() {
    }

    // ---- internal buffer ----------------------------------------------------------------------------------------

    public static int internalStored(ItemStack flashlight) {
        return Math.min(flashlight.getOrDefault(ModComponents.ENERGY.get(), 0), internalCapacity());
    }

    public static int internalCapacity() {
        return FlashlightConfig.flashlightCapacity();
    }

    // ---- installed battery --------------------------------------------------------------------------------------

    /** @return a copy of the installed battery, or {@link ItemStack#EMPTY}. Mutating it does not affect the flashlight. */
    public static ItemStack getBattery(ItemStack flashlight) {
        ItemContainerContents contents = flashlight.get(ModComponents.BATTERY.get());
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    public static void setBattery(ItemStack flashlight, ItemStack battery) {
        if (battery.isEmpty()) {
            flashlight.remove(ModComponents.BATTERY.get());
        } else {
            flashlight.set(ModComponents.BATTERY.get(), ItemContainerContents.fromItems(List.of(battery)));
        }
    }

    /** Anything that can hand out FE through the standard item capability (and isn't a flashlight itself). */
    public static boolean isValidBattery(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof FlashlightItem) {
            return false;
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage != null && storage.canExtract() && storage.getMaxEnergyStored() > 0;
    }

    public static int batteryStored(ItemStack battery) {
        IEnergyStorage storage = battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage == null ? 0 : storage.getEnergyStored();
    }

    public static int batteryCapacity(ItemStack battery) {
        IEnergyStorage storage = battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }

    // ---- totals -------------------------------------------------------------------------------------------------

    public static int stored(ItemStack flashlight) {
        return (int) Math.min(Integer.MAX_VALUE,
                (long) internalStored(flashlight) + batteryStored(getBattery(flashlight)));
    }

    public static int capacity(ItemStack flashlight) {
        return (int) Math.min(Integer.MAX_VALUE,
                (long) internalCapacity() + batteryCapacity(getBattery(flashlight)));
    }

    // ---- transfer -----------------------------------------------------------------------------------------------

    /**
     * Consumes up to {@code amount} FE, internal buffer first and then the battery.
     *
     * @return the FE actually consumed
     */
    public static int drain(ItemStack flashlight, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int fromInternal = Math.min(internalStored(flashlight), amount);
        if (fromInternal > 0) {
            flashlight.set(ModComponents.ENERGY.get(), internalStored(flashlight) - fromInternal);
        }
        int remaining = amount - fromInternal;
        int fromBattery = 0;
        if (remaining > 0) {
            ItemStack battery = getBattery(flashlight);
            IEnergyStorage storage = battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
            if (storage != null) {
                fromBattery = storage.extractEnergy(remaining, false);
                if (fromBattery > 0) {
                    // A spent disposable battery is used up; rechargeable ones from other mods stay installed.
                    boolean spent = battery.getItem() instanceof BatteryItem && batteryStored(battery) <= 0;
                    setBattery(flashlight, spent ? ItemStack.EMPTY : battery); // write the modified copy back
                }
            }
        }
        return fromInternal + fromBattery;
    }

    /**
     * Charges the internal buffer first, then the installed battery.
     *
     * @return the FE actually accepted
     */
    public static int charge(ItemStack flashlight, int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int space = Math.max(0, internalCapacity() - internalStored(flashlight));
        int toInternal = Math.min(Math.min(amount, space), FlashlightConfig.batteryTransfer());
        if (toInternal > 0 && !simulate) {
            flashlight.set(ModComponents.ENERGY.get(), internalStored(flashlight) + toInternal);
        }
        int remaining = Math.min(amount, FlashlightConfig.batteryTransfer()) - toInternal;
        int toBattery = 0;
        if (remaining > 0) {
            ItemStack battery = getBattery(flashlight);
            IEnergyStorage storage = battery.isEmpty() ? null : battery.getCapability(Capabilities.EnergyStorage.ITEM);
            if (storage != null && storage.canReceive()) {
                toBattery = storage.receiveEnergy(remaining, simulate);
                if (toBattery > 0 && !simulate) {
                    setBattery(flashlight, battery);
                }
            }
        }
        return toInternal + toBattery;
    }
}
