package dev.flashlight.energy;

import dev.flashlight.ModComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** An {@link IEnergyStorage} view of the FE stored in an item stack's {@code flashlight:energy} component. */
public class StackEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;
    private final int capacity;
    private final int maxReceive;
    private final int maxExtract;

    public StackEnergyStorage(ItemStack stack, int capacity, int maxReceive, int maxExtract) {
        this.stack = stack;
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int stored = getEnergyStored();
        int accepted = Mth.clamp(Math.min(toReceive, maxReceive), 0, capacity - stored);
        if (accepted > 0 && !simulate) {
            stack.set(ModComponents.ENERGY.get(), stored + accepted);
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        int stored = getEnergyStored();
        int taken = Mth.clamp(Math.min(toExtract, maxExtract), 0, stored);
        if (taken > 0 && !simulate) {
            stack.set(ModComponents.ENERGY.get(), stored - taken);
        }
        return taken;
    }

    @Override
    public int getEnergyStored() {
        return Math.min(stack.getOrDefault(ModComponents.ENERGY.get(), 0), capacity);
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0;
    }

    @Override
    public boolean canReceive() {
        return maxReceive > 0;
    }
}
