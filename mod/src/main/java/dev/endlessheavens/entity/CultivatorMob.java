package dev.endlessheavens.entity;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Anything besides players that has a realm: people and spirit beasts. */
public abstract class CultivatorMob extends PathfinderMob {
    private static final EntityDataAccessor<Integer> REALM = SynchedEntityData.defineId(CultivatorMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(CultivatorMob.class, EntityDataSerializers.BOOLEAN);

    /** Only for the aura. */
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(CultivatorMob.class, EntityDataSerializers.INT);

    /** What somebody does who neither walks nor fights. SIT: on a seat. DOZE: standing, with the head down. CAMP: on the ground, at a fire of their own. */
    public enum Rest { NONE, SIT, DOZE, CAMP }
    private static final EntityDataAccessor<Integer> REST = SynchedEntityData.defineId(CultivatorMob.class, EntityDataSerializers.INT);

    // One entry per realm. Subclasses scale them.
    private static final double[] HEALTH = {24, 50, 110, 220, 420, 800, 1300, 2100};
    private static final double[] DAMAGE = {4, 7, 12, 18, 27, 40, 56, 75};
    private static final float[] TECHNIQUE_DAMAGE = {5, 9, 15, 22, 32, 46, 62, 82};
    private static final int[] XP = {8, 20, 50, 120, 250, 500, 900, 1500};
    private static final double AURA_RANGE = 8;

    private int nextDodge;

    protected CultivatorMob(EntityType<? extends CultivatorMob> type, Level level) {
        super(type, level);
        applyRealm(0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH[0]).add(Attributes.ATTACK_DAMAGE, DAMAGE[0])
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 24);
    }

    // --- What subclasses decide ---

    protected double healthFactor() { return 1; }
    protected double damageFactor() { return 1; }
    protected SpiritRoot element() { return SpiritRoot.NONE; }
    protected boolean dodges() { return true; }
    /** Fights on, whoever stands in front of it. */
    public boolean isBold() { return this instanceof GateGuardian || this instanceof SkyDragon || this instanceof PlayerDouble || this instanceof SectMember; }
    /** How strong the visible aura is. */
    protected Realm auraRealm() { return getRealm(); }
    /** Lotuses open below the feet of a sect's master. */
    protected boolean isLeader() { return false; }
    /** Slows weaker players who come close. */
    protected boolean hasAura() { return true; }

