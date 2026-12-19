package dev.flashlight;

import dev.flashlight.energy.FlashlightEnergy;
import dev.flashlight.item.FlashlightItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-side power drain. Runs on both dedicated and integrated servers. */
@EventBusSubscriber(modid = FlashlightMod.MOD_ID)
public final class ServerEvents {
    /**
     * Energy is billed in chunks rather than every tick: every change to the stack's components has to be synced to
     * the owner and to everyone watching them, and a lit flashlight would otherwise resend its stack 20 times a second.
     */
    private static final int DRAIN_INTERVAL_TICKS = 10;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % DRAIN_INTERVAL_TICKS != 0) {
            return;
        }
        InteractionHand hand = FlashlightItem.getEmittingHand(player);
        if (hand == null || player.getAbilities().instabuild) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        int wanted = FlashlightConfig.energyPerTick() * DRAIN_INTERVAL_TICKS;
        int got = FlashlightEnergy.drain(stack, wanted);
        if (got < wanted || FlashlightEnergy.stored(stack) <= 0) {
            stack.set(ModComponents.ACTIVE.get(), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.COMPARATOR_CLICK,
                    SoundSource.PLAYERS, 0.6f, 0.4f);
        }
    }

    private ServerEvents() {
    }
}
