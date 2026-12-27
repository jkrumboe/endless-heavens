package dev.endlessheavens.entity;

import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/** A long dragon that circles in the sky. It ignores people until one of them is foolish enough to strike it. */
public class SkyDragon extends CultivatorMob {
    /** Where its body has been, newest first. Only used for drawing. */
    public static final int LENGTH = 72;
    public final Vec3[] trail = new Vec3[LENGTH];
    private BlockPos anchor = BlockPos.ZERO;
    private int angry, breath, passing;

    public SkyDragon(EntityType<? extends SkyDragon> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        noCulling = true;
        setPersistenceRequired();
        setRealm(Realm.DOMAIN_LORD);
    }

    public static AttributeSupplier.Builder createAttributes() { return CultivatorMob.createAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 96); }

    public void setAnchor(BlockPos pos) { anchor = pos; }

    @Override
    protected double healthFactor() { return 2; }
    @Override
    protected SpiritRoot element() { return SpiritRoot.LIGHTNING; }
    @Override
    protected boolean dodges() { return false; }
    @Override
    protected boolean hasAura() { return angry > 0; }
    @Override
    protected Realm randomRealm(ServerLevelAccessor level) { return Realm.DOMAIN_LORD; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        System.arraycopy(trail, 0, trail, 1, LENGTH - 1);
        trail[0] = position();
        if (trail[1] == null) for (int i = 1; i < LENGTH; i++) trail[i] = position().subtract(getForward().scale(0.5 * i));
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) setPos(position().add(getDeltaMovement()));
        calculateEntityAnimation(false);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (anchor.equals(BlockPos.ZERO)) anchor = blockPosition();
        LivingEntity target = getTarget();
        if (angry > 0) angry--;
        if (angry == 0 || target == null || !target.isAlive() || target.distanceToSqr(Vec3.atCenterOf(anchor)) > 120 * 120 || target instanceof Player p && (p.isCreative() || p.isSpectator())) {
            setTarget(null);
            target = null;
        }
        Vec3 goal;
        double speed = 0.55;
        if (target == null) {
            double a = Math.atan2(getZ() - anchor.getZ(), getX() - anchor.getX()) + 0.35;
            goal = Vec3.atCenterOf(anchor).add(Math.cos(a) * 38, Math.sin(tickCount * 0.02) * 9, Math.sin(a) * 38);
            if (getHealth() < getMaxHealth() && tickCount % 20 == 0) heal(10);
        } else {
            // Dives at its enemy, races past and turns around high above.
            speed = 0.95;
            if (passing > 0) {
                passing--;
                goal = position().add(getDeltaMovement().normalize().scale(10)).add(0, 5, 0);
            } else goal = target.getBoundingBox().getCenter();
            if (passing == 0 && distanceTo(target) < 3.2) {
                doHurtTarget(target);
                playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.3F);
                passing = 45;
            }
            if (--breath <= 0 && distanceTo(target) > 10) {
                breath = 140;
                lookAt(target, 360, 360);
                setYHeadRot(getYRot());
                Techniques.cast(new Techniques.Cast(this, Technique.STAR_FALL, techniqueDamage(), element(), 0));
            }
        }
        Vec3 want = goal.subtract(position()).normalize().scale(speed);
        Vec3 now = getDeltaMovement().lerp(want, target == null ? 0.05 : 0.09);
        if (now.length() < 0.2) now = want;
        setDeltaMovement(now);
        setYRot((float) (Mth.atan2(now.z, now.x) * Mth.RAD_TO_DEG) - 90);
        setXRot((float) (-Mth.atan2(now.y, now.horizontalDistance()) * Mth.RAD_TO_DEG));
        yBodyRot = getYRot();
        setYHeadRot(getYRot());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) return false;
        boolean hurt = super.hurt(source, amount);
        if (hurt && level() instanceof ServerLevel && source.getEntity() instanceof LivingEntity attacker) {
            if (angry == 0) playSound(SoundEvents.ENDER_DRAGON_GROWL, 5, 0.8F);
            angry = 1200;
            setTarget(attacker);
        }
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Anchor", anchor.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        anchor = BlockPos.of(tag.getLong("Anchor"));
    }

    @Override
    protected SoundEvent getAmbientSound() { return random.nextInt(4) == 0 ? SoundEvents.ENDER_DRAGON_AMBIENT : null; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override
    protected float getSoundVolume() { return 4; }
    @Override
    public boolean isPushable() { return false; }
    @Override
    public boolean causeFallDamage(float distance, float factor, DamageSource source) { return false; }
}
