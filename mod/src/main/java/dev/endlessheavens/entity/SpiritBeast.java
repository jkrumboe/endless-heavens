package dev.endlessheavens.entity;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import dev.endlessheavens.wild.Companions;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Animals that have learned to cultivate. Some of them choose a person to go with, see {@link Companions}. */
public class SpiritBeast extends CultivatorMob implements PlayerRideableJumping {
    public enum Kind {
        /** Keeps to itself, answers attacks with fox fire, and grows more tails with every realm. */
        SPIRIT_FOX(0.8, 0.8, 0.33, SpiritRoot.FIRE, 1, 0),
        /** Hunts from inside the mist. */
        MIST_TIGER(1.2, 1.25, 0.31, SpiritRoot.NONE, 2, 0.95),
        /** Slow to anger, hard to stop. */
        IRONBACK_BOAR(1.7, 1.1, 0.27, SpiritRoot.EARTH, 1, 1.05),
        /** Rare and gentle. Shares its wisdom with those who bring herbs. */
        QILIN(1.6, 1.2, 0.3, SpiritRoot.LIGHTNING, 3, 1.1),
        /** Carries the sky on its back, and people across lakes. */
        MIRROR_TORTOISE(2.4, 0.7, 0.19, SpiritRoot.WATER, 1, 0.95),
        /** Lives where the clouds are, and only comes down to eat. */
        CLOUD_CRANE(0.8, 0.8, 0.27, SpiritRoot.NONE, 2, 1.05),
        /** Always in a herd, always ready to run. */
        STAR_DEER(1, 0.7, 0.34, SpiritRoot.WOOD, 1, 1.15),
        /** Knows where the old herbs grow. */
        MOON_HARE(0.5, 0.4, 0.36, SpiritRoot.NONE, 0, 0),
        /** Hunts in a pack, and only where the pack is at home. */
        FROST_WOLF(1, 1.1, 0.33, SpiritRoot.WATER, 1, 0.95),
        /** Lies still until somebody comes too close. */
        MARSH_SERPENT(1.4, 1.2, 0.25, SpiritRoot.WOOD, 2, 0),
        /** Glides between the stars and comes down where something glows. */
        VOID_RAY(1.1, 0.8, 0.3, SpiritRoot.SHADOW, 4, 0.5),
        /** Rules over a piece of a star, and lets everybody know. */
        ASTRAL_LION(1.6, 1.3, 0.33, SpiritRoot.METAL, 5, 1.15),
        /** So large that small clouds follow it. It has never needed to be angry. */
        CLOUD_KUN(2.6, 0.9, 0.28, SpiritRoot.WATER, 5, 2.3),
        // The divine ones, see DivineBeast. The Azure Dragon, the fourth of them, has its own body
        VERMILION_BIRD(6, 1.1, 0.3, SpiritRoot.FIRE, 9, 0),
        WHITE_TIGER(7, 1.2, 0.36, SpiritRoot.METAL, 9, 0),
        BLACK_TORTOISE(8, 1.1, 0.2, SpiritRoot.WATER, 9, 0);

        final double health, damage, speed;
        final SpiritRoot element;
        /** The realm a person must have reached before such a beast walks beside them. */
        public final int pride;
        /** Where a rider sits, or 0 for beasts that carry nobody. */
        public final double saddle;

