package dev.endlessheavens.entity;

import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** A hostile wandering cultivator. Its realm is random, and players below it cannot see how strong it is. */
public class RogueCultivator extends Monster {
    private static final EntityDataAccessor<Integer> REALM =
            SynchedEntityData.defineId(RogueCultivator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHARGING =
            SynchedEntityData.defineId(RogueCultivator.class, EntityDataSerializers.BOOLEAN);

    // One entry per realm.
    private static final double[] HEALTH = {24, 50, 110};
    private static final double[] DAMAGE = {4, 7, 12};
    private static final float[] PALM_DAMAGE = {5, 9, 15};
    private static final int[] XP = {8, 20, 50};
    private static final double AURA_RANGE = 8;

    private int nextDodge;

    public RogueCultivator(EntityType<? extends RogueCultivator> type, Level level) {
        super(type, level);
        xpReward = XP[0];
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH[0])
                .add(Attributes.ATTACK_DAMAGE, DAMAGE[0])
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 4, 80));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 5, 14, 120));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(REALM, 0);
        builder.define(CHARGING, false);
    }

    public Realm getRealm() {
        return Realm.byIndex(entityData.get(REALM));
    }

    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    public void setRealm(Realm realm) {
        int i = realm.ordinal();
        entityData.set(REALM, i);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[i]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE[i]);
        xpReward = XP[i];
        setHealth(getMaxHealth());
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type,
                                        @Nullable SpawnGroupData data) {
        float roll = level.getRandom().nextFloat();
        setRealm(roll < 0.6F ? Realm.BODY_TEMPERING : roll < 0.9F ? Realm.QI_AWAKENING : Realm.QI_TRANSFORMATION);
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Realm", getRealm().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Realm")) {
            float health = getHealth();
            setRealm(Realm.byIndex(tag.getInt("Realm")));
            if (tag.contains("Health")) setHealth(health);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        int realm = getRealm().ordinal();
        if (realm > 0 && tickCount % 5 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.2, getZ(), realm, 0.35, 0.1, 0.35, 0.01);
        }
        if (tickCount % 20 == 0) {
            for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(AURA_RANGE))) {
                int above = realm - Realm.of(player).ordinal();
                if (above > 0 && !player.isCreative() && !player.isSpectator()) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, above - 1, true, false, true), this);
                }
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Trained cultivators sometimes slip out of the way of an attack.
        if (getRealm().ordinal() > 0 && !isNoAi() && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !isCharging()
                && tickCount > nextDodge && random.nextInt(3) == 0) {
            nextDodge = tickCount + 100;
            setDeltaMovement(attacker.getLookAngle().yRot(random.nextBoolean() ? 1.5F : -1.5F).multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.2, 0));
            Techniques.cast(new Techniques.Cast(this, Technique.FLASH_STEP, 0, SpiritRoot.NONE, 0));
            return false;
        }
        return super.hurt(source, amount);
    }

    /** Stands still for a second with a raised palm, then strikes. The pause is the player's chance to step away. */
    private class CastGoal extends Goal {
        private static final int WINDUP = 20;
        private final Technique technique;
        private final double minRange, maxRange;
        private final int pause;
        private int timer;
        private int readyAt;

        CastGoal(Technique technique, double minRange, double maxRange, int pause) {
            this.technique = technique;
            this.minRange = minRange;
            this.maxRange = maxRange;
            this.pause = pause;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && tickCount >= readyAt && getRealm().ordinal() >= (technique == Technique.QI_PALM ? 0 : 1)
                    && distanceTo(target) >= minRange && distanceTo(target) < maxRange && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return timer > 0 && getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            timer = WINDUP;
            getNavigation().stop();
            entityData.set(CHARGING, true);
            playSound(SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.8F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30F, 30F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    getX() + getLookAngle().x * 0.7, getY() + 1.3, getZ() + getLookAngle().z * 0.7, 2, 0.1, 0.1, 0.1, 0.01);
            if (--timer == 0) {
                lookAt(target, 360F, 360F);
                Techniques.cast(new Techniques.Cast(RogueCultivator.this, technique, PALM_DAMAGE[getRealm().ordinal()], SpiritRoot.NONE, 0));
            }
        }

        @Override
        public void stop() {
            entityData.set(CHARGING, false);
            readyAt = tickCount + pause;
        }
    }
}
