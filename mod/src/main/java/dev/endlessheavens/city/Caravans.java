package dev.endlessheavens.city;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.road.Roads;
import dev.endlessheavens.road.Traveller;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Shop;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.story.Task;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Goods on the way from one town to the next. Far from everybody a caravan is only a place on a road that moves. Where a player can see it, there are people,
 * mules and, sometimes, bandits. What becomes of it shows in the shops at its end.
 */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Caravans extends SavedData {
    /** Blocks between a player and a caravan that is really there, and one that is not any more. */
    private static final int SEEN = 72, GONE = 104;
    /** Ticks for one step along the road. */
    private static final int PACE = 24;
    private static final int LASTS = 48000, WAIT = 6000, GATE = 9;
    /** For escorts: how far from the caravan is still with it. */
    private static final int WITH = 40;

    public static final class Trip {
        final int id;
        final BlockPos from, to;
        final Spot start, end;
        /** Point of the road, counted from its first end. */
        double at;
        /** Points before the end where somebody waits for it, or -1. */
        int ambush;
        /** Whoever has been hired, and until when the caravan waits for them. */
        @Nullable UUID escort;
        long waits;

        // Not saved
        @Nullable Roads.Way way;
        @Nullable UUID leader;
        List<UUID> others = List.of(), foes = List.of();
        boolean fighting;
        int lost;

        Trip(int id, BlockPos from, BlockPos to, Spot start, Spot end) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.start = start;
            this.end = end;
        }

        /** Points left to go. */
        public double left() { return way == null ? 999 : forward() ? way.size() - 1 - GATE - at : at - GATE; }
        boolean forward() { return way.a.centre().equals(from); }
        public Vec3 place() { return way == null ? Vec3.atCenterOf(from) : way.at(at); }
        public boolean isFighting() { return fighting; }
        public boolean isThere() { return leader != null; }
        public Spot end() { return end; }
        public int id() { return id; }
        /** For tests and pictures: there are only so many points left, and bandits wait or not. */
        public void skip(double left, boolean bandits) {
            at = way == null ? at : forward() ? way.size() - 1 - GATE - left : GATE + left;
            ambush = bandits ? (int) left - 2 : -1;
        }
        public void hire(ServerPlayer p) { escort = p.getUUID(); }
    }

    /** What a town has more or less of than usual, and until when. */
    private record Supply(boolean plenty, long until) {}

    private final List<Trip> trips = new ArrayList<>();
    private final Map<String, Supply> supplies = new HashMap<>();
    private int next;

    public static Caravans of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Caravans::new, Caravans::load), "endlessheavens_caravans"); }
    @Nullable
    public static Trip trip(MinecraftServer server, int id) { return of(server).trips.stream().filter(t -> t.id == id).findFirst().orElse(null); }
    public static List<Trip> all(MinecraftServer server) { return of(server).trips; }
    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }

    // --- What it means for a town ---

    /** Percent on top of every price here: less after a caravan has come, more after one was lost. */
    public static int prices(MinecraftServer server, Spot town) {
        Supply s = of(server).supplies.get(CityLife.key(town));
        return s == null || s.until < server.overworld().getGameTime() ? 0 : s.plenty ? -10 : 20;
    }
    public static boolean isStocked(MinecraftServer server, Spot town) { return prices(server, town) < 0; }

    public static void supply(MinecraftServer server, Spot town, boolean plenty) {
        Caravans c = of(server);
        long now = server.overworld().getGameTime();
        c.supplies.values().removeIf(s -> s.until < now);
        c.supplies.put(CityLife.key(town), new Supply(plenty, now + LASTS));
        c.setDirty();
    }

    // --- Setting out ---

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 10 != 3) return;
        ServerLevel level = server.overworld();
        Caravans c = of(server);
        for (Trip t : List.copyOf(c.trips)) c.move(level, t);
        double often = Config.CARAVANS.get();
        if (server.getTickCount() % 600 != 3 || often <= 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) {
            List<Roads.Way> ways = Roads.near(level, p.blockPosition(), 260).stream().filter(w -> w.whole && w.size() > 40).toList();
            if (ways.isEmpty() || level.random.nextDouble() * 3 > often) continue;
            if (c.trips.stream().filter(t -> t.place().distanceToSqr(p.position()) < 700 * 700).count() >= 1 + Math.round(often)) continue;
            Roads.Way w = ways.get(level.random.nextInt(ways.size()));
            if (c.trips.stream().anyMatch(t -> t.way == w)) continue;
            c.send(level, w, level.random.nextBoolean());
        }
    }

    /** A new caravan at one end of a road. */
    public Trip send(ServerLevel level, Roads.Way w, boolean forward) {
        Roads.Place a = forward ? w.a : w.b, b = forward ? w.b : w.a;
        Trip t = new Trip(++next, a.centre(), b.centre(), a.spot(level), b.spot(level));
        t.way = w;
        t.at = forward ? GATE : w.size() - 1 - GATE;
        t.ambush = level.random.nextInt(100) < 40 ? (int) (w.size() * (0.35 + 0.35 * level.random.nextDouble())) : -1;
        trips.add(t);
        setDirty();
        return t;
    }

    // --- On the way ---

    private void move(ServerLevel level, Trip t) {
        if (t.way == null) { // the world was closed in between
            t.way = Roads.near(level, t.from, 300).stream().filter(w -> w.a.centre().equals(t.from) && w.b.centre().equals(t.to) || w.b.centre().equals(t.from) && w.a.centre().equals(t.to)).findFirst().orElse(null);
            if (t.way == null && ++t.lost > 1200) finish(level, t, true); // there is no such road any more
            return;
        }
        ServerPlayer guard = t.escort == null ? null : level.getServer().getPlayerList().getPlayer(t.escort);
        if (t.waits > 0) {
            if (guard != null && guard.level() == level && guard.position().distanceToSqr(t.place()) < 24 * 24) {
                t.waits = 0;
                say(guard, ChatFormatting.GOLD, "caravan_go", t.end.displayName());
            } else if (level.getGameTime() > t.waits) {
                t.waits = 0;
                t.escort = null; // they go without
            }
        }
        Player near = level.getNearestPlayer(t.place().x, t.place().y, t.place().z, t.isThere() ? GONE : SEEN, false);
        if (t.isThere()) {
            if (near == null) vanish(level, t);
            else walk(level, t);
            return;
        }
        if (near != null && level.isPositionEntityTicking(BlockPos.containing(t.place()))) {
            appear(level, t);
            return;
        }
        if (t.waits > 0) return;
        t.at += (t.forward() ? 1 : -1) * 10.0 / PACE;
        if (level.getServer().getTickCount() % 200 == 3) setDirty();
        if (t.ambush >= 0 && t.left() < t.ambush) {
            t.ambush = -1;
            if (level.random.nextInt(100) < 45) {
                finish(level, t, true);
                return;
            }
            News.add(level.getServer(), "caravan_fought", t.start.displayName(), t.end.displayName());
        }
        if (t.left() <= 0) finish(level, t, false);
    }

    private static BlockPos ground(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at).above();
        // On the road, not on the roof of a tree above it
        for (int i = 0; i < 6; i++) if (level.getBlockState(pos.above(1 - i)).getCollisionShape(level, pos.above(1 - i)).isEmpty() && !level.getBlockState(pos.above(-i)).getCollisionShape(level, pos.above(-i)).isEmpty()) return pos.above(1 - i);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private void appear(ServerLevel level, Trip t) {
        int back = t.forward() ? -1 : 1;
        List<UUID> all = new ArrayList<>();
        Traveller leader = person(level, t, Traveller.Kind.LEADER, "family_merchant", 0);
        for (int i = 0; i < 2; i++) all.add(person(level, t, Traveller.Kind.GUARD, i == 0 ? "house_guard" : "city_guard", back * (i == 0 ? 0.7 : 3.4)).getUUID());
        for (int i = 0; i < 2; i++) {
            Mule mule = new PackMule(level);
            BlockPos pos = ground(level, t.way.at(t.at + back * (1.3 + i * 0.9)));
            mule.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, leader.getYRot(), 0);
            mule.setTamed(true);
            mule.getSlot(499).set(new ItemStack(Items.CHEST)); // the bags on its back
            mule.goalSelector.removeAllGoals(g -> true);
            mule.addTag(StoryLogic.TAG);
            mule.setPersistenceRequired();
            level.addFreshEntity(mule);
            mule.setLeashedTo(leader, true);
            all.add(mule.getUUID());
        }
        t.leader = leader.getUUID();
        t.others = all;
    }

    /** Its rope belongs to the caravan. When the mule falls behind, the rope is let go and picked up again, and nothing lies on the road. */
    public static final class PackMule extends Mule {
        public PackMule(ServerLevel level) { super(EntityType.MULE, level); }
        @Override
        public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(ItemStack stack, float up) { return stack.is(Items.LEAD) ? null : super.spawnAtLocation(stack, up); }
    }

    private static Traveller person(ServerLevel level, Trip t, Traveller.Kind kind, String look, double behind) {
        Traveller e = EndlessHeavens.TRAVELLER.get().create(level);
        BlockPos pos = ground(level, t.way.at(t.at + behind));
        e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        Realm here = Realm.inTheWild(level, pos);
        e.setRealm(kind == Traveller.Kind.GUARD ? here : Realm.BODY_TEMPERING);
        e.set(kind, Traveller.Temper.FRIENDLY, look, null);
        e.number = t.id;
        if (kind == Traveller.Kind.GUARD) e.hold(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_JIAN.get()));
        level.addFreshEntity(e);
        return e;
    }

    private static void vanish(ServerLevel level, Trip t) {
        if (t.leader != null && level.getEntity(t.leader) instanceof Traveller l) {
            Qi.vanish(level, l, 8);
            l.discard();
        }
        for (UUID id : t.others) if (level.getEntity(id) instanceof Mob m) {
            if (m instanceof Mule mule) mule.dropLeash(true, false);
            m.discard();
        }
        for (UUID id : t.foes) if (level.getEntity(id) instanceof Mob m) m.discard();
        t.leader = null;
        t.others = t.foes = List.of();
        if (t.fighting && t.ambush < 0) t.ambush = (int) t.left() + 1; // whoever runs away does not know how it ended
        t.fighting = false;
    }

    private void walk(ServerLevel level, Trip t) {
        if (!(level.getEntity(t.leader) instanceof Traveller leader) || !leader.isAlive()) {
            finish(level, t, true);
            return;
        }
        if (t.fighting) {
            fight(level, t, leader);
            return;
        }
        int step = t.forward() ? 1 : -1;
        Vec3 goal = t.way.at(t.at + step * 2.5);
        if (t.waits == 0 && !leader.isBusy()) {
            if (leader.position().multiply(1, 0, 1).distanceToSqr(goal.multiply(1, 0, 1)) < 12) {
                t.at += step;
                t.lost = 0;
            } else if (++t.lost > 60) { // a step that nobody can take
                t.lost = 0;
                t.at += step * 2;
                BlockPos over = ground(level, t.way.at(t.at));
                leader.teleportTo(over.getX() + 0.5, over.getY(), over.getZ() + 0.5);
            }
            if (leader.getNavigation().isDone() || level.getServer().getTickCount() % 40 == 3) leader.getNavigation().moveTo(goal.x, goal.y + 1, goal.z, 0.62);
        } else leader.getNavigation().stop();
        int n = 0;
        for (UUID id : t.others) {
            if (!(level.getEntity(id) instanceof Mob m)) continue;
            n++;
            double far = m.distanceToSqr(leader);
            if (far > 20 * 20) m.teleportTo(leader.getX(), leader.getY(), leader.getZ());
            else if (far > (m instanceof Mule ? 14 + n * 8 : 12)) {
                Vec3 to = t.way.at(t.at - step * (n * 0.8 + 0.5));
                if (n <= 2) to = to.add((n == 1 ? 1.6 : -1.6), 0, n == 1 ? 1.6 : -1.6);
                m.getNavigation().moveTo(to.x, to.y + 1, to.z, m instanceof Mule ? 1.15 : 0.8);
            }
            if (m instanceof Mule mule && !mule.isLeashed() && far < 7 * 7) mule.setLeashedTo(leader, true);
        }
        if (level.getServer().getTickCount() % 80 == 3) level.playSound(null, leader.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.NEUTRAL, 0.5F, 1.6F);
        if (t.ambush >= 0 && t.left() < t.ambush) attack(level, t, leader);
        else if (t.left() <= 0) finish(level, t, false);
    }

    // --- Bandits ---

    private void attack(ServerLevel level, Trip t, Traveller leader) {
        t.ambush = -1;
        t.fighting = true;
        t.lost = 0;
        ServerPlayer p = level.getNearestPlayer(leader, 48) instanceof ServerPlayer q && !q.isSpectator() ? q : null;
        Realm realm = Realm.byIndex(Math.max(0, (p == null ? leader.getRealm() : Realm.of(p)).ordinal() - 1));
        List<UUID> foes = new ArrayList<>();
        for (int i = 0, n = 2 + level.random.nextInt(2) + (t.escort != null ? 1 : 0); i < n; i++) {
            Mob foe = StoryLogic.foe(level, Task.Kind.BANDITS, i == 0 && p != null ? Realm.of(p) : realm, SectLogic.openSpot(level, leader.blockPosition(), 11, level.random));
            foes.add(foe.getUUID());
        }
        t.foes = foes;
        level.playSound(null, leader.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 24, 1.3F);
        for (ServerPlayer q : level.players()) if (q.distanceToSqr(leader) < 64 * 64) say(q, ChatFormatting.RED, "caravan_attack");
        fight(level, t, leader);
    }

    private void fight(ServerLevel level, Trip t, Traveller leader) {
        List<LivingEntity> foes = new ArrayList<>();
        for (UUID id : t.foes) if (level.getEntity(id) instanceof LivingEntity e && e.isAlive()) foes.add(e);
        leader.getNavigation().stop();
        if (foes.isEmpty() || ++t.lost > 300) {
            for (LivingEntity e : foes) e.discard();
            t.fighting = false;
            t.lost = 0;
            t.foes = List.of();
            News.add(level.getServer(), "caravan_fought", t.start.displayName(), t.end.displayName());
            for (UUID id : t.others) if (level.getEntity(id) instanceof Mob m) m.setTarget(null);
            return;
        }
        int n = 0;
        List<LivingEntity> ours = new ArrayList<>();
        for (UUID id : t.others) if (level.getEntity(id) instanceof Traveller g && g.isAlive()) {
            if (g.getTarget() == null || !g.getTarget().isAlive()) g.setTarget(foes.get(n % foes.size()));
            ours.add(g);
            n++;
        }
        if (ours.isEmpty()) ours.add(leader);
        n = 0;
        for (LivingEntity e : foes) if (e instanceof Mob m && (m.getTarget() == null || !m.getTarget().isAlive())) m.setTarget(ours.get(n++ % ours.size()));
    }

    // --- The end of the road ---

    private void finish(ServerLevel level, Trip t, boolean lost) {
        MinecraftServer server = level.getServer();
        trips.remove(t);
        setDirty();
        vanish(level, t);
        if (t.way == null) return;
        supply(server, t.end, !lost);
        News.add(server, lost ? "caravan_lost" : "caravan_arrived", t.start.displayName(), t.end.displayName());
        ServerPlayer p = t.escort == null ? null : server.getPlayerList().getPlayer(t.escort);
        if (p != null) Jobs.escorted(p, t, !lost && p.level() == level && p.position().distanceToSqr(t.place()) < WITH * WITH);
    }

    // --- Going along ---

    /** Whether somebody can be hired in this town today, and for which road. */
    @Nullable
    static Roads.Way road(ServerPlayer p, Spot town) {
        if (Config.CARAVANS.get() <= 0 || p.level() != p.server.overworld()) return null;
        List<Roads.Way> ways = Roads.near(p.serverLevel(), town.centre(), 260).stream().filter(w -> w.whole && w.size() > 40 && (isAt(w.a, town) || isAt(w.b, town))).toList();
        return ways.isEmpty() ? null : ways.get(Math.floorMod((int) CityLogic.day(p) + CityLife.key(town).hashCode(), ways.size()));
    }
    private static boolean isAt(Roads.Place place, Spot town) { return Math.abs(place.centre().getX() - town.centre().getX()) < 24 && Math.abs(place.centre().getZ() - town.centre().getZ()) < 24; }
    static Spot other(ServerPlayer p, Roads.Way w, Spot town) { return (isAt(w.a, town) ? w.b : w.a).spot(p.serverLevel()); }

    /** The caravan waits in front of the gate. */
    static Trip hire(ServerPlayer p, Roads.Way w, Spot town) {
        Trip t = of(p.server).send(p.serverLevel(), w, isAt(w.a, town));
        t.escort = p.getUUID();
        t.waits = p.serverLevel().getGameTime() + WAIT;
        t.ambush = (int) (w.size() * (0.35 + 0.3 * p.getRandom().nextDouble())); // nobody pays for a quiet walk
        return t;
    }

    public static Page talk(ServerPlayer p, Traveller e) {
        CultivationLogic.get(p).discover("caravan");
        Trip t = trip(p.server, e.number);
        if (t == null) return Page.of("caravan.lost").leave();
        if (e.kind() == Traveller.Kind.GUARD) return Page.of("caravan.guard." + Math.floorMod(e.getId(), 3)).leave();
        Page page = Page.of(t.waits > 0 ? "caravan.waits" : "caravan.leader", t.start.displayName(), t.end.displayName());
        page.option("option.look_at_goods", q -> {
            Shop.open(q, new Shop.Counter(e, e.getDisplayName(), Component.translatable("dialogue.endlessheavens.caravan.shop"), Shop.Currency.STONES, x -> goods(t), null, null));
            return null;
        });
        if (t.escort == null && t.left() > 40 && Jobs.canTake(p)) page.option("option.go_along", q -> {
            if (t.escort != null || !trips(q).contains(t)) return null;
            t.escort = q.getUUID();
            Jobs.join(q, t);
            return Page.of("caravan.joined", t.end.displayName()).leave();
        });
        return page.leave();
    }
    private static List<Trip> trips(ServerPlayer p) { return of(p.server).trips; }

    /** Straight from the mule, before the shops add their share. */
    private static List<Shop.Ware> goods(Trip t) {
        RandomSource r = RandomSource.create(t.id * 7919L + t.from.asLong());
        List<Shop.Ware> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            var o = Trading.treasure(r, i == 2 ? 1 : 0, null);
            if (all.stream().noneMatch(w -> ItemStack.isSameItemSameComponents(w.item(), o.item()))) all.add(Shop.ware(o.item(), Math.max(1, Math.round(o.price() * 0.85F)), 1));
        }
        all.add(Shop.ware(new ItemStack(Items.BREAD, 6), 1, 8));
        return all;
    }

    // --- Saving ---

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Trip t : trips) {
            CompoundTag one = new CompoundTag();
            one.putInt("id", t.id);
            one.putLong("from", t.from.asLong());
            one.putLong("to", t.to.asLong());
            one.put("start", t.start.save());
            one.put("end", t.end.save());
            one.putDouble("at", t.at);
            one.putInt("ambush", t.ambush);
            one.putLong("waits", t.waits);
            if (t.escort != null) one.putUUID("escort", t.escort);
            list.add(one);
        }
        tag.put("trips", list);
        CompoundTag stock = new CompoundTag();
        supplies.forEach((key, s) -> stock.putLong(key, s.plenty ? s.until : -s.until));
        tag.put("supplies", stock);
        tag.putInt("next", next);
        return tag;
    }

    private static Caravans load(CompoundTag tag, HolderLookup.Provider provider) {
        Caravans c = new Caravans();
        for (Tag x : tag.getList("trips", Tag.TAG_COMPOUND)) if (x instanceof CompoundTag one) {
            Trip t = new Trip(one.getInt("id"), BlockPos.of(one.getLong("from")), BlockPos.of(one.getLong("to")), Spot.load(one.getCompound("start")), Spot.load(one.getCompound("end")));
            t.at = one.getDouble("at");
            t.ambush = one.getInt("ambush");
            t.waits = one.getLong("waits");
            if (one.hasUUID("escort")) t.escort = one.getUUID("escort");
            c.trips.add(t);
        }
        CompoundTag stock = tag.getCompound("supplies");
        for (String key : stock.getAllKeys()) c.supplies.put(key, new Supply(stock.getLong(key) > 0, Math.abs(stock.getLong(key))));
        c.next = tag.getInt("next");
        return c;
    }
}
