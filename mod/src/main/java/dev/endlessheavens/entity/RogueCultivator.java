package dev.endlessheavens.entity;

import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A hostile wandering cultivator. Its realm is random, and players below it cannot see how strong it is. */
public class RogueCultivator extends CultivatorMob implements Enemy {
    public RogueCultivator(EntityType<? extends RogueCultivator> type, Level level) { super(type, level); }

    private boolean lord;
    private SpiritRoot element = SpiritRoot.NONE;

    /** A rival on the way to becoming a Domain Lord, who has already found their domain. */
    public void makeLord(Realm realm) {
        lord = true;
        setRealm(realm);
        element = SpiritRoot.random(random);
        setCustomName(Component.translatable("entity.endlessheavens.rival_lord", element.displayName()));
    }

    @Override
    protected SpiritRoot element() { return element; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 0, 4, 20, 80));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 1, 5, 14, 20, 120));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_RAIN, 3, 6, 20, 24, 240));
        goalSelector.addGoal(1, new CastGoal(Technique.DRAGON_UPPERCUT, 3, 0, 4, 16, 160));
        goalSelector.addGoal(1, new CastGoal(Technique.STAR_FALL, 4, 8, 26, 26, 360));
        goalSelector.addGoal(0, new CastGoal(Technique.DOMAIN, 4, 0, 12, 30, 700) {
            @Override
            public boolean canUse() { return (lord || getRealm() == Realm.DOMAIN_LORD) && super.canUse(); }
        });
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected boolean shouldDespawnInPeaceful() { return true; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
