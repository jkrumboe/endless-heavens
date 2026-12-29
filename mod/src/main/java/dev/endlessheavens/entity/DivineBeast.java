package dev.endlessheavens.entity;

import dev.endlessheavens.city.News;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.hidden.SmallWorlds;
import dev.endlessheavens.item.BeastCore;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import dev.endlessheavens.world.SpiritWorld;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * One of the beasts that hold up the sky. Each lives in a small world of its own and sleeps until somebody comes close.
 * The tiger grows wild when it is wounded, the tortoise withdraws into its shell, and the bird rises from its ashes once.
 */
public class DivineBeast extends SpiritBeast {
    private static final double WAKES = 15;
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10);
    private boolean awake, reborn;
    /** How many times it has changed because of its wounds. */
    private int turns;
    /** Ticks in which nothing hurts it much: inside the shell, or as a heap of ashes. */
    private int safe;
    private int dive;

    public DivineBeast(EntityType<? extends SpiritBeast> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.6);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
        bar.setColor(switch (kind()) {
            case VERMILION_BIRD -> BossEvent.BossBarColor.RED;
            case BLACK_TORTOISE -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.WHITE;
        });
        bar.setVisible(false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        switch (kind()) {
            case WHITE_TIGER -> {
                goalSelector.addGoal(1, new CastGoal(Technique.WHITE_TIGER, 0, 6, 22, 26, 300));
                goalSelector.addGoal(1, new CastGoal(Technique.TIGER_CLAWS, 0, 0, 5, 14, 110));
                goalSelector.addGoal(1, new CastGoal(Technique.LIONS_ROAR, 0, 0, 8, 24, 260));
                goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.55F));
            }
            case BLACK_TORTOISE -> {
                goalSelector.addGoal(1, new CastGoal(Technique.SWALLOWING_MIRE, 0, 4, 17, 26, 320));
                goalSelector.addGoal(1, new CastGoal(Technique.THUNDER_DRUM, 0, 0, 8, 28, 340));
                goalSelector.addGoal(1, new CastGoal(Technique.FROZEN_MOON, 0, 0, 8, 22, 260));
            }
            default -> {
                goalSelector.addGoal(1, new CastGoal(Technique.PHOENIX_FLIGHT, 0, 5, 26, 26, 200));
                goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 0, 3, 18, 14, 80));
            }
        }
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> awake));
    }

    /** As large as it looks, see BeastRenderer. */
    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) { return super.getDefaultDimensions(pose).scale(1 + 0.15F * getRealm().ordinal()); }
    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        refreshDimensions();
    }

    @Override
    protected Realm randomRealm(ServerLevelAccessor level) { return SpiritWorld.is(level.getLevel()) ? Realm.DOMAIN_LORD : Realm.GOLDEN_CORE; }
    @Override
    protected boolean hasAura() { return awake; }
    @Override
    protected boolean isLeader() { return true; }
    @Override
    protected boolean dodges() { return false; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }
    @Override
    public boolean canYield() { return false; }
    /** Nobody owns one. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) { return InteractionResult.PASS; }

    public boolean isSafe() { return safe > 0; }
    public boolean isAwake() { return awake; }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        bar.setName(getDisplayName());
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        if (!awake) {
            lie(true);
            if (tickCount % 10 == 0 && level.getNearestPlayer(getX(), getY(), getZ(), WAKES, e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown()) != null) wake();
            return;
        }
        if (safe > 0) {
            safe--;
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            Qi.send(level, Qi.of(kind() == Kind.VERMILION_BIRD ? Qi.Look.EMBER : Qi.Look.MIST, kind().color(), 1.6F), getX(), getY() + 0.6, getZ(), 4, 0.9, 0.4, 0.9, 0.03);
            if (safe == 0) rise(level);
            return;
        }
        lie(false);
        if (tickCount % 20 == 0 && getTarget() == null && level.getNearestPlayer(this, 60) == null) { // everybody has fled
            awake = false;
            setHealth(getMaxHealth());
            turns = 0;
            bar.setVisible(false);
            setNoGravity(false);
            return;
        }
        if (kind() == Kind.VERMILION_BIRD) fly();
    }

    private void wake() {
        awake = true;
        bar.setVisible(true);
        lie(false);
        playSound(kind() == Kind.VERMILION_BIRD ? SoundEvents.PHANTOM_DEATH : kind() == Kind.WHITE_TIGER ? SoundEvents.RAVAGER_ROAR : SoundEvents.ELDER_GUARDIAN_CURSE, 4, 0.6F);
        Qi.send((ServerLevel) level(), Qi.of(Qi.Look.RING, kind().color(), 12, 24), getX(), getY() + 0.2, getZ(), 1, 0, 0, 0, 0);
        for (ServerPlayer p : near()) CultivationLogic.title(p, getName(), "divine_wakes");
    }

    /** Circles above its enemy, dives, and climbs again. */
    private void fly() {
        LivingEntity target = getTarget();
        setNoGravity(true);
        if (target == null) {
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        double a = tickCount * 0.045;
        boolean down = dive > 0;
        Vec3 goal = down ? target.getBoundingBox().getCenter() : target.position().add(Math.cos(a) * 9, 6.5, Math.sin(a) * 9);
        if (down) {
            dive--;
            if (getBoundingBox().inflate(0.4).intersects(target.getBoundingBox())) {
                doHurtTarget(target);
                target.igniteForSeconds(4);
                dive = 0;
            }
        } else if (!isCharging() && random.nextInt(turns > 0 ? 50 : 80) == 0) {
            dive = 34;
            playSound(SoundEvents.PHANTOM_SWOOP, 2, 0.6F);
        }
        Vec3 way = goal.subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(Math.min(way.length() * 0.2, down ? 0.85 : 0.5)), isCharging() ? 0.03 : 0.12));
        lookAt(target, 30, 30);
        yBodyRot = getYRot();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level)) return super.hurt(source, amount);
        if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
        if (!awake && source.getEntity() instanceof LivingEntity) wake();
        if (safe > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (kind() == Kind.VERMILION_BIRD) return false;
            amount *= 0.12F;
        }
        boolean hurt = super.hurt(source, amount);
        if (!hurt || !isAlive()) return hurt;
        float left = getHealth() / getMaxHealth();
        if (kind() == Kind.BLACK_TORTOISE && left < (turns == 0 ? 0.66F : 0.33F) && turns < 2) {
            turns++;
            safe = 110;
            lie(true);
            Techniques.cast(new Techniques.Cast(this, Technique.BLACK_TORTOISE, techniqueDamage(), element(), 0));
            tell("divine_shell");
        } else if (kind() == Kind.WHITE_TIGER && left < 0.5F && turns == 0) {
            turns = 1;
            playSound(SoundEvents.RAVAGER_ROAR, 4, 0.8F);
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 0, false, false));
            Qi.burst(level, getX(), getY(), getZ(), 0xFFFFFF, 60, 0.2);
            tell("divine_rage");
        }
        return hurt;
    }

    /** Out of the shell, or out of the ashes. */
    private void rise(ServerLevel level) {
        lie(false);
        Qi.burst(level, getX(), getY(), getZ(), kind().color(), 90, 0.25);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 1.2F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), e -> e instanceof Player)) {
            e.hurt(damageSources().mobAttack(this), techniqueDamage() * 0.6F);
            if (kind() == Kind.VERMILION_BIRD) e.igniteForSeconds(5);
        }
        if (kind() == Kind.VERMILION_BIRD) setDeltaMovement(0, 0.9, 0);
    }

    @Override
    public void die(DamageSource source) {
        if (kind() == Kind.VERMILION_BIRD && !reborn && level() instanceof ServerLevel && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            reborn = true;
            turns = 1;
            safe = 90;
            setHealth(getMaxHealth() * 0.35F);
            setNoGravity(false);
            lie(true);
            playSound(SoundEvents.FIRE_EXTINGUISH, 2, 0.6F);
            tell("divine_ashes");
            return;
        }
        super.die(source);
        bar.removeAllPlayers();
        if (!(level() instanceof ServerLevel level)) return;
        List<ServerPlayer> all = near();
        for (ServerPlayer p : all) {
            CultivationLogic.get(p).discover("divine_beast");
            CultivationLogic.addInsight(p, 40);
            News.add(level.getServer(), "divine", p.getDisplayName(), getName());
        }
        SmallWorlds.slain(level, this);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean hitByPlayer) {
        if (!hitByPlayer) return;
        spawnAtLocation(BeastCore.of(element(), getRealm(), true, 1));
        spawnAtLocation(BeastCore.of(element(), getRealm(), false, 3 + random.nextInt(3)));
        spawnAtLocation(new ItemStack(ModItems.HIGH_STONE.get(), 1 + getRealm().ordinal() / 2));
        for (int i = 0; i < Math.max(1, near().size()); i++) spawnAtLocation(new ItemStack(ModItems.TROPHIES.get(kind()).get())); // nobody has to share it
    }

    private List<ServerPlayer> near() { return ((ServerLevel) level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) < 60 * 60); }
    private void tell(String key) { for (ServerPlayer p : near()) p.displayClientMessage(Component.translatable("message.endlessheavens." + key, getName()), true); }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }
    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Reborn", reborn);
        tag.putInt("Turns", turns);
    }
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        reborn = tag.getBoolean("Reborn");
        turns = tag.getInt("Turns");
    }
}
