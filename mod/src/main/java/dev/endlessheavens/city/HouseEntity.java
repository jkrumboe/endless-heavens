package dev.endlessheavens.city;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.story.Saga.Spot;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A house that can belong to somebody. The generator (tools/estates.py) writes how large it is and where things can be added, seen from the plaque:
 * the first number goes clockwise from where the plaque looks, the second up, the third outwards.
 */
public class HouseEntity extends BlockEntity {
    /** Everything that can be added. */
    public enum Upgrade {
        GARDEN(15), STRONGROOM(20), WORKSHOP(40), GATHERING(60), KEEPER(30), LODGERS(40);
        private final int price;
        Upgrade(int price) { this.price = price; }
        public int price(int tier) { return price * (tier + 1); }
        public String key() { return "house.endlessheavens." + name().toLowerCase(java.util.Locale.ROOT); }
    }
    /** All houses in loaded chunks. */
    private static final Map<Level, Map<BlockPos, HouseEntity>> LOADED = new WeakHashMap<>();

    int tier;
    @Nullable UUID owner;
    String ownerName = "";
    final Set<Upgrade> upgrades = EnumSet.noneOf(Upgrade.class);
    /** Days on which something was last done here. */
    long rentDay, gardenDay, mealDay = -1;
    /** {smallest, largest} for each direction. */
    private int[] bounds = {-6, 6, -2, 8, -16, 0};
    private final Map<Upgrade, int[]> slots = new EnumMap<>(Upgrade.class);
    @Nullable UUID keeper;
    /** The middle of the bed of herbs, once there is one. */
    @Nullable BlockPos gardenAt;

    public HouseEntity(BlockPos pos, BlockState state) { super(ModBlocks.HOUSE_ENTITY.get(), pos, state); }

    public int tier() { return tier; }
    @Nullable public UUID owner() { return owner; }
    public Set<Upgrade> upgrades() { return upgrades; }
    public Component displayName() { return Component.translatable("house.endlessheavens." + tier); }

    // --- Where things are ---

    private Direction out() { return getBlockState().getValue(HousePlaque.FACING); }

    BlockPos at(int side, int up, int out) { return worldPosition.relative(out().getClockWise(), side).above(up).relative(out(), out); }

    public boolean contains(BlockPos pos) {
        BlockPos d = pos.subtract(worldPosition);
        Direction out = out(), side = out.getClockWise();
        int a = d.getX() * side.getStepX() + d.getZ() * side.getStepZ(), c = d.getX() * out.getStepX() + d.getZ() * out.getStepZ();
        return a >= bounds[0] && a <= bounds[1] && d.getY() >= bounds[2] && d.getY() <= bounds[3] && c >= bounds[4] && c <= bounds[5];
    }

    /** The place that was meant for it, or, if somebody has built there, the nearest free one inside. */
    BlockPos slot(Upgrade u) {
        int[] s = slots.get(u);
        BlockPos wanted = s == null || s.length < 3 ? at((bounds[0] + bounds[1]) / 2, -1, bounds[4] + 5) : at(s[0], s[1], s[2]);
        if (isFree(wanted)) return wanted;
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(wanted.offset(-12, -2, -12), wanted.offset(12, 3, 12))) {
            if (contains(p) && isFree(p) && (best == null || p.distSqr(wanted) < best.distSqr(wanted))) best = p.immutable();
        }
        return best == null ? wanted : best;
    }
    private boolean isFree(BlockPos p) { return level.getBlockState(p).canBeReplaced() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP); }

    /** For houses that were not generated. */
    public void survey(int tier, int... bounds) {
        this.tier = tier;
        this.bounds = bounds;
        setChanged();
    }
    public void slot(Upgrade u, int side, int up, int out) { slots.put(u, new int[] {side, up, out}); }

    // --- Living here ---

    static void tick(Level level, BlockPos pos, BlockState state, HouseEntity e) {
        if (level.getGameTime() % 40 != Math.floorMod(pos.asLong(), 40L) || e.owner == null || !(level instanceof ServerLevel l)) return;
        if (!e.upgrades.contains(Upgrade.KEEPER) || l.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 48, false) == null) return;
        if (e.keeper != null && l.getEntity(e.keeper) instanceof Citizen c && c.isAlive()) return;
        Citizen c = Citizen.actor(l, "steward", Component.translatable("role.endlessheavens.keeper"), e.slot(Upgrade.KEEPER), Citizen.Errand.KEEPER, null);
        c.setHouse(pos);
        e.keeper = c.getUUID();
    }

    void dismissKeeper() {
        if (keeper != null && level instanceof ServerLevel l && l.getEntity(keeper) instanceof Citizen c) c.discard();
        keeper = null;
    }

    /** The place this house stands in. */
    Spot spot() {
        if (!(level instanceof ServerLevel l)) return Spot.NOWHERE;
        var here = dev.endlessheavens.world.Settlement.at(l, worldPosition);
        return here == null ? Spot.NOWHERE : Spot.of(here, l.dimension().location().toString(), worldPosition.getY());
    }

    /** The house that somebody owns at this place, or null. */
    @Nullable
    public static HouseEntity ownedAt(Level level, BlockPos pos) { return owned(level, pos); }
    @Nullable
    static HouseEntity owned(Level level, BlockPos pos) {
        for (HouseEntity e : LOADED.getOrDefault(level, Map.of()).values()) if (e.owner != null && !e.isRemoved() && e.contains(pos)) return e;
        return null;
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

    // --- Saving ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Tier", tier);
        tag.putIntArray("Bounds", bounds);
        CompoundTag s = new CompoundTag();
        slots.forEach((u, at) -> s.putIntArray(u.name(), at));
        tag.put("Slots", s);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
        int bits = 0;
        for (Upgrade u : upgrades) bits |= 1 << u.ordinal();
        tag.putInt("Upgrades", bits);
        tag.putLong("RentDay", rentDay);
        tag.putLong("GardenDay", gardenDay);
        tag.putLong("MealDay", mealDay);
        if (gardenAt != null) tag.putLong("GardenAt", gardenAt.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tier = Mth.clamp(tag.getInt("Tier"), 0, 2);
        if (tag.getIntArray("Bounds").length == 6) bounds = tag.getIntArray("Bounds");
        slots.clear();
        for (Upgrade u : Upgrade.values()) if (tag.getCompound("Slots").getIntArray(u.name()).length == 3) slots.put(u, tag.getCompound("Slots").getIntArray(u.name()));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        upgrades.clear();
        for (Upgrade u : Upgrade.values()) if ((tag.getInt("Upgrades") >> u.ordinal() & 1) != 0) upgrades.add(u);
        rentDay = tag.getLong("RentDay");
        gardenDay = tag.getLong("GardenDay");
        mealDay = tag.contains("MealDay") ? tag.getLong("MealDay") : -1;
        gardenAt = tag.contains("GardenAt") ? BlockPos.of(tag.getLong("GardenAt")) : null;
    }
}
