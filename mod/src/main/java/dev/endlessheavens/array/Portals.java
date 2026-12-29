package dev.endlessheavens.array;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SiteStructure;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** All teleportation arrays of the world. Whoever has stood at one, or belongs to the sect it belongs to, can travel there from any other. */
public final class Portals extends SavedData {
    private static final SavedData.Factory<Portals> FACTORY = new SavedData.Factory<>(Portals::new, Portals::load);
    private static final List<String> CONNECTED = List.of("town", "city", "capital"), SEARCHED = List.of("town", "city", "capital", Settlement.SECT);
    private static final int WAYS = 6, SECTS = 3, FAR = 5;
    private final List<Place> all = new ArrayList<>();
    /** The places that a public array was connected with when it was built. Nobody has to have been there. */
    private final Map<String, List<Place>> ways = new HashMap<>();
    /** Arrays of towns and cities that somebody has mended, and those from before arrays could be broken. */
    private final java.util.Set<String> whole = new java.util.HashSet<>();

    /** name: as text that can be saved, see nameOf. */
    public record Place(ResourceKey<Level> dimension, BlockPos pos, String name, @Nullable UUID owner, boolean open) {
        boolean isAt(ResourceKey<Level> d, BlockPos p) { return dimension.equals(d) && pos.equals(p); }
        public String key() { return "portal/" + dimension.location() + "/" + pos.asLong(); }
        /** village, town, city, capital, sect, or array for everything that people have laid themselves. */
        public String kind() {
            var m = KIND.matcher(name);
            return owner != null ? "array" : name.contains("portal.sect") ? "sect" : m.find() ? m.group(1) : "array";
        }
    }
    private static final java.util.regex.Pattern KIND = java.util.regex.Pattern.compile("kind\\.([a-z]+)");

    // --- How far they reach, and whether they work at all ---

    /** What an array can do. blocks: how far within its own world. */
    public enum Rank {
        BREEZE(1500, false, 0x4FE088), RIVER(4000, false, 0x4AA8FF), CLOUD(12000, false, 0xB48CFF), HEAVEN(Integer.MAX_VALUE, true, 0xFFC84A);
        public final int blocks;
        /** Whether it leads to other worlds. */
        public final boolean beyond;
        /** Its light, so that one knows from afar what it can do. */
        public final int color;
        Rank(int blocks, boolean beyond, int color) {
            this.color = color;
            this.blocks = blocks;
            this.beyond = beyond;
        }
        public Component displayName() { return Component.translatable("array_rank.endlessheavens." + name().toLowerCase(java.util.Locale.ROOT)).withColor(color); }
        public Component reach() { return beyond ? Component.translatable("array_rank.endlessheavens.beyond") : Component.translatable("array_rank.endlessheavens.blocks", blocks); }

        /** For the arrays that belong to everybody. */
        public static Rank of(String kind, int sphere) {
            if (sphere >= Settlement.STARS) return HEAVEN;
            return switch (kind) { case "capital" -> HEAVEN; case "city" -> CLOUD; default -> RIVER; };
        }
        public static Rank of(dev.endlessheavens.craft.Quality q) { return values()[q.ordinal()]; }
    }

    public static Rank rankAt(ServerLevel level, ArrayEntity at) {
        if (!at.isPublicProperty()) return Rank.of(at.quality());
        Settlement town = Settlement.at(level, at.getBlockPos());
        return Rank.of(town == null ? "sect" : town.kind(), Settlement.sphere(level));
    }

