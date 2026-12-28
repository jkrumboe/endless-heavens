package dev.endlessheavens.entity;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Somebody who died with a sword in the hand and has not noticed. Guards the tomb it was buried in. */
public class BoneCultivator extends CultivatorMob implements Enemy {
    public BoneCultivator(EntityType<? extends BoneCultivator> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 1, 5, 12, 26, 180));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 0.95, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, type, data);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(switch (random.nextInt(3)) { case 0 -> ModItems.IRON_JIAN.get(); case 1 -> ModItems.IRON_DAO.get(); default -> ModItems.IRON_QIANG.get(); }));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
        return result;
    }

    /** Gets up out of the ground. */
    public void rise() {
        setPersistenceRequired();
        if (level() instanceof ServerLevel level) Qi.vanish(level, this, 16);
        playSound(SoundEvents.SKELETON_STEP, 1.4F, 0.6F);
    }

    /** Old bones do not mind a cut, but they break. */
    @Override
    public boolean hurt(DamageSource source, float amount) { return super.hurt(source, source.is(DamageTypeTags.IS_PROJECTILE) ? amount * 0.5F : source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 1.5F : amount); }

    @Override
    protected double healthFactor() { return 0.8; }
    @Override
    protected double damageFactor() { return 0.8; }
    @Override
    protected boolean dodges() { return false; }
    @Override
    protected boolean hasAura() { return false; }
    @Override
    protected boolean shouldDespawnInPeaceful() { return true; }
    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.SKELETON_AMBIENT; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SKELETON_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SKELETON_DEATH; }
}
