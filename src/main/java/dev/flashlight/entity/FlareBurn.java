package dev.flashlight.entity;

import dev.flashlight.FlareColors;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Anything that burns like a flare (thrown flares and flarrows): the shared one-minute timeline, colour handling and
 * particles. The light itself is drawn on the client by {@code FlareLights}.
 */
public interface FlareBurn {
    // ---- timeline (ticks) ---------------------------------------------------------------------------------------
    /** Total burn time: one minute. */
    int LIFETIME = 60 * 20;
    /** Full intensity until here (45 s). */
    int FULL_UNTIL = 45 * 20;
    /** Dimming from full to half over the next 12 s, i.e. until 57 s. The last three seconds are the sputter/fade-out. */
    int DIM_UNTIL = 57 * 20;

    /** @return the dye RGB, or -1 for an undyed (warm white) flare. */
    int getFlareColor();

    /** Age in ticks as the client sees it, with sub-tick precision. */
    float getAgeTicks(float partialTick);

    /** Where the light sits relative to the entity (e.g. a flarrow's light sits behind its tip so it isn't inside the block it's stuck in). */
    default Vec3 getLightOffset(float partialTick) {
        return new Vec3(0, 0.15, 0);
    }

    /** The color of the emitted light as RGB 0-1, normalised so its brightest channel is 1. */
    default float[] getLightColor() {
        return lightColor(getFlareColor());
    }

    static float[] lightColor(int rgb) {
        if (rgb < 0) {
            return FlareColors.UNDYED_LIGHT;
        }
        float r = (rgb >> 16 & 0xFF) / 255f, g = (rgb >> 8 & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        float max = Math.max(1e-3f, Math.max(r, Math.max(g, b)));
        return new float[]{r / max, g / max, b / max};
    }

    /**
     * Brightness multiplier (0..1) for a flare of the given age.
     * <ul>
     *   <li>0-45 s: 1.0</li>
     *   <li>45-57 s: linearly down to 0.5</li>
     *   <li>57-60 s with {@code sputter}: gutters at up to half brightness, with more and more dropouts until it's dead</li>
     *   <li>57-60 s without {@code sputter}: holds at 0.5 for two seconds, then fades smoothly to nothing over the final second
     *       (no flicker at all, for people sensitive to flashing)</li>
     * </ul>
     *
     * @param seed any per-flare value; only used to de-synchronise the sputter of different flares
     */
    static float brightnessAt(float ageTicks, boolean sputter, int seed) {
        if (ageTicks >= LIFETIME) {
            return 0f;
        }
        if (ageTicks < FULL_UNTIL) {
            return 1f;
        }
        if (ageTicks < DIM_UNTIL) {
            return Mth.lerp((ageTicks - FULL_UNTIL) / (DIM_UNTIL - FULL_UNTIL), 1f, 0.5f);
        }
        float into = (ageTicks - DIM_UNTIL) / (LIFETIME - DIM_UNTIL); // 0..1 over the final 3 s
        if (!sputter) {
            return into < 2f / 3f ? 0.5f : 0.5f * (1f - (into - 2f / 3f) * 3f);
        }
        // Sputter: re-roll every 3 ticks (~6-7 Hz), and the chance of being "off" rises as it dies.
        int step = (int) (ageTicks / 3f);
        float roll = hash01(seed, step);
        float chanceOn = 0.85f - 0.8f * into;
        if (roll > chanceOn) {
            return 0f;
        }
        return 0.5f * (1f - into) * (0.6f + 0.4f * hash01(seed + 101, step));
    }

    private static float hash01(int seed, int step) {
        int h = seed * 73856093 ^ step * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535f;
    }

    /** Sparks and a little smoke while it's burning. Colour follows the dye; cosmetic and client-only. */
    static void emitParticles(Entity entity, int rgb, float ageTicks, Vec3 at) {
        float brightness = brightnessAt(ageTicks, true, entity.getId());
        if (brightness <= 0f) {
            return;
        }
        var level = entity.level();
        var random = entity.getRandom();
        if (random.nextFloat() < 0.5f + 0.5f * brightness) {
            double px = at.x + (random.nextDouble() - 0.5) * 0.1;
            double pz = at.z + (random.nextDouble() - 0.5) * 0.1;
            double dy = 0.01 + random.nextDouble() * 0.03;
            if (rgb < 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, px, at.y, pz, 0, dy, 0);
            } else {
                Vector3f color = new Vector3f((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f);
                level.addParticle(new DustParticleOptions(color, 0.7f), px, at.y, pz, 0, dy, 0);
            }
        }
        if (entity.tickCount % 3 == 0) {
            level.addParticle(ParticleTypes.SMOKE, at.x, at.y + 0.05, at.z, 0, 0.02, 0);
        }
    }
}
