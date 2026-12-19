package dev.flashlight.entity;

import dev.flashlight.FlareColors;
import dev.flashlight.ModEntities;
import dev.flashlight.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A thrown flare. It is a plain physics projectile: it bounces, rolls and slides off edges (it never sticks), deals
 * one point of damage to the first entity it hits, and burns out after exactly one minute of loaded time.
 * <p>
 * The light itself is drawn on the client by {@code FlareLights}; this class only owns the timeline.
 */
public class FlareEntity extends Projectile implements ItemSupplier {
    // ---- timeline (ticks) ---------------------------------------------------------------------------------------
    /** Total burn time: one minute. */
    public static final int LIFETIME = 60 * 20;
    /** Full intensity until here (45 s). */
    public static final int FULL_UNTIL = 45 * 20;
    /** Dimming from full to half over the next 12 s, i.e. until 57 s. */
    public static final int DIM_UNTIL = 57 * 20;
    // The last three seconds (57-60 s) are the sputter / fade-out.

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(FlareEntity.class, EntityDataSerializers.INT);
    /** Game time at which the flare was lit; the client derives the flare's age from this. */
    private static final EntityDataAccessor<Long> DATA_BIRTH =
            SynchedEntityData.defineId(FlareEntity.class, EntityDataSerializers.LONG);

    private static final double GRAVITY = 0.04;
    private static final double RESTITUTION = 0.55;
    private static final float HIT_DAMAGE = 1.0f;

    /** Server-side age in ticks (only counts while the flare is loaded). */
    private int age;
    private boolean hasHurt;

