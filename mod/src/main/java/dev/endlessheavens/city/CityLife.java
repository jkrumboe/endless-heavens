package dev.endlessheavens.city;

import dev.endlessheavens.story.Saga.Spot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;

/** What the cities think of one player, and what the player does there: work, houses, enemies made at auctions. Saved with the cultivation. */
public final class CityLife {
    public static final int LOWEST = -100, HIGHEST = 300;

    /** One settlement, as it knows this player. */
    public static final class Town {
        public final Spot spot;
        public int repute;
        /** The highest standing ever reached, so that every gift is given only once. */
        public int best;
        public int jobsDone;
        /** Which of today's jobs are taken, one bit each. */
        int taken;
        long day = -1;
        /** The last festival that was seen, and the last one that was won. */
        public long feastSeen = -1, feastDone = -1;

        Town(Spot spot) { this.spot = spot; }

        public void add(int amount) { repute = Mth.clamp(repute + amount, LOWEST, HIGHEST); }
        public int tier() { return tierOf(repute); }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.put("spot", spot.save());
            tag.putInt("repute", repute);
            tag.putInt("best", best);
            tag.putInt("jobsDone", jobsDone);
            tag.putInt("taken", taken);
            tag.putLong("day", day);
            tag.putLong("feastSeen", feastSeen);
            tag.putLong("feastDone", feastDone);
            return tag;
        }
        static Town load(CompoundTag tag) {
            Town t = new Town(Spot.load(tag.getCompound("spot")));
            t.repute = tag.getInt("repute");
            t.best = tag.getInt("best");
            t.jobsDone = tag.getInt("jobsDone");
            t.taken = tag.getInt("taken");
            t.day = tag.getLong("day");
            t.feastSeen = tag.getLong("feastSeen");
            t.feastDone = tag.getLong("feastDone");
            return t;
        }
    }

    /** From -1, unwelcome, to 4, honorary citizen. */
    public static final int[] STEPS = {20, 60, 130, 240};
    public static int tierOf(int repute) {
        if (repute <= -20) return -1;
        int tier = 0;
        for (int s : STEPS) if (repute >= s) tier++;
        return tier;
    }

    public record House(BlockPos pos, String world, String town, int tier) {}

    /** Somebody who lost an auction to the player and did not take it well. temper: 0 proud, 1 quiet, 2 rich. */
    public record Grudge(int who, int temper, int price, CompoundTag lot) {}

    public final Map<String, Town> towns = new LinkedHashMap<>();
    public final List<Job> jobs = new ArrayList<>();
    public final List<House> houses = new ArrayList<>();
    @Nullable public Grudge grudge;
    /** Citizens who have had enough of the player for today. */
    final Set<String> met = new HashSet<>();
    long metDay = -1;

    /** Where a festival race leads next. Only the HUD needs it, and it is never kept. */
    @Nullable public BlockPos gate;
    public int gatesLeft;

    public Town town(Spot spot) { return towns.computeIfAbsent(key(spot), k -> new Town(spot)); }
    static String key(Spot spot) { return spot.world() + "/" + spot.id(); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag all = new ListTag(), work = new ListTag(), homes = new ListTag(), names = new ListTag();
        towns.values().forEach(t -> all.add(t.save()));
        jobs.forEach(j -> work.add(j.save()));
        for (House h : houses) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", h.pos.asLong());
            t.putString("world", h.world);
            t.putString("town", h.town);
            t.putInt("tier", h.tier);
            homes.add(t);
        }
        met.stream().sorted().forEach(m -> names.add(net.minecraft.nbt.StringTag.valueOf(m)));
        tag.put("towns", all);
        tag.put("jobs", work);
        tag.put("houses", homes);
        tag.put("met", names);
        tag.putLong("metDay", metDay);
        if (grudge != null) {
            CompoundTag t = new CompoundTag();
            t.putInt("who", grudge.who);
            t.putInt("temper", grudge.temper);
            t.putInt("price", grudge.price);
            t.put("lot", grudge.lot);
            tag.put("grudge", t);
        }
        if (gate != null) {
            tag.putLong("gate", gate.asLong());
            tag.putInt("gatesLeft", gatesLeft);
        }
        return tag;
    }

    public static CityLife load(CompoundTag tag) {
        CityLife c = new CityLife();
        for (Tag t : tag.getList("towns", Tag.TAG_COMPOUND)) {
            Town town = Town.load((CompoundTag) t);
            c.towns.put(key(town.spot), town);
        }
        for (Tag t : tag.getList("jobs", Tag.TAG_COMPOUND)) c.jobs.add(Job.load((CompoundTag) t));
        for (Tag t : tag.getList("houses", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag h) c.houses.add(new House(BlockPos.of(h.getLong("pos")), h.getString("world"), h.getString("town"), h.getInt("tier")));
        for (Tag t : tag.getList("met", Tag.TAG_STRING)) c.met.add(t.getAsString());
        if (tag.contains("metDay")) c.metDay = tag.getLong("metDay");
        if (tag.contains("grudge")) {
            CompoundTag t = tag.getCompound("grudge");
            c.grudge = new Grudge(t.getInt("who"), t.getInt("temper"), t.getInt("price"), t.getCompound("lot"));
        }
        if (tag.contains("gate")) {
            c.gate = BlockPos.of(tag.getLong("gate"));
            c.gatesLeft = tag.getInt("gatesLeft");
        }
        return c;
    }
}