        Kind(double health, double damage, double speed, SpiritRoot element, int pride, double saddle) {
            this.pride = pride;
            this.saddle = saddle;
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.element = element;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }
        /** A boss with a world of its own. Nobody tames one. */
        public boolean isDivine() { return ordinal() >= VERMILION_BIRD.ordinal(); }
        public int color() { return this == VERMILION_BIRD ? 0xFF6A3A : this == WHITE_TIGER ? 0xF4F0E0 : this == BLACK_TORTOISE ? 0x4C9CC8 : element.color; }
        /** Runs from people it does not know. */
        public boolean isShy() { return this == MOON_HARE || this == STAR_DEER || this == CLOUD_CRANE || this == CLOUD_KUN; }
        public boolean flies() { return this == CLOUD_CRANE || this == VOID_RAY || this == CLOUD_KUN || this == VERMILION_BIRD; }
        /** Never still for long, and at home where there is no ground. */
        public boolean drifts() { return this == VOID_RAY || this == CLOUD_KUN; }
        /** Defends the ground around its nest. */
        public boolean isTerritorial() { return this == MIST_TIGER || this == FROST_WOLF || this == MARSH_SERPENT || this == IRONBACK_BOAR || this == ASTRAL_LION; }
        /** Came with the wild. These do not stay forever where nobody looks. */
        public boolean isNew() { return ordinal() > QILIN.ordinal(); }

        public boolean eats(ItemStack s) {
            return switch (this) {
                case SPIRIT_FOX, MIST_TIGER, FROST_WOLF, MARSH_SERPENT, ASTRAL_LION -> s.is(ItemTags.MEAT);
                case VOID_RAY -> s.is(Items.GLOW_BERRIES) || s.is(Items.GLOWSTONE_DUST) || s.is(ModItems.HERBS);
                case MIRROR_TORTOISE, CLOUD_CRANE, CLOUD_KUN -> s.is(ItemTags.FISHES);
                case IRONBACK_BOAR -> s.is(ModItems.HERBS) || s.is(Items.CARROT) || s.is(Items.POTATO) || s.is(Items.BEETROOT) || s.is(Items.APPLE);
                case MOON_HARE -> s.is(ModItems.HERBS) || s.is(Items.CARROT);
                case QILIN, STAR_DEER -> s.is(ModItems.HERBS);
                case VERMILION_BIRD, WHITE_TIGER, BLACK_TORTOISE -> false;
            };
        }
    }

    private Kind kind;
    private boolean blessed; // a qilin gives its blessing once
    private int hideTimer;

    private static final EntityDataAccessor<Optional<UUID>> MASTER = SynchedEntityData.defineId(SpiritBeast.class, EntityDataSerializers.OPTIONAL_UUID);
    /** Lies on the ground: beaten and spared, or told to wait. */
    private static final EntityDataAccessor<Boolean> LYING = SynchedEntityData.defineId(SpiritBeast.class, EntityDataSerializers.BOOLEAN);
    /** What this beast thinks of people, 0 to 100. */
    private final Map<UUID, Integer> trust = new HashMap<>();
    /** The nest it watches over. */
    @Nullable private BlockPos home;
    /** Until when it has had enough to eat, and until when it admits defeat. Game time. */
    private long full, beaten;
    /** Told to stay where it is. Only for companions. */
    public boolean waits;
    /** Until then a crane stays in the air. */
    private int aloft;
    private Vec3 course = Vec3.ZERO;
    private float leap;

