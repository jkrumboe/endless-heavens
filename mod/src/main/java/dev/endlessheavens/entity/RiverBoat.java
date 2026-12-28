package dev.endlessheavens.entity;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The covered boats of the canals, and the dragon boats that race on them. */
public class RiverBoat extends Boat {
    /** Where people sit, from the middle towards the bow. */
    private static final double[] SAMPAN = {-1.45, -0.35, 0.3, 1.0}, DRAGON = {1.62, 1.05, 0.42, -0.2, -0.82, -1.45};

    public RiverBoat(EntityType<? extends RiverBoat> type, Level level) { super(type, level); }

    public boolean isDragon() { return getType() == EndlessHeavens.DRAGON_BOAT.get(); }
    @Override
    public Item getDropItem() { return (isDragon() ? ModItems.DRAGON_BOAT : ModItems.SAMPAN).get(); }
    @Override
    protected int getMaxPassengers() { return isDragon() ? DRAGON.length : SAMPAN.length; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity who, EntityDimensions size, float scale) {
        double[] seats = isDragon() ? DRAGON : SAMPAN;
        double z = seats[Mth.clamp(getPassengers().indexOf(who), 0, seats.length - 1)];
        return new Vec3(0, isDragon() ? 0.42 : 0.34, z).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Many paddles make a dragon boat fast. */
    @Override
    public void tick() {
        super.tick();
        if (!isDragon() || !isControlledByLocalInstance() || !(getControllingPassenger() instanceof LivingEntity rower) || rower.zza <= 0 || !isInWater()) return;
        Vec3 way = Vec3.directionFromRotation(0, getYRot()).scale(0.008 + 0.004 * getPassengers().size());
        if (getDeltaMovement().horizontalDistance() < 0.75) setDeltaMovement(getDeltaMovement().add(way));
    }

    /** Hits the ground without falling apart. */
    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) { resetFallDistance(); }
}
