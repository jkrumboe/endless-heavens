package dev.endlessheavens.map;

import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.array.Portals;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.open.HeavenMap;
import dev.endlessheavens.open.OpenHeaven;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.star.StarMap;
import dev.endlessheavens.star.StarSea;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.Site;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** The map of all worlds. The same picture serves an array, the wheel of a ship and somebody who only wants to look. The server remembers what each place on it does. */
public final class WorldMap {
    /** The order of Settlement.EARTH, SKY, STARS and HEAVEN. */
    public static final List<ResourceKey<Level>> WORLDS = List.of(Level.OVERWORLD, SpiritWorld.KEY, StarSea.KEY, OpenHeaven.KEY);
    public static final int VIEW = 0, ARRAY = 1, HELM = 2, MODES = 3;
    /** Added to the mode. MASTER: may open and close this array for others. TALISMAN: may step through space. */
    public static final int MASTER = 16, OPEN = 32, TALISMAN = 64;
    /** Of a place. NEWS: heard of, but never been there. */
    public static final int SEEN = 1, BROKEN = 2, HERE = 4, NEWS = 8, FAR = 16, GOAL = 32;
    /** How many squares of stars are drawn around the player. */
    private static final int STARS = 3;

    /** go: null if there is no way. label: a key for Settlement.named. */
    private record Line(MapNet.Entry shown, @Nullable BlockPos pos, String label, @Nullable Atlas.Spot spot, @Nullable Consumer<ServerPlayer> go) {}

    /** A map that is being drawn. */
    public static final class Sheet {
        private final ServerPlayer p;
        private final List<Line> lines = new ArrayList<>();
        private final ResourceKey<Level> world;
        private final net.minecraft.world.phys.Vec3 at;
        private int mode;
        @Nullable private Consumer<ServerPlayer> lock;
        private Sheet(ServerPlayer p, int mode) {
            this.p = p;
            this.world = p.level().dimension();
            this.at = p.position();
            this.mode = mode;
        }

        /** Arrays and helms only listen to somebody who still stands in front of them. */
        boolean isHere() { return mode % 16 == VIEW || p.level().dimension() == world && p.position().closerThan(at, 10); }

        void add(ResourceKey<Level> world, BlockPos at, String kind, Component name, Component note, int price, int flags, @Nullable Atlas.Spot spot, int radius, int color, String label, @Nullable Consumer<ServerPlayer> go) {
            int w = WORLDS.indexOf(world);
            if (w < 0) return;
            lines.add(new Line(new MapNet.Entry(w, at.getX(), at.getZ(), kind, name, note, go == null ? -1 : price, flags, spot == null ? "" : spot.site(), spot == null ? 0 : spot.turned(), radius, color), at, label, spot, go));
        }
    }

    private static final Map<ServerPlayer, Sheet> OPEN_NOW = new WeakHashMap<>();

    private WorldMap() {}

    private static Component text(String key, Object... args) { return Component.translatable("map.endlessheavens." + key, args); }

    public static boolean knows(ServerPlayer p, ResourceKey<Level> world) {
        Cultivation c = CultivationLogic.get(p);
        return world == Level.OVERWORLD || world.equals(p.level().dimension()) || p.isCreative()
                || c.hasDiscovered(world.equals(SpiritWorld.KEY) ? SpiritWorld.ARRIVED : world.equals(StarSea.KEY) ? StarSea.ARRIVED : OpenHeaven.ARRIVED);
    }

    private static void show(Sheet s, Component title, Component line) {
        ServerPlayer p = s.p;
        OPEN_NOW.put(p, s);
        int known = 0;
        for (int i = 0; i < WORLDS.size(); i++) if (knows(p, WORLDS.get(i))) known |= 1 << i;
        Network.send(p, new MapNet.MapPayload(s.mode, title, line, WORLDS.indexOf(p.level().dimension()), known, Purse.count(p), s.lines.stream().map(Line::shown).toList()));
    }

    /** Everything that is on the map whatever it is for. ways: what an array, a ship or a talisman makes of a settlement; null for no way. */
    private record Way(int price, Component note, int flags, @Nullable Consumer<ServerPlayer> go) {}

