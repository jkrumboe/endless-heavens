package dev.endlessheavens.road;

import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.city.Hours;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.effect.Qi;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Somebody on the way from one place to another. Never saved: the road is never empty, but it is never the same people either. */
public class Traveller extends CultivatorMob {
    public enum Kind {
        WANDERER, TRADER, MONK, HEALER, HERMIT, /** Of a caravan. */ LEADER, GUARD, /** One of the great names of this world. */ MASTER, /** Stands at a spirit vein. */ KEEPER;
        public boolean stays() { return this == MASTER || this == KEEPER; }
        public boolean isCaravan() { return this == LEADER || this == GUARD; }
    }
    public enum Temper { FRIENDLY, PROUD, GREEDY }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Traveller.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(Traveller.class, EntityDataSerializers.STRING);

    Temper temper = Temper.FRIENDLY;
    /** The road taken, or null for the open land. */
    @Nullable private Roads.Way way;
    private int point, step = 1;
    /** Across the open land: a direction. */
    private Vec3 course = new Vec3(1, 0, 0);
    /** Whom somebody greedy has their eye on, and until when they wait for an answer. */
    @Nullable ServerPlayer mark;
    long patience;
    /** Players who have already had what can be had only once. */
    public final Set<UUID> served = new HashSet<>();
    /** Number of the caravan, or of the great cultivator. */
    public int number = -1;
    /** The stone of the vein a keeper watches. */
    @Nullable public net.minecraft.core.BlockPos post;
    /** How many of each of their goods a trader has sold. */
    final int[] sold = new int[8];
    /** Stands still until this tick, to talk. */
    int still;

    public Traveller(EntityType<? extends Traveller> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0);
        builder.define(LOOK, "stranger");
    }

    public Kind kind() { return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)]; }
    public String skin() { return entityData.get(LOOK); }
    public Temper temper() { return temper; }

    public void set(Kind kind, Temper temper, String look, @Nullable Component name) {
        entityData.set(KIND, kind.ordinal());
        entityData.set(LOOK, look);
        this.temper = temper;
        setCustomName(name != null ? name : Component.translatable("role.endlessheavens.traveller." + kind.name().toLowerCase(java.util.Locale.ROOT)));
    }

    /** Follows a road from this point on. */
    public void follow(Roads.Way way, int point, int step) {
        this.way = way;
        this.point = point;
        this.step = step;
    }
    public void head(Vec3 course) { this.course = course.multiply(1, 0, 1).normalize(); }
    @Nullable public Roads.Way way() { return way; }
    public int point() { return point; }
    public void hold(EquipmentSlot slot, ItemStack item) {
        setItemSlot(slot, item);
        setDropChance(slot, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 0, 4, 20, 100));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(4, new Walk());
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() { return kind().isCaravan() && super.canUse(); }
        });
    }

    // --- On the way ---

    public boolean isBusy() { return isTalking(); }
    private boolean isTalking() { return tickCount < still; }
    public boolean isNewTo(Player p) { return !served.contains(p.getUUID()); }
    /** Enough for today. */
    public void refuse(Player p) { served.add(p.getUUID()); }
    public ServerLevel serverLevel() { return (ServerLevel) level(); }
    /** Stops for a talk. */
    void listen(ServerPlayer p) {
        still = tickCount + 200;
        getNavigation().stop();
        getLookControl().setLookAt(p);
    }

    /** Caravans are led by Caravans, everybody else walks by themselves. */
    private final class Walk extends Goal {
        private int stuck, wait;
        Walk() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() { return !kind().isCaravan() && !kind().stays() && resting() == Rest.NONE && !isTalking() && mark == null && getTarget() == null; }
        @Override
        public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            if (--wait > 0) return;
            wait = 10;
            Vec3 to;
            if (way != null) {
                if (distanceToSqr(way.at(point)) < 36) point += step * 2;
                if (point < 4 || point > way.size() - 5) step = -step; // turned back at the gate
                point = Mth.clamp(point, 3, way.size() - 4);
                to = way.at(point).add(-Math.signum(way.at(point + 1).z - way.at(point).z) * step, 0, Math.signum(way.at(point + 1).x - way.at(point).x) * step); // keeps to one side
            } else to = position().add(course.scale(12));
            BlockPos at = BlockPos.containing(to.x, way == null ? getY() : to.y, to.z);
            if (!level().isLoaded(at)) return;
            if (way == null) at = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (!getNavigation().isDone()) return;
            boolean goes = level().getFluidState(at.below()).isEmpty() && getNavigation().moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 0.72);
            if (goes) {
                stuck = 0;
                return;
            }
            if (way != null) point += step * 2;
            else course = course.yRot((random.nextBoolean() ? 1 : -1) * (0.6F + random.nextFloat()));
            if (++stuck > 30) point = way == null ? 0 : Mth.clamp(point, 3, way.size() - 4);
        }
    }

    /** Sits down beside a fire for the night. */
    public void camp() {
        getNavigation().stop();
        rest(Rest.CAMP, null);
        hold(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
    }

    /** Where the fire burns. */
    public Vec3 fire() {
        double a = Math.toRadians(yBodyRot);
        return position().add(-Math.sin(a) * 1.5, 0, Math.cos(a) * 1.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && resting() == Rest.CAMP) {
            Vec3 f = fire();
            if (random.nextInt(9) == 0) level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, f.x, f.y + 0.6, f.z, 0, 0.05, 0);
            if (random.nextInt(5) == 0) level().addParticle(Qi.of(Qi.Look.MOTE, 0xFF9A40, 0.5F, 26), f.x + random.nextGaussian() * 0.15, f.y + 0.5, f.z + random.nextGaussian() * 0.15, 0, 0.035, 0);
            if (random.nextInt(24) == 0) level().playLocalSound(f.x, f.y, f.z, SoundEvents.CAMPFIRE_CRACKLE, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5F, 0.8F + random.nextFloat() * 0.4F, false);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (resting() == Rest.CAMP) setYRot(yBodyRot);
        if (tickCount % 20 != 7) return;
        if (!kind().isCaravan()) {
            Player near = level.getNearestPlayer(this, 116);
            if (near == null || tickCount > 14000 && level.getNearestPlayer(this, 40) == null) {
                discard();
                return;
            }
            if (resting() == Rest.CAMP && Hours.time(level) > 23600 | Hours.time(level) < 11000 && !isTalking()) rest(Rest.NONE, null);
            if (resting() == Rest.NONE && onGround() && getTarget() == null && !isTalking() && tickCount > 200 && !kind().stays() && Hours.time(level) > 14200 && Hours.time(level) < 21000 && getId() % 3 != 0) camp();
            Travellers.watch(this);
        }
        boolean lamp = Hours.isDark(level) && resting() == Rest.NONE && kind() != Kind.LEADER;
        if (lamp == getOffhandItem().isEmpty()) hold(EquipmentSlot.OFFHAND, lamp ? new ItemStack(DecoBlocks.ALL.get("paper_lantern").get()) : ItemStack.EMPTY);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTarget() != null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            listen(p);
            Travellers.talk(p, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive() && source.getEntity() instanceof ServerPlayer p && !p.isCreative() && !kind().isCaravan()) p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount(), () -> { if (isAlive() && !isRemoved()) Travellers.fight(p, this, true); }));
        return hurt;
    }

    @Override
    protected boolean dodges() { return true; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
