package dev.endlessheavens.craft;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;

/** What a player knows about the crafts. Saved with the cultivation. */
public final class Artisan {
    /** Somebody wants something made: which recipe, how good, how many, and what they pay. */
    public record Order(int recipe, int quality, int count, int stones, int customer, boolean done) {
        Order finished() { return new Order(recipe, quality, count, stones, customer, true); }
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("o", new int[] {recipe, quality, count, stones, customer, done ? 1 : 0});
            return tag;
        }
        static Order load(CompoundTag tag) {
            int[] o = tag.getIntArray("o");
            return o.length < 6 ? null : new Order(o[0], Mth.clamp(o[1], 0, 3), o[2], o[3], o[4], o[5] == 1);
        }
    }

    public static final class Skill {
        public int rank;
        public float xp;
        /** Something fine and difficult has been made on this rank. Without it nobody is promoted. */
        public boolean masterpiece;
        public int failures;
        public long orderDay = -1;
        public List<Order> orders = new ArrayList<>();

        public boolean needsMasterpiece() { return rank > 0 && rank < Craft.LAST_RANK && !masterpiece; }

        /** Returns whether a new rank was reached. */
        boolean learn(float amount) {
            if (rank >= Craft.LAST_RANK) return false;
            xp = Math.min(xp + amount, Craft.needed(rank));
            if (xp < Craft.needed(rank) || needsMasterpiece()) return false;
            rank++;
            xp = 0;
            masterpiece = false;
            return true;
        }
    }

    private static final int[] PRACTICE = {1, 4, 9, 18, 35};
    private final Skill[] skills = {new Skill(), new Skill(), new Skill()};
    /** How often each recipe has succeeded. */
    private final Map<String, Integer> made = new HashMap<>();
    private final Set<Secret> secrets = EnumSet.noneOf(Secret.class);
    /** Ingredients whose right heat is known. */
    private final Set<String> tasted = new TreeSet<>();

    public Skill skill(Craft craft) { return skills[craft.ordinal()]; }
    public boolean knows(Secret s) { return secrets.contains(s); }
    public Set<Secret> secrets() { return secrets; }
    public int made(String recipe) { return made.getOrDefault(recipe, 0); }
    void count(String recipe) { made.merge(recipe, 1, Integer::sum); }

    /** 0 to 5: how well the hands know this recipe. */
    public int practice(String recipe) {
        int n = made(recipe), p = 0;
        while (p < PRACTICE.length && n >= PRACTICE[p]) p++;
        return p;
    }

    public boolean hasTasted(Item item) { return knows(Secret.BITTER_TONGUE) || tasted.contains(BuiltInRegistries.ITEM.getKey(item).toString()); }
    boolean taste(Item item) { return tasted.add(BuiltInRegistries.ITEM.getKey(item).toString()); }

    public int bits() {
        int bits = 0;
        for (Secret s : secrets) bits |= 1 << s.ordinal();
        return bits;
    }

    /** Chance in percent that something is left over: another pill, or part of the metal. */
    public int thrift(Craft craft, String recipe) { return Math.min(50, 4 * skill(craft).rank + 6 * practice(recipe)); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        for (Craft craft : Craft.values()) {
            Skill s = skill(craft);
            CompoundTag t = new CompoundTag();
            t.putInt("rank", s.rank);
            t.putFloat("xp", s.xp);
            t.putBoolean("masterpiece", s.masterpiece);
            t.putInt("failures", s.failures);
            t.putLong("day", s.orderDay);
            ListTag orders = new ListTag();
            s.orders.forEach(o -> orders.add(o.save()));
            t.put("orders", orders);
            tag.put(craft.id(), t);
        }
        CompoundTag counts = new CompoundTag();
        made.forEach(counts::putInt);
        tag.put("made", counts);
        ListTag known = new ListTag(), heats = new ListTag();
        secrets.forEach(s -> known.add(StringTag.valueOf(s.id())));
        tasted.forEach(s -> heats.add(StringTag.valueOf(s)));
        tag.put("secrets", known);
        tag.put("tasted", heats);
        return tag;
    }

    public static Artisan load(CompoundTag tag) {
        Artisan a = new Artisan();
        for (Craft craft : Craft.values()) {
            CompoundTag t = tag.getCompound(craft.id());
            Skill s = a.skill(craft);
            s.rank = Mth.clamp(t.getInt("rank"), 0, Craft.LAST_RANK);
            s.xp = t.getFloat("xp");
            s.masterpiece = t.getBoolean("masterpiece");
            s.failures = t.getInt("failures");
            s.orderDay = t.contains("day") ? t.getLong("day") : -1;
            for (Tag o : t.getList("orders", Tag.TAG_COMPOUND)) {
                Order order = Order.load((CompoundTag) o);
                if (order != null) s.orders.add(order);
            }
        }
        CompoundTag counts = tag.getCompound("made");
        for (String key : counts.getAllKeys()) a.made.put(key, counts.getInt(key));
        for (Tag s : tag.getList("secrets", Tag.TAG_STRING)) for (Secret secret : Secret.values()) if (secret.id().equals(s.getAsString())) a.secrets.add(secret);
        for (Tag s : tag.getList("tasted", Tag.TAG_STRING)) a.tasted.add(s.getAsString());
        return a;
    }
}
