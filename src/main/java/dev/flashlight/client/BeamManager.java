package dev.flashlight.client;

import dev.flashlight.FlashlightConfig;
import dev.flashlight.FlashlightMod;
import dev.flashlight.item.FlashlightItem;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.SpotLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Owns one Veil {@link SpotLightData} per player who is holding a lit flashlight, and keeps it glued to that player's
 * hand every frame. No vanilla light sources (or light-level tricks) are involved: it's all Veil's deferred lighting.
 */
@EventBusSubscriber(modid = FlashlightMod.MOD_ID, value = Dist.CLIENT)
public final class BeamManager {
    /** Don't bother lighting up flashlights that are further away than this (squared). */
    private static final double MAX_DISTANCE_SQ = 96.0 * 96.0;

    private static final Map<UUID, LightRenderHandle<SpotLightData>> BEAMS = new HashMap<>();

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        // Veil draws its lights later in the frame; AFTER_SKY is the first stage, so every beam is current by then.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            freeAll();
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        Map<UUID, Boolean> seen = new HashMap<>();

        for (AbstractClientPlayer player : level.players()) {
            InteractionHand hand = FlashlightItem.getEmittingHand(player);
            if (hand == null || player.isSpectator() || player.distanceToSqr(cameraPos) > MAX_DISTANCE_SQ) {
                continue;
            }
            LightRenderHandle<SpotLightData> handle = BEAMS.get(player.getUUID());
            if (handle == null || !handle.isValid()) {
                handle = VeilRenderSystem.renderer().getLightRenderer().addLight(new SpotLightData());
                BEAMS.put(player.getUUID(), handle);
            }
            boolean rightSide = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
            float side = rightSide ? 1f : -1f;
            boolean firstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson();

            SpotLightData light = handle.getLightData();
            configure(light);
            if (firstPerson) {
                placeFromCamera(light, camera, side);
            } else {
                placeFromEntity(light, player, partialTick, side);
            }
            seen.put(player.getUUID(), Boolean.TRUE);
        }

        for (Iterator<Map.Entry<UUID, LightRenderHandle<SpotLightData>>> it = BEAMS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, LightRenderHandle<SpotLightData>> entry = it.next();
            if (!seen.containsKey(entry.getKey())) {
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
        for (LightRenderHandle<SpotLightData> handle : BEAMS.values()) {
            handle.free();
        }
        BEAMS.clear();
    }

    private static void configure(SpotLightData light) {
        // Veil spot light: `size` is the outer half-angle of the cone, `angle` the width of the soft edge inside it.
        float outer = (float) Math.toRadians(FlashlightConfig.beamAngleDegrees());
        float soft = Mth.clamp((float) Math.toRadians(FlashlightConfig.beamSoftnessDegrees()), 0.01f, outer);
        light.setColor(1.0f, 0.94f, 0.82f)
                .setBrightness(FlashlightConfig.beamBrightness())
                .setSize(outer)
                .setAngle(soft)
                .setDistance(FlashlightConfig.beamRange())
                .setOcclusionEnabled(FlashlightConfig.beamShadows())
                .setInscatteringStrength(FlashlightConfig.beamVisibility());
    }

    /** Your own flashlight in first person: aim exactly where the camera looks, emit from near the held item. */
    private static void placeFromCamera(SpotLightData light, Camera camera, float side) {
        Vector3f look = new Vector3f(camera.getLookVector());
        Vector3f left = new Vector3f(camera.getLeftVector());
        Vector3f up = new Vector3f(camera.getUpVector());
        Vec3 pos = camera.getPosition();
        light.getPositionMutable().set(
                pos.x + look.x * 0.35 - left.x * 0.28 * side - up.x * 0.22,
                pos.y + look.y * 0.35 - left.y * 0.28 * side - up.y * 0.22,
                pos.z + look.z * 0.35 - left.z * 0.28 * side - up.z * 0.22);
        aim(light, look, up);
    }

    /** Everyone else (and yourself in third person): interpolated head orientation, emitting from about hand height. */
    private static void placeFromEntity(SpotLightData light, AbstractClientPlayer player, float partialTick, float side) {
        float yaw = player.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
        float pitch = player.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        float sy = Mth.sin(yaw), cy = Mth.cos(yaw), sp = Mth.sin(pitch), cp = Mth.cos(pitch);
        Vector3f look = new Vector3f(-sy * cp, -sp, cy * cp);
        Vector3f up = new Vector3f(-sy * sp, cp, cy * sp);
        Vector3f right = new Vector3f(-cy, 0, -sy);

        Vec3 eye = player.getEyePosition(partialTick);
        light.getPositionMutable().set(
                eye.x + look.x * 0.35 + right.x * 0.3 * side - up.x * 0.3,
                eye.y + look.y * 0.35 + right.y * 0.3 * side - up.y * 0.3,
                eye.z + look.z * 0.35 + right.z * 0.3 * side - up.z * 0.3);
        aim(light, look, up);
    }

    /** Same convention as {@link SpotLightData#setTo(Camera)}: the cone points along {@code look}. */
    private static void aim(SpotLightData light, Vector3f look, Vector3f up) {
        light.getOrientationMutable().identity().lookAlong(-look.x, -look.y, -look.z, up.x, up.y, up.z);
    }

    private BeamManager() {
    }
}
