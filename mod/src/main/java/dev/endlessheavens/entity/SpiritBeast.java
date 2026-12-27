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

/** Animals that have learned to cultivate. */
public class SpiritBeast extends CultivatorMob {
    public enum Kind {
        /** Keeps to itself, answers attacks with fox fire, and grows more tails with every realm. */
        SPIRIT_FOX(0.8, 0.8, 0.33, SpiritRoot.FIRE),
        /** Hunts from inside the mist. */
        MIST_TIGER(1.2, 1.25, 0.31, SpiritRoot.NONE),
        /** Slow to anger, hard to stop. */
        IRONBACK_BOAR(1.7, 1.1, 0.27, SpiritRoot.EARTH),
        /** Rare and gentle. Shares its wisdom with those who bring herbs. */
        QILIN(1.6, 1.2, 0.3, SpiritRoot.LIGHTNING);

        final double health, damage, speed;
        final SpiritRoot element;

        Kind(double health, double damage, double speed, SpiritRoot element) {
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.element = element;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    private Kind kind;
    private boolean blessed; // a qilin gives its blessing once
    private int hideTimer;

    public SpiritBeast(EntityType<? extends SpiritBeast> type, Level level) {
        super(type, level);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind().speed);
    }

    /** Needed while the parent constructors are still running, so it cannot be a constructor argument. */
    public Kind kind() {
        if (kind == null) kind = Kind.valueOf(EntityType.getKey(getType()).getPath().toUpperCase(Locale.ROOT));
        return kind;
    }

    @Override protected double healthFactor() { return kind().health; }
    @Override protected double damageFactor() { return kind().damage; }
    @Override protected SpiritRoot element() { return kind().element; }
    @Override protected boolean dodges() { return kind() == Kind.SPIRIT_FOX; }
    @Override protected boolean hasAura() { return kind() == Kind.MIST_TIGER; }
    @Override protected boolean shouldDespawnInPeaceful() { return kind() == Kind.MIST_TIGER; }
    @Override public boolean removeWhenFarAway(double distance) { return kind() == Kind.MIST_TIGER; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        switch (kind()) {
            case SPIRIT_FOX -> goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 0, 4, 14, 15, 70));
            case MIST_TIGER -> {
                goalSelector.addGoal(1, new CastGoal(Technique.LIONS_ROAR, 1, 0, 6, 25, 260));
                goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F));
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
            }
            case IRONBACK_BOAR -> goalSelector.addGoal(1, new ChargeGoal());
            case QILIN -> {
                goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 0, 3, 16, 15, 50));
                goalSelector.addGoal(3, new TemptGoal(this, 1.0, Ingredient.of(ModItems.HERBS), false));
            }
        }
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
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
        if (kind() == Kind.MIST_TIGER && getTarget() != null && distanceTo(getTarget()) > 7 && --hideTimer <= 0) {
            hideTimer = 240;
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
            Qi.vanish((ServerLevel) level(), this, 45);
        }
    }

    // --- The qilin's blessing ---

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind() != Kind.QILIN || !stack.is(ModItems.HERBS) || getTarget() != null) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            stack.consume(1, p);
            playSound(SoundEvents.HORSE_EAT, 1F, 1.2F);
            if (blessed) {
                CultivationLogic.hint(p, "qilin_again");
            } else {
                blessed = true;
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
        if (kind() == Kind.QILIN && source.getEntity() instanceof ServerPlayer p) {
            CultivationLogic.addDeviation(p, 40);
            CultivationLogic.hint(p, "qilin_killed");
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean hitByPlayer) {
        super.dropCustomDeathLoot(level, source, hitByPlayer);
        int realm = getRealm().ordinal();
        if (hitByPlayer && random.nextFloat() < 0.35F + 0.3F * realm) spawnAtLocation(new ItemStack(ModItems.BEAST_CORE.get(), 1 + random.nextInt(1 + realm)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Blessed", blessed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        blessed = tag.getBoolean("Blessed");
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
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind()) {
            case SPIRIT_FOX -> SoundEvents.FOX_HURT;
            case MIST_TIGER -> SoundEvents.POLAR_BEAR_HURT;
            case IRONBACK_BOAR -> SoundEvents.HOGLIN_HURT;
            case QILIN -> SoundEvents.HORSE_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind()) {
            case SPIRIT_FOX -> SoundEvents.FOX_DEATH;
            case MIST_TIGER -> SoundEvents.POLAR_BEAR_DEATH;
            case IRONBACK_BOAR -> SoundEvents.HOGLIN_DEATH;
            case QILIN -> SoundEvents.HORSE_DEATH;
        };
    }

    @Override
    public float getVoicePitch() { return kind() == Kind.MIST_TIGER ? 0.5F : super.getVoicePitch(); }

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