    public FlareEntity(EntityType<? extends FlareEntity> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            this.entityData.set(DATA_BIRTH, level.getGameTime());
        }
    }

    public FlareEntity(Level level, Entity owner) {
        this(ModEntities.FLARE.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
    }

    public FlareEntity(Level level, double x, double y, double z) {
        this(ModEntities.FLARE.get(), level);
        setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_COLOR, -1);
        builder.define(DATA_BIRTH, 0L);
    }

    // ---- color --------------------------------------------------------------------------------------------------

    /** @return the dye RGB, or -1 for an undyed (warm white) flare. */
    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public void setColor(int rgbOrMinusOne) {
        this.entityData.set(DATA_COLOR, rgbOrMinusOne < 0 ? -1 : rgbOrMinusOne & 0xFFFFFF);
    }

    public void setColorFrom(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        setColor(dyed == null ? -1 : dyed.rgb());
    }

    /** The color of the emitted light as RGB 0-1, normalised so its brightest channel is 1. */
    public float[] getLightColor() {
        int rgb = getColor();
        if (rgb < 0) {
            return FlareColors.UNDYED_LIGHT;
        }
        float r = (rgb >> 16 & 0xFF) / 255f, g = (rgb >> 8 & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        float max = Math.max(1e-3f, Math.max(r, Math.max(g, b)));
        return new float[]{r / max, g / max, b / max};
    }

    @Override
    public ItemStack getItem() {
        ItemStack stack = new ItemStack(ModItems.FLARE.get());
        if (getColor() >= 0) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(getColor(), false));
        }
        return stack;
    }

    // ---- timeline -----------------------------------------------------------------------------------------------

    /** Age in ticks as the client sees it, with sub-tick precision. */
    public float getAgeTicks(float partialTick) {
        return Math.max(0f, (float) (this.level().getGameTime() - this.entityData.get(DATA_BIRTH)) + partialTick);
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
    public static float brightnessAt(float ageTicks, boolean sputter, int seed) {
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

    // ---- simulation ---------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            if (++this.age >= LIFETIME) {
                discard();
                return;
            }
        }

        Vec3 v = getDeltaMovement();

        // One point of damage to the first thing we run into, then we just bounce off it like anything else.
        if (!this.level().isClientSide && !this.hasHurt) {
            Vec3 from = position();
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(this.level(), this, from, from.add(v),
                    getBoundingBox().expandTowards(v).inflate(1.0), this::canHitEntity);
            if (hit != null) {
                this.hasHurt = true;
                hit.getEntity().hurt(damageSources().thrown(this, getOwner()), HIT_DAMAGE);
                v = new Vec3(-v.x * 0.3, Math.max(0.1, Math.abs(v.y) * 0.3), -v.z * 0.3);
            }
        }

        // Gravity and drag (water slows it right down).
        if (isInWater()) {
            v = v.scale(0.8).add(0, -0.01, 0);
        } else {
            v = v.scale(0.99).add(0, -GRAVITY, 0);
        }

        Vec3 before = position();
        move(MoverType.SELF, v);
        Vec3 moved = position().subtract(before);

        // Entity.move() zeroes blocked velocity components; work out which axes were blocked ourselves and bounce.
        double nx = v.x, ny = v.y, nz = v.z;
        double impact = 0;
        if (Math.abs(moved.x - v.x) > 1.0E-6) {
            impact = Math.max(impact, Math.abs(v.x));
            nx = -v.x * RESTITUTION;
        }
        if (Math.abs(moved.z - v.z) > 1.0E-6) {
            impact = Math.max(impact, Math.abs(v.z));
            nz = -v.z * RESTITUTION;
        }
        if (Math.abs(moved.y - v.y) > 1.0E-6) {
            impact = Math.max(impact, Math.abs(v.y));
            ny = -v.y * RESTITUTION;
            if (v.y < 0) {              // landed on something
                if (Math.abs(ny) < 0.06) {
                    ny = 0;             // too weak to bounce: come to rest
                }
                nx *= 0.75;
                nz *= 0.75;
            }
        }
        if (onGround()) {               // rolling friction
            nx *= 0.85;
            nz *= 0.85;
        }
        if (Math.abs(nx) < 0.003) nx = 0;
        if (Math.abs(nz) < 0.003) nz = 0;
        setDeltaMovement(nx, ny, nz);

        if (impact > 0.2 && !this.level().isClientSide) {
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_HIT, SoundSource.NEUTRAL,
                    Math.min(1f, (float) impact), 1.4f + this.random.nextFloat() * 0.3f);
        }

        if (this.level().isClientSide) {
            emitParticles();
        }
    }

    /** Sparks and a little smoke while it's burning. Colour follows the dye; cosmetic and client-only. */
    private void emitParticles() {
        float brightness = brightnessAt(getAgeTicks(0f), true, getId());
        if (brightness <= 0f) {
            return;
        }
        int rgb = getColor();
        if (this.random.nextFloat() < 0.5f + 0.5f * brightness) {
            double px = getX() + (this.random.nextDouble() - 0.5) * 0.1;
            double pz = getZ() + (this.random.nextDouble() - 0.5) * 0.1;
            double dy = 0.01 + this.random.nextDouble() * 0.03;
            if (rgb < 0) {
                this.level().addParticle(ParticleTypes.SMALL_FLAME, px, getY() + 0.1, pz, 0, dy, 0);
            } else {
                Vector3f color = new Vector3f((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f);
                this.level().addParticle(new DustParticleOptions(color, 0.7f), px, getY() + 0.1, pz, 0, dy, 0);
            }
        }
        if (this.tickCount % 3 == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.15, getZ(), 0, 0.02, 0);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---- persistence --------------------------------------------------------------------------------------------

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", this.age);
        tag.putInt("Color", getColor());
        tag.putBoolean("HasHurt", this.hasHurt);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.age = tag.getInt("Age");
        this.hasHurt = tag.getBoolean("HasHurt");
        setColor(tag.contains("Color") ? tag.getInt("Color") : -1);
        // The flare only ages while loaded, so re-derive the (synced) birth time from the age we saved.
        this.entityData.set(DATA_BIRTH, this.level().getGameTime() - this.age);
    }
}