    private static void places(Sheet s, List<Portals.Place> heard, Function<Object, Way> ways) {
        ServerPlayer p = s.p;
        Atlas atlas = Atlas.get(p.server);
        Atlas.Spot here = Atlas.here(p);
        List<Portals.Place> left = new ArrayList<>(heard);
        for (Atlas.Spot q : atlas.all()) {
            Portals.Place place = q.array() == null ? null : heard.stream().filter(o -> o.dimension().equals(q.dimension()) && o.pos().equals(q.array())).findFirst().orElse(null);
            if (place != null) left.remove(place);
            boolean seen = atlas.hasSeen(p, q);
            if (place == null && !seen || !knows(p, q.dimension())) continue;
            Way way = ways.apply(place != null && s.mode % 16 == ARRAY ? place : q);
            ServerLevel there = p.server.getLevel(q.dimension());
            int flags = (seen ? SEEN : NEWS) | (q.equals(here) ? HERE : 0) | (q.array() != null && there != null && Portals.isBroken(there, q.array(), q.kind()) ? BROKEN : 0) | way.flags;
            s.add(q.dimension(), q.centre(), q.kind(), q.title(), way.note, way.price, flags, q, 0, 0, q.name(), way.go);
        }
        for (Portals.Place q : left) {
            if (!knows(p, q.dimension())) continue;
            Way way = ways.apply(q);
            Component name = Component.Serializer.fromJson(q.name(), p.registryAccess());
            s.add(q.dimension(), q.pos(), q.kind(), name == null ? Component.empty() : name, way.note, way.price, way.flags | (Portals.isBroken(p.server, q) ? BROKEN : 0), null, 0, 0, "map.endlessheavens.kind." + q.kind(), way.go);
        }
        OwnSect own = OwnSects.of(p);
        if (own != null) s.add(own.world, own.centre, "own", Component.literal(own.name), Component.empty(), 0, SEEN, null, 0, 0, "map.endlessheavens.kind.own", null);
        Waypoint w = CultivationLogic.get(p).standing.waypoint;
        if (w != null) for (ResourceKey<Level> world : WORLDS) if (world.location().toString().equals(w.world())) s.add(world, w.pos(), "goal", w.title(), Component.empty(), 0, SEEN | GOAL, null, 0, 0, w.name(), null);
    }

    /** The stars around the ship, or around the first harbour. */
    private static void stars(Sheet s, Function<StarMap.Star, Way> ways) {
        ServerPlayer p = s.p;
        ServerLevel sea = p.server.getLevel(StarSea.KEY);
        if (sea == null || !knows(p, StarSea.KEY) && s.mode != HELM) return;
        StarMap map = StarSea.map(sea);
        boolean there = StarSea.is(p.level());
        for (StarMap.Star q : map.around(there ? p.getX() : 0, there ? p.getZ() : 0, STARS)) {
            boolean seen = CultivationLogic.get(p).hasDiscovered(q.key());
            Way way = ways.apply(q);
            s.add(StarSea.KEY, new BlockPos(q.x(), q.y(), q.z()), "star", q.title(), Component.empty().append(q.kind().displayName()).append(way.note.getString().isEmpty() ? "" : " \u00b7 ").append(way.note), way.price,
                    (seen ? SEEN : NEWS) | way.flags | (there && q.distance(p.getX(), p.getZ()) < q.radius() + 60 ? HERE : 0), null, q.radius(), q.kind().color, "star.endlessheavens.name." + q.name(), way.go);
        }
    }

    private static void lands(Sheet s) {
        ServerPlayer p = s.p;
        ServerLevel heaven = p.server.getLevel(OpenHeaven.KEY);
        if (heaven == null || !knows(p, OpenHeaven.KEY)) return;
        boolean there = OpenHeaven.is(p.level());
        for (HeavenMap.Land l : OpenHeaven.map(heaven).around(there ? p.getX() : 0, there ? p.getZ() : 0, STARS))
            s.add(OpenHeaven.KEY, l.centre(), "land", l.kind().displayName(), Component.empty(), 0, SEEN | (there && l.distance(p.getX(), p.getZ()) < l.radius() ? HERE : 0), null, l.radius(), l.kind().color, "heaven.endlessheavens." + l.kind().id(), null);
    }

    private static final Way NOTHING = new Way(0, Component.empty(), 0, null);

