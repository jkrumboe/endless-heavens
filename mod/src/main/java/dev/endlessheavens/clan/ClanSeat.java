package dev.endlessheavens.clan;

import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.story.Saga.Spot;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** The altar with the tablets of the ancestors. It knows which family lives in this manor, hangs its signs and calls its people. */
public class ClanSeat extends BlockEntity {
    /** All manors in loaded chunks. */
    private static final Map<Level, Map<BlockPos, ClanSeat>> LOADED = new WeakHashMap<>();

    @Nullable private Clan clan;
    /** In a capital the rival family lives in the same city. */
    private boolean second;
    private int realm = -1;
    /** {smallest, largest} for each direction, counted like the places of the people: sideways, up, out. */
    private int[] bounds = {-6, 6, -4, 20, -12, 12};
    private final Map<String, int[]> places = new HashMap<>();
    /** The day on which everybody was last called. */
    private long called = -1;

    public ClanSeat(BlockPos pos, BlockState state) { super(ModBlocks.CLAN_SEAT.get(), pos, state); }

    @Nullable public Clan clan() { return clan; }

    /** For manors that were not generated. */
    public void settle(Clan clan, Realm realm, int[] bounds, Map<String, int[]> places) {
        this.clan = clan;
        this.realm = realm.ordinal();
        this.bounds = bounds;
        this.places.clear();
        this.places.putAll(places);
        setChanged();
    }

    private Direction out() { return getBlockState().getValue(ClanTablet.FACING); }
    public int[] bounds() { return bounds; }
    public BlockPos at(int side, int up, int out) { return worldPosition.relative(out().getClockWise(), side).above(up).relative(out(), out); }

    static void tick(Level level, BlockPos pos, BlockState state, ClanSeat e) {
        if (level.getGameTime() % 40 != Math.floorMod(pos.asLong(), 40L) || !(level instanceof ServerLevel l)) return;
        if (l.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 64, false) == null) return;
        if (e.clan == null && !e.identify(l)) return;
        if (e.called != CityLogic.day(l)) e.call(l);
    }

    private boolean identify(ServerLevel level) {
        Settlement here = Settlement.at(level, worldPosition);
        if (here == null) return false;
        clan = Clan.of(Spot.of(here, level.dimension().location().toString(), worldPosition.getY()));
        if (clan == null) clan = Clan.SHEN;
        if (second) clan = clan.rival();
        realm = Math.min(5, here.realm().ordinal() + 1);
        setChanged();
        return true;
    }

    /** Hangs the colours of the family and fills the places that are empty. */
    private void call(ServerLevel level) {
        BlockPos a = at(bounds[0], bounds[2], bounds[4]), b = at(bounds[1], bounds[3], bounds[5]);
        if (!level.hasChunksAt(a, b)) return;
        if (called < 0) for (BlockPos p : BlockPos.betweenClosed(a, b)) {
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (s.getBlock() instanceof ClanBanner) level.setBlock(p, s.setValue(ClanBanner.CLAN, clan.ordinal()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            else if (isSign(s)) level.setBlock(p, copy(s, DecoBlocks.ALL.get(clan.id() + "_emblem").get().defaultBlockState()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        called = CityLogic.day(level);
        setChanged();
        var home = level.getEntitiesOfClass(ClanMember.class, net.minecraft.world.phys.AABB.encapsulatingFullBlocks(a, b).inflate(16), m -> m.isAlive() && m.clan() == clan);
        places.forEach((name, at) -> {
            ClanMember.Role role = name.startsWith("DISCIPLE") ? ClanMember.Role.DISCIPLE : ClanMember.Role.valueOf(name);
            BlockPos where = at(at[0], at[1], at[2]);
            if (home.stream().anyMatch(m -> m.role() == role && (role != ClanMember.Role.DISCIPLE || m.getRestrictCenter().equals(where)))) return;
            int r = switch (role) { case PATRIARCH -> realm + 1; case HEIR, STEWARD -> realm; default -> realm - 1; };
            ClanMember.add(level, clan, role, Realm.byIndex(Mth.clamp(r, 0, 5)), where, out().toYRot(), Math.floorMod(where.asLong() * 31 >> 3, 97));
        });
    }

    private static boolean isSign(BlockState s) {
        for (Clan c : Clan.values()) if (s.is(DecoBlocks.ALL.get(c.id() + "_emblem").get())) return true;
        return false;
    }
    private static BlockState copy(BlockState from, BlockState to) {
        for (Property<?> p : from.getProperties()) if (to.hasProperty(p)) to = copy(from, to, p);
        return to;
    }
    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> p) { return to.setValue(p, from.getValue(p)); }

    /** The nearest manor around a place, of one family or of any. */
    @Nullable
    public static ClanSeat near(Level level, BlockPos pos, int reach, @Nullable Clan clan) {
        ClanSeat best = null;
        for (ClanSeat e : LOADED.getOrDefault(level, Map.of()).values()) {
            if (e.isRemoved() || e.worldPosition.distSqr(pos) > (double) reach * reach || best != null && e.worldPosition.distSqr(pos) > best.worldPosition.distSqr(pos)) continue;
            if (e.clan == null && level instanceof ServerLevel l) e.identify(l);
            if (clan == null || e.clan == clan) best = e;
        }
        return best;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (!level.isClientSide) LOADED.computeIfAbsent(level, l -> new HashMap<>()).put(worldPosition, this);
    }
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && LOADED.containsKey(level)) LOADED.get(level).remove(worldPosition, this);
    }
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null && !level.isClientSide) LOADED.computeIfAbsent(level, l -> new HashMap<>()).put(worldPosition, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (clan != null) tag.putString("Clan", clan.id());
        tag.putBoolean("Second", second);
        if (realm >= 0) Realm.byIndex(realm).save(tag, "Realm");
        tag.putIntArray("Bounds", bounds);
        CompoundTag t = new CompoundTag();
        places.forEach(t::putIntArray);
        tag.put("Places", t);
        tag.putLong("Called", called);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        clan = Clan.byName(tag.getString("Clan"));
        second = tag.getBoolean("Second");
        realm = tag.contains("Realm", net.minecraft.nbt.Tag.TAG_STRING) ? Realm.load(tag, "Realm").ordinal() : tag.contains("Realm") ? tag.getInt("Realm") : -1;
        if (tag.getIntArray("Bounds").length == 6) bounds = tag.getIntArray("Bounds");
        places.clear();
        CompoundTag t = tag.getCompound("Places");
        for (String k : t.getAllKeys()) if (t.contains(k, Tag.TAG_INT_ARRAY) && t.getIntArray(k).length == 3) places.put(k, t.getIntArray(k));
        called = tag.contains("Called") ? tag.getLong("Called") : -1;
    }
}