    /** Whether nobody can travel from here or to here until it is mended. Only happens to towns and cities, and always to the same ones. */
    public static boolean isBroken(ServerLevel level, BlockPos pos, String kind) {
        if (!kind.equals("town") && !kind.equals("city") || Settlement.sphere(level) >= Settlement.STARS) return false;
        long dice = net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(level.getSeed() * 31 + pos.asLong() * 7919);
        return Math.floorMod(dice, 100L) < dev.endlessheavens.Config.BROKEN_ARRAYS.get() && !get(level.getServer()).whole.contains(new Place(level.dimension(), pos, "", null, true).key());
    }
    public static boolean isBroken(MinecraftServer server, Place q) {
        ServerLevel level = server.getLevel(q.dimension);
        return q.owner == null && level != null && isBroken(level, q.pos, q.kind());
    }
    static boolean isBroken(ServerLevel level, ArrayEntity at) {
        if (!at.isPublicProperty()) return false;
        Settlement town = Settlement.at(level, at.getBlockPos());
        return town != null && isBroken(level, at.getBlockPos(), town.kind());
    }
    public static void mend(MinecraftServer server, ResourceKey<Level> dimension, BlockPos pos) {
        get(server).whole.add(new Place(dimension, pos, "", null, true).key());
        get(server).setDirty();
    }

    /** Whether an array of this rank can bring somebody from here to there. */
    public static boolean inReach(ServerPlayer p, Rank rank, Place to) {
        return p.isCreative() || (to.dimension.equals(p.level().dimension()) ? to.pos.distSqr(p.blockPosition()) <= (double) rank.blocks * rank.blocks : rank.beyond);
    }

