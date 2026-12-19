package dev.flashlight;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class FlashlightConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    private static final ModConfigSpec.IntValue FLASHLIGHT_CAPACITY;
    private static final ModConfigSpec.IntValue BATTERY_CAPACITY;
    private static final ModConfigSpec.IntValue BATTERY_TRANSFER;
    private static final ModConfigSpec.IntValue ENERGY_PER_TICK;

    private static final ModConfigSpec.DoubleValue BEAM_RANGE;
    private static final ModConfigSpec.DoubleValue BEAM_ANGLE;
    private static final ModConfigSpec.DoubleValue BEAM_SOFTNESS;
    private static final ModConfigSpec.DoubleValue BEAM_BRIGHTNESS;
    private static final ModConfigSpec.BooleanValue BEAM_SHADOWS;
    private static final ModConfigSpec.DoubleValue BEAM_FOG;

    private static final ModConfigSpec.DoubleValue FLARE_RADIUS;
    private static final ModConfigSpec.DoubleValue FLARE_BRIGHTNESS;
    private static final ModConfigSpec.BooleanValue FLARE_SPUTTER;
    private static final ModConfigSpec.IntValue FLARE_MAX_LIGHTS;

    static {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        server.push("energy");
        FLASHLIGHT_CAPACITY = server.comment("FE the flashlight itself can store (its internal buffer).")
                .defineInRange("flashlightCapacity", 10_000, 0, Integer.MAX_VALUE);
        BATTERY_CAPACITY = server.comment("FE the Flashlight Battery item can store.")
                .defineInRange("batteryCapacity", 50_000, 1, Integer.MAX_VALUE);
        BATTERY_TRANSFER = server.comment("Max FE per tick the battery item accepts/gives, and max FE per tick the flashlight accepts.")
                .defineInRange("transferRate", 1_000, 1, Integer.MAX_VALUE);
        ENERGY_PER_TICK = server.comment("FE drained per tick while the flashlight is on (20 ticks = 1 second).")
                .defineInRange("energyPerTick", 2, 0, 100_000);
        server.pop();
        SERVER_SPEC = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("beam");
        BEAM_RANGE = client.comment("How far the beam reaches, in blocks.")
                .defineInRange("range", 32.0, 4.0, 128.0);
        BEAM_ANGLE = client.comment("Outer half-angle of the cone, in degrees.")
                .defineInRange("coneAngle", 28.0, 5.0, 85.0);
        BEAM_SOFTNESS = client.comment("Width of the soft edge of the cone, in degrees (clamped to the cone angle).")
                .defineInRange("edgeSoftness", 14.0, 0.0, 85.0);
        BEAM_BRIGHTNESS = client.comment("Brightness multiplier of the beam.")
                .defineInRange("brightness", 1.6, 0.1, 10.0);
        BEAM_SHADOWS = client.comment("Use Veil's cheap block-based occlusion so light doesn't pass through solid blocks.")
                .define("blockShadows", true);
        BEAM_FOG = client.comment("Strength of the visible beam in the air (Veil in-scattering). 0 disables it.")
                .defineInRange("beamVisibility", 0.0, 0.0, 5.0);
        client.pop();
        client.push("flare");
        FLARE_RADIUS = client.comment("How far a flare's light reaches at full brightness, in blocks.")
                .defineInRange("radius", 16.0, 2.0, 64.0);
        FLARE_BRIGHTNESS = client.comment("Brightness multiplier of flare light.")
                .defineInRange("brightness", 2.0, 0.1, 10.0);
        FLARE_SPUTTER = client.comment(
                        "In its last 3 seconds a flare sputters: it flickers on and off (up to ~7 times a second) while dying.",
                        "Set this to false to replace that with a smooth, flicker-free fade: half brightness for 2 seconds,",
                        "then a one second fade to nothing. Recommended if you are sensitive to flashing lights.")
                .define("sputter", true);
        FLARE_MAX_LIGHTS = client.comment("Most flare lights drawn at once (nearest first); keeps flare spam cheap.")
                .defineInRange("maxLights", 32, 1, 256);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    // Config values throw if read before the config has loaded (e.g. tooltips in the main menu), so guard.
    public static int flashlightCapacity() {
        return SERVER_SPEC.isLoaded() ? FLASHLIGHT_CAPACITY.getAsInt() : 10_000;
    }

    public static int batteryCapacity() {
        return SERVER_SPEC.isLoaded() ? BATTERY_CAPACITY.getAsInt() : 50_000;
    }

    public static int batteryTransfer() {
        return SERVER_SPEC.isLoaded() ? BATTERY_TRANSFER.getAsInt() : 1_000;
    }

    public static int energyPerTick() {
        return SERVER_SPEC.isLoaded() ? ENERGY_PER_TICK.getAsInt() : 2;
    }

    public static float beamRange() {
        return CLIENT_SPEC.isLoaded() ? BEAM_RANGE.get().floatValue() : 32f;
    }

    public static float beamAngleDegrees() {
        return CLIENT_SPEC.isLoaded() ? BEAM_ANGLE.get().floatValue() : 28f;
    }

    public static float beamSoftnessDegrees() {
        return CLIENT_SPEC.isLoaded() ? BEAM_SOFTNESS.get().floatValue() : 14f;
    }

    public static float beamBrightness() {
        return CLIENT_SPEC.isLoaded() ? BEAM_BRIGHTNESS.get().floatValue() : 1.6f;
    }

    public static boolean beamShadows() {
        return !CLIENT_SPEC.isLoaded() || BEAM_SHADOWS.get();
    }

    public static float beamVisibility() {
        return CLIENT_SPEC.isLoaded() ? BEAM_FOG.get().floatValue() : 0f;
    }

    public static float flareRadius() {
        return CLIENT_SPEC.isLoaded() ? FLARE_RADIUS.get().floatValue() : 16f;
    }

    public static float flareBrightness() {
        return CLIENT_SPEC.isLoaded() ? FLARE_BRIGHTNESS.get().floatValue() : 2f;
    }

    public static boolean flareSputter() {
        return !CLIENT_SPEC.isLoaded() || FLARE_SPUTTER.get();
    }

    public static int flareMaxLights() {
        return CLIENT_SPEC.isLoaded() ? FLARE_MAX_LIGHTS.get() : 32;
    }

    private FlashlightConfig() {
    }
}
