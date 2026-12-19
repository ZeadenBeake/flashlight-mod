package dev.flashlight.client;

import dev.flashlight.FlashlightMod;
import dev.flashlight.ModItems;
import dev.flashlight.item.FlashlightItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = FlashlightMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Lets the item model switch to the glowing-lens variant: see models/item/flashlight.json "overrides".
        event.enqueueWork(() -> ItemProperties.register(ModItems.FLASHLIGHT.get(),
                ResourceLocation.fromNamespaceAndPath(FlashlightMod.MOD_ID, "active"),
                (stack, level, entity, seed) -> FlashlightItem.isOn(stack) ? 1.0f : 0.0f));
    }

    private ClientSetup() {
    }
}
