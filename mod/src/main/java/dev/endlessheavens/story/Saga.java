package dev.endlessheavens.story;

import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.world.Settlement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

/** One player's story so far: what they chose, whom they angered, and what is still to come. Saved with the cultivation. */
public final class Saga {
    /** Those who remember an insult. */
    public enum Power {
        /** House Luan, whose young master is not used to hearing no. */ HOUSE,
        /** Lords, magistrates and guards. */ LAW,
        /** The Hollow Court, which puts out the lamps. */ COURT;
        public Component displayName() { return Component.translatable("power.endlessheavens." + name().toLowerCase(Locale.ROOT)); }
    }

    /** A settlement as the story remembers it. */
    public record Spot(String name, BlockPos centre, int radius, String world) {
        public static final Spot NOWHERE = new Spot("", BlockPos.ZERO, 0, "");

        public static Spot of(Settlement s, String world, int y) {
            int radius = switch (s.kind()) {
                case "village" -> 33;
                case "town" -> s.above() ? 77 : 53;
                case "city" -> s.above() ? 153 : 105;
                default -> s.above() ? 201 : 153;
            };
            return new Spot(s.key(), new BlockPos(s.x(), y, s.z()), radius, world);
        }

        public MutableComponent displayName() { return name.isEmpty() ? Component.translatable("saga.endlessheavens.somewhere") : Settlement.named(name); }
        public String id() { return centre.getX() + "/" + centre.getZ(); }
        public boolean contains(BlockPos pos, String in, int more) {
            return !name.isEmpty() && world.equals(in) && Math.max(Math.abs(pos.getX() - centre.getX()), Math.abs(pos.getZ() - centre.getZ())) <= radius + more;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("name", name);
            tag.putLong("centre", centre.asLong());
            tag.putInt("radius", radius);
            tag.putString("world", world);
            return tag;
        }
        public static Spot load(CompoundTag tag) { return new Spot(tag.getString("name"), BlockPos.of(tag.getLong("centre")), tag.getInt("radius"), tag.getString("world")); }
    }

    /** A line in the chronicle of this life. */
    public record Line(String key, String place, int day, @Nullable Clan clan) {}

    /** Something that will happen: a scene, or one of its results. */
    record Coming(String scene, String result, long due, Spot spot, @Nullable Clan clan) {}

    private static final int LINES = 80;

    public final Set<String> marks = new HashSet<>();
    public final List<Line> log = new ArrayList<>();
    public final List<Task> tasks = new ArrayList<>();
    final List<Coming> coming = new ArrayList<>();
    /** City events that happened lately, so that they do not repeat at once. */
    final List<String> recent = new ArrayList<>();
    /** From -100, feared, to 100, loved. */
    public int renown;
    private final int[] grudge = new int[Power.values().length];
    /** Decides which of the possible chapters this life gets. -1: the story has not begun. */
    public int fate = -1;
    long nextMain, nextEvent, begun;
    /** What the main story waits for, as a language key. */
    public String goal = "";
    /** What happens if the game is closed in the middle of a fight. */
    String unfinished = "";
    Spot unfinishedAt = Spot.NOWHERE;
    @Nullable Clan unfinishedWith;

    // Not saved
    @Nullable public Fight fight;
    @Nullable public UUID actor;
    @Nullable Scene playing;
    /** The family that the scene is about. */
    @Nullable Clan with;
    Spot stage = Spot.NOWHERE;
    int patience;

    /** Whoever the player is fighting because of the story. */
    public static final class Fight {
        final Scene scene;
        final Spot spot;
        @Nullable final Clan clan;
        final BlockPos centre;
        final String win, lose;
        /** Null for a duel. */
        @Nullable final Task.Kind attackers;
        final int waves;
        final float strength;
        int wave, wait = 4, time;
        public List<UUID> foes = List.of();

        Fight(Scene scene, Spot spot, @Nullable Clan clan, BlockPos centre, String win, String lose, @Nullable Task.Kind attackers, int waves, float strength) {
            this.scene = scene;
            this.spot = spot;
            this.clan = clan;
            this.centre = centre;
            this.win = win;
            this.lose = lose;
            this.attackers = attackers;
            this.waves = waves;
            this.strength = strength;
        }
    }

