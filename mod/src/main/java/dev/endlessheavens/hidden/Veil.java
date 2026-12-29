package dev.endlessheavens.hidden;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** An array that hides what lies behind it. How much of it somebody sees depends on who is looking. */
public class Veil extends Entity {
    public enum Kind { TREASURE, WORLD }
    private static final EntityDataAccessor<String> KEY = SynchedEntityData.defineId(Veil.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Veil.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LAND = SynchedEntityData.defineId(Veil.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(Veil.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EXIT = SynchedEntityData.defineId(Veil.class, EntityDataSerializers.BOOLEAN);
    /** How much this client's player sees of it, 0 to 1. */
    public float seen, lastSeen;

    public Veil(EntityType<? extends Veil> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static Veil raise(ServerLevel level, BlockPos at, String key, Kind kind, SmallWorlds.Kind land, int tier, boolean exit) {
        Veil v = EndlessHeavens.VEIL.get().create(level);
        v.entityData.set(KEY, key);
        v.entityData.set(KIND, kind.ordinal());
        v.entityData.set(LAND, land.ordinal());
        v.entityData.set(TIER, tier);
        v.entityData.set(EXIT, exit);
        v.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(v);
        return v;
    }

    public String key() { return entityData.get(KEY); }
    public Kind kind() { return Kind.values()[Mth.clamp(entityData.get(KIND), 0, 1)]; }
    public SmallWorlds.Kind land() { return SmallWorlds.Kind.byIndex(entityData.get(LAND)); }
    public int tier() { return entityData.get(TIER); }
    public boolean isExit() { return entityData.get(EXIT); }
    public int color() { return kind() == Kind.TREASURE ? 0xFFD872 : land().color; }

    /** What somebody sees of it. An array that is too weak for them hides nothing. */
    public float visibleTo(Player p) {
        Cultivation c = p.getData(EndlessHeavens.CULTIVATION);
        if (isExit() || c.hasDiscovered(key())) return 1;
        int above = Realm.of(p).ordinal() - tier();
        double far = distanceTo(p);
        if (above >= 2) return 0.85F;
        if (above == 1) return 0.5F;
        if (above == 0) return far < 24 ? 0.16F + 0.08F * Mth.sin(tickCount * 0.07F) : 0;
        return far < 14 && tickCount % 170 < 14 ? 0.12F * Mth.sin((tickCount % 170) / 14F * Mth.PI) : 0; // the air shimmers for a moment
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(KEY, "").define(KIND, 0).define(LAND, 0).define(TIER, 0).define(EXIT, false); }
    /** Nobody aims at what they do not see. */
    @Override
    public boolean isPickable() { return !level().isClientSide || seen > 0.3F; }
    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96 * 96; }
    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastSeen = seen;
            Player me = dev.endlessheavens.client.EndlessHeavensClient.me();
            seen += ((me == null ? 0 : visibleTo(me)) - seen) * 0.12F;
            if (seen > 0.3F && random.nextInt(3) == 0) level().addParticle(Qi.of(Qi.Look.GATHER, color(), 0.9F), getX(), getY() + 1.6, getZ(), random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian());
            return;
        }
        if (tickCount % 5 == 0) for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, new AABB(getX() - 0.9, getY(), getZ() - 0.9, getX() + 0.9, getY() + 2.6, getZ() + 0.9), p -> p.isAlive() && !p.isSpectator())) if (knows(p)) use(p);
    }

    private boolean knows(ServerPlayer p) { return isExit() || CultivationLogic.get(p).hasDiscovered(key()) || Realm.of(p).ordinal() > tier(); }

    private void use(ServerPlayer p) {
        if (isRemoved()) return;
        if (isExit()) SmallWorlds.leave(p);
        else HiddenPlaces.open(p, this);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND && knows(p)) use(p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
}
