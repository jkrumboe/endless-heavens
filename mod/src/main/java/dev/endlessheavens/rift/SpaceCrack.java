package dev.endlessheavens.rift;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.CultivationLogic;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A tear in space. It pulls at what is near, and leads into the void, or out of it again. */
public class SpaceCrack extends Entity {
    /** WOUND: left behind by a blow, far too narrow to pass, but sharp. */
    public enum Kind { NATURAL, MADE, WOUND, EXIT }
    /** How long it takes to open and to close. */
    public static final int OPENING = 30;
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SpaceCrack.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SpaceCrack.class, EntityDataSerializers.INT);
    /** Ticks that are left, or -1 if it stays. */
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpaceCrack.class, EntityDataSerializers.INT);
    /** The piece of void behind it, or -1 if nobody has been there yet. */
    int pocket = -1;
    @Nullable private UUID owner;
    /** How far it is open, on the client. */
    public float wide, lastWide;

    public SpaceCrack(EntityType<? extends SpaceCrack> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static SpaceCrack open(ServerLevel level, Vec3 at, int life, float size, Kind kind) {
        SpaceCrack c = new SpaceCrack(EndlessHeavens.SPACE_CRACK.get(), level);
        c.entityData.set(SIZE, size);
        c.entityData.set(KIND, kind.ordinal());
        c.entityData.set(LIFE, life);
        c.setPos(at);
        c.setYRot(level.random.nextFloat() * 360);
        level.addFreshEntity(c);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.AMBIENT, 1.5F * size, 0.4F);
        if (kind != Kind.WOUND) level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.AMBIENT, 1.2F, 0.5F);
        return c;
    }

    public void setOwner(Entity e) { owner = e.getUUID(); }
    public float size() { return entityData.get(SIZE); }
    public Kind kind() { return Kind.values()[Mth.clamp(entityData.get(KIND), 0, 3)]; }
    public int life() { return entityData.get(LIFE); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1F).define(KIND, 0).define(LIFE, 200);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) { return super.getDimensions(pose).scale(size()); }
    @Override
    public boolean isPickable() { return false; }
    @Override
    public boolean isPushable() { return false; }
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }

    @Override
    public void tick() {
        super.tick();
        int life = life();
        if (level().isClientSide) {
            lastWide = wide;
            wide += ((life >= 0 && life < OPENING ? 0 : 1) - wide) * 0.12F;
            shine();
            return;
        }
        if (life >= 0) {
            if (life == 0) {
                discard();
                return;
            }
            entityData.set(LIFE, life - 1);
            if (life == OPENING) playSound(SoundEvents.BEACON_DEACTIVATE, 1, 0.5F);
        }
        if (tickCount % 70 == 1) playSound(SoundEvents.PORTAL_AMBIENT, 0.6F, 0.5F);
        if (tickCount < OPENING || life >= 0 && life < OPENING) return;
        Kind kind = kind();
        Vec3 middle = getBoundingBox().getCenter();
        double far = kind == Kind.WOUND ? 5 : kind == Kind.EXIT ? 0 : 4.5 * size();
        if (far > 0) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(far), this::grabs)) {
            Vec3 way = middle.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
            double d = way.length();
            if (d > far || d < 0.2 || e.isShiftKeyDown()) continue; // whoever stands firm is not moved
            double pull = 0.05 * (1 - d / far) * (kind == Kind.WOUND ? 2 : 1);
            e.push(way.x / d * pull, way.y / d * pull * 0.4, way.z / d * pull);
            e.hurtMarked = true;
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox(), this::grabs)) {
            if (e instanceof ServerPlayer p && kind != Kind.WOUND) {
                if (kind == Kind.EXIT) Rift.leave(p, false);
                else Rift.enter(p, this);
            } else if (kind != Kind.EXIT && tickCount % 10 == 0) {
                Entity by = owner == null ? null : ((ServerLevel) level()).getEntity(owner);
                float harm = kind != Kind.WOUND || !(by instanceof ServerPlayer p) ? 6 : 6 + 1.5F * CultivationLogic.get(p).level();
                e.hurt(by instanceof ServerPlayer p ? damageSources().indirectMagic(p, p) : damageSources().magic(), harm);
            }
        }
    }

    private boolean grabs(LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && !e.getUUID().equals(owner) && !(e instanceof ServerPlayer p && p.isCreative() && kind() == Kind.WOUND);
    }

    /** Light and dust are drawn into it. */
    private void shine() {
        if (wide < 0.3F) return;
        double h = getBbHeight(), y = getY() + h / 2;
        for (int i = 0; i < 2; i++) level().addParticle(Qi.of(Qi.Look.GATHER, random.nextInt(3) == 0 ? 0xE8D8FF : 0x8A48FF, 0.9F * size()), getX(), y + (random.nextDouble() - 0.5) * h * 0.7, getZ(), random.nextGaussian() * 1.5, random.nextGaussian(), random.nextGaussian() * 1.5);
        if (random.nextInt(8) == 0) level().addParticle(Qi.of(Qi.Look.SPARK, 0xC8A8FF, 1.2F * size()), getX() + random.nextGaussian() * 0.4, y + random.nextGaussian() * h * 0.4, getZ() + random.nextGaussian() * 0.4, 0, 0, 0);
        if (random.nextInt(5) == 0) level().addParticle(Qi.of(Qi.Look.INK, Qi.INK_COLOR, 1.4F * size()), getX(), y, getZ(), random.nextGaussian() * 0.03, 0.01, random.nextGaussian() * 0.03);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(SIZE, tag.contains("Size") ? tag.getFloat("Size") : 1);
        entityData.set(KIND, tag.getInt("Kind"));
        entityData.set(LIFE, tag.contains("Life") ? tag.getInt("Life") : 2400);
        pocket = tag.contains("Pocket") ? tag.getInt("Pocket") : -1;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Size", size());
        tag.putInt("Kind", kind().ordinal());
        tag.putInt("Life", life());
        tag.putInt("Pocket", pocket);
        if (owner != null) tag.putUUID("Owner", owner);
    }
}