    // --- What it is opened for ---

    /** Anybody may look at what they know. With a spatial talisman they can also go there. */
    public static void look(ServerPlayer p) {
        boolean talisman = SpatialTravel.hasTalisman(p);
        Sheet s = new Sheet(p, VIEW | (talisman ? TALISMAN : 0));
        lands(s);
        stars(s, q -> NOTHING);
        places(s, Portals.known(p, null), q -> {
            if (!talisman || !(q instanceof Atlas.Spot spot) || !spot.dimension().equals(p.level().dimension()) || !Atlas.get(p.server).hasSeen(p, spot)) return NOTHING;
            double far = Math.sqrt(spot.centre().atY(0).distSqr(p.blockPosition().atY(0)));
            if (far > SpatialTravel.REACH) return new Way(0, text("talisman_far", SpatialTravel.REACH), FAR, null);
            return new Way(SpatialTravel.price(far), text("talisman_qi", SpatialTravel.qi(far)), 0, r -> SpatialTravel.begin(r, spot, null));
        });
        show(s, text("title"), text(talisman ? "line.talisman" : "line"));
    }

    /** Somebody stands on an array that works. */
    public static void atArray(ServerPlayer p, ArrayEntity at) {
        boolean master = at.belongsTo(p);
        Portals.Rank rank = Portals.rankAt(p.serverLevel(), at);
        Sheet s = new Sheet(p, ARRAY | (master ? MASTER : 0) | (at.isOpen() ? OPEN : 0));
        if (master) s.lock = r -> {
            if (!at.isNear(r)) return;
            at.setOpen(!at.isOpen());
            atArray(r, at);
        };
        lands(s);
        stars(s, q -> NOTHING);
        places(s, Portals.choices(p, at), o -> {
            if (!(o instanceof Portals.Place q)) return NOTHING;
            if (Portals.isBroken(p.server, q)) return new Way(0, text("broken"), 0, null);
            if (!Portals.inReach(p, rank, q)) return new Way(0, text(q.dimension().equals(p.level().dimension()) ? "too_far" : "other_world"), FAR, null);
            int price = Portals.price(p, q);
            return new Way(price, Component.empty(), 0, r -> {
                if (at.isNear(r) && at.leaving == 0 && (r.isCreative() || Purse.take(r, price))) at.depart(r, q, r.isCreative() ? 0 : price);
            });
        });
        show(s, at.placeName(), text("line.array", rank.displayName(), rank.reach()));
    }

    /** At the wheel. sail: null if there is no way to that star. */
    public static void atHelm(ServerPlayer p, Component title, Component line, Function<StarMap.Star, Fare> sail, List<Harbour> harbours) {
        Sheet s = new Sheet(p, HELM);
        lands(s);
        stars(s, q -> {
            Fare f = sail.apply(q);
            return f == null ? NOTHING : new Way(f.price, f.note, 0, f.go);
        });
        places(s, Portals.known(p, null), q -> NOTHING);
        for (Harbour h : harbours) s.add(h.world, h.at, "dock", h.name, h.fare.note, h.fare.price, SEEN, null, 0, 0, "place.endlessheavens.star_dock", h.fare.go);
        show(s, title, line);
    }
    public record Fare(int price, Component note, Consumer<ServerPlayer> go) {}
    /** Where a ship lands in another world. */
    public record Harbour(ResourceKey<Level> world, BlockPos at, Component name, Fare fare) {}

    // --- What the player does with it ---

    public static void travel(ServerPlayer p, int index) {
        Line l = line(p, index);
        if (l == null || l.go == null || !p.isAlive() || !OPEN_NOW.get(p).isHere() || Purse.count(p) < l.shown.price() && !p.isCreative()) return;
        OPEN_NOW.remove(p);
        l.go.accept(p);
    }

    /** mark: one of the signs in the plan of the place, or -1 for the place itself. */
    public static void point(ServerPlayer p, int index, int mark) {
        Line l = line(p, index);
        if (l == null) return;
        if (l.shown.is(GOAL)) {
            Waypoint.clear(p);
            return;
        }
        ResourceKey<Level> world = WORLDS.get(l.shown.world());
        Site.Mark m = markOf(l, mark);
        if (m != null) Waypoint.set(p, world, l.spot.at(m), "mark.endlessheavens." + m.kind(), 7);
        else if (l.pos != null) Waypoint.set(p, world, l.pos, l.label, l.shown.kind().equals("array") ? 6 : 34);
    }

