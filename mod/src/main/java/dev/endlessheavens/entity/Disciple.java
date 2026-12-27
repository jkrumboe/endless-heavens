package dev.endlessheavens.entity;

import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSectDialogues;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.own.Pupil;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.technique.Technique;
import java.util.EnumSet;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** A disciple of a player's sect. Name, realm and job come from the sect's records. */
public class Disciple extends CultivatorMob {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Disciple.class, EntityDataSerializers.INT);
    @Nullable private UUID sectId, pupilId;
    private Pupil.Job job = Pupil.Job.TRAIN;

    public Disciple(EntityType<? extends Disciple> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 0, 4, 20, 90));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 1, 5, 14, 20, 120));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_RAIN, 3, 6, 18, 22, 220));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(3, new FollowMaster());
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 7F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::isEnemy));
    }

    /** Monsters, and anyone who attacks a member. */
    private boolean isEnemy(LivingEntity e) {
        if (e instanceof Creeper) return false;
        if (e instanceof SectMember m) return m.getTarget() instanceof ServerPlayer p && isMember(p) && !m.isInDuel();
        return e instanceof Enemy;
    }

    @Nullable
    private OwnSect sect() { return level() instanceof ServerLevel l ? OwnSects.byId(l.getServer(), sectId) : null; }

    private boolean isMember(@Nullable LivingEntity e) {
        OwnSect s = e instanceof ServerPlayer ? sect() : null;
        return s != null && s.members.containsKey(e.getUUID());
    }

    private boolean isFriend(@Nullable LivingEntity e) { return isMember(e) || e instanceof Disciple d && sectId != null && sectId.equals(d.sectId); }

    @Override
    public boolean canAttack(LivingEntity target) { return !isFriend(target) && super.canAttack(target); }

    @Override
    public void setTarget(@Nullable LivingEntity target) { if (target == null || !isFriend(target)) super.setTarget(target); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLOR, 0);
    }

    public int color() { return Math.floorMod(entityData.get(COLOR), OwnSect.COLORS.length); }
    @Nullable public UUID sectId() { return sectId; }
    @Nullable public UUID pupilId() { return pupilId; }

    /** Takes over what the records say. */
    public void represent(OwnSect s, Pupil p) {
        sectId = s.id;
        pupilId = p.id;
        job = p.job;
        entityData.set(COLOR, s.color);
        setCustomName(Component.literal(p.name));
        if (getRealm() != p.realm) setRealm(p.realm);
        if (getMainHandItem().isEmpty()) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            setDropChance(EquipmentSlot.MAINHAND, 0);
        }
        if (job == Pupil.Job.FOLLOW) clearRestriction();
        else restrictTo(s.centre, job == Pupil.Job.GUARD ? 24 : 14);
        setPersistenceRequired();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 20 != 0) return;
        OwnSect s = sect();
        Pupil p = s == null ? null : s.pupil(pupilId);
        if (p == null || !getUUID().equals(p.body)) { // dismissed, or someone else stands for them now
            ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 20, 0.3, 0.6, 0.3, 0.03);
            discard();
            return;
        }
        represent(s, p);
        if (getTarget() == null) {
            if (getHealth() < getMaxHealth()) heal(getMaxHealth() * 0.03F);
            if (job == Pupil.Job.TRAIN && random.nextInt(3) == 0) {
                swing(InteractionHand.MAIN_HAND);
                ((ServerLevel) level()).sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1.4, getZ(), 8, 0.3, 0.4, 0.3, 0.4);
            }
            ServerPlayer master = master();
            if (job == Pupil.Job.FOLLOW && master != null) {
                LivingEntity foe = master.getLastHurtByMob() != null ? master.getLastHurtByMob() : master.getLastHurtMob();
                if (foe != null && foe.isAlive() && !(foe instanceof Player) && !(foe instanceof SectMember m && m.isInDuel()) && distanceToSqr(foe) < 256 && canAttack(foe)) setTarget(foe);
            }
        }
    }

    @Nullable
    private ServerPlayer master() {
        OwnSect s = sect();
        return s == null ? null : ((ServerLevel) level()).getServer().getPlayerList().getPlayer(s.leader);
    }

    private class FollowMaster extends Goal {
        FollowMaster() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() { return job == Pupil.Job.FOLLOW && getTarget() == null && master() != null && master().level() == level() && distanceToSqr(master()) > 36; }

        @Override
        public boolean canContinueToUse() { return canUse(); }

        @Override
        public void tick() {
            ServerPlayer master = master();
            if (master == null || tickCount % 10 != 0) return;
            if (distanceToSqr(master) > 24 * 24 && master.onGround()) {
                BlockPos pos = SectLogic.openSpot((ServerLevel) level(), master.blockPosition(), 2, random);
                teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            } else getNavigation().moveTo(master, 1.15);
        }

        @Override
        public void stop() { getNavigation().stop(); }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTarget() != null) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            getNavigation().stop();
            getLookControl().setLookAt(p);
            OwnSectDialogues.talk(p, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity e && isFriend(e)) return false;
        return super.hurt(source, amount);
    }

    /** Nobody is lost for good: they are carried home and need half a day of rest. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        OwnSect s = sect();
        Pupil p = s == null ? null : s.pupil(pupilId);
        if (p != null && getUUID().equals(p.body)) OwnSects.wounded((ServerLevel) level(), s, p);
    }

    public boolean isFriendTo(Player player) { return isMember(player); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (sectId != null) tag.putUUID("SectId", sectId);
        if (pupilId != null) tag.putUUID("PupilId", pupilId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("SectId")) sectId = tag.getUUID("SectId");
        if (tag.hasUUID("PupilId")) pupilId = tag.getUUID("PupilId");
    }

    @Override
    protected boolean hasAura() { return false; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
