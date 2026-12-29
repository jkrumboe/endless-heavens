package dev.endlessheavens.entity;

import dev.endlessheavens.sect.Trading;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import dev.endlessheavens.city.Hours;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;

/** Someone from the Golden Scale Merchants. Nobody can harm them: they pay for very good protection. */
public class Merchant extends CultivatorMob {
    private static final String[] NAMES = {"Fat Cat Jin", "Old Qian", "Madam Bao", "Smiling Du", "Uncle Fu", "Lady Yin", "Three Coins Hai", "Granny Cai"};
    /** Leads auctions instead of a shop. */
    private boolean auctioneer;
    /** 0 in towns, 1 in great cities, 2 in the Spirit World: better houses sell more and better things. */
    private int grade;

    public Merchant(EntityType<? extends Merchant> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MoveTowardsRestrictionGoal(this, 0.7));
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.Goal() { // asleep at the counter
            { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override
            public boolean canUse() { return isClosed() && distanceToSqr(getRestrictCenter().getBottomCenter()) < 10; }
            @Override
            public void start() {
                getNavigation().stop();
                rest(Rest.DOZE, null);
            }
            @Override
            public void stop() { rest(Rest.NONE, null); }
        });
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 7F));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.4));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean hasAura() { return false; }
    @Override
    protected boolean dodges() { return false; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    public boolean hurt(DamageSource source, float amount) { return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount); }

    // --- Day and night ---

    private long awake;
    @Nullable private Boolean inn;

    /** Has benches for guests, and is open longer than the others. */
    public boolean keepsInn() {
        if (inn == null) {
            int seats = 0;
            BlockPos here = hasRestriction() ? getRestrictCenter() : blockPosition();
            if (!level().hasChunksAt(here.offset(-9, -1, -9), here.offset(9, 1, 9))) return false; // looks again later, instead of making the world wait
            for (BlockPos p : BlockPos.betweenClosed(here.offset(-9, -1, -9), here.offset(9, 1, 9))) if (isBench(p)) seats++;
            inn = seats >= 4 && !auctioneer;
        }
        return inn;
    }
    private boolean isBench(BlockPos p) { return level().getBlockState(p).getBlock() instanceof dev.endlessheavens.block.SeatBlock s && s.isPlain(); }

    /** Auctions go on all night. Everybody else sleeps, but a customer is a customer. */
    public boolean isClosed() {
        if (auctioneer || !Hours.count(level()) || level().getGameTime() < awake) return false;
        int t = Hours.time(level());
        return t < Hours.MORNING && t >= (keepsInn() ? Hours.LAST_ORDER : Hours.CLOSING) + (level() instanceof ServerLevel l && t < Hours.LAST_ORDER + Hours.FEAST ? feast(l) : 0);
    }
    private long feastDay = -1;
    private int feast;
    private int feast(ServerLevel level) {
        if (feastDay != level.getDayTime() / Hours.DAY) {
            feastDay = level.getDayTime() / Hours.DAY;
            feast = Hours.feast(level, getRestrictCenter());
        }
        return feast;
    }
    /** Whoever comes in the middle of the night pays for it. */
    public boolean isGrumpy() { return level().getGameTime() < awake; }

    public boolean rouse(int ticks) {
        if (!isClosed()) return false;
        awake = level().getGameTime() + ticks;
        playSound(net.minecraft.sounds.SoundEvents.VILLAGER_NO, 0.6F, 0.8F);
        return true;
    }

    private static final int[] TUNE = {0, 2, 5, 7, 9, 12, 14, 17};

    /** Somebody plucks a few strings in the inn, as long as there are guests. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 7 != 0 || !Hours.count(level())) return;
        int t = Hours.time(level());
        if (t < Hours.EVENING || t > Hours.LIGHTS_OUT || random.nextInt(5) > 2 || (tickCount / 7 & 63) > 40 || !keepsInn() || level().getNearestPlayer(this, 24) == null) return;
        note = net.minecraft.util.Mth.clamp(note + random.nextInt(5) - 2, 0, TUNE.length - 1);
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HARP.value(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.35F, (float) Math.pow(2, (TUNE[note] - 9) / 12.0));
    }
    private int note = 3;

    public boolean isAuctioneer() { return auctioneer; }
    public int grade() { return grade; }
    public void setGrade(int value) { grade = net.minecraft.util.Mth.clamp(value, 0, 2); }
    public void setAuctioneer(boolean value) { auctioneer = value; }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, type, data);
        if (!hasCustomName()) setCustomName(Component.literal(NAMES[random.nextInt(NAMES.length)]));
        setPersistenceRequired();
        restrictTo(blockPosition(), 4);
        return result;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            getNavigation().stop();
            Trading.talk(p, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Auctioneer", auctioneer);
        tag.putInt("Grade", grade);
        tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        auctioneer = tag.getBoolean("Auctioneer");
        setGrade(tag.getInt("Grade"));
        if (tag.contains("Home")) restrictTo(net.minecraft.core.BlockPos.of(tag.getLong("Home")), 4);
    }
}