    // --- Realm ---

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(REALM, 0);
        builder.define(CHARGING, false);
        builder.define(ELEMENT, 0);
        builder.define(REST, 0);
    }

    public Realm getRealm() { return Realm.byIndex(entityData.get(REALM)); }
    public boolean isCharging() { return entityData.get(CHARGING); }
    public Rest resting() { return Rest.values()[Mth.clamp(entityData.get(REST), 0, Rest.values().length - 1)]; }

    /** Never saved, so nobody is found inside of a bench after the world was closed. */
    protected void rest(Rest rest, @Nullable net.minecraft.core.BlockPos seat) {
        Rest before = resting();
        entityData.set(REST, rest.ordinal());
        noPhysics = rest == Rest.SIT;
        setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        if (before == Rest.SIT && rest == Rest.NONE) setPos(getX(), getY() + 0.65, getZ());
    }
    @Override
    public boolean isNoGravity() { return entityData != null && resting() == Rest.SIT || super.isNoGravity(); }
    @Override
    public boolean isPushable() { return resting() != Rest.SIT && !isSleeping() && super.isPushable(); }
    @Override
    public void travel(net.minecraft.world.phys.Vec3 way) { if (resting() != Rest.SIT) super.travel(way); }

    static final float MOST_HEALTH = 1024;
    private float toughness = 1;
    /** Nobody can have more health than the game allows. Who should have more loses less of it instead. */
    public float toughness() { return toughness; }
    public static double usualHealth(int realm) { return HEALTH[realm]; }

    protected void setCharging(boolean charging) { entityData.set(CHARGING, charging); }
    public float techniqueDamage() { return (float) (TECHNIQUE_DAMAGE[getRealm().ordinal()] * damageFactor()); }

    public void setRealm(Realm realm) {
        entityData.set(REALM, realm.ordinal());
        applyRealm(realm.ordinal());
    }

    private void applyRealm(int i) {
        double full = HEALTH[i] * healthFactor();
        toughness = (float) Math.max(1, full / MOST_HEALTH);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(full, MOST_HEALTH));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE[i] * damageFactor());
        xpReward = XP[i];
        setHealth(getMaxHealth());
    }

    protected Realm randomRealm(ServerLevelAccessor level) { return Realm.inTheWild(level, blockPosition()); }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        if (type != MobSpawnType.STRUCTURE) setRealm(randomRealm(level)); // buildings decide who guards them
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        getRealm().save(tag, "Realm");
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Realm")) {
            float health = getHealth();
            setRealm(Realm.load(tag, "Realm"));
            if (tag.contains("Health")) setHealth(health);
        }
    }

    // --- Behaviour ---

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (level().isClientSide && isAlive() && !isInvisible() && !isSleeping()) Qi.aura(level(), this, auraRealm(), SpiritRoot.values()[Mth.clamp(entityData.get(ELEMENT), 0, SpiritRoot.values().length - 1)], isLeader());
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        int realm = getRealm().ordinal();
        if (tickCount % 20 == 1) entityData.set(ELEMENT, element().ordinal());
        if (hasAura() && tickCount % 20 == 0) {
            for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(AURA_RANGE))) {
                int above = realm - Realm.of(player).ordinal();
                if (above > 0 && !player.isCreative() && !player.isSpectator()) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, Math.min(above - 1, 3), true, false, true), this);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Trained cultivators sometimes slip out of the way of an attack.
        if (dodges() && getRealm().ordinal() > 0 && !isNoAi() && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !isCharging()
                && tickCount > nextDodge && random.nextInt(3) == 0) {
            nextDodge = tickCount + 100;
            setDeltaMovement(attacker.getLookAngle().yRot(random.nextBoolean() ? 1.5F : -1.5F).multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.2, 0));
            Techniques.cast(new Techniques.Cast(this, Technique.FLASH_STEP, 0, element(), 0));
            return false;
        }
        return super.hurt(source, amount);
    }

    /** Stands still for a moment, then casts. The pause is the player's chance to step away. */
    protected class CastGoal extends Goal {
        private final Technique technique;
        private final int minRealm, windup, pause;
        private final double minRange, maxRange;
        private int timer, readyAt;

        public CastGoal(Technique technique, int minRealm, double minRange, double maxRange, int windup, int pause) {
            this.technique = technique;
            this.minRealm = minRealm;
            this.minRange = minRange;
            this.maxRange = maxRange;
            this.windup = windup;
            this.pause = pause;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && tickCount >= readyAt && getRealm().ordinal() >= minRealm
                    && distanceTo(target) >= minRange && distanceTo(target) < maxRange && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() { return timer > 0 && getTarget() != null && getTarget().isAlive(); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            timer = windup;
            getNavigation().stop();
            setCharging(true);
            playSound(SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.8F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30F, 30F);
            ServerLevel level = (ServerLevel) level();
            Qi.send(level, Qi.of(Qi.Look.GATHER, Qi.color(element()), 1), getX() + getLookAngle().x * 0.7, getEyeY() - 0.4, getZ() + getLookAngle().z * 0.7, 3, 0, 0, 0, 0.9);
            if (timer == windup) Qi.send(level, Qi.of(Qi.trace(dev.endlessheavens.cultivation.Realm.of(CultivatorMob.this)) == null ? Qi.Look.CIRCLE : Qi.trace(dev.endlessheavens.cultivation.Realm.of(CultivatorMob.this)), Qi.color(element()), 1.4F, windup), getX(), getY() + 0.06, getZ(), 1, 0, 0, 0, 0);
            if (--timer == 0) {
                lookAt(target, 360F, 360F);
                float factor = switch (technique) {
                    case NEEDLE_RAIN -> 0.3F;
                    case SWORD_RAIN, SWORD_ARRAY -> 0.4F;
                    case DOMAIN -> 0.25F;
                    case PETAL_BLADES -> 0.35F;
                    case LIONS_ROAR, FROZEN_MOON -> 0.7F;
                    case TIGER_CLAWS, THUNDER_DRUM -> 0.45F;
                    case THOUSAND_FISTS, WHIRLWIND, THORN_GARDEN, SWALLOWING_MIRE, WILDFIRE, CLOUD_HANDS -> 0.22F;
                    case AZURE_DRAGON, NINE_SUNS -> 0.35F;
                    default -> 1;
                };
                Techniques.cast(new Techniques.Cast(CultivatorMob.this, technique, techniqueDamage() * factor, element(), 0));
            }
        }

        @Override
        public void stop() {
            setCharging(false);
            readyAt = tickCount + pause;
        }
    }
}
