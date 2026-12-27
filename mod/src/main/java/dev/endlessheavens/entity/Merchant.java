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
import net.minecraft.world.level.ServerLevelAccessor;

/** Someone from the Golden Scale Merchants. Nobody can harm them: they pay for very good protection. */
public class Merchant extends CultivatorMob {
    private static final String[] NAMES = {"Fat Cat Jin", "Old Qian", "Madam Bao", "Smiling Du", "Uncle Fu", "Lady Yin", "Three Coins Hai", "Granny Cai"};
    /** Leads auctions instead of a shop. */
    private boolean auctioneer;

    public Merchant(EntityType<? extends Merchant> type, Level level) { super(type, level); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MoveTowardsRestrictionGoal(this, 0.7));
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

    public boolean isAuctioneer() { return auctioneer; }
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
        tag.putLong("Home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        auctioneer = tag.getBoolean("Auctioneer");
        if (tag.contains("Home")) restrictTo(net.minecraft.core.BlockPos.of(tag.getLong("Home")), 4);
    }
}
