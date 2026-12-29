package dev.endlessheavens.heart;

import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.road.Traveller;
import dev.endlessheavens.technique.Technique;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/** What goes on inside of somebody: a master's lessons, their intent, what they carry with them, and what they have proved. Saved with the cultivation. */
public final class Heart {
    // --- The master ---

    /** Number of the great cultivator who teaches this player, or -1. */
    public int master = -1;
    /** What the master thinks of the player, 0 to 100. */
    public int trust = 50;
    /** How many lessons are done, and how far the current one has come. -1: not asked for yet. */
    public int lesson, progress = -1;
    /** For the lesson about one technique. */
    @Nullable public Technique studied;
    /** Good deeds that a disappointed master still wants to see. */
    public int amends;
    /** The player has stood by the master in danger. */
    public boolean repaid;
    /** Game time from which the master may need help, or 0. */
    public long danger;
    /** A master has taught this player everything. That stays, whoever comes next. */
    public boolean graduated;
    /** Somebody has seen what the player is made of and will come, or -1. */
    public int offer = -1;
    public long offerAt;

    // --- Intent ---

    @Nullable public Intent intent;
    public float depth;

    // --- What is carried along ---

    /** Innocent people killed, promises broken, and good deeds. */
    public int blood, broken, deeds;
    /** Which memories rest, and how heavy they were then. */
    final Map<Memory, Integer> laid = new EnumMap<>(Memory.class);

    // --- Crafts ---

    /** The rank that a guild has confirmed for each craft. */
    private final int[] badges = new int[Craft.values().length];
    final long[] examDay = {-1, -1, -1};

    // --- Not saved ---

    /** The master, as they stand in the world right now, and for how many more seconds. */
    @Nullable Traveller body;
    int stays;
    /** Seconds until the master comes to look at a finished lesson. */
    int report = 6;
    /** Seconds of sitting in one place that has something to say. */
    int listening;
    @Nullable Intent heard;
    final Set<Intent> refused = new HashSet<>();
    /** Where the player stood a second ago, and since when they have not moved. */
    net.minecraft.world.phys.Vec3 stood = net.minecraft.world.phys.Vec3.ZERO;
    long stillSince;
    /** The current technique was thrown from a firm stand, and how often its force may still go on to others. */
    boolean rooted;
    int echoes;
    /** The technique before this one, when that was, and until when the guard is still remembered. */
    @Nullable Technique last;
    long lastCast, moonUntil;
    /** The memory that speaks right now, and until when it waits for an answer. */
    @Nullable public Memory facing;
    int wait;
    /** The memory that has taken a shape, and whether the player has said that it was not them. */
    @Nullable public Memory fighting;
    boolean denied;
    /** A test of patience in front of this great cultivator: seconds left to sit, and seconds left to sit down. */
    int tester = -1, testing, grace;
    boolean seated, warned, shielded;
    @Nullable Trouble trouble;

    /** Enemies of the master, who found them first. */
    static final class Trouble {
        BlockPos place = BlockPos.ZERO;
        java.util.List<java.util.UUID> foes = new java.util.ArrayList<>();
        int wave, time;
    }

    public int badge(Craft craft) { return badges[craft.ordinal()]; }
    public void setBadge(Craft craft, int rank) { badges[craft.ordinal()] = Mth.clamp(rank, 0, Craft.LAST_RANK); }
    /** The craft with the highest confirmed rank, or null. */
    @Nullable
    public Craft pride() {
        Craft best = null;
        for (Craft c : Craft.values()) if (badge(c) > (best == null ? 0 : badge(best))) best = c;
        return best;
    }

    public boolean hasMaster() { return master >= 0; }
    @Nullable public Lesson lesson() { return !hasMaster() || lesson >= Lesson.values().length ? null : Lesson.path(master).get(lesson); }
    public boolean isTaught() { return hasMaster() && lesson >= Lesson.values().length; }
    /** Everything is done, only the master has not seen it yet. */
    public boolean isLessonDone() { return lesson() != null && progress >= lesson().amount; }
    /** The lesson has been explained, and is not done yet. */
    boolean learns(Lesson l) { return progress >= 0 && lesson() == l; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("master", master);
        tag.putInt("trust", trust);
        tag.putInt("lesson", lesson);
        tag.putInt("progress", progress);
        if (studied != null) tag.putString("studied", studied.getSerializedName());
        tag.putInt("amends", amends);
        tag.putBoolean("repaid", repaid);
        tag.putLong("danger", danger);
        tag.putBoolean("graduated", graduated);
        tag.putInt("offer", offer);
        tag.putLong("offerAt", offerAt);
        if (intent != null) tag.putString("intent", intent.id());
        tag.putFloat("depth", depth);
        tag.putInt("blood", blood);
        tag.putInt("broken", broken);
        tag.putInt("deeds", deeds);
        CompoundTag rest = new CompoundTag();
        laid.forEach((m, n) -> rest.putInt(m.id(), n));
        tag.put("laid", rest);
        tag.putIntArray("badges", badges.clone());
        tag.putLongArray("examDay", examDay.clone());
        return tag;
    }

    public static Heart load(CompoundTag tag) {
        Heart h = new Heart();
        if (!tag.contains("master")) return h; // from before 1.10
        h.master = tag.getInt("master");
        h.trust = Mth.clamp(tag.getInt("trust"), 0, 100);
        h.lesson = Mth.clamp(tag.getInt("lesson"), 0, Lesson.values().length);
        h.progress = tag.getInt("progress");
        h.studied = Technique.byName(tag.getString("studied"));
        h.amends = tag.getInt("amends");
        h.repaid = tag.getBoolean("repaid");
        h.danger = tag.getLong("danger");
        h.graduated = tag.getBoolean("graduated");
        h.offer = tag.getInt("offer");
        h.offerAt = tag.getLong("offerAt");
        h.intent = Intent.byId(tag.getString("intent"));
        h.depth = tag.getFloat("depth");
        h.blood = tag.getInt("blood");
        h.broken = tag.getInt("broken");
        h.deeds = tag.getInt("deeds");
        CompoundTag rest = tag.getCompound("laid");
        for (Memory m : Memory.values()) if (rest.contains(m.id())) h.laid.put(m, rest.getInt(m.id()));
        int[] ranks = tag.getIntArray("badges");
        for (int i = 0; i < Math.min(ranks.length, h.badges.length); i++) h.badges[i] = Mth.clamp(ranks[i], 0, Craft.LAST_RANK);
        long[] days = tag.getLongArray("examDay");
        System.arraycopy(days, 0, h.examDay, 0, Math.min(days.length, h.examDay.length));
        return h;
    }
}
