package dev.flashlight;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> REGISTER =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, FlashlightMod.MOD_ID);

    /** FE stored in the item itself (the flashlight's internal buffer, or a battery's charge). */
    public static final Supplier<DataComponentType<Integer>> ENERGY = REGISTER.register("energy",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, Integer.MAX_VALUE))
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Whether the flashlight is switched on. */
    public static final Supplier<DataComponentType<Boolean>> ACTIVE = REGISTER.register("active",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    /**
     * The battery installed in a flashlight. Stored as item container contents (a single slot) because
     * it has proper equals/hashCode, which stack-matching and sync diffing rely on.
     */
    public static final Supplier<DataComponentType<ItemContainerContents>> BATTERY = REGISTER.register("battery",
            () -> DataComponentType.<ItemContainerContents>builder()
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                    .build());

    private ModComponents() {
    }
}
