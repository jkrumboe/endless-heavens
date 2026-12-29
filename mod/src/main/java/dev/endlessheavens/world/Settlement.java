package dev.endlessheavens.world;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.sect.SectLogic;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** A village, town or city with a name and a history of its own. Both follow from where it stands, so nothing has to be saved. The texts are in tools/stories.py. */
public record Settlement(String kind, int sphere, long seed, int x, int z) {
    public static final int EARTH = 0, SKY = 1, STARS = 2, HEAVEN = 3;
    public static final TagKey<Structure> PLACES = TagKey.create(Registries.STRUCTURE, EndlessHeavens.id("places"));
    /** Not a settlement, but candidates() can look for them too. */
    public static final String SECT = "sect";
    public static final int LEGENDS = 12, SKY_LEGENDS = 8, STAR_LEGENDS = 4;

    public Settlement(String kind, boolean above, long seed, int x, int z) { this(kind, above ? SKY : EARTH, seed, x, z); }

    /** Whether this is a place of the Spirit World. */
    public boolean above() { return sphere == SKY; }
    public static int sphere(net.minecraft.world.level.Level level) { return dev.endlessheavens.open.OpenHeaven.is(level) ? HEAVEN : dev.endlessheavens.star.StarSea.is(level) ? STARS : SpiritWorld.is(level) ? SKY : EARTH; }
    private int of(int earth, int sky, int stars) { return sphere == EARTH ? earth : sphere == SKY ? sky : stars; }

    /** The settlement at this position, or null. */
    @Nullable
    public static Settlement at(ServerLevel level, BlockPos pos) { return of(level, level.structureManager().getStructureWithPieceAt(pos, PLACES)); }

    @Nullable
    public static Settlement of(ServerLevel level, StructureStart start) {
        if (!start.isValid() || !(start.getStructure() instanceof SiteStructure s) || s.kind().isEmpty() || !(start.getPieces().getFirst() instanceof SiteStructure.Land land)) return null;
        return new Settlement(s.kind(), s.sphere(), level.getSeed(), land.centre().getX(), land.centre().getZ());
    }

    /** What this kind of place is measured by. Each world begins where the one below ends. */
    public Realm realm() {
        if (sphere == HEAVEN) return Realm.SAINT;
        if (sphere == STARS) return Realm.DOMAIN_LORD;
        return switch (kind) {
            case "village" -> Realm.BODY_TEMPERING;
            case "town" -> above() ? Realm.GOLDEN_CORE : Realm.QI_AWAKENING;
            case "city" -> above() ? Realm.NASCENT_SOUL : Realm.QI_TRANSFORMATION;
            default -> above() ? Realm.DOMAIN_LORD : Realm.GOLDEN_CORE;
        };
    }

    private String sky() { return sphere == EARTH ? "" : sphere == SKY ? "sky_" : sphere == STARS ? "star_" : "open_"; }
    private int pick(int salt, int count) {
        long hash = RandomSupport.mixStafford13(RandomSupport.mixStafford13(RandomSupport.mixStafford13(seed + x * 341873128712L) + z * 132897987541L) + salt);
        return (int) Math.floorMod(hash, (long) count);
    }
    private int legend() { return pick(1, of(LEGENDS, SKY_LEGENDS, STAR_LEGENDS)); }
    private String legendKey() { return "city.endlessheavens." + sky() + "legend." + legend() + "."; }
    /** The two halves of the name, for places where only a text can be kept. */
    public String key() { return legendKey() + "end." + pick(2, 2) + "|city.endlessheavens." + sky() + "name." + pick(3, sphere == EARTH ? 24 : 16); }

    /** Turns what key() returns, or any other language key, into a name. */
    public static MutableComponent named(String key) {
        int cut = key.indexOf('|');
        return cut < 0 ? Component.translatable(key) : Component.translatable(key.substring(0, cut), Component.translatable(key.substring(cut + 1)));
    }

    public MutableComponent name() { return named(key()); }
    public Component kindName() { return Component.translatable("city.endlessheavens." + sky() + "kind." + kind); }
    public Component line() { return Component.translatable("city.endlessheavens.line", kindName(), realm().displayName()); }
    private Component founder() { return Component.translatable("city.endlessheavens." + sky() + "founder." + pick(4, sphere == EARTH ? 12 : 8)); }

