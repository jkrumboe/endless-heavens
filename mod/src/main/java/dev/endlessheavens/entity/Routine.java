package dev.endlessheavens.entity;

import dev.endlessheavens.block.SeatBlock;
import dev.endlessheavens.block.WorkshopBlock;
import dev.endlessheavens.city.HouseEntity;
import dev.endlessheavens.city.Hours;
import dev.endlessheavens.sect.SectLogic;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The day of a citizen: work, a place to sit, the inn in the evening, and a bed at night. Beds are found with the list the game keeps of them, so this also
 * works in worlds that were made before. Whoever is far from all players does not walk, but is simply there.
 */
final class Routine extends Goal {
    private enum Doing { WORK, SIT, INN, HOME, SLEEP, WATCH }
    /** Paths that may be looked for in one tick, by all people of the world together. */
    private static final int PATHS = 3;
    private static final int SEEN = 72;
    private static int tick, paths;

    private final Citizen c;
    private final int late;
    @Nullable private Doing doing;
    private BlockPos goal = BlockPos.ZERO;
    private int next, until, walked, tries;
    private boolean there;
    private long feastDay = -1;
    private int feast;

    Routine(Citizen c) {
        this.c = c;
        late = Math.floorMod(c.getUUID().hashCode() / 7, 900);
        next = 40 + Math.floorMod(c.getUUID().hashCode(), 200);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private ServerLevel level() { return (ServerLevel) c.level(); }

    /** Everybody is a little earlier or later than the others. */
    private int time() { return Math.floorMod(Hours.time(c.level()) - late, Hours.DAY); }

    private int feast() {
        if (feastDay != level().getDayTime() / Hours.DAY) {
            feastDay = level().getDayTime() / Hours.DAY;
            feast = Hours.feast(level(), c.getRestrictCenter());
        }
        return feast;
    }

    /** Some like company in the evening. */
    private boolean goesOut() { return (c.getKind() == Citizen.Kind.CITIZEN || c.getKind() == Citizen.Kind.MONK) && Math.floorMod(c.getUUID().hashCode() / 31, 100) < 50; }

    /** What somebody like this does now, or null for walking about. */
    @Nullable
    private Doing plan() {
        int t = time();
        if (c.getKind() == Citizen.Kind.GUARD) return Hours.isDark(c.level()) && (c.getUUID().hashCode() & 1) == 0 ? Doing.WATCH : null;
        if (t < Hours.EVENING || t >= Hours.MORNING) return c.getKind() == Citizen.Kind.FAMILY ? null : (c.getUUID().hashCode() >> 3 & 1) == 0 && c.getKind() == Citizen.Kind.CITIZEN ? Doing.WORK : Doing.SIT;
        if (t >= Hours.LIGHTS_OUT + feast()) return Doing.SLEEP;
        return t < Hours.HOME + feast() && goesOut() ? Doing.INN : Doing.HOME;
    }

    private boolean isDaytime(Doing d) { return d == Doing.WORK || d == Doing.SIT; }

    @Override
    public boolean canUse() {
        if (c.tickCount < next || !c.followsRoutine()) return false;
        Doing d = plan();
        next = c.tickCount + (d != null && !isDaytime(d) ? 60 : 300) + c.getRandom().nextInt(200);
        if (d == null || isDaytime(d) && c.getRandom().nextInt(2) != 0) return false;
        BlockPos g = find(d);
        if (g == null) return false;
        doing = d;
        goal = g;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (doing == null || !c.followsRoutine()) return false;
        if (until > 0 && c.tickCount > until) return false;
        Doing now = plan();
        return now == doing || isDaytime(doing) && now != null && isDaytime(now);
    }

    @Override
    public boolean requiresUpdateEveryTick() { return false; }

    @Override
    public void start() {
        there = false;
        until = 0;
        walked = 0;
        tries = 0;
    }

    @Override
    public void stop() {
        if (there && (doing == Doing.HOME || doing == Doing.SLEEP)) Hours.windows(level(), goal, false);
        c.getNavigation().stop();
        c.rest(CultivatorMob.Rest.NONE, null);
        if (c.getKind() != Citizen.Kind.GUARD) c.hold(ItemStack.EMPTY);
        doing = null;
        there = false;
    }

    // --- Where to ---

    @Nullable
    private BlockPos find(Doing d) {
        return switch (d) {
            case WORK, SIT -> {
                BlockPos one = spot(d == Doing.SIT);
                yield one != null ? one : spot(d != Doing.SIT);
            }
            case INN -> {
                Merchant inn = level().getEntitiesOfClass(Merchant.class, new AABB(c.getRestrictCenter()).inflate(64, 20, 64), Merchant::keepsInn).stream().min(Comparator.comparingDouble(c::distanceToSqr)).orElse(null);
                BlockPos seat = inn == null ? null : seat(inn.getRestrictCenter(), 8, 2);
                yield seat != null ? seat : bed();
            }
            case HOME, SLEEP -> bed();
            case WATCH -> {
                BlockPos post = SectLogic.openSpot(level(), c.getRestrictCenter(), 12 + c.getRandom().nextInt(26), c.getRandom());
                yield level().isLoaded(post) && level().canSeeSky(post) ? post : null;
            }
        };
    }

    /** One's own bed. It stays the same for as long as it stands. */
    @Nullable
    private BlockPos bed() {
        BlockPos mine = c.bed();
        var beds = level().getPoiManager();
        if (mine != null && level().isLoaded(mine)) {
            if (level().getBlockState(mine).getBlock() instanceof BedBlock) return mine;
            c.setBed(null);
            mine = null;
        }
        if (mine != null) return null;
        for (int far : new int[] {16, 32, 56}) {
            var found = beds.take(t -> t.is(PoiTypes.HOME), (t, pos) -> level().isLoaded(pos) && isFree(pos), c.getRestrictCenter(), far);
            if (found.isEmpty()) continue;
            c.setBed(found.get().immutable());
            return c.bed();
        }
        next = c.tickCount + 600; // nothing here, so there is no hurry to ask again
        // Large families share a house: a mat on the floor beside somebody else's bed
        List<BlockPos> all = beds.findAll(t -> t.is(PoiTypes.HOME), pos -> level().isLoaded(pos) && HouseEntity.ownedAt(level(), pos) == null, c.getRestrictCenter(), 56, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).toList();
        return all.isEmpty() ? null : all.get(Math.floorMod(c.getUUID().hashCode() / 13, all.size())).immutable();
    }

    /** Not in a house that belongs to a player, and not where one of them wakes up. */
    private boolean isFree(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.OCCUPIED) || HouseEntity.ownedAt(level(), pos) != null) return false;
        for (ServerPlayer p : level().players()) if (p.getRespawnPosition() != null && p.getRespawnPosition().closerThan(pos, 3)) return false;
        return true;
    }

    /** Something to do close by: a bench, a workshop, a field. */
    @Nullable
    private BlockPos spot(boolean sit) {
        BlockPos here = c.blockPosition();
        if (sit) return seat(here, 13, 2);
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(here.offset(-9, -1, -9), here.offset(9, 1, 9))) {
            BlockState s = level().getBlockState(p);
            if ((s.getBlock() instanceof WorkshopBlock || s.getBlock() instanceof FarmBlock || isCounter(s)) && inReach(p)) all.add(p.immutable());
        }
        return all.isEmpty() ? null : all.get(c.getRandom().nextInt(all.size()));
    }

    private boolean inReach(BlockPos p) { return p.closerThan(c.getRestrictCenter(), 30) && HouseEntity.ownedAt(level(), p) == null; }
    static boolean isCounter(BlockState s) { return s.is(dev.endlessheavens.block.DecoBlocks.ALL.get("shop_counter").get()); }

    @Nullable
    private BlockPos seat(BlockPos around, int r, int up) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -up, -r), around.offset(r, up, r)))
            if (level().getBlockState(p).getBlock() instanceof SeatBlock s && s.isPlain() && !SeatBlock.isTaken(level(), p) && HouseEntity.ownedAt(level(), p) == null) all.add(p.immutable());
        return all.isEmpty() ? null : all.get(c.getRandom().nextInt(all.size()));
    }

    // --- On the way ---

    @Override
    public void tick() {
        if (doing == null) return;
        if (there) {
            act();
            return;
        }
        walked += 2;
        double far = c.distanceToSqr(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5);
        if (far < (doing == Doing.WATCH ? 6 : 3.4)) {
            arrive();
            return;
        }
        if (walked % 20 != 0 && walked != 2) return;
        if (level().getNearestPlayer(c, SEEN) == null) { // nobody is there who could watch
            if (level().isLoaded(goal)) arrive();
            return;
        }
        if (!c.getNavigation().isDone()) return;
        if (tick != level().getServer().getTickCount()) {
            tick = level().getServer().getTickCount();
            paths = 0;
        }
        if (paths++ >= PATHS) return;
        if (++tries > 9) { // a ladder, or a wall
            if (doing == Doing.WATCH || tries > 40) {
                doing = null;
                return;
            }
            if (!isSeen()) arrive();
            return;
        }
        c.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, doing == Doing.WATCH ? 0.5 : 0.62);
    }

    /** Whether a player looks this way. */
    private boolean isSeen() {
        for (Player p : level().players()) {
            if (p.isSpectator() || p.distanceToSqr(c) > SEEN * SEEN) continue;
            if (p.distanceToSqr(c) < 25 || p.getLookAngle().dot(c.getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.3 && p.hasLineOfSight(c)) return true;
        }
        return false;
    }

    // --- There ---

    private void arrive() {
        there = true;
        c.getNavigation().stop();
        BlockState state = level().getBlockState(goal);
        if (isDaytime(doing)) doing = state.getBlock() instanceof SeatBlock ? Doing.SIT : Doing.WORK;
        switch (doing) {
            case WATCH -> until = c.tickCount + 40 + c.getRandom().nextInt(60);
            case SIT -> {
                until = c.tickCount + 500 + c.getRandom().nextInt(900);
                sit(state);
            }
            case INN -> {
                if (state.getBlock() instanceof SeatBlock) {
                    sit(state);
                    c.hold(new ItemStack(Items.BOWL));
                } else home();
            }
            case WORK -> {
                until = c.tickCount + 300 + c.getRandom().nextInt(500);
                c.hold(new ItemStack(state.getBlock() instanceof FarmBlock ? Items.IRON_HOE : state.getBlock() instanceof WorkshopBlock ? Items.IRON_INGOT : Items.PAPER));
            }
            case HOME -> home();
            case SLEEP -> {
                if (state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED) && goal.equals(c.bed())) c.startSleeping(goal);
                else {
                    home();
                    Hours.windows(level(), goal, false);
                    c.rest(CultivatorMob.Rest.DOZE, null);
                }
            }
            case null -> { }
        }
    }

    private void home() {
        if (c.distanceToSqr(goal.getCenter()) > 20) {
            BlockPos beside = SectLogic.openSpot(level(), goal, 1, c.getRandom());
            c.moveTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
        }
        Hours.windows(level(), goal, true);
    }

    private void sit(BlockState state) {
        if (!(state.getBlock() instanceof SeatBlock s) || SeatBlock.isTaken(level(), goal)) {
            until = c.tickCount;
            return;
        }
        c.moveTo(goal.getX() + 0.5, goal.getY() + s.height() - 0.6, goal.getZ() + 0.5, state.getValue(HorizontalDirectionalBlock.FACING).toYRot(), 0);
        c.yBodyRot = c.yHeadRot = c.getYRot();
        c.rest(CultivatorMob.Rest.SIT, goal);
    }

    private void act() {
        var random = c.getRandom();
        switch (doing) {
            case WORK -> {
                c.getLookControl().setLookAt(goal.getX() + 0.5, goal.getY() + 0.6, goal.getZ() + 0.5);
                if (random.nextInt(14) != 0) return;
                c.swing(InteractionHand.MAIN_HAND);
                BlockState state = level().getBlockState(goal);
                SoundEvent sound = state.getBlock() instanceof FarmBlock ? SoundEvents.HOE_TILL : state.getBlock() instanceof WorkshopBlock ? SoundEvents.CHAIN_HIT : SoundEvents.BOOK_PAGE_TURN;
                c.playSound(sound, 0.35F, 0.9F + random.nextFloat() * 0.3F);
            }
            case INN, SIT -> {
                if (c.resting() == CultivatorMob.Rest.NONE) return;
                if (random.nextInt(60) == 0) {
                    var others = level().getEntitiesOfClass(Citizen.class, c.getBoundingBox().inflate(4, 1, 4), o -> o != c);
                    if (!others.isEmpty()) c.getLookControl().setLookAt(others.get(random.nextInt(others.size())));
                }
                if (doing == Doing.INN && random.nextInt(110) == 0) {
                    c.swing(InteractionHand.MAIN_HAND);
                    c.playSound(SoundEvents.GENERIC_DRINK, 0.25F, 1);
                }
            }
            case SLEEP -> {
                if (!c.isSleeping() && c.resting() != CultivatorMob.Rest.DOZE) until = c.tickCount;
                else if (random.nextInt(300) == 0) c.playSound(SoundEvents.FOX_SLEEP, 0.2F, 0.6F);
            }
            case HOME -> {
                if (random.nextInt(100) == 0) c.getLookControl().setLookAt(c.getX() + random.nextGaussian() * 4, c.getEyeY(), c.getZ() + random.nextGaussian() * 4);
            }
            case WATCH -> {
                if (random.nextInt(25) == 0) c.getLookControl().setLookAt(c.getX() + random.nextGaussian() * 8, c.getEyeY(), c.getZ() + random.nextGaussian() * 8);
            }
            case null -> { }
        }
    }
}