    /** Through space to one of the signs. */
    public static void step(ServerPlayer p, int index, int mark) {
        Line l = line(p, index);
        Site.Mark m = l == null ? null : markOf(l, mark);
        if (m == null || (OPEN_NOW.get(p).mode & TALISMAN) == 0 || !Atlas.get(p.server).hasSeen(p, l.spot)) return;
        SpatialTravel.begin(p, l.spot, m);
    }

    public static void lock(ServerPlayer p) {
        Sheet s = OPEN_NOW.get(p);
        if (s != null && s.lock != null) s.lock.accept(p);
    }

    @Nullable
    private static Site.Mark markOf(Line l, int mark) {
        if (l.spot == null || mark < 0 || !Site.exists(l.spot.site())) return null;
        List<Site.Mark> all = Site.get(l.spot.site()).marks();
        return mark < all.size() ? all.get(mark) : null;
    }

    @Nullable
    private static Line line(ServerPlayer p, int index) {
        Sheet s = OPEN_NOW.get(p);
        return s == null || index < 0 || index >= s.lines.size() ? null : s.lines.get(index);
    }

    /** For tests: the names of everything with a way to it, and where it is in the list. */
    public static List<Integer> ways(ServerPlayer p) {
        Sheet s = OPEN_NOW.get(p);
        List<Integer> all = new ArrayList<>();
        if (s != null) for (int i = 0; i < s.lines.size(); i++) if (s.lines.get(i).go != null) all.add(i);
        return all;
    }
    /** For tests: the first way to a place of this kind in one of the worlds, or -1. */
    public static int way(ServerPlayer p, String kind, ResourceKey<Level> world) {
        List<MapNet.Entry> all = entries(p);
        return ways(p).stream().filter(i -> all.get(i).world() == WORLDS.indexOf(world) && (kind.isEmpty() || all.get(i).kind().equals(kind))).findFirst().orElse(-1);
    }
    public static List<MapNet.Entry> entries(ServerPlayer p) { return OPEN_NOW.containsKey(p) ? OPEN_NOW.get(p).lines.stream().map(Line::shown).toList() : List.of(); }

    // --- The land in the background ---

    /** How many squares are being drawn for somebody right now. */
    private static final Map<java.util.UUID, java.util.concurrent.atomic.AtomicInteger> BUSY = new java.util.concurrent.ConcurrentHashMap<>();

    /** Only land around places that the player knows is drawn, the rest stays white. */
    public static void ask(ServerPlayer p, MapNet.AskPayload q) {
        Sheet s = OPEN_NOW.get(p);
        if (q.world() < 0 || q.world() > Settlement.SKY || Math.abs(q.x()) > 30000 || Math.abs(q.z()) > 30000) return;
        ServerLevel level = p.server.getLevel(WORLDS.get(q.world()));
        double x = (q.x() + 0.5) * Terrain.SIZE, z = (q.z() + 0.5) * Terrain.SIZE;
        boolean near = level != null && knows(p, level.dimension()) && (p.level() == level && Math.hypot(p.getX() - x, p.getZ() - z) < 2600
                || s != null && s.lines.stream().anyMatch(l -> l.shown.world() == q.world() && Math.hypot(l.shown.x() - x, l.shown.z() - z) < (l.shown.is(SEEN) ? 1900 : 1100)));
        var busy = BUSY.computeIfAbsent(p.getUUID(), u -> new java.util.concurrent.atomic.AtomicInteger());
        if (!near || busy.get() > 48) {
            if (!near) Network.send(p, new MapNet.LandPayload(q.world(), q.x(), q.z(), new byte[0], new byte[0]));
            return;
        }
        busy.incrementAndGet();
        Util.backgroundExecutor().execute(() -> {
            try {
                MapNet.LandPayload land = Terrain.draw(level, q.world(), q.x(), q.z());
                p.server.execute(() -> { if (!p.hasDisconnected()) Network.send(p, land); });
            } finally {
                busy.decrementAndGet();
            }
        });
    }
}
