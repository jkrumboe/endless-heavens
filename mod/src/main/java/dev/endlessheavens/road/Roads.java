package dev.endlessheavens.road;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SiteStructure;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;

/**
 * Which settlements are neighbours, and the way from one gate to the other. Everything follows from the seed of the world: no chunk is loaded for it, and
 * every chunk comes to the same result. Working out a way takes a moment, so the server asks with near(), which answers as soon as it knows.
 */
public final class Roads {
    /** Neighbours are never farther apart than this, in blocks. */
    private static final int FAR = 860;
    /** The land is looked at in steps of this many blocks. */
    private static final int GRID = 16;
    /** Blocks between two points of a finished way. */
    public static final int STEP = 3;
    private static final int SWIM = 84, CUT = 13;
    /** What is left of a road that would have to cross a sea or a mountain. */
    private static final int STUMP = 64;
    /** Where the land around a settlement is as it always was. Paths go around it out there. */
    private static final int TRAIL_OUT = 22;
    private static final Map<ServerLevel, Roads> ALL = Collections.synchronizedMap(new WeakHashMap<>());

    /** A settlement as the roads see it. */
    public record Place(Settlement town, BlockPos centre, Vec3 front, int half) {
        public Spot spot(ServerLevel level) { return Spot.of(town, level.dimension().location().toString(), centre.getY()); }
        /** Where the road begins. */
        BlockPos gate(int out) { return centre.offset((int) Math.round(front.x * (half + out)), 0, (int) Math.round(front.z * (half + out))); }
        /** The gates that are not the main one: at the sides, and at the back where there is no palace. The numbers belong to tools/sites.py. */
        public List<Door> doors() {
            int off = switch (town.kind()) { case "village" -> 3; case "town" -> 11; default -> 37; };
            Vec3 right = new Vec3(front.z, 0, -front.x);
            List<Door> all = new ArrayList<>();
            for (int side = -1; side <= 1; side += 2) all.add(new Door(centre.offset((int) Math.round(right.x * side * half + front.x * off), 0, (int) Math.round(right.z * side * half + front.z * off)), right.scale(side)));
            if (!town.kind().equals("city")) all.add(new Door(centre.offset((int) Math.round(-front.x * half), 0, (int) Math.round(-front.z * half)), front.scale(-1)));
            return all;
        }
        boolean isGreat() { return town.kind().equals("city") || town.kind().equals("capital"); }
    }

    /** A gate at the edge of a settlement, and where it looks. */
    public record Door(BlockPos pos, Vec3 out) {
        double[] at(int far) { return new double[] {pos.getX() + out.x * far, pos.getZ() + out.z * far}; }
    }

    public enum StopKind { TEAHOUSE, SHRINE, CAMP }
    /** A house by the road. side: where the road is, as a quarter turn. */
    public record Stop(StopKind kind, BlockPos pos, int turn, int at) {}

    /** The way from a to b. Points are STEP blocks apart. Its heights are those of the road, not of the land. */
    public static final class Way {
        public final Place a, b;
        final double[] x, y, z;
        final boolean[] bridge;
        /** Whether one can walk all the way. */
        public final boolean whole;
        final float half;
        final List<Stop> stops;
        final int minX, minZ, maxX, maxZ;

        Way(Place a, Place b, double[] x, double[] y, double[] z, boolean[] bridge, boolean whole, List<Stop> stops) {
            this.a = a;
            this.b = b;
            this.x = x;
            this.y = y;
            this.z = z;
            this.bridge = bridge;
            this.whole = whole;
            this.stops = stops;
            half = a == b ? a.isGreat() ? 2.1F : 1.6F : a.isGreat() && b.isGreat() ? 2.6F : a.isGreat() || b.isGreat() ? 2.1F : 1.6F;
            minX = (int) Arrays.stream(x).min().orElse(0);
            maxX = (int) Arrays.stream(x).max().orElse(0);
            minZ = (int) Arrays.stream(z).min().orElse(0);
            maxZ = (int) Arrays.stream(z).max().orElse(0);
        }