    /** How it began, what changed it, and what people talk about today. */
    public List<Component> history() {
        int years = (sphere == HEAVEN ? 40000 : of(120, 2000, 9000)) + pick(5, sphere == EARTH ? 78 : 700) * 10;
        return List.of(Component.translatable(legendKey() + "begin", name(), founder(), String.valueOf(years)), Component.translatable(legendKey() + "turn", name(), founder()),
                Component.translatable("city.endlessheavens." + sky() + "today." + pick(6, sphere == EARTH ? 8 : 6)));
    }

    // --- Finding one ---

    /** One that was found but does not have to be built yet. */
    public record Found(Settlement settlement, ChunkPos chunk, @Nullable BlockPos array) {}

    @Nullable
    public static Found find(ServerLevel level, BlockPos from, int radius, List<String> kinds) {
        if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) return null; // the game would search everything for nothing
        var places = level.registryAccess().registryOrThrow(Registries.STRUCTURE).holders().filter(h -> h.value() instanceof SiteStructure s && s.sphere() == sphere(level) && kinds.contains(s.kind())).toList();
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(places), from, radius, false);
        if (found == null || !(found.getSecond().value() instanceof SiteStructure s)) return null;
        ChunkPos chunk = new ChunkPos(found.getFirst());
        StructureStart start = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(s);
        Settlement there = start == null ? null : of(level, start); // it may have moved aside for a mountain
        if (there != null) return new Found(there, chunk, ((SiteStructure.Land) start.getPieces().getFirst()).array());
        BlockPos middle = chunk.getMiddleBlockPosition(0);
        return new Found(new Settlement(s.kind(), s.sphere(), level.getSeed(), middle.getX(), middle.getZ()), chunk, null);
    }

    /** Every chunk around a place in which one of these kinds could begin, the nearest first. Asking what really begins there costs time, see in(). */
    public static List<ChunkPos> candidates(ServerLevel level, BlockPos from, int reach, List<String> kinds) {
        if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) return List.of();
        ChunkPos middle = new ChunkPos(from);
        Set<ChunkPos> all = new HashSet<>();
        for (var set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement p) || set.value().structures().stream().noneMatch(e -> isOne(level, e.structure().value(), kinds))) continue;
            int n = reach / p.spacing() + 1;
            for (int i = -n; i <= n; i++) for (int k = -n; k <= n; k++) {
                ChunkPos c = p.getPotentialStructureChunk(level.getSeed(), middle.x + i * p.spacing(), middle.z + k * p.spacing());
                if (c.getChessboardDistance(middle) <= reach) all.add(c);
            }
        }
        return all.stream().sorted(Comparator.comparingInt(c -> c.distanceSquared(middle))).toList();
    }

    private static boolean isOne(ServerLevel level, Structure s, List<String> kinds) { return s instanceof SiteStructure t && t.sphere() == sphere(level) && (kinds.contains(t.kind()) || t.kind().isEmpty() && kinds.contains(SECT) && dev.endlessheavens.sect.Sect.byName(t.site()) != null); }

    /** What begins in this chunk, or null. It does not have to be built yet. */
    @Nullable
    public static Found in(ServerLevel level, ChunkPos chunk, List<String> kinds) {
        for (StructureStart start : level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
            Settlement s = isOne(level, start.getStructure(), kinds) ? of(level, start) : null;
            if (s != null) return new Found(s, chunk, ((SiteStructure.Land) start.getPieces().getFirst()).array());
        }
        return null;
    }

    /** The nearest one of these kinds that the player is not already in, or null. */
    @Nullable
    public static Found next(ServerPlayer p, List<String> kinds) {
        ServerLevel level = p.serverLevel();
        Settlement here = at(level, p.blockPosition());
        Found next = find(level, p.blockPosition(), 10, kinds);
        if (next == null || !next.settlement.equals(here)) return next;
        return Stream.of(p.blockPosition().east(700), p.blockPosition().west(700), p.blockPosition().south(700), p.blockPosition().north(700))
                .map(from -> find(level, from, 6, kinds)).filter(f -> f != null && !f.settlement.equals(here)).min(Comparator.comparingDouble(f -> p.distanceToSqr(f.settlement.x, p.getY(), f.settlement.z))).orElse(null);
    }

    /** Points the way to the nearest great city that the player is not already in. Returns its name, or null. */
    @Nullable
    public static Component track(ServerPlayer p) {
        Found next = next(p, List.of("city", "capital"));
        if (next == null) return null;
        SectLogic.track(p, new BlockPos(next.settlement.x, p.getBlockY(), next.settlement.z), next.settlement.key());
        return next.settlement.name();
    }
}
