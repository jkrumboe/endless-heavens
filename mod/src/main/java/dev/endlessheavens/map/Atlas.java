package dev.endlessheavens.map;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.Portals;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.Site;
import dev.endlessheavens.world.SiteStructure;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Every village, city and sect that somebody has seen or heard of, and who has been where. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Atlas extends SavedData {
    private static final SavedData.Factory<Atlas> FACTORY = new SavedData.Factory<>(Atlas::new, Atlas::load);

    /** kind: village, town, city, capital, sect or ruin. name: a language key, see Settlement.named. turned: a Rotation. array: null if there is none. */
    public record Spot(ResourceKey<Level> dimension, BlockPos centre, String kind, String site, int turned, String name, @Nullable BlockPos array) {
        public String key() { return dimension.location() + "/" + centre.getX() + "/" + centre.getZ(); }
        public Component title() { return Settlement.named(name); }
        public Rotation rotation() { return Rotation.values()[Math.floorMod(turned, 4)]; }
        /** Where a sign of its plan is in the world. */
        public BlockPos at(Site.Mark m) { return centre.offset(new BlockPos(m.x(), 0, m.z()).rotate(rotation())); }
    }

    private final Map<String, Spot> spots = new LinkedHashMap<>();
    private final Map<UUID, Set<String>> seen = new HashMap<>();

    public static Atlas get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "endlessheavens_atlas"); }

    /** Puts a place on the map. Returns null for everything that is not drawn there. */
    @Nullable
    public static Spot note(ServerLevel level, StructureStart start) {
        if (!start.isValid() || !(start.getStructure() instanceof SiteStructure s) || !(start.getPieces().getFirst() instanceof SiteStructure.Land land)) return null;
        Sect sect = Portals.sectOf(start);
        Settlement town = Settlement.of(level, start);
        String name = town != null ? town.key() : sect != null ? "sect.endlessheavens." + sect.getSerializedName() : "place.endlessheavens." + s.site();
        return get(level.getServer()).put(new Spot(level.dimension(), land.centre(), town != null ? town.kind() : sect != null ? "sect" : "ruin", land.site(), land.turned(), name, land.array()));
    }

    public Spot put(Spot spot) {
        if (!spot.equals(spots.put(spot.key(), spot))) setDirty();
        return spot;
    }

    /** Returns whether this is new to them. */
    public boolean see(ServerPlayer p, Spot spot) {
        boolean news = seen.computeIfAbsent(p.getUUID(), u -> new HashSet<>()).add(spot.key());
        if (news) setDirty();
        return news;
    }

    public boolean hasSeen(ServerPlayer p, Spot spot) { return seen.getOrDefault(p.getUUID(), Set.of()).contains(spot.key()); }
    public List<Spot> all() { return List.copyOf(spots.values()); }

    /** The place whose array this is, or null. */
    @Nullable
    public Spot at(ResourceKey<Level> dimension, BlockPos array) {
        for (Spot s : spots.values()) if (array.equals(s.array) && s.dimension.equals(dimension)) return s;
        return null;
    }

    /** What the player stands in, or null. */
    @Nullable
    public static Spot here(ServerPlayer p) { return note(p.serverLevel(), p.serverLevel().structureManager().getStructureWithPieceAt(p.blockPosition(), Settlement.PLACES)); }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        SpatialTravel.tick(p);
        if (p.tickCount % 40 != 21) return;
        Waypoint.check(p);
        Spot here = here(p);
        if (here != null) get(p.server).see(p, here);
    }

    private static Atlas load(CompoundTag tag, HolderLookup.Provider provider) {
        Atlas a = new Atlas();
        for (Tag t : tag.getList("spots", Tag.TAG_COMPOUND)) {
            CompoundTag s = (CompoundTag) t;
            Spot spot = new Spot(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(s.getString("world"))), BlockPos.of(s.getLong("at")), s.getString("kind"), s.getString("site"), s.getInt("turned"),
                    s.getString("name"), s.contains("array") ? BlockPos.of(s.getLong("array")) : null);
            if (spot.site.isEmpty() || Site.exists(spot.site)) a.spots.put(spot.key(), spot);
        }
        CompoundTag seen = tag.getCompound("seen");
        for (String who : seen.getAllKeys()) {
            Set<String> set = new HashSet<>();
            for (Tag t : seen.getList(who, Tag.TAG_STRING)) set.add(t.getAsString());
            a.seen.put(UUID.fromString(who), set);
        }
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Spot s : spots.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("world", s.dimension.location().toString());
            t.putLong("at", s.centre.asLong());
            t.putString("kind", s.kind);
            t.putString("site", s.site);
            t.putInt("turned", s.turned);
            t.putString("name", s.name);
            if (s.array != null) t.putLong("array", s.array.asLong());
            list.add(t);
        }
        tag.put("spots", list);
        CompoundTag all = new CompoundTag();
        seen.forEach((who, keys) -> {
            ListTag l = new ListTag();
            for (String k : keys) l.add(StringTag.valueOf(k));
            all.put(who.toString(), l);
        });
        tag.put("seen", all);
        return tag;
    }
}
