package dev.endlessheavens.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Invisible seat. Sitting on it is what "meditating" means, so everyone sees the pose without extra syncing. */
public class MeditationSeat extends Entity {
    public MeditationSeat(EntityType<? extends MeditationSeat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        boolean groundGone = level().getBlockState(BlockPos.containing(getX(), getY() - 0.1, getZ())).isAir();
        if (groundGone) ejectPassengers();
        if (getPassengers().isEmpty()) discard();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return level().getBlockState(blockPosition()).getBlock() instanceof dev.endlessheavens.block.TubBlock ? position().add(0, 0.7, 0) : position(); // out over the rim
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
