package dev.endlessheavens.entity;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectDialogues;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.technique.Technique;
import java.util.Locale;
import java.util.UUID;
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
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Someone who belongs to a sect: disciples, elders and the sect master. */
public class SectMember extends CultivatorMob {
    public enum Role {
        DISCIPLE(16), ELDER(5), MASTER(4);
        final int roam;
        Role(int roam) { this.roam = roam; }
        public Component displayName() { return Component.translatable("role.endlessheavens." + name().toLowerCase(Locale.ROOT)); }
    }

    private static final EntityDataAccessor<Integer> SECT = SynchedEntityData.defineId(SectMember.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(SectMember.class, EntityDataSerializers.INT);
    private static final String[] FAMILY = {"Lin", "Zhao", "Bai", "Shen", "Mo", "Gu", "Ye", "Xu", "Han", "Jiang", "Luo", "Qin", "Su", "Wei", "Tang", "Yun"};
    private static final String[] GIVEN = {"Feng", "Yue", "Hao", "Xue", "Chen", "Lan", "Wuji", "Ruo", "Tian", "Mei", "Shan", "Jun", "Qing", "Zhen", "An", "Rong", "Lei", "Hua", "Yi", "Ning"};

    @Nullable private BlockPos home;
    // Duels. Challengers only exist for one duel.
    @Nullable private UUID duelist;
    private boolean challenger;
    private int leaveIn = -1;

    public SectMember(EntityType<? extends SectMember> type, Level level) { super(type, level); }

    /** What only the people of one sect do. */
    private void art(Sect sect, Technique technique, int realm, double from, double to, int windup, int pause) {
        goalSelector.addGoal(1, new CastGoal(technique, realm, from, to, windup, pause) {
            @Override
            public boolean canUse() { return getSect() == sect && super.canUse(); }
        });
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 0, 4, 20, 90));
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_WAVE, 1, 5, 14, 20, 120) {
            @Override
            public boolean canUse() { return getSect() == Sect.AZURE_CLOUD && super.canUse(); }
        });
        goalSelector.addGoal(1, new CastGoal(Technique.NEEDLE_RAIN, 1, 3, 12, 20, 140) {
            @Override
            public boolean canUse() { return getSect() == Sect.THOUSAND_SHADOWS && super.canUse(); }
        });
        goalSelector.addGoal(1, new CastGoal(Technique.BLOOD_PALM, 1, 0, 4, 20, 140) {
            @Override
            public boolean canUse() { return getSect() == Sect.CRIMSON_MOON && super.canUse(); }
        });
        goalSelector.addGoal(1, new CastGoal(Technique.MOUNTAIN_CRUSH, 1, 0, 5, 24, 160) {
            @Override
            public boolean canUse() { return getSect() == Sect.IRON_MOUNTAIN && super.canUse(); }
        });
        goalSelector.addGoal(1, new CastGoal(Technique.PETAL_BLADES, 1, 0, 6, 20, 260) {
            @Override
            public boolean canUse() { return getSect() == Sect.HUNDRED_HERBS && super.canUse(); }
        });
        goalSelector.addGoal(1, new CastGoal(Technique.SWORD_RAIN, 1, 5, 18, 20, 180) {
            @Override
            public boolean canUse() { return getSect() == Sect.NINE_HEAVENS && super.canUse(); }
        });
        art(Sect.AZURE_CLOUD, Technique.CRANE_DIVE, 2, 5, 13, 22, 260);
        art(Sect.THOUSAND_SHADOWS, Technique.SPIRIT_CHAINS, 2, 3, 12, 22, 320);
        art(Sect.CRIMSON_MOON, Technique.TIGER_CLAWS, 1, 0, 4, 16, 120);
        art(Sect.CRIMSON_MOON, Technique.PHOENIX_FLIGHT, 2, 6, 20, 24, 300);
        art(Sect.IRON_MOUNTAIN, Technique.STONE_SPIKES, 1, 3, 11, 22, 150);
        art(Sect.IRON_MOUNTAIN, Technique.THUNDER_DRUM, 3, 0, 6, 22, 320);
        art(Sect.HUNDRED_HERBS, Technique.FROZEN_MOON, 1, 0, 6, 22, 260);
        art(Sect.HUNDRED_HERBS, Technique.WHIRLWIND, 2, 4, 15, 22, 300);
        art(Sect.NINE_HEAVENS, Technique.HEAVEN_PALM, 3, 4, 20, 26, 280);
        art(Sect.NINE_HEAVENS, Technique.AZURE_DRAGON, 4, 5, 20, 28, 480);
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05, false));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 7F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::isEnemy));
    }

    private boolean isEnemy(LivingEntity e) {
        if (duelist != null) return false;
        if (e instanceof ServerPlayer p) {
            Standing s = CultivationLogic.get(p).standing;
            return s.reputation(getSect()) <= -50 || s.sect != getSect() && getSect().isEnemyOf(s.sect);
        }
        return e instanceof RogueCultivator || e instanceof SectMember other && getSect().isEnemyOf(other.getSect());
    }

    // --- Who this is ---

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SECT, 0);
        builder.define(ROLE, 0);
    }

    public Sect getSect() { return Sect.values()[Mth.clamp(entityData.get(SECT), 0, Sect.values().length - 1)]; }
    public Role getRole() { return Role.values()[Mth.clamp(entityData.get(ROLE), 0, Role.values().length - 1)]; }

    public void setup(Sect sect, Role role) {
        entityData.set(SECT, sect.ordinal());
        entityData.set(ROLE, role.ordinal());
        setItemSlot(EquipmentSlot.MAINHAND, switch (sect) {
            case AZURE_CLOUD -> weapon(role, ModItems.IRON_JIAN.get(), WeaponItem.Kind.SWORD, WeaponItem.Kind.CLOUD_PARTING_SWORD);
            case THOUSAND_SHADOWS -> weapon(role, ModItems.WEAPONS.get(WeaponItem.Kind.DAGGER).get(), WeaponItem.Kind.DAGGER, WeaponItem.Kind.THOUSAND_NIGHT_FANG);
            case CRIMSON_MOON -> weapon(role, ModItems.IRON_DAO.get(), WeaponItem.Kind.SABER, WeaponItem.Kind.MOON_DRINKER);
            case IRON_MOUNTAIN -> weapon(role, ModItems.IRON_QIANG.get(), WeaponItem.Kind.HAMMER, WeaponItem.Kind.MOUNTAIN_HEART);
            case NINE_HEAVENS -> weapon(role, ModItems.WEAPONS.get(WeaponItem.Kind.GLAIVE).get(), WeaponItem.Kind.STAFF, WeaponItem.Kind.NINTH_DAWN);
            case HUNDRED_HERBS -> weapon(role, ModItems.WEAPONS.get(WeaponItem.Kind.FLUTE).get(), WeaponItem.Kind.FAN, WeaponItem.Kind.EVERGREEN_FAN);
        });
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setPersistenceRequired();
    }

    private static ItemStack weapon(Role role, Item disciple, WeaponItem.Kind elder, WeaponItem.Kind master) {
        return role == Role.DISCIPLE ? new ItemStack(disciple) : (role == Role.ELDER ? elder : master).stack();
    }

    @Override
    protected SpiritRoot element() { return getSect() == Sect.THOUSAND_SHADOWS ? SpiritRoot.SHADOW : SpiritRoot.NONE; }
    @Override
    protected boolean isLeader() { return getRole() == Role.MASTER; }
    @Override
    protected boolean hasAura() { return false; }
    @Override
    protected boolean dodges() { return getRole() != Role.DISCIPLE || getSect() == Sect.THOUSAND_SHADOWS; }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, type, data);
        setup(getSect(), getRole());
        if (!hasCustomName()) setCustomName(Component.literal(FAMILY[random.nextInt(FAMILY.length)] + " " + GIVEN[random.nextInt(GIVEN.length)]));
        setHome(blockPosition());
        return result;
    }

    public void setHome(BlockPos pos) {
        home = pos.immutable();
        restrictTo(home, getRole().roam);
    }

    @Nullable public BlockPos home() { return home; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Sect", getSect().getSerializedName());
        tag.putInt("Role", getRole().ordinal());
        if (home != null) tag.putLong("Home", home.asLong());
        tag.putBoolean("Challenger", challenger);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Sect sect = Sect.byName(tag.getString("Sect"));
        entityData.set(SECT, sect == null ? 0 : sect.ordinal());
        entityData.set(ROLE, tag.getInt("Role"));
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
        if (tag.getBoolean("Challenger")) leaveIn = 1; // their duel is long over
    }

    // --- Meeting players ---

    /** Belongs to the player's own sect and has no quarrel with them. */
    public boolean isFriendTo(Player player) {
        return player.getData(dev.endlessheavens.EndlessHeavens.CULTIVATION).standing.sect == getSect() && getTarget() != player;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTarget() != null || duelist != null) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            getNavigation().stop();
            getLookControl().setLookAt(p);
            SectDialogues.talk(p, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // --- Duels ---

    public void startDuel(ServerPlayer player) {
        duelist = player.getUUID();
        challenger = true;
        setTarget(player);
    }

    /** Attacks a player's sect together with others and leaves no body behind. */
    public void startRaid(ServerPlayer player) {
        challenger = true;
        setTarget(player);
    }

    public boolean isDuelling(Player player) { return player.getUUID().equals(duelist); }
    public boolean isInDuel() { return duelist != null; }

    /** Stops fighting, bows out and leaves. */
    public void endDuel() {
        duelist = null;
        setTarget(null);
        setLastHurtByMob(null);
        getNavigation().stop();
        leaveIn = 60;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (leaveIn > 0 && --leaveIn == 0) {
            Qi.vanish((ServerLevel) level(), this, 25);
            discard();
            return;
        }
        if (duelist != null) {
            Player p = level().getPlayerByUUID(duelist);
            if (p == null) endDuel();
            else if (getTarget() != p && leaveIn < 0) setTarget(p);
        } else if (getTarget() == null && tickCount % 40 == 0 && getHealth() < getMaxHealth()) {
            heal(getMaxHealth() * 0.05F);
        }
        if (getRole() != Role.DISCIPLE && !challenger && tickCount % 1200 == 0) SectLogic.replaceFallenDisciples((ServerLevel) level(), this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (leaveIn > 0) return false;
        if (duelist != null && source.getEntity() instanceof LivingEntity e && !e.getUUID().equals(duelist)) return false;
        boolean hurt = super.hurt(source, amount);
        if (hurt && duelist == null && source.getEntity() instanceof ServerPlayer p) SectLogic.onMemberHurt(p, this);
        return hurt;
    }

    /** Elders and masters cannot be killed for good: they retreat to their hall. */
    @Override
    public void die(DamageSource source) {
        if (getRole() != Role.DISCIPLE && !challenger && level() instanceof ServerLevel level && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Qi.vanish(level, this, 40);
            setHealth(getMaxHealth());
            setTarget(null);
            if (home != null) teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
            if (source.getEntity() instanceof ServerPlayer p) {
                SectLogic.onMemberKilled(p, this);
                p.sendSystemMessage(Component.translatable("message.endlessheavens.elder_retreats", getName()));
            }
            return;
        }
        super.die(source);
        if (source.getEntity() instanceof ServerPlayer p) SectLogic.onMemberKilled(p, this);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
