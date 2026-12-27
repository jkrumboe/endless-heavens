package dev.endlessheavens.entity;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.world.Gate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Guards the way out of the Mortal World. Fights in three phases, each with more techniques. */
public class GateGuardian extends CultivatorMob implements Enemy {
    private static final double ARENA = 45;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.endlessheavens.gate_guardian"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private int phase = 1, alone;

    public GateGuardian(EntityType<? extends GateGuardian> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return CultivatorMob.createAttributes().add(Attributes.SCALE, 1.5).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 60).add(Attributes.STEP_HEIGHT, 1.2);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Art(Technique.MOUNTAIN_CRUSH, 1, 0, 6, 26, 110));
        goalSelector.addGoal(1, new Art(Technique.SWORD_WAVE, 1, 6, 30, 16, 60));
        goalSelector.addGoal(1, new Art(Technique.SWORD_RAIN, 1, 5, 30, 24, 200));
        goalSelector.addGoal(1, new Art(Technique.LIONS_ROAR, 2, 0, 8, 26, 220));
        goalSelector.addGoal(1, new Art(Technique.SWORD_ARRAY, 2, 0, 24, 30, 320));
        goalSelector.addGoal(1, new Art(Technique.SHADOW_STEP, 3, 6, 14, 14, 120));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 30F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** A technique that is only used from a certain phase on. */
    private class Art extends CastGoal {
        private final int fromPhase;
        Art(Technique technique, int fromPhase, double min, double max, int windup, int pause) {
            super(technique, 0, min, max, windup, pause);
            this.fromPhase = fromPhase;
        }
        @Override
        public boolean canUse() { return phase >= fromPhase && super.canUse(); }
    }

    @Override
    protected double healthFactor() { return 3.2; }
    @Override
    protected boolean dodges() { return phase >= 3; }
    @Override
    protected Realm randomRealm(ServerLevelAccessor level) { return Realm.GOLDEN_CORE; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    public int phase() { return phase; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
        int now = getHealth() > getMaxHealth() * 0.66F ? 1 : getHealth() > getMaxHealth() * 0.33F ? 2 : 3;
        if (now > phase) {
            phase = now;
            say("guardian_phase_" + phase);
            bar.setColor(phase == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
            ((ServerLevel) level()).sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.5, getZ(), 3, 0.3, 0.5, 0.3, 0);
            playSound(SoundEvents.WITHER_SPAWN, 0.6F, 1.4F);
            if (phase == 3) getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34);
        }
        // Returns to stone when nobody is left to fight.
        alone = level().getNearestPlayer(this, ARENA) == null ? alone + 1 : 0;
        if (alone > 200) discard();
    }

    private void say(String key) {
        for (Player p : level().players()) if (p.distanceToSqr(this) < ARENA * ARENA) p.sendSystemMessage(Component.translatable("message.endlessheavens." + key).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        say("guardian_defeated");
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(this) > ARENA * ARENA) continue;
            Cultivation c = CultivationLogic.get(p);
            if (c.realm().ordinal() >= Realm.GOLDEN_CORE.ordinal() && c.discover(Gate.OPENED)) CultivationLogic.addInsight(p, 60);
        }
    }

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
    public boolean canAttack(LivingEntity target) { return !(target instanceof GateGuardian) && super.canAttack(target); }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
}
