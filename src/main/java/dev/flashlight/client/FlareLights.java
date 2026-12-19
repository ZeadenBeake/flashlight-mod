package dev.flashlight.client;

import dev.flashlight.FlashlightConfig;
import dev.flashlight.FlashlightMod;
import dev.flashlight.entity.FlareBurn;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.PointLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One Veil point light per burning flare or flarrow (nearest first, capped by config), tracking the flare every frame. */
@EventBusSubscriber(modid = FlashlightMod.MOD_ID, value = Dist.CLIENT)
public final class FlareLights {
    private static final double MAX_DISTANCE_SQ = 128.0 * 128.0;

    private static final Map<Integer, LightRenderHandle<PointLightData>> LIGHTS = new HashMap<>();

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            freeAll();
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cameraPos = event.getCamera().getPosition();

        List<Entity> flares = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof FlareBurn && !entity.isRemoved() && entity.distanceToSqr(cameraPos) < MAX_DISTANCE_SQ) {
                flares.add(entity);
            }
        }
        flares.sort((a, b) -> Double.compare(a.distanceToSqr(cameraPos), b.distanceToSqr(cameraPos)));

        boolean sputter = FlashlightConfig.flareSputter();
        float radius = FlashlightConfig.flareRadius();
        float brightnessScale = FlashlightConfig.flareBrightness();
        int max = FlashlightConfig.flareMaxLights();

        Set<Integer> live = new HashSet<>();
        for (Entity flare : flares) {
            FlareBurn burn = (FlareBurn) flare;
            if (live.size() >= max) {
                break;
            }
            float brightness = FlareBurn.brightnessAt(burn.getAgeTicks(partialTick), sputter, flare.getId());
            if (brightness <= 0.001f) {
                continue; // dead, or in a sputter dropout: no light this frame
            }
            LightRenderHandle<PointLightData> handle = LIGHTS.get(flare.getId());
            if (handle == null || !handle.isValid()) {
                handle = VeilRenderSystem.renderer().getLightRenderer().addLight(new PointLightData());
                LIGHTS.put(flare.getId(), handle);
            }
            float[] color = burn.getLightColor();
            Vec3 pos = flare.getPosition(partialTick).add(burn.getLightOffset(partialTick));
            handle.getLightData()
                    .setPosition(pos.x, pos.y, pos.z)
                    .setColor(color[0], color[1], color[2])
                    .setBrightness(brightnessScale * brightness)
                    .setRadius(radius * (0.6f + 0.4f * brightness)) // the pool of light shrinks a little as it fades
                    .setOcclusionEnabled(FlashlightConfig.beamShadows());
            live.add(flare.getId());
        }

        for (Iterator<Map.Entry<Integer, LightRenderHandle<PointLightData>>> it = LIGHTS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, LightRenderHandle<PointLightData>> entry = it.next();
            if (!live.contains(entry.getKey())) {
                entry.getValue().free();
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        freeAll();
    }

    private static void freeAll() {
        for (LightRenderHandle<PointLightData> handle : LIGHTS.values()) {
            handle.free();
        }
        LIGHTS.clear();
    }

    private FlareLights() {
    }
}
