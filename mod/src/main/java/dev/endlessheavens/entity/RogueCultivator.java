package dev.endlessheavens.entity;

import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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

    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(RogueCultivator.class, EntityDataSerializers.STRING);
    /** For opponents from a story: they fight nobody else. */
    @Nullable private UUID rival;
    private boolean yields;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, "");
    }

    /** Takes a part in somebody's story. */
    public void play(String look, @Nullable Component name, @Nullable UUID rival, boolean yields) {
        entityData.set(LOOK, look);
        if (name != null) setCustomName(name);
        this.rival = rival;
        this.yields = yields;
    }

    public String look() { return entityData.get(LOOK); }
    public String skin() { return look().isEmpty() ? "rogue_cultivator" : look(); }
    /** An affair between two people, which is no business of the guards. */
    public boolean isDuel() { return rival != null; }
    public boolean yieldsTo(Player p) { return yields && p.getUUID().equals(rival); }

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
        CastGoal[] own = { // everybody has picked up something else on the road
                new CastGoal(Technique.GALE_KICK, 0, 3, 7, 18, 140), new CastGoal(Technique.THOUSAND_FISTS, 1, 0, 4, 18, 180), new CastGoal(Technique.FINGER_RAY, 1, 5, 16, 20, 130), new CastGoal(Technique.SOUL_CHIME, 1, 0, 7, 20, 280),
                new CastGoal(Technique.PHOENIX_FLIGHT, 2, 6, 20, 24, 300), new CastGoal(Technique.HEAVEN_PALM, 3, 4, 20, 26, 320), new CastGoal(Technique.VOID_SWALLOW, 3, 4, 18, 26, 400), new CastGoal(Technique.WHITE_TIGER, 3, 5, 20, 24, 340)};
        goalSelector.addGoal(1, own[Math.floorMod(getUUID().hashCode(), 4)]);
        goalSelector.addGoal(1, own[4 + Math.floorMod(getUUID().hashCode() / 7, 4)]);
        goalSelector.addGoal(0, new CastGoal(Technique.DOMAIN, 4, 0, 12, 30, 700) {
            @Override
            public boolean canUse() { return (lord || getRealm().atLeast(Realm.DOMAIN_LORD)) && super.canUse(); }
        });
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> rival == null || e.getUUID().equals(rival)));
    }

    @Override
    protected boolean shouldDespawnInPeaceful() { return !getTags().contains(dev.endlessheavens.story.StoryLogic.TAG); }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
