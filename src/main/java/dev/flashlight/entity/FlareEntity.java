package dev.flashlight.entity;

import dev.flashlight.ModEntities;
import dev.flashlight.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

/**
 * A thrown flare. It is a plain physics projectile: it bounces, rolls and slides off edges (it never sticks), deals
 * one point of damage to the first entity it hits, and burns out after exactly one minute of loaded time.
 * <p>
 * The light itself is drawn on the client by {@code FlareLights}; this class only owns the timeline.
 */
public class FlareEntity extends Projectile implements ItemSupplier, FlareBurn {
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

    @Override
    public ItemStack getItem() {
        ItemStack stack = new ItemStack(ModItems.FLARE.get());
        if (getColor() >= 0) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(getColor(), false));
        }
        return stack;
    }

    // ---- timeline (shared with flarrows: see FlareBurn) ---------------------------------------------------------

    @Override
    public int getFlareColor() {
        return getColor();
    }

    @Override
    public float getAgeTicks(float partialTick) {
        return Math.max(0f, (float) (this.level().getGameTime() - this.entityData.get(DATA_BIRTH)) + partialTick);
    }

    // ---- simulation ---------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            if (++this.age >= FlareBurn.LIFETIME) {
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

    private void emitParticles() {
        FlareBurn.emitParticles(this, getColor(), getAgeTicks(0f), position().add(0, 0.1, 0));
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
