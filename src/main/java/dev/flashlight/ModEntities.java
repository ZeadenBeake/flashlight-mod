package dev.flashlight;

import dev.flashlight.entity.FlareEntity;
import dev.flashlight.entity.FlarrowEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, FlashlightMod.MOD_ID);

    public static final Supplier<EntityType<FlareEntity>> FLARE = ENTITIES.register("flare",
            () -> EntityType.Builder.<FlareEntity>of(FlareEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(8)
                    .updateInterval(2)      // it bounces around, so sync it more often than the default for projectiles
                    .build("flare"));

    public static final Supplier<EntityType<FlarrowEntity>> FLARROW = ENTITIES.register("flarrow",
            () -> EntityType.Builder.<FlarrowEntity>of(FlarrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .eyeHeight(0.13f)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("flarrow"));

    private ModEntities() {
    }
}
