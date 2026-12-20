package dev.flashlight.entity;

import dev.flashlight.ModEntities;
import dev.flashlight.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * An arrow tipped with a flare. Fired from any bow or crossbow, it sticks to blocks (vanilla arrow behaviour) and to
 * the entities it hits (it rides along with them), burns exactly like a thrown flare, and can never be picked up.
 * Damage is a fixed, minimal amount regardless of draw strength or enchantments.
 */
public class FlarrowEntity extends AbstractArrow implements FlareBurn {
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(FlarrowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_BIRTH =
            SynchedEntityData.defineId(FlarrowEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_STUCK_ID =
            SynchedEntityData.defineId(FlarrowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_STUCK_OFFSET =
            SynchedEntityData.defineId(FlarrowEntity.class, EntityDataSerializers.VECTOR3);

    public static final float DAMAGE = 1.0f;

    private int age;

    public FlarrowEntity(EntityType<? extends FlarrowEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public FlarrowEntity(Level level, LivingEntity owner, ItemStack ammo, @Nullable ItemStack weapon) {
        super(ModEntities.FLARROW.get(), owner, level, new ItemStack(ModItems.FLARROW.get()), weapon);
        this.pickup = Pickup.DISALLOWED;
        setColorFrom(ammo);
    }

    public FlarrowEntity(Level level, double x, double y, double z, ItemStack ammo) {
        super(ModEntities.FLARROW.get(), x, y, z, level, new ItemStack(ModItems.FLARROW.get()), null);
        this.pickup = Pickup.DISALLOWED;
        setColorFrom(ammo);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOR, -1);
        builder.define(DATA_BIRTH, 0L);
        builder.define(DATA_STUCK_ID, -1);
        builder.define(DATA_STUCK_OFFSET, new Vector3f());
    }

    // ---- appearance -------------------------------------------------------------------------------------------------

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public void setColorFrom(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        this.entityData.set(DATA_COLOR, dyed == null ? -1 : dyed.rgb());
    }

    @Override
    public int getFlareColor() {
        return getColor();
    }

    @Override
    public float getAgeTicks(float partialTick) {
        return Math.max(0f, (float) (this.level().getGameTime() - this.entityData.get(DATA_BIRTH)) + partialTick);
    }

    @Override
    public Vec3 getLightOffset(float partialTick) {
        Vec3 pos = getPosition(partialTick);
        if (!isStuckInEntity()) {
            // Embedded in a block? Then push the light out through the face the arrow went into. Backing off along the
            // arrow doesn't work: at a shallow angle that barely leaves the wall.
            Vec3 out = outOfBlock(pos);
            if (out != null) {
                return out;
            }
        }
        // In flight, or stuck in an entity: sit a little behind the tip.
        return getViewVector(partialTick).scale(-0.35);
    }

    /** Offset that moves {@code pos} to just outside the solid block it's embedded in, or null if it isn't in one. */
    @Nullable
    private Vec3 outOfBlock(Vec3 pos) {
        var level = this.level();
        Vec3 view = getViewVector(1f);
        // The tip sits on or just inside a face, so the block it's "in" may be on either side of that face.
        // Also look slightly around it: an arrow skimming the surface at a shallow angle can sit right on the face.
        java.util.List<BlockPos> cells = new java.util.ArrayList<>();
        cells.add(BlockPos.containing(pos));
        cells.add(BlockPos.containing(pos.add(view.scale(0.15))));
        for (int i = 0; i < 8; i++) {
            cells.add(BlockPos.containing(pos.x + ((i & 1) == 0 ? -0.2 : 0.2), pos.y + ((i & 2) == 0 ? -0.2 : 0.2), pos.z + ((i & 4) == 0 ? -0.2 : 0.2)));
        }
        for (BlockPos cell : cells) {
            if (level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
                continue;
            }
            Direction bestDir = null;
            double bestDist = Double.MAX_VALUE, bestFace = 0;
            for (Direction dir : Direction.values()) {
                BlockPos neighbour = cell.relative(dir);
                if (!level.getBlockState(neighbour).getCollisionShape(level, neighbour).isEmpty()) {
                    continue;
                }
                int c = dir.getAxis().choose(cell.getX(), cell.getY(), cell.getZ());
                double face = dir.getAxisDirection() == Direction.AxisDirection.POSITIVE ? c + 1 : c;
                double d = Math.abs(dir.getAxis().choose(pos.x, pos.y, pos.z) - face);
                if (d < bestDist) {
                    bestDist = d;
                    bestDir = dir;
                    bestFace = face;
                }
            }
            if (bestDir != null) {
                // Put the light 0.4 blocks out from that face, measured along its normal.
                double move = bestFace + bestDir.getAxisDirection().getStep() * 0.4
                        - bestDir.getAxis().choose(pos.x, pos.y, pos.z);
                // `move` is already signed along the axis, so use the axis itself, not the direction's step.
                return switch (bestDir.getAxis()) {
                    case X -> new Vec3(move, 0, 0);
                    case Y -> new Vec3(0, move, 0);
                    case Z -> new Vec3(0, 0, move);
                };
            }
        }
        return null;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        // Called from the super constructor, so this can't depend on any field of ours.
        return new ItemStack(ModItems.FLARROW.get());
    }

    @Override
    protected boolean tryPickup(net.minecraft.world.entity.player.Player player) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    // ---- sticking to entities ---------------------------------------------------------------------------------------

    @Nullable
    private Entity getStuckTarget() {
        int id = this.entityData.get(DATA_STUCK_ID);
        return id < 0 ? null : this.level().getEntity(id);
    }

    private boolean isStuckInEntity() {
        return this.entityData.get(DATA_STUCK_ID) >= 0;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        // Same on both sides is not needed: the server decides; the client learns through the synched data.
        if (this.level().isClientSide || isStuckInEntity()) {
            return;
        }
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        var source = this.damageSources().arrow(this, owner != null ? owner : this);
        if (target.hurt(source, DAMAGE)) {
            if (this.isOnFire()) {
                target.igniteForSeconds(5);
            }
            if (target.isAlive() || target.getType() != EntityType.PLAYER) {
                Vec3 offset = hit.getLocation().subtract(target.position());
                this.entityData.set(DATA_STUCK_OFFSET, offset.toVector3f());
                this.entityData.set(DATA_STUCK_ID, target.getId());
                this.setNoPhysics(true);
                this.setDeltaMovement(Vec3.ZERO);
            }
        } else {
            // Ignored (invulnerable, blocking...): bounce off and fall.
            this.setDeltaMovement(this.getDeltaMovement().scale(-0.1));
            this.setYRot(this.getYRot() + 180f);
            this.yRotO += 180f;
        }
    }

    // ---- ticking ----------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.tickCount == 1 && this.age == 0) {
            this.entityData.set(DATA_BIRTH, this.level().getGameTime());
        }
        super.tick();

        int stuckId = this.entityData.get(DATA_STUCK_ID);
        if (stuckId >= 0) {
            Entity target = this.level().getEntity(stuckId);
            if (target != null && target.isAlive()) {
                Vector3f off = this.entityData.get(DATA_STUCK_OFFSET);
                this.setPos(target.getX() + off.x, target.getY() + off.y, target.getZ() + off.z);
                this.setDeltaMovement(Vec3.ZERO);
            } else if (!this.level().isClientSide && (target == null || !target.isAlive())) {
                // Whatever it was stuck in is gone: drop.
                this.entityData.set(DATA_STUCK_ID, -1);
                this.setNoPhysics(false);
            }
        }

        if (this.level().isClientSide) {
            FlareBurn.emitParticles(this, getColor(), getAgeTicks(0f), position().add(getLightOffset(0f)));
        } else if (++this.age >= FlareBurn.LIFETIME) {
            this.discard();
        }
    }

    // ---- persistence ------------------------------------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", this.age);
        tag.putInt("Color", getColor());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.age = tag.getInt("Age");
        this.entityData.set(DATA_COLOR, tag.contains("Color") ? tag.getInt("Color") : -1);
        this.entityData.set(DATA_BIRTH, this.level().getGameTime() - this.age);
        this.pickup = Pickup.DISALLOWED;
        // Stuck-in-entity state is not saved: after a reload it just falls or sits where it is.
    }
}