    public int grudge(Power p) { return grudge[p.ordinal()]; }
    void addGrudge(Power p, int amount) { grudge[p.ordinal()] = Mth.clamp(grudge(p) + amount, -100, 100); }
    public void addRenown(int amount) { renown = Mth.clamp(renown + amount, -100, 100); }
    public boolean has(String mark) { return marks.contains(mark); }
    public boolean isDone(String scene) { return marks.contains("done/" + scene); }

    void write(String key, Spot spot, int day, @Nullable Clan clan) {
        log.add(new Line(key, spot.name(), day, clan));
        while (log.size() > LINES) log.removeFirst();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("fate", fate);
        tag.putInt("renown", renown);
        tag.putIntArray("grudge", grudge.clone());
        tag.putLong("nextMain", nextMain);
        tag.putLong("nextEvent", nextEvent);
        tag.putLong("begun", begun);
        tag.putString("goal", goal);
        tag.put("marks", strings(marks.stream().sorted().toList()));
        tag.put("recent", strings(recent));
        ListTag lines = new ListTag(), jobs = new ListTag(), later = new ListTag();
        for (Line l : log) {
            CompoundTag t = new CompoundTag();
            t.putString("key", l.key);
            t.putString("place", l.place);
            t.putInt("day", l.day);
            if (l.clan != null) t.putString("clan", l.clan.id());
            lines.add(t);
        }
        for (Task t : tasks) jobs.add(t.save());
        for (Coming c : coming) {
            CompoundTag t = new CompoundTag();
            t.putString("scene", c.scene);
            t.putString("result", c.result);
            t.putLong("due", c.due);
            t.put("spot", c.spot.save());
            if (c.clan != null) t.putString("clan", c.clan.id());
            later.add(t);
        }
        tag.put("log", lines);
        tag.put("tasks", jobs);
        tag.put("coming", later);
        String open = fight == null ? unfinished : fight.scene.id + ":" + fight.lose;
        if (!open.isEmpty()) {
            tag.putString("unfinished", open);
            tag.put("unfinishedAt", (fight == null ? unfinishedAt : fight.spot).save());
            Clan clan = fight == null ? unfinishedWith : fight.clan;
            if (clan != null) tag.putString("unfinishedWith", clan.id());
        }
        return tag;
    }

    public static Saga load(CompoundTag tag) {
        Saga s = new Saga();
        if (!tag.contains("fate")) return s;
        s.fate = tag.getInt("fate");
        s.renown = tag.getInt("renown");
        int[] angry = tag.getIntArray("grudge");
        System.arraycopy(angry, 0, s.grudge, 0, Math.min(angry.length, s.grudge.length));
        s.nextMain = tag.getLong("nextMain");
        s.nextEvent = tag.getLong("nextEvent");
        s.begun = tag.getLong("begun");
        s.goal = tag.getString("goal");
        tag.getList("marks", Tag.TAG_STRING).forEach(t -> s.marks.add(t.getAsString()));
        tag.getList("recent", Tag.TAG_STRING).forEach(t -> s.recent.add(t.getAsString()));
        for (Tag t : tag.getList("log", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag l) s.log.add(new Line(l.getString("key"), l.getString("place"), l.getInt("day"), Clan.byName(l.getString("clan"))));
        for (Tag t : tag.getList("tasks", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag l) s.tasks.add(Task.load(l));
        for (Tag t : tag.getList("coming", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag l) s.coming.add(new Coming(l.getString("scene"), l.getString("result"), l.getLong("due"), Spot.load(l.getCompound("spot")), Clan.byName(l.getString("clan"))));
        s.unfinished = tag.getString("unfinished");
        if (!s.unfinished.isEmpty()) s.unfinishedAt = Spot.load(tag.getCompound("unfinishedAt"));
        s.unfinishedWith = Clan.byName(tag.getString("unfinishedWith"));
        return s;
    }

    private static ListTag strings(List<String> all) {
        ListTag list = new ListTag();
        all.forEach(s -> list.add(StringTag.valueOf(s)));
        return list;
    }
}
