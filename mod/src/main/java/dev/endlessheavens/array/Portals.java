package dev.endlessheavens.array;

import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** All teleportation arrays of the world. Whoever has stood at one, or belongs to the sect it belongs to, can travel there from any other. */
public final class Portals extends SavedData {
    private static final int PER_PAGE = 8;
    private static final SavedData.Factory<Portals> FACTORY = new SavedData.Factory<>(Portals::new, Portals::load);
    private final List<Place> all = new ArrayList<>();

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
        return get(p.server).all.stream().filter(q -> !q.isAt(p.level().dimension(), except) && (q.dimension != SpiritWorld.KEY || c.hasDiscovered(SpiritWorld.ARRIVED))
                        && (p.getUUID().equals(q.owner) || q.owner != null && sect != null && sect.members.containsKey(q.owner) || q.open && c.hasDiscovered(q.key())))
                .sorted(Comparator.comparing((Place q) -> !q.dimension.equals(p.level().dimension())).thenComparingDouble(q -> q.pos.distSqr(p.blockPosition()))).toList();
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
        List<Place> places = known(p, at.getBlockPos());
        Dialogue.Page page = Dialogue.Page.of(places.isEmpty() ? "portal.none" : "portal", at.placeName(), places.size(), Purse.count(p));
        for (Place q : places.subList(Math.min(from, places.size()), Math.min(places.size(), from + PER_PAGE))) {
            int price = price(p, q);
            Component name = Component.Serializer.fromJson(q.name, p.registryAccess());
            Component where = q.dimension.equals(p.level().dimension()) ? Component.translatable("dialogue.endlessheavens.portal.blocks", Math.round(Math.sqrt(q.pos.distSqr(p.blockPosition()))))
                    : Component.translatable(q.dimension == SpiritWorld.KEY ? "place.endlessheavens.spirit_world" : "dialogue.endlessheavens.portal.below");
            page.option(Component.translatable("dialogue.endlessheavens.portal.go", name, where, price), p.isCreative() || Purse.count(p) >= price, at.kind().stack(), r -> {
                if (isNear(r, at) && at.leaving == 0 && (r.isCreative() || Purse.take(r, price))) at.depart(r, q, r.isCreative() ? 0 : price);
                return null;
            });
        }
        if (places.size() > from + PER_PAGE) page.option("portal.more", r -> page(r, at, from + PER_PAGE));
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
        for (Tag t : tag.getList("places", Tag.TAG_COMPOUND)) {
            CompoundTag q = (CompoundTag) t;
            p.all.add(new Place(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(q.getString("dimension"))), BlockPos.of(q.getLong("pos")), q.getString("name"), q.hasUUID("owner") ? q.getUUID("owner") : null, q.getBoolean("open")));
        }
        return p;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Place q : all) {
            CompoundTag t = new CompoundTag();
            t.putString("dimension", q.dimension.location().toString());
            t.putLong("pos", q.pos.asLong());
            t.putString("name", q.name);
            if (q.owner != null) t.putUUID("owner", q.owner);
            t.putBoolean("open", q.open);
            list.add(t);
        }
        tag.put("places", list);
        return tag;
    }
}
