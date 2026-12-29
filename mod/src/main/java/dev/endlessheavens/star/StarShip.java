package dev.endlessheavens.star;

import dev.endlessheavens.EndlessHeavens;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A ship that knows its way. It comes when it is called, takes everybody along who stands close, sails to the other dock and leaves again. */
public class StarShip extends Entity {
    private static final double SPEED = 2.4;
    public static final int SEATS = 6;

    private enum Phase { COMING, BOARDING, SAILING, LEAVING }

    private Phase phase = Phase.COMING;
    private List<Vec3> way = List.of();
    private final List<UUID> crew = new ArrayList<>();
    private Vec3 berth = Vec3.ZERO;
    private int leg, timer;
    /** At the end of the way lies another world instead of a dock. */
    private boolean crossing;
    @Nullable private net.minecraft.resources.ResourceKey<Level> beyond;
    /** Which world lies at the end of the way. */
    public StarShip beyond(net.minecraft.resources.ResourceKey<Level> world) {
        beyond = world;
        return this;
    }
    @Nullable private StarMap.Star goal;

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;

    public StarShip(EntityType<? extends StarShip> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Lets a ship come to somebody. */
    public static StarShip call(ServerPlayer p, Vec3 berth, List<Vec3> way, @Nullable StarMap.Star goal, boolean crossing) {
        StarShip s = new StarShip(EndlessHeavens.STAR_SHIP.get(), p.serverLevel());
        s.berth = berth;
        s.way = way;
        s.goal = goal;
        s.crossing = crossing;
        s.crew.add(p.getUUID());
        s.moveTo(berth.x, berth.y + 16, berth.z - 34, 0, 0);
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(berth); // the ship only moves where the land is awake
        p.serverLevel().getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(at), 5, at);
        p.serverLevel().addFreshEntity(s);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 1.4F, 1.3F);
        return s;
    }

    /** A ship under way that waits for people who have just come into this world. */
    static StarShip wait(ServerLevel level, Vec3 at, List<Vec3> way, @Nullable StarMap.Star goal, List<ServerPlayer> crew) {
        StarShip s = new StarShip(EndlessHeavens.STAR_SHIP.get(), level);
        s.phase = Phase.BOARDING;
        s.berth = at;
        s.way = way;
        s.goal = goal;
        for (ServerPlayer p : crew) s.crew.add(p.getUUID());
        s.moveTo(at.x, at.y, at.z, 180, 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                double t = 1.0 / lerpSteps--;
                setPos(Mth.lerp(t, getX(), lerpX), Mth.lerp(t, getY(), lerpY), Mth.lerp(t, getZ(), lerpZ));
                setYRot((float) Mth.rotLerp(t, getYRot(), lerpYaw));
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        timer++;
        switch (phase) {
            case COMING -> {
                if (steer(berth, true, 0.9) || timer > 160) next(Phase.BOARDING);
            }
            case BOARDING -> {
                setDeltaMovement(getDeltaMovement().scale(0.6));
                if (timer >= 12) board(level);
                if (timer >= 40) next(getPassengers().isEmpty() ? Phase.LEAVING : Phase.SAILING);
            }
            case SAILING -> {
                if (timer % 3 == 0) StarSea.wake(level, position().subtract(getForward().scale(4)));
                if (getPassengers().isEmpty()) next(Phase.LEAVING);
                else if (steer(way.get(leg), leg == way.size() - 1 && !crossing, SPEED) && ++leg >= way.size()) arrive();
            }
            case LEAVING -> {
                steer(position().add(getForward().scale(20)).add(0, 5, 0), false, 1.2);
                if (timer > 90) discard();
            }
        }
        if (tickCount > 20 * 240) {
            ejectPassengers();
            discard();
        }
    }

    private void next(Phase p) {
        phase = p;
        timer = 0;
    }

    private void board(ServerLevel level) {
        if (timer == 12 && !crew.isEmpty() && phase == Phase.BOARDING && level.getPlayerByUUID(crew.getFirst()) instanceof ServerPlayer first)
            for (ServerPlayer p : level.players()) if (p != first && !p.isSpectator() && !crew.contains(p.getUUID()) && p.distanceToSqr(first) < 100 && !p.isPassenger()) crew.add(p.getUUID()); // friends on the pier come along
        for (UUID id : crew) if (level.getPlayerByUUID(id) instanceof ServerPlayer p && p.getVehicle() != this && p.isAlive() && p.distanceToSqr(this) < 60 * 60) {
            dev.endlessheavens.cultivation.Flight.stop(p, false);
            p.startRiding(this, true);
        }
    }

    /** Turns towards a place and moves. Returns whether it has been reached. */
    private boolean steer(Vec3 to, boolean stop, double speed) {
        Vec3 way = to.subtract(position());
        double far = way.length();
        if (far < (stop ? 0.5 : 14)) {
            if (stop) setPos(to);
            return true;
        }
        double fast = stop ? Mth.clamp(far * 0.05, 0.12, speed) : speed;
        Vec3 v = getDeltaMovement().lerp(way.scale(fast / far), stop && far < 24 ? 0.3 : 0.06);
        if (stop && v.length() > far) v = way;
        Vec3 there = position().add(v);
        if (!((ServerLevel) level()).isPositionEntityTicking(net.minecraft.core.BlockPos.containing(there))) { // that part of the world is not there yet
            setDeltaMovement(v.scale(0.5));
            return false;
        }
        setDeltaMovement(v);
        setPos(there);
        double flat = v.horizontalDistance();
        if (flat > 0.15) setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(-v.x, v.z) * Mth.RAD_TO_DEG), 3.5F));
        return false;
    }

    private void arrive() {
        List<ServerPlayer> people = new ArrayList<>();
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) people.add(p);
        if (crossing) {
            StarSea.cross(this, people, beyond);
            discard();
            return;
        }
        ejectPassengers();
        Vec3 pier = way.getLast().subtract(StarSea.berth(net.minecraft.core.BlockPos.ZERO));
        int i = 0;
        for (ServerPlayer p : people) {
            p.teleportTo(pier.x + 0.5 + (i % 3 - 1), pier.y + 0.4, pier.z + 0.5 + i++ / 3);
            p.resetFallDistance();
        }
        level().playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.2F, 0.8F);
        next(Phase.LEAVING);
    }

    @Nullable
    public StarMap.Star goal() { return goal; }
    public boolean isUnderWay() { return phase == Phase.SAILING; }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 3;
    }
    @Override
    public double lerpTargetX() { return lerpSteps > 0 ? lerpX : getX(); }
    @Override
    public double lerpTargetY() { return lerpSteps > 0 ? lerpY : getY(); }
    @Override
    public double lerpTargetZ() { return lerpSteps > 0 ? lerpZ : getZ(); }
    @Override
    public float lerpTargetYRot() { return lerpSteps > 0 ? (float) lerpYaw : getYRot(); }

    @Override
    protected boolean canAddPassenger(Entity e) { return getPassengers().size() < SEATS; }
    @Override
    protected void positionRider(Entity e, MoveFunction move) {
        int i = Math.max(0, getPassengers().indexOf(e));
        Vec3 seat = new Vec3(i % 2 == 0 ? 0.55 : -0.55, 0.62, new double[] {3.1, 0.7, -0.5}[Math.min(2, i / 2)]) // the first two sit in front of the sails and see where they are going
                .yRot(-getYRot() * Mth.DEG_TO_RAD);
        move.accept(e, getX() + seat.x, getY() + seat.y, getZ() + seat.z);
    }
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity e) { return position().add(0, 1.2, 0); }
    @Override
    public boolean isPickable() { return false; }
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 260 * 260; }
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