    public SpiritBeast(EntityType<? extends SpiritBeast> type, Level level) {
        super(type, level);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind().speed);
        if (kind() == Kind.MIRROR_TORTOISE) {
            getAttribute(NeoForgeMod.SWIM_SPEED).setBaseValue(3);
            getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).setBaseValue(1);
        }
    }

    /** Needed while the parent constructors are still running, so it cannot be a constructor argument. */
    public Kind kind() {
        if (kind == null) kind = Kind.valueOf(EntityType.getKey(getType()).getPath().toUpperCase(Locale.ROOT));
        return kind;
    }

    @Override protected double healthFactor() { return kind().health; }
    @Override protected double damageFactor() { return kind().damage; }
    @Override protected SpiritRoot element() { return kind().element; }
    @Override protected boolean dodges() { return (kind() == Kind.SPIRIT_FOX || kind() == Kind.MOON_HARE) && !isVehicle(); }
    @Override protected boolean hasAura() { return kind() == Kind.MIST_TIGER && master() == null; }
    @Override protected boolean shouldDespawnInPeaceful() { return kind() == Kind.MIST_TIGER && master() == null; }
    @Override public boolean removeWhenFarAway(double distance) { return (kind() == Kind.MIST_TIGER || kind().isNew()) && master() == null && home == null && trust.isEmpty(); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        switch (kind()) {
            case SPIRIT_FOX -> goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 0, 4, 14, 15, 70));
            case MIST_TIGER -> {
                goalSelector.addGoal(1, new CastGoal(Technique.TIGER_CLAWS, 1, 0, 4, 14, 130));
                goalSelector.addGoal(1, new CastGoal(Technique.LIONS_ROAR, 1, 0, 6, 25, 260));
                goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F));
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> master() == null && !isBeaten() && trustOf(e) < 34 && (home == null || home.closerToCenterThan(e.position(), GROUNDS))));
            }
            case IRONBACK_BOAR -> goalSelector.addGoal(1, new ChargeGoal());
            case QILIN -> {
                goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 0, 3, 16, 15, 50));
                goalSelector.addGoal(3, new TemptGoal(this, 1.0, Ingredient.of(ModItems.HERBS), false));
            }
            case MIRROR_TORTOISE -> goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 1, 0, 4, 25, 160));
            case CLOUD_CRANE -> goalSelector.addGoal(1, new CastGoal(Technique.CRANE_DIVE, 1, 3, 12, 15, 120));
            case STAR_DEER, MOON_HARE, CLOUD_KUN -> {}
            case VOID_RAY -> goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 1, 4, 14, 15, 110));
            case ASTRAL_LION -> {
                goalSelector.addGoal(1, new CastGoal(Technique.LIONS_ROAR, 1, 0, 7, 22, 200));
                goalSelector.addGoal(1, new CastGoal(Technique.STAR_FALL, 5, 7, 22, 26, 420));
                goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.5F));
            }
            case FROST_WOLF -> {
                goalSelector.addGoal(1, new CastGoal(Technique.FROZEN_MOON, 2, 0, 6, 20, 320));
                goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.4F));
            }
            case MARSH_SERPENT -> goalSelector.addGoal(1, new CastGoal(Technique.NEEDLE_RAIN, 1, 4, 12, 22, 130));
        }
        if (kind().isTerritorial()) targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                e -> home != null && master() == null && !isBeaten() && trustOf(e) < 34 && home.closerToCenterThan(e.position(), GROUNDS)));
        if (kind().isShy()) {
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 9, 1, 1.35, e -> master() == null && !isBeaten() && trustOf(e) < 20 && !e.isShiftKeyDown() && !offers(e)) {
                @Override
                public void start() {
                    super.start();
                    if (kind() == Kind.CLOUD_CRANE && toAvoid != null) fly(position().subtract(toAvoid.position()).normalize().add(0, 0.9, 0), 90);
                }
            });
            goalSelector.addGoal(2, new PanicGoal(this, 1.5) {
                @Override
                public boolean canUse() { return master() == null && getTarget() == null && super.canUse(); }
            });
        }
        if (kind() != Kind.QILIN) goalSelector.addGoal(3, new TemptGoal(this, 0.9, s -> kind().eats(s), false) {
            @Override
            public boolean canUse() { return getTarget() == null && level().getGameTime() >= full && super.canUse(); }
        });
        goalSelector.addGoal(0, new Stay());
        goalSelector.addGoal(4, new FollowMaster());
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() { return (master() != null || !kind().isShy() || home != null) && !isBeaten() && super.canUse(); }
            @Override
            protected void alertOther(Mob other, LivingEntity target) { // only wolves have a pack
                if (kind() == Kind.FROST_WOLF && master() == null && other instanceof SpiritBeast b && b.kind() == Kind.FROST_WOLF && b.master() == null) super.alertOther(other, target);
            }
        }.setAlertOthers());
    }

    @Override
    protected Realm randomRealm(ServerLevelAccessor level) {
        Realm realm = super.randomRealm(level);
        return kind() == Kind.QILIN && realm == Realm.BODY_TEMPERING ? Realm.QI_AWAKENING : realm;
    }

    public static boolean canSpawn(EntityType<? extends Mob> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return Mob.checkMobSpawnRules(type, level, reason, pos, random) && level.canSeeSky(pos);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (kind().flies() && !kind().isDivine()) soar();
        if (isBeaten() && getTarget() != null) super.setTarget(null);
        if (tickCount % 20 == 3) everySecond();
        if (kind() == Kind.MIST_TIGER && getTarget() != null && distanceTo(getTarget()) > 7 && --hideTimer <= 0) {
            hideTimer = 240;
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
            Qi.vanish((ServerLevel) level(), this, 45);
        }
    }

    // --- People ---

    /** How far a nest's owner lets nobody come, and how far away it begins to growl. */
    public static final double GROUNDS = 12, EDGE = 24;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MASTER, Optional.empty());
        builder.define(LYING, false);
    }

    /** The person it has chosen, or null. */
    @Nullable public UUID master() { return entityData == null ? null : entityData.get(MASTER).orElse(null); }
    public boolean isMaster(@Nullable Entity e) { return e instanceof Player && e.getUUID().equals(master()); }
    public void setMaster(@Nullable UUID player) {
        entityData.set(MASTER, Optional.ofNullable(player));
        trust.clear();
        beaten = 0;
        entityData.set(LYING, false);
        if (player == null) return;
        home = null;
        clearRestriction();
        setPersistenceRequired();
        super.setTarget(null);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
    }
    /** The records of the person are what counts, this here is only the body. */
    @Override
    public boolean shouldBeSaved() { return master() == null && super.shouldBeSaved(); }
    @Nullable
    private ServerPlayer masterHere() { return master() != null && level().getPlayerByUUID(master()) instanceof ServerPlayer p && p.isAlive() ? p : null; }

    public int trustOf(@Nullable Entity e) { return e == null ? 0 : trust.getOrDefault(e.getUUID(), 0); }
    public void addTrust(Player p, int amount) {
        trust.merge(p.getUUID(), amount, (a, b) -> Math.min(100, a + b));
        setPersistenceRequired();
    }
    private boolean offers(LivingEntity e) { return level().getGameTime() >= full && (kind().eats(e.getMainHandItem()) || kind().eats(e.getOffhandItem())); }

    @Nullable public BlockPos home() { return home; }
    public void setHome(BlockPos nest) {
        home = nest;
        restrictTo(nest, 14);
        setPersistenceRequired();
    }

    public boolean isLying() { return entityData.get(LYING); }
    protected void lie(boolean down) { if (isLying() != down) entityData.set(LYING, down); }
    public boolean isBeaten() { return beaten > level().getGameTime(); }
    /** Whoever holds back can win without killing. Works once for every beast. */
    public boolean canYield() { return master() == null && beaten == 0; }
    public void giveIn(ServerPlayer p) {
        beaten = level().getGameTime() + 500;
        addTrust(p, kind() == Kind.QILIN ? 0 : 60);
        super.setTarget(null);
        getNavigation().stop();
        entityData.set(LYING, true);
    }

    private void everySecond() {
        if (master() == null) {
            if (isLying() && !isBeaten()) entityData.set(LYING, false);
            if (home != null && !hasRestriction()) restrictTo(home, 14);
            if (home != null && kind().isTerritorial() && !isBeaten() && getTarget() == null) for (Player o : level().players())
                if (o instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() && home.closerToCenterThan(p.position(), EDGE) && trustOf(p) < 34) Companions.growl(p, this);
        } else entityData.set(LYING, waits && !isVehicle() && getTarget() == null);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (master() != null && (target instanceof Player || target instanceof SpiritBeast b && b.master() != null || target instanceof Citizen || target instanceof Merchant || target instanceof Disciple d && masterHere() != null && d.isFriendTo(masterHere()))) return false;
        return super.canAttack(target);
    }
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && (master() != null && !canAttack(target) || isBeaten() || waits)) return;
        super.setTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (master() != null && (isMaster(source.getEntity()) || source.is(DamageTypes.IN_WALL))) return false;
        if (master() != null && source.getEntity() instanceof Player p && level().getServer() != null && !level().getServer().isPvpAllowed()) return false;
        return super.hurt(source, amount);
    }
    @Override
    public boolean causeFallDamage(float height, float factor, DamageSource source) {
        return !kind().flies() && kind() != Kind.QILIN && super.causeFallDamage(master() != null ? height - 6 : height, factor, source);
    }

    /** Lies down and does not move. */
    private class Stay extends Goal {
        Stay() { setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK)); }
        @Override
        public boolean canUse() { return !isInWater() && (isBeaten() || master() != null && waits && getTarget() == null); }
        @Override
        public void start() { getNavigation().stop(); }
    }

    private class FollowMaster extends Goal {
        FollowMaster() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override
        public boolean canUse() { return masterHere() != null && !waits && !isVehicle() && getTarget() == null && distanceToSqr(masterHere()) > 25; }
        @Override
        public boolean canContinueToUse() { return masterHere() != null && !waits && !isVehicle() && getTarget() == null && distanceToSqr(masterHere()) > 9; }
        @Override
        public void tick() {
            ServerPlayer p = masterHere();
            if (p == null) return;
            getLookControl().setLookAt(p);
            if (tickCount % 8 != 0) return;
            if (kind().flies() && (distanceToSqr(p) > 14 * 14 || p.getY() > getY() + 4)) {
                fly(p.position().add(0, 2.5, 0).subtract(position()).normalize(), 16);
                if (distanceToSqr(p) < 40 * 40) return;
            }
            if (distanceToSqr(p) > 22 * 22 && (p.onGround() || p.isInWater())) Companions.beside(p, SpiritBeast.this);
            else getNavigation().moveTo(p, 1.3);
        }
        @Override
        public void stop() { getNavigation().stop(); }
    }

    // --- In the air ---

    private void fly(Vec3 way, int ticks) {
        course = way;
        aloft = ticks;
    }
    private void soar() {
        if (isVehicle()) { // the server has to know as well, or it takes the rider for a cheater
            if (!isNoGravity()) setNoGravity(true);
            return;
        }
        if (isNoGravity()) setNoGravity(false);
        if (aloft > 0) {
            aloft--;
            setDeltaMovement(getDeltaMovement().lerp(course.scale(0.42), 0.18));
            if (course.horizontalDistanceSqr() > 0.01) setYRot((float) Math.toDegrees(Math.atan2(-course.x, course.z)));
            yBodyRot = getYRot();
        } else if (!onGround() && getDeltaMovement().y < (kind().drifts() ? -0.04 : -0.12)) setDeltaMovement(getDeltaMovement().x, kind().drifts() ? -0.04 : -0.12, getDeltaMovement().z);
        if (kind().drifts() && aloft == 0 && !isLying() && getTarget() == null && random.nextInt(onGround() ? 30 : 70) == 0) { // never still for long, and never far from land
            var top = net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING;
            boolean land = level().getHeight(top, (int) (getX() + getForward().x * 16), (int) (getZ() + getForward().z * 16)) > getY() - 24, low = level().getHeight(top, getBlockX(), getBlockZ()) > getY() - (kind() == Kind.CLOUD_KUN ? 16 : 5);
            Vec3 ahead = getForward().multiply(1, 0, 1).normalize().yRot((float) (land ? random.nextGaussian() * 0.7 : Math.PI + random.nextGaussian() * 0.3));
            fly(ahead.add(0, low ? 0.35 : -0.1, 0), 30 + random.nextInt(50));
        }
    }

    // --- Riding ---

    /** Only grown beasts carry somebody. */
    public boolean canCarry(Player p) { return kind().saddle > 0 && isMaster(p) && getRealm().ordinal() > 0 && !isVehicle() && !isInvisible(); }
    public float size() { return 1 + 0.15F * getRealm().ordinal(); }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() { return isMaster(getFirstPassenger()) ? (Player) getFirstPassenger() : super.getControllingPassenger(); }
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, net.minecraft.world.entity.EntityDimensions box, float scale) { return new Vec3(0, kind().saddle * size(), 0); }
    @Override
    protected Vec3 getRiddenInput(Player p, Vec3 way) { return new Vec3(p.xxa * 0.5F, 0, p.zza > 0 ? p.zza : p.zza * 0.3F); }
    @Override
    protected float getRiddenSpeed(Player p) { return (float) (kind().speed * (kind() == Kind.MIRROR_TORTOISE && !isInWater() ? 0.7 : 0.85) * (1 + 0.06 * getRealm().ordinal())); }

    @Override
    protected void tickRidden(Player p, Vec3 way) {
        super.tickRidden(p, way);
        setRot(p.getYRot(), p.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (!isControlledByLocalInstance()) return;
        Vec3 v = getDeltaMovement();
        if (kind() == Kind.MIRROR_TORTOISE && isInWater()) { // swims at the surface, and dives when its rider looks down
            if (way.z > 0 && p.getXRot() > 35) setDeltaMovement(v.x, Math.max(-0.25, v.y - 0.07), v.z);
            else if (getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value()) > 0.55) setDeltaMovement(v.x, Math.min(0.2, v.y + 0.06), v.z);
            return;
        }
        if (leap <= 0 || !onGround()) return;
        double turn = Math.toRadians(getYRot());
        double far = way.z > 0 ? 0.45 * leap : 0;
        setDeltaMovement(v.x - Math.sin(turn) * far, 0.42 + 0.5 * leap, v.z + Math.cos(turn) * far);
        hasImpulse = true;
        leap = 0;
    }

    /** With somebody on its back a crane goes where that person looks. */
    @Override
    public void travel(Vec3 way) {
        if (!kind().flies() || !(getControllingPassenger() instanceof Player p)) {
            super.travel(way);
            return;
        }
        if (!isNoGravity()) setNoGravity(true);
        if (!isControlledByLocalInstance()) return;
        Vec3 look = p.getLookAngle();
        double speed = (kind() == Kind.VOID_RAY ? 0.95 : kind() == Kind.CLOUD_KUN ? 0.75 : 0.46) * (1 + 0.08 * getRealm().ordinal());
        Vec3 to = p.zza > 0 ? look.scale(speed) : new Vec3(0, onGround() ? 0 : -0.045, 0);
        if (p.xxa != 0) to = to.add(new Vec3(p.xxa * 0.2, 0, 0).yRot((float) -Math.toRadians(p.getYRot())));
        setDeltaMovement(getDeltaMovement().lerp(to, 0.14));
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override
    public void onPlayerJump(int power) { leap = power >= 90 ? 1 : 0.4F + 0.4F * power / 90; }
    @Override
    public boolean canJump() { return !kind().flies() && kind() != Kind.MIRROR_TORTOISE; }
    @Override
    public void handleStartJump(int power) {}
    @Override
    public void handleStopJump() {}

    // --- The qilin's blessing ---

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (master() != null || kind() != Kind.QILIN || !stack.is(ModItems.HERBS) || blessed && level().getGameTime() >= full) {
            if (!(player instanceof ServerPlayer p)) return hand == InteractionHand.MAIN_HAND && (isMaster(player) || kind().eats(stack) || isLying()) ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
            return Companions.touch(p, this, stack, hand) ? InteractionResult.CONSUME : super.mobInteract(player, hand);
        }
        if (getTarget() != null) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            stack.consume(1, p);
            playSound(SoundEvents.HORSE_EAT, 1F, 1.2F);
            if (blessed) {
                CultivationLogic.hint(p, "qilin_again");
            } else {
                blessed = true;
                full = level().getGameTime() + Companions.DIGEST;
                addTrust(p, 25);
                CultivationLogic.addInsight(p, 30);
                var c = CultivationLogic.get(p);
                c.setDeviation(0);
                c.setQi(c.maxQi());
                p.sendSystemMessage(Component.translatable("message.endlessheavens.qilin_blessing"));
                Qi.burst((ServerLevel) level(), p.getX(), p.getY(), p.getZ(), Qi.GOLD, 60, 0.12);
                Qi.send((ServerLevel) level(), Qi.of(Qi.Look.LOTUS, Qi.GOLD, 2, 80), p.getX(), p.getY() + 0.08, p.getZ(), 1, 0, 0, 0, 0);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2F, 0.7F);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (master() != null) {
            Companions.fell(this);
            return;
        }
        if (kind() == Kind.QILIN && source.getEntity() instanceof ServerPlayer p) {
            CultivationLogic.addDeviation(p, 40);
            CultivationLogic.hint(p, "qilin_killed");
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean hitByPlayer) {
        super.dropCustomDeathLoot(level, source, hitByPlayer);
        if (master() != null) return;
        int realm = getRealm().ordinal();
        if (hitByPlayer && random.nextFloat() < 0.35F + 0.3F * realm) spawnAtLocation(dev.endlessheavens.item.BeastCore.of(element(), getRealm(), false, 1 + random.nextInt(1 + realm)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Blessed", blessed);
        CompoundTag known = new CompoundTag();
        trust.forEach((who, much) -> known.putInt(who.toString(), much));
        if (!known.isEmpty()) tag.put("Trust", known);
        tag.putLong("Full", full);
        tag.putLong("Beaten", beaten);
        if (home != null) tag.putLong("Nest", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        blessed = tag.getBoolean("Blessed");
        CompoundTag known = tag.getCompound("Trust");
        for (String who : known.getAllKeys()) try { trust.put(UUID.fromString(who), known.getInt(who)); } catch (IllegalArgumentException ignored) {}
        full = tag.getLong("Full");
        beaten = tag.getLong("Beaten");
        if (tag.contains("Nest")) setHome(BlockPos.of(tag.getLong("Nest")));
    }

    // --- Sounds ---

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return switch (kind()) {
            case SPIRIT_FOX -> SoundEvents.FOX_AMBIENT;
            case MIST_TIGER -> SoundEvents.CAT_PURREOW;
            case IRONBACK_BOAR -> SoundEvents.HOGLIN_AMBIENT;
            case QILIN -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case MIRROR_TORTOISE -> SoundEvents.TURTLE_AMBIENT_LAND;
            case CLOUD_CRANE -> SoundEvents.PARROT_AMBIENT;
            case STAR_DEER -> SoundEvents.LLAMA_AMBIENT;
            case MOON_HARE -> SoundEvents.RABBIT_AMBIENT;
            case FROST_WOLF -> SoundEvents.WOLF_AMBIENT;
            case MARSH_SERPENT -> SoundEvents.CAT_HISS;
            case VOID_RAY -> SoundEvents.PHANTOM_FLAP;
            case CLOUD_KUN -> SoundEvents.CONDUIT_AMBIENT;
            case ASTRAL_LION, WHITE_TIGER -> SoundEvents.RAVAGER_AMBIENT;
            case VERMILION_BIRD -> SoundEvents.PHANTOM_AMBIENT;
            case BLACK_TORTOISE -> SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind()) {
            case SPIRIT_FOX -> SoundEvents.FOX_HURT;
            case MIST_TIGER -> SoundEvents.POLAR_BEAR_HURT;
            case IRONBACK_BOAR -> SoundEvents.HOGLIN_HURT;
            case QILIN, STAR_DEER -> SoundEvents.HORSE_HURT;
            case MIRROR_TORTOISE -> SoundEvents.TURTLE_HURT;
            case CLOUD_CRANE -> SoundEvents.PARROT_HURT;
            case MOON_HARE -> SoundEvents.RABBIT_HURT;
            case FROST_WOLF -> SoundEvents.WOLF_HURT;
            case MARSH_SERPENT -> SoundEvents.CAT_HURT;
            case VOID_RAY -> SoundEvents.PHANTOM_HURT;
            case CLOUD_KUN -> SoundEvents.DOLPHIN_HURT;
            case ASTRAL_LION, WHITE_TIGER -> SoundEvents.RAVAGER_HURT;
            case VERMILION_BIRD -> SoundEvents.PHANTOM_HURT;
            case BLACK_TORTOISE -> SoundEvents.TURTLE_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind()) {
            case SPIRIT_FOX -> SoundEvents.FOX_DEATH;
            case MIST_TIGER -> SoundEvents.POLAR_BEAR_DEATH;
            case IRONBACK_BOAR -> SoundEvents.HOGLIN_DEATH;
            case QILIN, STAR_DEER -> SoundEvents.HORSE_DEATH;
            case MIRROR_TORTOISE -> SoundEvents.TURTLE_DEATH;
            case CLOUD_CRANE -> SoundEvents.PARROT_DEATH;
            case MOON_HARE -> SoundEvents.RABBIT_DEATH;
            case FROST_WOLF -> SoundEvents.WOLF_DEATH;
            case MARSH_SERPENT -> SoundEvents.CAT_DEATH;
            case VOID_RAY -> SoundEvents.PHANTOM_DEATH;
            case CLOUD_KUN -> SoundEvents.DOLPHIN_DEATH;
            case ASTRAL_LION, WHITE_TIGER -> SoundEvents.RAVAGER_DEATH;
            case VERMILION_BIRD -> SoundEvents.PHANTOM_DEATH;
            case BLACK_TORTOISE -> SoundEvents.TURTLE_DEATH;
        };
    }

    @Override
    public float getVoicePitch() { return kind() == Kind.MIST_TIGER || kind() == Kind.MARSH_SERPENT ? 0.5F : kind() == Kind.STAR_DEER ? 1.5F : super.getVoicePitch(); }
    public void setFull(long until) { full = until; }
    public boolean isFull() { return level().getGameTime() < full; }

    /** Lowers its head, paws the ground, then runs straight ahead. Stepping aside makes it miss. */
    private class ChargeGoal extends Goal {
        private int timer, readyAt;
        private Vec3 direction = Vec3.ZERO;

        ChargeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && tickCount >= readyAt && onGround() && distanceTo(target) > 4 && distanceTo(target) < 13 && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() { return timer > 0; }
        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            timer = 38;
            getNavigation().stop();
            setCharging(true);
            playSound(SoundEvents.HOGLIN_ANGRY, 1F, 0.7F);
        }

        @Override
        public void tick() {
            timer--;
            LivingEntity target = getTarget();
            if (timer > 18) {
                if (target != null) lookAt(target, 30F, 30F);
                return;
            }
            if (timer == 18) {
                if (target == null) { timer = 0; return; }
                direction = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            }
            setDeltaMovement(direction.x * 0.75, getDeltaMovement().y, direction.z * 0.75);
            for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4), e -> e == target)) {
                doHurtTarget(hit);
                hit.knockback(1.6, -direction.x, -direction.z);
                timer = 0;
            }
        }

        @Override
        public void stop() {
            setCharging(false);
            readyAt = tickCount + 70;
        }
    }
}
