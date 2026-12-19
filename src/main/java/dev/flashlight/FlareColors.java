package dev.flashlight;

import net.minecraft.world.item.DyeColor;

import java.util.Map;

/**
 * The light/tint color of a flare made with each vanilla dye. These are deliberately more saturated than the dye
 * textures (a "black" flare would otherwise be an invisible black light). {@code tools/gen_flare_recipes.py} reads this
 * table to generate the crafting recipes, so keep the {@code DyeColor.X, 0xRRGGBB} line format.
 */
public final class FlareColors {
    public static final Map<DyeColor, Integer> RGB = Map.ofEntries(
            Map.entry(DyeColor.WHITE, 0xEAF4FF),
            Map.entry(DyeColor.ORANGE, 0xFF8C1E),
            Map.entry(DyeColor.MAGENTA, 0xFF32DC),
            Map.entry(DyeColor.LIGHT_BLUE, 0x5ABEFF),
            Map.entry(DyeColor.YELLOW, 0xFFE13C),
            Map.entry(DyeColor.LIME, 0x8CFF28),
            Map.entry(DyeColor.PINK, 0xFF82B4),
            Map.entry(DyeColor.GRAY, 0x96A0AA),
            Map.entry(DyeColor.LIGHT_GRAY, 0xD2D7DC),
            Map.entry(DyeColor.CYAN, 0x1EE6E6),
            Map.entry(DyeColor.PURPLE, 0xA03CFF),
            Map.entry(DyeColor.BLUE, 0x3250FF),
            Map.entry(DyeColor.BROWN, 0xBE6E32),
            Map.entry(DyeColor.GREEN, 0x1EDC3C),
            Map.entry(DyeColor.RED, 0xFF1E14),
            Map.entry(DyeColor.BLACK, 0x5A3CC8)   // "blacklight" violet
    );

    /** Tint of the flare item/head when no dye is used: a warm white. */
    public static final int UNDYED_TINT = 0xFFD9A8;
    /** Light color (RGB 0-1) of an undyed flare. */
    public static final float[] UNDYED_LIGHT = {1.0f, 0.88f, 0.70f};

    private FlareColors() {
    }
}