    private static Portals get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "endlessheavens_portals"); }

    static void remember(ServerLevel level, ArrayEntity e) {
        Portals p = get(level.getServer());
        p.all.removeIf(q -> q.isAt(level.dimension(), e.getBlockPos()));
        p.all.add(new Place(level.dimension(), e.getBlockPos(), Component.Serializer.toJson(e.placeName(), level.registryAccess()), e.owner, e.open));
        p.setDirty();
    }

    static void forget(ServerLevel level, BlockPos pos) {
        Portals p = get(level.getServer());
        for (List<Place> list : p.ways.values()) if (list.removeIf(q -> q.isAt(level.dimension(), pos))) p.setDirty();
        if (p.all.removeIf(q -> q.isAt(level.dimension(), pos))) p.setDirty();
    }

    static Component nameOf(ServerLevel level, BlockPos pos, @Nullable Component own) {
        if (own != null) return own;
        Settlement town = Settlement.at(level, pos);
        if (town != null) return Component.translatable("dialogue.endlessheavens.portal.place", town.kindName(), town.name());
        Sect sect = sectOf(level.structureManager().getStructureWithPieceAt(pos, Settlement.PLACES));
        if (sect != null) return nameOf(sect);
        return Component.translatable("message.endlessheavens.portal_place", Component.translatable(level.getBiome(pos).unwrapKey().map(k -> k.location().toLanguageKey("biome")).orElse("?")), pos.getX(), pos.getZ());
    }

    private static Component nameOf(Sect sect) { return Component.translatable("dialogue.endlessheavens.portal.place", Component.translatable("dialogue.endlessheavens.portal.sect"), sect.displayName()); }

    /** The sect whose home this is, or null. */
    @Nullable
    public static Sect sectOf(StructureStart start) { return start.isValid() && start.getStructure() instanceof SiteStructure s ? Sect.byName(s.site()) : null; }

    /** The town or sect that begins in this chunk and has an array, or null. */
    @Nullable
    private static Place in(ServerLevel level, ChunkPos chunk) {
        Settlement.Found f = Settlement.in(level, chunk, CONNECTED);
        if (f != null) for (StructureStart start : level.getChunk(chunk.x, chunk.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) dev.endlessheavens.map.Atlas.note(level, start);
        if (f != null) return f.array() == null ? null : new Place(level.dimension(), f.array(), Component.Serializer.toJson(Component.translatable("dialogue.endlessheavens.portal.place", f.settlement().kindName(), f.settlement().name()), level.registryAccess()), null, true);
        for (StructureStart start : level.getChunk(chunk.x, chunk.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
            Sect sect = sectOf(start);
            if (sect != null) dev.endlessheavens.map.Atlas.note(level, start);
            if (sect != null && start.getPieces().getFirst() instanceof SiteStructure.Land land && land.array() != null) return new Place(level.dimension(), land.array(), Component.Serializer.toJson(nameOf(sect), level.registryAccess()), null, true);
        }
        return null;
    }

    public static List<Place> known(ServerPlayer p, @Nullable BlockPos except) {
        Cultivation c = CultivationLogic.get(p);
        OwnSect sect = OwnSects.of(p);
        return get(p.server).all.stream().filter(q -> !q.isAt(p.level().dimension(), except) && q.dimension != dev.endlessheavens.open.InnerWorld.KEY && (q.dimension != dev.endlessheavens.open.OpenHeaven.KEY || c.hasDiscovered(dev.endlessheavens.open.OpenHeaven.ARRIVED)) && (q.dimension != dev.endlessheavens.star.StarSea.KEY || c.hasDiscovered(dev.endlessheavens.star.StarSea.ARRIVED)) && (q.dimension != SpiritWorld.KEY || c.hasDiscovered(SpiritWorld.ARRIVED))
                        && (p.getUUID().equals(q.owner) || q.owner != null && sect != null && sect.members.containsKey(q.owner) || q.open && c.hasDiscovered(q.key())))
                .sorted(Comparator.comparing((Place q) -> !q.dimension.equals(p.level().dimension())).thenComparingDouble(q -> q.pos.distSqr(p.blockPosition()))).toList();
    }

    // --- The arrays of the cities know each other ---

    /** How far the lines reach, in chunks. */
    private static final int REACH = 130, FAR_REACH = 640;

    /** A public array that still feels for the others: one chunk in every tick, so that nobody notices. */
    private static final class Search {
        final List<ChunkPos> left;
        final Map<BlockPos, Place> found = new HashMap<>();
        int sects, towns, cities;
        /** Large arrays look further, but only for other large ones. Nobody waits for that. */
        boolean far;
        Search(List<ChunkPos> left) { this.left = new ArrayList<>(left); }
    }
    private final Map<String, Search> searches = new HashMap<>();

    /** One step. Returns what was found once it is complete, or null. */
    @Nullable
    private List<Place> feel(ServerLevel level, BlockPos pos) {
        String key = new Place(level.dimension(), pos, "", null, true).key();
        List<Place> known = ways.get(key);
        if (known != null) return known;
        Search s = searches.computeIfAbsent(key, k -> new Search(Settlement.candidates(level, pos, REACH, SEARCHED)));
        if (!s.left.isEmpty() && (s.far ? s.cities < FAR : s.towns < WAYS || s.sects < SECTS)) {
            Place f = in(level, s.left.removeFirst());
            if (f != null && !f.pos.equals(pos) && !s.found.containsKey(f.pos)) {
                boolean sect = f.name.contains("portal.sect");
                if (s.far ? !sect && s.cities++ < FAR : sect ? s.sects++ < SECTS : s.towns++ < WAYS) s.found.put(f.pos, f);
            }
            return null;
        }
        Settlement here = s.far ? null : Settlement.at(level, pos);
        if (here != null && Rank.of(here.kind(), Settlement.EARTH).ordinal() >= Rank.CLOUD.ordinal()) {
            s.far = true;
            s.left.clear();
            s.left.addAll(Settlement.candidates(level, pos, FAR_REACH, List.of("city", "capital")));
            s.left.removeIf(c -> c.getChessboardDistance(new ChunkPos(pos)) < 40);
            return null;
        }
        searches.remove(key);
        known = new ArrayList<>(s.found.values());
        ways.put(key, known);
        setDirty();
        return known;
    }

    /** For every tick of a public array. Returns true when there is nothing left to do. */
    static boolean search(ServerLevel level, BlockPos pos) { return get(level.getServer()).feel(level, pos) != null; }

    /** Where a public array leads by itself: the nearest towns and cities. Searched for once and then remembered. */
    public static List<Place> connected(ServerLevel level, BlockPos pos) {
        Portals p = get(level.getServer());
        List<Place> known = null;
        String key = new Place(level.dimension(), pos, "", null, true).key();
        while (known == null) {
            known = p.feel(level, pos);
            Search s = p.searches.get(key);
            if (known == null && s != null && s.far) return new ArrayList<>(s.found.values());
        }
        return known;
    }

    /** Everything somebody can choose at this array. */
    public static List<Place> choices(ServerPlayer p, ArrayEntity at) {
        List<Place> places = new ArrayList<>(known(p, at.getBlockPos()));
        if (at.isPublicProperty()) for (Place q : connected(p.serverLevel(), at.getBlockPos())) if (places.stream().noneMatch(o -> o.isAt(q.dimension, q.pos))) places.add(q);
        places.sort(Comparator.comparing((Place q) -> !q.dimension.equals(p.level().dimension())).thenComparingDouble(q -> q.pos.distSqr(p.blockPosition())));
        return places;
    }

    /** Broken arrays that somebody at this place can hear about, the nearest first. */
    public static List<Place> brokenAround(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        List<Place> all = new ArrayList<>(known(p, null));
        for (ArrayEntity e : near(level, pos)) for (Place q : connected(level, e.getBlockPos())) if (all.stream().noneMatch(o -> o.isAt(q.dimension, q.pos))) all.add(q);
        var atlas = dev.endlessheavens.map.Atlas.get(p.server); // whoever has been there has seen it
        for (var s : atlas.all()) if (s.array() != null && atlas.hasSeen(p, s) && all.stream().noneMatch(o -> o.isAt(s.dimension(), s.array())))
            all.add(new Place(s.dimension(), s.array(), Component.Serializer.toJson(Component.translatable("dialogue.endlessheavens.portal.place", Component.translatable("map.endlessheavens.kind." + s.kind()), s.title()), level.registryAccess()), null, true));
        all.removeIf(q -> !q.dimension.equals(level.dimension()) || !isBroken(p.server, q));
        all.sort(Comparator.comparingDouble(q -> q.pos.distSqr(pos)));
        return all;
    }

    private static List<ArrayEntity> near(ServerLevel level, BlockPos pos) {
        List<ArrayEntity> all = new ArrayList<>();
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            var chunk = level.getChunkSource().getChunkNow((pos.getX() >> 4) + i, (pos.getZ() >> 4) + k);
            if (chunk != null) for (var b : chunk.getBlockEntities().values()) if (b instanceof ArrayEntity e && e.kind() == ArrayKind.TELEPORT && e.isPublicProperty()) all.add(e);
        }
        return all;
    }

    /** Settlements that were built before the arrays came get theirs as soon as somebody is there. Returns false if there is no room. */
    public static boolean raise(ServerLevel level, StructureStart start) {
        if (!(start.getPieces().getFirst() instanceof SiteStructure.Land land) || land.array() == null) return false;
        BlockPos pos = land.array();
        if (!level.isLoaded(pos)) return false;
        if (level.getBlockEntity(pos) instanceof ArrayEntity) return true;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-3, 0, -3), pos.offset(3, 2, 3))) if (!level.getBlockState(q).canBeReplaced()) return false;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, -1, 3))) {
            double d = Math.sqrt(q.distSqr(pos.below()));
            if (d < 3.7 && level.getBlockState(q).isSolidRender(level, q)) level.setBlockAndUpdate(q, d > 2.7 ? dev.endlessheavens.block.DecoBlocks.ALL.get("white_marble").get().defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        }
        level.setBlockAndUpdate(pos, dev.endlessheavens.block.ModBlocks.ARRAY.get().defaultBlockState().setValue(ArrayBlock.KIND, ArrayKind.TELEPORT).setValue(ArrayBlock.LIT, true));
        if (level.getBlockEntity(pos) instanceof ArrayEntity e) e.belongToAll();
        return true;
    }

    /** The settlement that this place belongs to gets its array, if it still has none. */
    static void raise(ServerLevel level, BlockPos pos) {
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, Settlement.PLACES);
        if (start.isValid()) raise(level, start);
    }

    /** Spirit stones for a journey, however many people stand on the array. */
    public static int price(ServerPlayer p, Place to) {
        if (!to.dimension.equals(p.level().dimension())) return 24;
        return Math.min(20, 1 + (int) (Math.sqrt(to.pos.distSqr(p.blockPosition())) / 400));
    }

    static void show(ServerPlayer p, ArrayEntity at) {
        CultivationLogic.get(p).discover(new Place(p.level().dimension(), at.getBlockPos(), "", null, true).key());
        CultivationLogic.get(p).markChanged();
        if (!at.open && !at.isMaster(p)) {
            CultivationLogic.hint(p, "array_foreign");
            return;
        }
        if (isBroken(p.serverLevel(), at)) Repairs.show(p, at);
        else dev.endlessheavens.map.WorldMap.atArray(p, at);
    }

    static boolean isNear(ServerPlayer p, ArrayEntity at) { return !at.isRemoved() && p.level() == at.getLevel() && p.distanceToSqr(at.middle()) < 64; }

    /** Somewhere around the goal, but at least on the ground. */
    static Vec3 astray(ServerLevel level, BlockPos goal) {
        for (int i = 0; i < 12; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, d = 40 + level.random.nextInt(90);
            BlockPos at = goal.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
            level.getChunk(at);
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at);
            if (at.getY() > level.getMinBuildHeight() + 2 && level.getFluidState(at.below()).isEmpty()) return Vec3.atBottomCenterOf(at);
        }
        return Vec3.atBottomCenterOf(goal).add(0, 0.13, 0);
    }

    private static Portals load(CompoundTag tag, HolderLookup.Provider provider) {
        Portals p = new Portals();
        p.all.addAll(read(tag.getList("places", Tag.TAG_COMPOUND)));
        CompoundTag ways = tag.getCompound("lines2"); // the older lists knew nothing of the sects, or of cities far away, so those arrays feel for the others once more
        for (String key : ways.getAllKeys()) p.ways.put(key, read(ways.getList(key, Tag.TAG_COMPOUND)));
        if (tag.contains("whole")) for (Tag t : tag.getList("whole", Tag.TAG_STRING)) p.whole.add(t.getAsString());
        else { // everything that worked before goes on working
            for (Place q : p.all) p.whole.add(q.key());
            CompoundTag old = tag.getCompound("lines");
            for (String key : old.getAllKeys()) {
                p.whole.add(key);
                for (Place q : read(old.getList(key, Tag.TAG_COMPOUND))) p.whole.add(q.key());
            }
        }
        return p;
    }

    private static List<Place> read(ListTag list) {
        List<Place> places = new ArrayList<>();
        for (Tag t : list) {
            CompoundTag q = (CompoundTag) t;
            places.add(new Place(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(q.getString("dimension"))), BlockPos.of(q.getLong("pos")), q.getString("name"), q.hasUUID("owner") ? q.getUUID("owner") : null, q.getBoolean("open")));
        }
        return places;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.put("places", write(all));
        CompoundTag ways = new CompoundTag();
        this.ways.forEach((key, places) -> ways.put(key, write(places)));
        tag.put("lines2", ways);
        ListTag whole = new ListTag();
        for (String key : this.whole) whole.add(net.minecraft.nbt.StringTag.valueOf(key));
        tag.put("whole", whole);
        return tag;
    }

    private static ListTag write(List<Place> places) {
        ListTag list = new ListTag();
        for (Place q : places) {
            CompoundTag t = new CompoundTag();
            t.putString("dimension", q.dimension.location().toString());
            t.putLong("pos", q.pos.asLong());
            t.putString("name", q.name);
            if (q.owner != null) t.putUUID("owner", q.owner);
            t.putBoolean("open", q.open);
            list.add(t);
        }
        return list;
    }
}
