package dev.flashlight.energy;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The FE capability a flashlight exposes to the world (chargers, cables, ...). It can be charged, filling the internal
 * buffer and then the installed battery, but it can't be drained from outside; only the lamp consumes power.
 */
public class FlashlightEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;

    public FlashlightEnergyStorage(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        return FlashlightEnergy.charge(stack, toReceive, simulate);
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return FlashlightEnergy.stored(stack);
    }

    @Override
    public int getMaxEnergyStored() {
        return FlashlightEnergy.capacity(stack);
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
