package dev.endlessheavens.clan;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.story.StoryLogic;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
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
import net.minecraft.world.level.Level;

/** Somebody who was born into one of the great families, or works for it. */
public class ClanMember extends CultivatorMob {
    public enum Role {
        DISCIPLE(11), STEWARD(5), HEIR(9), PATRIARCH(2);
        final int roam;
        Role(int roam) { this.roam = roam; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final EntityDataAccessor<Integer> CLAN = SynchedEntityData.defineId(ClanMember.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(ClanMember.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(ClanMember.class, EntityDataSerializers.INT);
    /** Called for by somebody in a town without a manor. Leaves again. */
    private int leaving = -1;

    public ClanMember(EntityType<? extends ClanMember> type, Level level) { super(type, level); }

    /** Takes a place in a family. */
    public static ClanMember add(ServerLevel level, Clan clan, Role role, Realm realm, BlockPos pos, float yaw, int look) {
        ClanMember m = EndlessHeavens.CLAN_MEMBER.get().create(level);
        m.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        m.yBodyRot = m.yHeadRot = yaw;
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        m.entityData.set(CLAN, clan.ordinal());
        m.entityData.set(ROLE, role.ordinal());
        m.entityData.set(LOOK, look);
        m.setRealm(realm);
        m.arm();
        m.setCustomName(title(clan, role));
        m.setPersistenceRequired();
        m.restrictTo(pos, role.roam);
        level.addFreshEntity(m);
        return m;
    }

    /** Only comes for a talk. Not kept when the world is saved. */
    public static ClanMember visitor(ServerLevel level, Clan clan, BlockPos pos) {
        ClanMember m = add(level, clan, Role.STEWARD, Realm.QI_AWAKENING, pos, 0, 0);
        m.leaving = 2400;
        m.addTag(StoryLogic.TAG);
        Qi.vanish(level, m, 16);
        return m;
    }

    public Clan clan() { return Clan.byIndex(entityData.get(CLAN)); }
    public Role role() { return Role.values()[Mth.clamp(entityData.get(ROLE), 0, 3)]; }
    public String skin() { return skin(clan(), role(), entityData.get(LOOK)); }
    /** Every other disciple is a woman. */
    public static String skin(Clan clan, Role role, int look) {
        return clan.id() + switch (role) {
            case DISCIPLE -> (look & 1) == 1 ? "_clan_woman" : "_clan";
            case HEIR -> clan.daughter ? "_heir_woman" : "_heir";
            default -> "_" + role.id();
        };
    }
    public static Component title(Clan clan, Role role) {
        return switch (role) {
            case HEIR -> clan.heir();
            case PATRIARCH -> clan.patriarch();
            default -> Component.translatable("clan.endlessheavens.role." + role.id(), clan.displayName());
        };
    }

    private void arm() {
        if (role() == Role.STEWARD) return;
        setItemSlot(EquipmentSlot.MAINHAND, clan().arms(role()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 0, 4, 20, 90));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 1, 5, 14, 20, 130));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_RAIN, 3, 6, 20, 24, 260));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05, false));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.7));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 7F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, ClanMember.class, 5F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false,
                e -> e.getTags().contains(StoryLogic.RAIDER) || e instanceof Enemy && !(e instanceof Creeper) && !(e instanceof RogueCultivator r && r.isDuel())));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLAN, 0);
        builder.define(ROLE, 0);
        builder.define(LOOK, 0);
    }

    @Override
    protected boolean hasAura() { return role() == Role.PATRIARCH; }
    @Override
    protected boolean isLeader() { return role() == Role.PATRIARCH; }
    @Override
    protected boolean dodges() { return role() == Role.HEIR || role() == Role.PATRIARCH; }
    /** Many live close together, so they hold it back. */
    @Override
    protected Realm auraRealm() { return role() == Role.PATRIARCH ? getRealm() : Realm.byIndex(Math.min(1, getRealm().ordinal())); }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (leaving >= 0 && leaving-- == 0) {
            Qi.vanish((ServerLevel) level(), this, 18);
            discard();
            return;
        }
        if (getTarget() == null && tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(getMaxHealth() * 0.05F);
        if (getTarget() instanceof Player p && tickCount % 20 == 0 && getHealth() == getMaxHealth() && distanceToSqr(p) > 40 * 40) setTarget(null);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer p && !p.isCreative()) ClanLogic.struck(p, this);
        return hurt;
    }

    /** Whoever carries the name of the family is not killed at home. They are carried inside, and they remember. */
    @Override
    public void die(DamageSource source) {
        if (role() != Role.DISCIPLE && leaving < 0 && level() instanceof ServerLevel level && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Qi.vanish(level, this, 40);
            setHealth(getMaxHealth());
            setTarget(null);
            setLastHurtByMob(null);
            BlockPos home = getRestrictCenter();
            teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
            if (source.getEntity() instanceof ServerPlayer p) ClanLogic.fallen(p, this);
            return;
        }
        super.die(source);
        if (source.getEntity() instanceof ServerPlayer p) ClanLogic.fallen(p, this);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTarget() != null) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            getNavigation().stop();
            getLookControl().setLookAt(p);
            Dialogue.open(p, this, getName(), ClanLogic.talk(p, this));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Clan", clan().id());
        tag.putInt("Role", role().ordinal());
        tag.putInt("Look", entityData.get(LOOK));
        tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Clan c = Clan.byName(tag.getString("Clan"));
        if (c != null) entityData.set(CLAN, c.ordinal());
        entityData.set(ROLE, tag.getInt("Role"));
        entityData.set(LOOK, tag.getInt("Look"));
        if (tag.contains("Home")) restrictTo(BlockPos.of(tag.getLong("Home")), role().roam);
    }
}
