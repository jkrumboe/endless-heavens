package dev.endlessheavens.array;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.sect.Dialogue;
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
    private static final List<String> CONNECTED = List.of("town", "city", "capital");
    private static final int WAYS = 6;
    private final List<Place> all = new ArrayList<>();
    /** The places that a public array was connected with when it was built. Nobody has to have been there. */
    private final Map<String, List<Place>> ways = new HashMap<>();

    /** name: as text that can be saved, see nameOf. */
    public record Place(ResourceKey<Level> dimension, BlockPos pos, String name, @Nullable UUID owner, boolean open) {
        boolean isAt(ResourceKey<Level> d, BlockPos p) { return dimension.equals(d) && pos.equals(p); }
        String key() { return "portal/" + dimension.location() + "/" + pos.asLong(); }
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
        if (town != null) return town.name();
        return Component.translatable("message.endlessheavens.portal_place", Component.translatable(level.getBiome(pos).unwrapKey().map(k -> k.location().toLanguageKey("biome")).orElse("?")), pos.getX(), pos.getZ());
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
    private static final int REACH = 130;

    /** A public array that still feels for the others: one chunk in every tick, so that nobody notices. */
    private static final class Search {
        final List<ChunkPos> left;
        final Map<BlockPos, Place> found = new HashMap<>();
        Search(List<ChunkPos> left) { this.left = new ArrayList<>(left); }
    }
    private final Map<String, Search> searches = new HashMap<>();

    /** One step. Returns what was found once it is complete, or null. */
    @Nullable
    private List<Place> feel(ServerLevel level, BlockPos pos) {
        String key = new Place(level.dimension(), pos, "", null, true).key();
        List<Place> known = ways.get(key);
        if (known != null) return known;
        Search s = searches.computeIfAbsent(key, k -> new Search(Settlement.candidates(level, pos, REACH, CONNECTED)));
        if (!s.left.isEmpty() && s.found.size() < WAYS) {
            Settlement.Found f = Settlement.in(level, s.left.removeFirst(), CONNECTED);
            if (f != null && f.array() != null && !f.array().equals(pos)) s.found.put(f.array(), new Place(level.dimension(), f.array(), Component.Serializer.toJson(f.settlement().name(), level.registryAccess()), null, true));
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
        while (known == null) known = p.feel(level, pos);
        return known;
    }

    /** Everything somebody can choose at this array. */
    static List<Place> choices(ServerPlayer p, ArrayEntity at) {
        List<Place> places = new ArrayList<>(known(p, at.getBlockPos()));
        if (at.isPublicProperty()) for (Place q : connected(p.serverLevel(), at.getBlockPos())) if (places.stream().noneMatch(o -> o.isAt(q.dimension, q.pos))) places.add(q);
        places.sort(Comparator.comparing((Place q) -> !q.dimension.equals(p.level().dimension())).thenComparingDouble(q -> q.pos.distSqr(p.blockPosition())));
        return places;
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
        Dialogue.open(p, null, at.kind().displayName(), page(p, at, 0));
    }

    private static boolean isNear(ServerPlayer p, ArrayEntity at) { return !at.isRemoved() && p.level() == at.getLevel() && p.distanceToSqr(at.middle()) < 64; }

    private static Dialogue.Page page(ServerPlayer p, ArrayEntity at, int from) {
        List<Place> places = choices(p, at);
        int most = at.owner != null && at.isMaster(p) ? 4 : 5; // with more answers they stand in two columns, and there the price is cut off
        Dialogue.Page page = Dialogue.Page.of(places.isEmpty() ? "portal.none" : "portal", at.placeName(), places.size(), Purse.count(p));
        for (Place q : places.subList(Math.min(from, places.size()), Math.min(places.size(), from + most))) {
            int price = price(p, q);
            Component name = Component.Serializer.fromJson(q.name, p.registryAccess());
            Component where = q.dimension.equals(p.level().dimension()) ? Component.translatable("dialogue.endlessheavens.portal.blocks", Math.round(Math.sqrt(q.pos.distSqr(p.blockPosition()))))
                    : Component.translatable(q.dimension == dev.endlessheavens.open.OpenHeaven.KEY ? "place.endlessheavens.open_heaven" : q.dimension == dev.endlessheavens.star.StarSea.KEY ? "place.endlessheavens.star_sea" : q.dimension == SpiritWorld.KEY ? "place.endlessheavens.spirit_world" : "dialogue.endlessheavens.portal.below");
            if (!CultivationLogic.get(p).hasDiscovered(q.key()) && !p.getUUID().equals(q.owner)) where = Component.translatable("dialogue.endlessheavens.portal.new", where);
            Component far = where;
            page.option(Component.translatable("dialogue.endlessheavens.portal.go", name, far, price), p.isCreative() || Purse.count(p) >= price, at.kind().stack(), r -> {
                if (isNear(r, at) && at.leaving == 0 && (r.isCreative() || Purse.take(r, price))) at.depart(r, q, r.isCreative() ? 0 : price);
                return null;
            });
        }
        if (places.size() > from + most) page.option("portal.more", r -> page(r, at, from + most));
        else if (from > 0) page.option("portal.first", r -> page(r, at, 0));
        if (at.owner != null && at.isMaster(p)) page.option(at.open ? "portal.close" : "portal.open", r -> {
            if (isNear(r, at)) at.setOpen(!at.open);
            return page(r, at, 0);
        });
        return page.leave();
    }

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
        CompoundTag ways = tag.getCompound("ways");
        for (String key : ways.getAllKeys()) p.ways.put(key, read(ways.getList(key, Tag.TAG_COMPOUND)));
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
        tag.put("ways", ways);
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