        public int size() { return x.length; }
        public boolean isBridge(int i) { return bridge[Mth.clamp(i, 0, x.length - 1)]; }
        public int length() { return x.length * STEP; }
        public Vec3 at(int i) {
            i = Mth.clamp(i, 0, x.length - 1);
            return new Vec3(x[i], y[i], z[i]);
        }
        /** A place on the way between two points. */
        public Vec3 at(double i) {
            int k = Mth.clamp((int) i, 0, x.length - 1);
            return at(k).lerp(at(k + 1), Mth.clamp(i - k, 0, 1));
        }
        /** Whether there is a road at this point, or only the land. */
        public boolean isBuilt(int i) { return whole || i * STEP < STUMP || a != b && (x.length - 1 - i) * STEP < STUMP; }
        public int nearest(double px, double pz) {
            int best = 0;
            double far = Double.MAX_VALUE;
            for (int i = 0; i < x.length; i++) {
                double d = (x[i] - px) * (x[i] - px) + (z[i] - pz) * (z[i] - pz);
                if (d < far) {
                    far = d;
                    best = i;
                }
            }
            return best;
        }
        public double distance(double px, double pz) {
            int i = nearest(px, pz);
            return Math.sqrt((x[i] - px) * (x[i] - px) + (z[i] - pz) * (z[i] - pz));
        }
        public List<Stop> stops() { return stops; }
        public Component other(Place from) { return (from == a ? b : a).town.name(); }
        boolean touches(int x1, int z1, int x2, int z2) { return maxX >= x1 && minX <= x2 && maxZ >= z1 && minZ <= z2; }
    }

    private record Cell(int set, int x, int z) {}
    private record Pair(BlockPos a, BlockPos b) {}

    private final ServerLevel level;
    private final ChunkGenerator generator;
    private final List<StructureSet> sets;
    private final Map<Cell, Optional<Place>> places = new ConcurrentHashMap<>();
    private final Map<Pair, Optional<Way>> ways = new ConcurrentHashMap<>();
    private final Map<Long, CompletableFuture<List<Way>>> asked = new ConcurrentHashMap<>();
    private final Map<Long, List<Way>> chunks = new ConcurrentHashMap<>(), chunkTrails = new ConcurrentHashMap<>();
    private final Map<BlockPos, List<Way>> trails = new ConcurrentHashMap<>();

    private Roads(ServerLevel level, List<StructureSet> sets) {
        this.level = level;
        this.sets = sets;
        generator = level.getChunkSource().getGenerator();
    }

