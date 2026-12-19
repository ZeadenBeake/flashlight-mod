package dev.flashlight.client;

import dev.flashlight.FlareColors;
import dev.flashlight.FlashlightMod;
import dev.flashlight.entity.FlarrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;

import java.util.EnumMap;
import java.util.Map;

/** Draws the arrow with one of 17 pre-coloured textures (vanilla's arrow renderer can't tint). */
public class FlarrowRenderer extends ArrowRenderer<FlarrowEntity> {
    private static final ResourceLocation UNDYED = tex("undyed");
    private static final Map<DyeColor, ResourceLocation> TEXTURES = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor dye : DyeColor.values()) {
            TEXTURES.put(dye, tex(dye.getName()));
        }
    }

    public FlarrowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(FlashlightMod.MOD_ID, "textures/entity/flarrow/flarrow_" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(FlarrowEntity entity) {
        int rgb = entity.getColor();
        if (rgb < 0) {
            return UNDYED;
        }
        DyeColor best = DyeColor.WHITE;
        long bestDist = Long.MAX_VALUE;
        for (Map.Entry<DyeColor, Integer> e : FlareColors.RGB.entrySet()) {
            int c = e.getValue();
            long dr = (c >> 16 & 255) - (rgb >> 16 & 255), dg = (c >> 8 & 255) - (rgb >> 8 & 255), db = (c & 255) - (rgb & 255);
            long d = dr * dr + dg * dg + db * db;
            if (d < bestDist) {
                bestDist = d;
                best = e.getKey();
            }
        }
        return TEXTURES.get(best);
    }
}
