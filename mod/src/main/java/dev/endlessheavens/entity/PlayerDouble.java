package dev.endlessheavens.entity;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Soul;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/** Looks like a player: either the empty body their soul has left, or the inner demon that knows all their techniques. */
public class PlayerDouble extends CultivatorMob implements Enemy {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(PlayerDouble.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DEMON = SynchedEntityData.defineId(PlayerDouble.class, EntityDataSerializers.BOOLEAN);
    private SpiritRoot element = SpiritRoot.NONE;
    private float strength = 1;

    public PlayerDouble(EntityType<? extends PlayerDouble> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(DEMON, false);
    }

    @Nullable public UUID getOwner() { return entityData.get(OWNER).orElse(null); }
    public boolean isDemon() { return entityData.get(DEMON); }

    private void copy(ServerPlayer p) {
        entityData.set(OWNER, Optional.of(p.getUUID()));
        Cultivation c = CultivationLogic.get(p);
        setRealm(c.realm());
        element = c.root();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor() && slot.getType() != EquipmentSlot.Type.HAND) continue;
            setItemSlot(slot, p.getItemBySlot(slot).copy());
            setDropChance(slot, 0);
        }
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(p.getMaxHealth());
        setHealth(p.getHealth());
    }

    public void setupBody(ServerPlayer p) {
        copy(p);
        moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        setYHeadRot(p.getYHeadRot());
        setNoAi(true);
        setPersistenceRequired();
    }

    public void setupDemon(ServerPlayer p) {
        copy(p);
        entityData.set(DEMON, true);
        setCustomName(Component.translatable("entity.endlessheavens.inner_demon"));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(p.getMaxHealth() * 1.6);
        setHealth(getMaxHealth());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Math.max(4, p.getMaxHealth() * 0.1));
        getAttribute(Attributes.ARMOR).setBaseValue(0);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
        strength = p.getMaxHealth() * 0.12F;
        Cultivation c = CultivationLogic.get(p);
        goalSelector.addGoal(0, new FloatGoal(this));
        for (int i = 0; i < Technique.MOVEMENT_SLOT; i++) {
            Technique t = c.slot(i);
            if (!Soul.canBeCopied(t)) continue;
            boolean far = t == Technique.SWORD_WAVE || t == Technique.SWORD_RAIN || t == Technique.STAR_FALL || t == Technique.NEEDLE_RAIN || t == Technique.SWORD_ARRAY || t == Technique.SHADOW_STEP;
            goalSelector.addGoal(1, new CastGoal(t, 0, far ? 3 : 0, far ? 18 : 4.5, 18, 90 + 40 * i));
        }
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
    }

    @Override
    protected void registerGoals() {}
    @Override
    protected SpiritRoot element() { return element; }
    @Override
    protected boolean hasAura() { return false; }
    @Override
    protected boolean dodges() { return isDemon(); }
    @Override
    public float techniqueDamage() { return strength; }

    @Nullable
    private ServerPlayer owner() { return level() instanceof ServerLevel l && getOwner() != null ? l.getServer().getPlayerList().getPlayer(getOwner()) : null; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || tickCount % 10 != 0) return;
        ServerPlayer owner = owner();
        // Neither exists without its owner.
        if (owner == null || !owner.isAlive() || !CultivationLogic.get(owner).owns(getUUID())) discard();
        else if (isDemon()) setTarget(owner);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDemon()) return source.getEntity() == owner() && super.hurt(source, amount);
        ServerPlayer owner = owner();
        if (owner != null && !level().isClientSide && amount > 0) Soul.back(owner, amount);
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) { return target.getUUID().equals(getOwner()); }
    @Override
    public boolean shouldBeSaved() { return false; }
    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }
    @Override
    public boolean shouldShowName() { return isDemon(); }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SOUL_ESCAPE.value(); }
}
