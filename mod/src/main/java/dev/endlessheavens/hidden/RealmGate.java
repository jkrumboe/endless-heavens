package dev.endlessheavens.hidden;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.effect.Qi;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** The way into a secret realm, and out of it again. */
public class RealmGate extends Entity {
    private static final EntityDataAccessor<Integer> NUMBER = SynchedEntityData.defineId(RealmGate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(RealmGate.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EXIT = SynchedEntityData.defineId(RealmGate.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(RealmGate.class, EntityDataSerializers.INT);
    /** How far it is open, on the client. */
    public float wide, lastWide;

    public RealmGate(EntityType<? extends RealmGate> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static RealmGate raise(ServerLevel level, BlockPos at, int number, boolean exit) {
        RealmGate g = EndlessHeavens.REALM_GATE.get().create(level);
        g.entityData.set(NUMBER, number);
        g.entityData.set(EXIT, exit);
        g.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(g);
        g.playSound(SoundEvents.BEACON_ACTIVATE, 2, 0.6F);
        return g;
    }

    public int number() { return entityData.get(NUMBER); }
    public HiddenKind kind() { return HiddenKind.byIndex(number()); }
    public boolean isOpen() { return entityData.get(OPEN); }
    public boolean isExit() { return entityData.get(EXIT); }

    void set(boolean open, int seconds) {
        entityData.set(OPEN, open);
        entityData.set(LEFT, seconds);
    }

    /** What stands above it. */
    public Component label() {
        int s = entityData.get(LEFT);
        return Component.translatable("hidden.endlessheavens.gate." + (isExit() ? "exit" : isOpen() ? "open" : "sealed"), s / 60, String.format("%02d", s % 60)).withColor(kind().color);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(NUMBER, 0).define(OPEN, false).define(EXIT, false).define(LEFT, 0); }
    @Override
    public boolean isPickable() { return true; }
    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256 * 256; }
    /** The light above it is seen from far away. */
    @Override
    public AABB getBoundingBoxForCulling() { return isExit() ? super.getBoundingBoxForCulling().inflate(2) : getBoundingBox().inflate(2).expandTowards(0, 160, 0); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastWide = wide;
            wide += ((isOpen() ? 1 : 0) - wide) * 0.06F;
            if (random.nextInt(isOpen() ? 1 : 3) == 0) {
                double a = random.nextDouble() * Mth.TWO_PI;
                level().addParticle(Qi.of(Qi.Look.GATHER, kind().color, 1), getX(), getY() + 2.2, getZ(), Math.cos(a) * 0.1, random.nextGaussian() * 0.05, Math.sin(a) * 0.1);
            }
            return;
        }
        if (tickCount % 20 == 3 && !HiddenRealms.isCurrent(level().getServer(), number())) {
            playSound(SoundEvents.BEACON_DEACTIVATE, 2, 0.6F);
            discard();
        }
        if (tickCount % 80 == 1) playSound(SoundEvents.BEACON_AMBIENT, 1.5F, 0.7F);
        // Walking through is enough
        if (isOpen() && tickCount % 5 == 0) for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, new AABB(getX() - 1.2, getY(), getZ() - 0.6, getX() + 1.2, getY() + 3.5, getZ() + 0.6), p -> p.isAlive() && !p.isSpectator())) use(p);
    }

    private void use(ServerPlayer p) {
        if (isExit()) HiddenRealms.leave(p, false);
        else HiddenRealms.enter(p);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) use(p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Number", number());
        tag.putBoolean("Exit", isExit());
    }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(NUMBER, tag.getInt("Number"));
        entityData.set(EXIT, tag.getBoolean("Exit"));
    }
}