    /** The roads of this world, or null if it has none. */
    @Nullable
    public static Roads of(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !Config.ROADS.get()) return null;
        Roads known = ALL.get(level);
        if (known != null) return known.sets.isEmpty() ? null : known;
        List<StructureSet> sets = new ArrayList<>();
        if (level.getServer().getWorldData().worldGenOptions().generateStructures() && level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator)
            for (var set : level.getChunkSource().getGeneratorState().possibleStructureSets())
                if (set.value().placement() instanceof RandomSpreadStructurePlacement && set.value().structures().stream().anyMatch(e -> e.structure().value() instanceof SiteStructure s && !s.isAbove() && !s.kind().isEmpty())) sets.add(set.value());
        Roads made = new Roads(level, sets);
        ALL.put(level, made);
        return sets.isEmpty() ? null : made;
    }

    /** For tests: a straight road over flat land. */
    static Way straight(Place a, Place b) {
        int n = (int) Math.sqrt(a.centre.distSqr(b.centre)) / STEP + 1;
        double[] x = new double[n], y = new double[n], z = new double[n];
        for (int i = 0; i < n; i++) {
            Vec3 at = Vec3.atCenterOf(a.centre).lerp(Vec3.atCenterOf(b.centre), i / (n - 1.0));
            x[i] = at.x;
            y[i] = a.centre.getY() - 1;
            z[i] = at.z;
        }
        return new Way(a, b, x, y, z, new boolean[n], true, List.of());
    }

    // --- Where the settlements are ---

    /** The settlement in one square of one kind of places. This is what the game will do itself once somebody comes there. */
    private Optional<Place> place(Cell cell) {
        Optional<Place> known = places.get(cell);
        return known != null ? known : places.computeIfAbsent(cell, this::look);
    }

    private Optional<Place> look(Cell cell) {
        StructureSet set = sets.get(cell.set);
        var placement = (RandomSpreadStructurePlacement) set.placement();
        var state = level.getChunkSource().getGeneratorState();
        ChunkPos chunk = placement.getPotentialStructureChunk(level.getSeed(), cell.x * placement.spacing(), cell.z * placement.spacing());
        if (!placement.isStructureChunk(state, chunk.x, chunk.z)) return Optional.empty();
        List<StructureSet.StructureSelectionEntry> left = new ArrayList<>(set.structures());
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(level.getSeed(), chunk.x, chunk.z);
        int all = left.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        while (!left.isEmpty()) {
            int n = left.size() == 1 && set.structures().size() == 1 ? 0 : random.nextInt(all), k = 0;
            for (var e : left) {
                n -= e.weight();
                if (n < 0) break;
                k++;
            }
            var chosen = left.remove(k);
            all -= chosen.weight();
            var structure = chosen.structure().value();
            StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(), state.randomState(), level.getStructureManager(), level.getSeed(), chunk, 0, level, structure.biomes()::contains);
            if (!start.isValid()) continue;
            Settlement town = Settlement.of(level, start);
            if (town == null || !(start.getPieces().getFirst() instanceof SiteStructure.Land land)) return Optional.empty(); // a sect: they do not want visitors
            return Optional.of(new Place(town, land.centre(), land.front(), land.reach()));
        }
        return Optional.empty();
    }

    private List<Place> placesNear(double x, double z, double far) {
        List<Place> all = new ArrayList<>();
        for (int s = 0; s < sets.size(); s++) {
            int size = ((RandomSpreadStructurePlacement) sets.get(s).placement()).spacing() * 16;
            for (int i = Math.floorDiv((int) (x - far), size); i <= Math.floorDiv((int) (x + far), size); i++)
                for (int k = Math.floorDiv((int) (z - far), size); k <= Math.floorDiv((int) (z + far), size); k++)
                    place(new Cell(s, i, k)).filter(p -> flat(p, x, z) <= far).ifPresent(all::add);
        }
        return all;
    }
    private static double flat(Place p, double x, double z) { return Math.sqrt((p.centre.getX() - x) * (p.centre.getX() - x) + (p.centre.getZ() - z) * (p.centre.getZ() - z)); }
    private static double flat(Place p, Place q) { return flat(p, q.centre.getX(), q.centre.getZ()); }

    /** Two are neighbours if nobody lives between them. */
    private boolean areNeighbours(Place a, Place b) {
        double far = flat(a, b);
        if (far > FAR) return false;
        for (Place c : placesNear((a.centre.getX() + b.centre.getX()) / 2.0, (a.centre.getZ() + b.centre.getZ()) / 2.0, far)) if (c != a && c != b && Math.max(flat(a, c), flat(b, c)) < far) return false;
        return true;
    }

    // --- Ways ---

    /** All ways that come closer than this to a place. Takes its time: only for the threads that make land. */
    public List<Way> ways(double x, double z, double reach) {
        List<Way> all = new ArrayList<>();
        List<Place> near = placesNear(x, z, FAR);
        for (int i = 0; i < near.size(); i++) for (int k = i + 1; k < near.size(); k++) {
            Place a = near.get(i), b = near.get(k);
            if (a.centre.compareTo(b.centre) > 0) { // the same way from both sides
                Place c = a;
                a = b;
                b = c;
            }
            double ax = a.centre.getX(), az = a.centre.getZ(), bx = b.centre.getX() - ax, bz = b.centre.getZ() - az;
            double t = Mth.clamp(((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz), 0, 1);
            double off = Math.hypot(ax + t * bx - x, az + t * bz - z);
            if (off > reach + 150 + 0.25 * Math.hypot(bx, bz)) continue;
            way(a, b).filter(w -> w.touches((int) (x - reach), (int) (z - reach), (int) (x + reach), (int) (z + reach)) && w.distance(x, z) <= reach).ifPresent(all::add);
        }
        return all;
    }

    private Optional<Way> way(Place a, Place b) {
        // Whoever comes second waits for the first
        return ways.computeIfAbsent(new Pair(a.centre, b.centre), k -> areNeighbours(a, b) ? Optional.ofNullable(new Finder(a, b).find()) : Optional.empty());
    }

    /** For the server: what is known about the ways around here. Empty until somebody has worked it out. */
    public static List<Way> near(ServerLevel level, BlockPos pos, double reach) {
        Roads roads = of(level);
        if (roads == null) return List.of();
        int x = pos.getX() >> 7, z = pos.getZ() >> 7;
        if (roads.asked.size() > 400) roads.asked.clear();
        var all = roads.asked.computeIfAbsent(ChunkPos.asLong(x, z), k -> CompletableFuture.supplyAsync(() -> roads.ways((x << 7) + 64, (z << 7) + 64, 400), Util.backgroundExecutor())
                .exceptionally(e -> { EndlessHeavens.LOGGER.error("Could not find the roads", e); return List.of(); })).getNow(List.of());
        return all.stream().filter(w -> w.distance(pos.getX(), pos.getZ()) <= reach).toList();
    }
    /** The ways right here, as soon as they are known. */
    public static CompletableFuture<List<Way>> here(ServerLevel level, BlockPos pos) {
        Roads roads = of(level);
        return roads == null ? CompletableFuture.completedFuture(List.of()) : CompletableFuture.supplyAsync(() -> roads.through(new ChunkPos(pos)), Util.backgroundExecutor());
    }
    /** Whether near() has an answer for this place. */
    public static boolean isKnown(ServerLevel level, BlockPos pos) {
        near(level, pos, 0);
        Roads roads = of(level);
        return roads != null && roads.asked.getOrDefault(ChunkPos.asLong(pos.getX() >> 7, pos.getZ() >> 7), new CompletableFuture<>()).isDone();
    }

    /** What runs through one chunk, for those who make it. */
    List<Way> through(ChunkPos chunk) {
        List<Way> known = chunks.get(chunk.toLong());
        if (known != null) return known;
        if (chunks.size() > 6000) chunks.clear();
        List<Way> made = ways(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), 28);
        chunks.put(chunk.toLong(), made);
        return made;
    }

    // --- From the other gates to the road ---

    /** Paths from the gates at the sides and at the back. a and b are the same place, and nobody travels on them from town to town. */
    public List<Way> trails(Place p) {
        return trails.computeIfAbsent(p.centre, k -> {
            List<Way> roads = new ArrayList<>(), all = new ArrayList<>();
            for (Place q : placesNear(p.centre.getX(), p.centre.getZ(), FAR)) if (!q.centre.equals(p.centre)) (p.centre.compareTo(q.centre) > 0 ? way(q, p) : way(p, q)).ifPresent(roads::add);
            for (Door door : p.doors()) {
                double[] from = door.at(TRAIL_OUT);
                double[] best = null;
                double least = Double.MAX_VALUE;
                for (Way w : roads) for (int i = 9; i < Math.min(45, w.x.length - 9); i++) {
                    int n = w.a.centre.equals(p.centre) ? i : w.x.length - 1 - i;
                    if (!w.isBuilt(n) || w.bridge[n] || w.bridge[n - 1] || w.bridge[n + 1]) continue;
                    double far = Math.hypot(w.x[n] - from[0], w.z[n] - from[1]);
                    for (int t = 1; t < 8; t++) // straight through the town is not a way
                        if (Math.abs(Mth.lerp(t / 8.0, from[0], w.x[n]) - p.centre.getX()) < p.half + 8 && Math.abs(Mth.lerp(t / 8.0, from[1], w.z[n]) - p.centre.getZ()) < p.half + 8) far += p.half * 0.25;
                    if (far >= least) continue;
                    least = far;
                    best = new double[] {w.x[n], w.z[n], w.y[n]};
                }
                Way way = best == null ? null : new Finder(p, door, best, roads).find();
                if (way == null || !way.whole) { // around to the main gate
                    BlockPos gate = p.gate(TRAIL_OUT);
                    Way other = new Finder(p, door, new double[] {gate.getX(), gate.getZ(), p.centre.getY()}, roads).find();
                    if (other != null && (way == null || other.whole)) way = other;
                }
                if (way != null) all.add(way);
            }
            return all;
        });
    }

    /** The paths of all gates that run through one chunk. */
    List<Way> trailsThrough(ChunkPos chunk) {
        List<Way> known = chunkTrails.get(chunk.toLong());
        if (known != null) return known;
        if (chunkTrails.size() > 6000) chunkTrails.clear();
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ();
        List<Way> made = new ArrayList<>();
        for (Place p : placesNear(x, z, 420)) if (Math.max(Math.abs(p.centre.getX() - x), Math.abs(p.centre.getZ() - z)) < p.half + 200)
            for (Way w : trails(p)) if (w.touches(x - 28, z - 28, x + 28, z + 28) && w.distance(x, z) <= 28) made.add(w);
        chunkTrails.put(chunk.toLong(), made);
        return made;
    }

    private List<Way> everything(ChunkPos chunk) {
        List<Way> trails = trailsThrough(chunk);
        if (trails.isEmpty()) return through(chunk);
        List<Way> all = new ArrayList<>(through(chunk));
        all.addAll(trails);
        return all;
    }

    /** All settlements around a place, for tests and pictures. Takes its time. */
    public List<Place> settlements(BlockPos pos, double far) { return placesNear(pos.getX(), pos.getZ(), far); }

    /** During world generation: a road or its edge is here, and a settlement leaves it alone. */
    public static boolean crosses(ServerLevel level, ChunkPos chunk, int x, int z) {
        Roads roads = of(level);
        if (roads == null) return false;
        for (Way w : roads.everything(chunk)) if (w.distance(x + 0.5, z + 0.5) < w.half + 2.5 && w.isBuilt(w.nearest(x, z))) return true;
        return false;
    }

    /** During world generation: nothing wild grows on the road, nor where a house stands by it. */
    public static boolean covers(ServerLevel level, BlockPos pos) {
        Roads roads = of(level);
        if (roads == null) return false;
        for (Way w : roads.everything(new ChunkPos(pos))) {
            int i = w.nearest(pos.getX() + 0.5, pos.getZ() + 0.5);
            if (pos.getY() > w.y[i] - 3 && w.isBuilt(i) && w.distance(pos.getX() + 0.5, pos.getZ() + 0.5) < w.half + 2.5) return true;
            for (Stop s : w.stops) if (Math.abs(s.pos.getX() - pos.getX()) < 9 && Math.abs(s.pos.getZ() - pos.getZ()) < 9 && pos.getY() > s.pos.getY() - 4) return true;
        }
        return false;
    }

    // --- Finding a way ---

    private final Map<Long, Short> heights = new ConcurrentHashMap<>();

    /** The highest solid block of the untouched land. */
    private int height(int x, int z) {
        long key = ChunkPos.asLong(x, z);
        Short known = heights.get(key);
        if (known != null) return known;
        if (heights.size() > 400000) heights.clear();
        short h = (short) (generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()) - 1);
        heights.put(key, h);
        return h;
    }

    /** Looks for the way that a mule would choose: around mountains, over the narrow part of a river, and never through a town. */
    private final class Finder {
        private final Place a, b;
        private final BlockPos from, to;
        private final int sea = generator.getSeaLevel();
        private final List<Place> others;
        private final int grid, margin;
        /** For a path from a gate: the gate, where it meets the road (x, z, height), and the houses it goes around. */
        @Nullable private final Door door;
        private final double[] goal;
        private final List<Stop> houses = new ArrayList<>();

        Finder(Place a, Place b) {
            this.a = a;
            this.b = b;
            from = a.gate(10);
            to = b.gate(10);
            others = placesNear((from.getX() + to.getX()) / 2.0, (from.getZ() + to.getZ()) / 2.0, flat(a, b));
            grid = GRID;
            margin = 5;
            door = null;
            goal = null;
        }

        Finder(Place p, Door door, double[] goal, List<Way> roads) {
            a = b = p;
            this.door = door;
            this.goal = goal;
            from = BlockPos.containing(door.at(TRAIL_OUT)[0], 0, door.at(TRAIL_OUT)[1]);
            to = BlockPos.containing(goal[0], 0, goal[1]);
            others = placesNear(p.centre.getX(), p.centre.getZ(), p.half + 400);
            grid = GRID / 2;
            margin = 17;
            for (Way w : roads) houses.addAll(w.stops);
        }

        private record Node(int x, int z) {}
        private record Open(Node node, double total) {}

        private boolean blocked(int x, int z) {
            for (Place p : others) if (Math.abs(x - p.centre.getX()) < p.half + margin && Math.abs(z - p.centre.getZ()) < p.half + margin) return true;
            for (Stop s : houses) if (Math.abs(x - s.pos.getX()) < 14 && Math.abs(z - s.pos.getZ()) < 14) return true;
            return false;
        }

        @Nullable
        Way find() {
            Node start = new Node(Math.floorDiv(from.getX(), grid), Math.floorDiv(from.getZ(), grid)), end = new Node(Math.floorDiv(to.getX(), grid), Math.floorDiv(to.getZ(), grid));
            Map<Node, Double> cost = new HashMap<>();
            Map<Node, Node> before = new HashMap<>();
            Set<Node> done = new HashSet<>();
            PriorityQueue<Open> open = new PriorityQueue<>((p, q) -> p.total != q.total ? Double.compare(p.total, q.total) : p.node.x != q.node.x ? Integer.compare(p.node.x, q.node.x) : Integer.compare(p.node.z, q.node.z));
            open.add(new Open(start, 0));
            cost.put(start, 0.0);
            double straight = Math.hypot(start.x - end.x, start.z - end.z);
            while (!open.isEmpty()) {
                Node n = open.poll().node;
                if (n.equals(end)) break;
                if (!done.add(n) || done.size() > 9000) continue;
                int h = Math.max(height(n.x * grid, n.z * grid), sea);
                boolean wet = height(n.x * grid, n.z * grid) < sea - 1;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    Node m = new Node(n.x + dx, n.z + dz);
                    if (done.contains(m) || Math.hypot(m.x - start.x, m.z - start.z) + Math.hypot(m.x - end.x, m.z - end.z) > straight * 1.45 + 34) continue;
                    if (blocked(m.x * grid, m.z * grid) && !m.equals(end) && (door != null || !blocked(n.x * grid, n.z * grid))) continue;
                    double far = Math.hypot(dx, dz);
                    int land = height(m.x * grid, m.z * grid);
                    double steep = Math.abs(Math.max(land, sea) - h) / (far * grid);
                    double c = cost.get(n) + far * (1 + 14 * steep * steep + (steep > 0.8 ? 14 : 0) + (land < sea - 1 || wet ? 5 : 0));
                    if (c >= cost.getOrDefault(m, Double.MAX_VALUE)) continue;
                    cost.put(m, c);
                    before.put(m, n);
                    open.add(new Open(m, c + Math.hypot(m.x - end.x, m.z - end.z)));
                }
            }
            if (!before.containsKey(end) && !start.equals(end)) return null;
            List<double[]> line = new ArrayList<>();
            for (Node n = end; n != null; n = before.get(n)) line.addFirst(new double[] {n.x * grid, n.z * grid});
            line.removeFirst();
            if (!line.isEmpty()) line.removeLast();
            if (door != null) {
                line.addFirst(door.at(TRAIL_OUT));
                line.addFirst(door.at(-3));
                line.add(new double[] {goal[0], goal[1]});
                for (int i = 0; i < 3; i++) line = soften(line);
                return build(even(line));
            }
            // Straight out of both gates
            line.addFirst(new double[] {a.gate(16).getX(), a.gate(16).getZ()});
            line.addFirst(new double[] {a.gate(-3).getX(), a.gate(-3).getZ()});
            line.add(new double[] {b.gate(16).getX(), b.gate(16).getZ()});
            line.add(new double[] {b.gate(-3).getX(), b.gate(-3).getZ()});
            for (int i = 0; i < 3; i++) line = soften(line);
            return build(even(line));
        }

        /** Cuts the corners. The ends stay. */
        private static List<double[]> soften(List<double[]> line) {
            List<double[]> out = new ArrayList<>();
            out.add(line.getFirst());
            for (int i = 0; i + 1 < line.size(); i++) {
                double[] p = line.get(i), q = line.get(i + 1);
                out.add(new double[] {p[0] * 0.75 + q[0] * 0.25, p[1] * 0.75 + q[1] * 0.25});
                out.add(new double[] {p[0] * 0.25 + q[0] * 0.75, p[1] * 0.25 + q[1] * 0.75});
            }
            out.add(line.getLast());
            return out;
        }

        /** The same line with points that are STEP blocks apart. */
        private static List<double[]> even(List<double[]> line) {
            List<double[]> out = new ArrayList<>();
            out.add(line.getFirst());
            double left = STEP;
            for (int i = 0; i + 1 < line.size(); i++) {
                double[] p = line.get(i), q = line.get(i + 1);
                double length = Math.hypot(q[0] - p[0], q[1] - p[1]), at = 0;
                while (length - at >= left) {
                    at += left;
                    out.add(new double[] {Mth.lerp(at / length, p[0], q[0]), Mth.lerp(at / length, p[1], q[1])});
                    left = STEP;
                }
                left -= length - at;
            }
            return out;
        }

        private Way build(List<double[]> line) {
            int n = line.size();
            double[] x = new double[n], z = new double[n], land = new double[n], y = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = line.get(i)[0];
                z[i] = line.get(i)[1];
                land[i] = height((int) Math.floor(x[i]), (int) Math.floor(z[i]));
                if (door != null && i * STEP < 19) { // the settlement lets its land run out over 16 blocks, as in SiteStructure
                    double t = Mth.clamp((i * STEP - 3) / 16.0, 0, 1);
                    land[i] = Mth.lerp(t * t * (3 - 2 * t), a.centre.getY(), land[i]);
                }
            }
            for (int i = 0; i < n; i++) {
                double sum = 0;
                int count = 0;
                for (int k = Math.max(0, i - 5); k <= Math.min(n - 1, i + 5); k++, count++) sum += Math.max(land[k], sea);
                y[i] = sum / count;
            }
            for (int i = 0; i < Math.min(8, n / 2); i++) { // level until the land of the settlement ends
                if (door == null || i < 2) y[i] = a.centre.getY();
                if (door == null) y[n - 1 - i] = b.centre.getY();
                else if (i < 2) y[n - 1 - i] = goal[2];
            }
            // Nowhere steeper than one block in two: between the lowest road above and the highest road below that keep to it
            double max = STEP * 0.5;
            double[] up = y.clone(), down = y.clone();
            for (int i = 1; i < n; i++) { up[i] = Math.max(up[i], up[i - 1] - max); down[i] = Math.min(down[i], down[i - 1] + max); }
            for (int i = n - 2; i >= 0; i--) { up[i] = Math.max(up[i], up[i + 1] - max); down[i] = Math.min(down[i], down[i + 1] + max); }
            boolean[] bridge = new boolean[n];
            int wet = 0, most = 0;
            double deepest = 0;
            for (int i = 0; i < n; i++) {
                y[i] = (up[i] + down[i]) / 2;
                boolean water = land[i] < sea - 1;
                if (water) y[i] = Math.max(y[i], sea + 1);
                bridge[i] = water || land[i] < y[i] - 4;
                wet = bridge[i] ? wet + STEP : 0;
                most = Math.max(most, wet);
                deepest = Math.max(deepest, land[i] - y[i]);
            }
            for (int i = 1; i < n; i++) y[i] = Math.max(y[i], y[i - 1] - max); // up to the bridges
            for (int i = n - 2; i >= 0; i--) y[i] = Math.max(y[i], y[i + 1] - max);
            boolean whole = most <= SWIM && deepest <= CUT;
            return new Way(a, b, x, y, z, bridge, whole, stops(x, y, z, bridge, whole));
        }

        /** One house by the road if it is long enough, two if it is very long. */
        private List<Stop> stops(double[] x, double[] y, double[] z, boolean[] bridge, boolean whole) {
            int n = x.length;
            if (door != null || !whole || n * STEP < 240) return List.of();
            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
            random.setLargeFeatureSeed(level.getSeed(), a.centre.getX() ^ b.centre.getZ(), a.centre.getZ() + 31 * b.centre.getX());
            List<Stop> all = new ArrayList<>();
            int first = random.nextInt(StopKind.values().length);
            int count = Mth.clamp(n * STEP / 300, 1, 3);
            for (int s = 0; s < count; s++) {
                int middle = (int) (n * (s + 1.0) / (count + 1));
                Stop best = null;
                double worst = 3.6;
                for (int i = middle - 20; i <= middle + 20; i += 2) for (int side = -1; side <= 1; side += 2) {
                    if (i < 12 || i >= n - 12) continue;
                    double dx = x[i + 2] - x[i - 2], dz = z[i + 2] - z[i - 2], l = Math.hypot(dx, dz);
                    // The front of a house looks along one of the four directions, so it only fits where the road runs that way, more or less
                    boolean alongX = Math.abs(dx) > Math.abs(dz);
                    int ox = alongX ? 0 : side, oz = alongX ? side : 0;
                    double off = 11 + Math.min(Math.abs(dx), Math.abs(dz)) / l * 5;
                    int px = (int) Math.round(x[i] + ox * off), pz = (int) Math.round(z[i] + oz * off);
                    double bad = Math.min(Math.abs(dx), Math.abs(dz)) / l * 2;
                    for (int cx = -6; cx <= 6; cx += 6) for (int cz = -6; cz <= 6; cz += 6) {
                        int h = height(px + cx, pz + cz);
                        bad = Math.max(bad, h < sea ? 99 : Math.abs(h - y[i]));
                    }
                    for (int k = i - 3; k <= i + 3; k++) if (bridge[k]) bad = 99;
                    for (int k = 0; k < n; k++) if (Math.abs(x[k] - px) < 7 && Math.abs(z[k] - pz) < 7) bad = 99; // the road comes back here
                    if (bad >= worst) continue;
                    worst = bad;
                    // Templates look south. Quarter turns clockwise until the front looks at the road.
                    int turn = oz < 0 ? 0 : ox > 0 ? 1 : oz > 0 ? 2 : 3;
                    best = new Stop(StopKind.values()[(first + s) % 3], new BlockPos(px, (int) Math.round(y[i]), pz), turn, i);
                }
                if (best != null) all.add(best);
            }
            return all;
        }
    }
}
