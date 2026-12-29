package dev.endlessheavens.cultivation;

import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.sect.Standing;
import dev.endlessheavens.technique.Technique;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

/** One player's cultivation. Rules for changing it live in {@link CultivationLogic}. */
public class Cultivation {
    public static final IAttachmentSerializer<CompoundTag, Cultivation> SERIALIZER = new IAttachmentSerializer<>() {
        @Override
        public Cultivation read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) { return Cultivation.load(tag); }

        @Override
        public CompoundTag write(Cultivation c, HolderLookup.Provider provider) { return c.save(); }
    };

    /** Seconds of plain meditation needed to finish each stage. */
    private static final double[] CORE_BONUS = {0, 0.05, 0.11, 0.2};
    private static final int[] REQUIRED = {60, 90, 120, 180, 240, 300, 360, 420, 480, 660, 780, 900, 1050, 1200, 1400, 1650, 1900, 2200, 2550, 2900, 3300, 3700, 4200, 4700};

    private Realm realm = Realm.BODY_TEMPERING;
    private int stage;
    private float qi = 50, progress, body, insight, deviation;
    private SpiritRoot root = SpiritRoot.NONE;
    /** Further elements, weaker than the first. */
    private final List<SpiritRoot> minorRoots = new ArrayList<>();
    /** Null for characters from before 1.2 until a testing stone has seen them. */
    @Nullable RootGrade grade;
    /** The grade is known, to the player and to everyone who listens to gossip. */
    boolean tested;
    /** Null until the body has been looked at. */
    @Nullable Constitution constitution;
    private Manual manual = Manual.BREATHING_BASICS;
    /** 0 closed, 1 first effect, 2 second effect. */
    private final int[] meridians = new int[Meridian.ALL.length];
    private final List<Foundation> foundations = new ArrayList<>();
    private final Set<String> discoveries = new HashSet<>();

    /** The life this character was born into: empty for characters from before births existed. */
    public String birth = "";

    /** Choices, enemies and what is still to come. */
    public dev.endlessheavens.story.Saga saga = new dev.endlessheavens.story.Saga();
    /** What cities think of the player, and what the player does there. */
    public dev.endlessheavens.city.CityLife city = new dev.endlessheavens.city.CityLife();
    /** What the great families think of the player. */
    public dev.endlessheavens.clan.ClanLife clans = new dev.endlessheavens.clan.ClanLife();
    /** What this player has learned at the cauldron and the forge. */
    public dev.endlessheavens.craft.Artisan artisan = new dev.endlessheavens.craft.Artisan();
    /** The beasts that go with this player. */
    public dev.endlessheavens.wild.Herd herd = new dev.endlessheavens.wild.Herd();
    /** Master, intent, memories and badges. */
    public dev.endlessheavens.heart.Heart heart = new dev.endlessheavens.heart.Heart();
    /** Whether the aura is shown, hidden, or neither. */
    public Presence.Mode presence = Presence.Mode.PLAIN;
    /** The next death does not count. */
    public boolean returns;

    /** Sect, rank, reputation and mission. */
    public Standing standing = new Standing();
    /** Set while the player is on their own sect's grounds, where a formation gathers Qi. */
    boolean atHome;

    /** How well the golden core was formed. Null before that realm. */
    @Nullable public Quality core;
    /** Game time from which the soul can save its body from death again. */
    public long soulReady;
    /** Where the body waits while the soul is out, or null. Saved, so nobody stays a ghost after a crash. */
    @Nullable Vec3 bodyPlace;
    String bodyWorld = "";
    int bodyMode;
    @Nullable UUID bodyId;
    /** Where the player left the Mortal World. */
    @Nullable public BlockPos mortalGate;
    /** Where the crack was, and when the void behind it falls apart. */
    @Nullable public Vec3 riftFrom;
    public String riftWorld = "";
    public long riftEnds;
    /** Standing in the Spirit World. Kept here so the screen knows. */
    boolean above;
    /** In the Star Sea, where Domain Lords become Saints. */
    boolean amongStars;
    public void amongStars(boolean there) { amongStars = above = there; }
    /** In Open Heaven, where Saints make worlds. */
    boolean inHeaven;
    public void inHeaven(boolean there) { inHeaven = above = there; }
    /** What has been chosen for a world of one's own, in the order of WorldPart. -1 is still open. */
    private final int[] worldParts = {-1, -1, -1, -1};
    /** Where somebody was before they went into a small world. */
    @Nullable public Vec3 worldFrom;
    public String worldFromName = "";
    /** The sky of the small world somebody is in. Only sent. */
    public int worldSky;
    public int[] worldParts() { return worldParts.clone(); }
    public int worldPart(dev.endlessheavens.open.WorldPart p) { return worldParts[p.ordinal()]; }
    public void worldPart(dev.endlessheavens.open.WorldPart p, int choice) {
        worldParts[p.ordinal()] = Mth.clamp(choice, -1, 3);
        markChanged();
    }
    public boolean hasWorldParts() { return java.util.Arrays.stream(worldParts).allMatch(i -> i >= 0); }
    /** The law of one's own world, or -1. */
    public int law() { return realm.atLeast(Realm.WORLD_CREATOR) ? worldParts[3] : -1; }
    /** Waves that are left, as a tone. */
    public int strikesForShow() { return Math.max(0, 9 - strikesLeft); }
    /** Where the next wave of a Saint's tribulation will strike: x and z. */
    double[][] marks = {};
    /** Lets the client draw the right stars in the sky. Only sent, never needed again. */
    public long starSeed;
    /** The last enemy of a breakthrough. Not saved. */
    @Nullable UUID foe;
    int foeMissing;

    /** Riding the sword right now. Not saved. */
    public boolean flying;

    /** Part of the next tribulation's damage that a pill takes away. */
    public float ward;

    /** Known techniques and how practised each one is. */
    private final Map<Technique, Float> techniques = new EnumMap<>(Technique.class);
    private final Technique[] slots = new Technique[Technique.SLOTS];
    private final int[] cooldowns = new int[Technique.values().length];

    /** Qi density where the player stands. Kept here so the screen can show it. */
    public float density = 1;

    /** Not saved: so that a name is only shown when somebody arrives. */
    @Nullable dev.endlessheavens.world.Settlement lastTown;

    // Not saved: these reset on death and when leaving the world.
    int strikesLeft;
    /** The testing stone under this player's hand. */
    @Nullable BlockPos testing;
    int testTicks;
    final List<Component> crowd = new ArrayList<>();
    /** Ticks left of a marrow washing. */
    int washing;
    int strikeTimer;
    float tribulationDamage;
    /** How badly prepared the running breakthrough was begun, 0 to 100. */
    int breakRisk;
    /** Until when a second press means it. */
    long warnedUntil;
    boolean changed = true;
    public boolean guarding;
    public long guardStarted, guardEnded;
    public int wallRunTicks;
    /** How tired the body was a moment ago, see CultivationLogic.fast. */
    float hunger;

    public Cultivation() { learn(Technique.QI_PALM); }

    public Cultivation(int realm, int stage, float qi, float progress) {
        this();
        set(Realm.byIndex(realm), stage);
        setQi(qi);
        setProgress(progress);
    }

    // --- Saving and syncing use the same format ---

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 2);
        realm.save(tag, "realm");
        tag.putInt("stage", stage);
        tag.putFloat("qi", qi);
        tag.putBoolean("amounts", true);
        tag.putFloat("progress", progress);
        tag.putFloat("body", body);
        tag.putFloat("insight", insight);
        tag.putFloat("deviation", deviation);
        tag.putString("root", root.getSerializedName());
        ListTag minor = new ListTag();
        minorRoots.forEach(r -> minor.add(StringTag.valueOf(r.getSerializedName())));
        tag.put("minorRoots", minor);
        if (grade != null) tag.putString("grade", grade.id());
        tag.putBoolean("tested", tested);
        tag.putString("birth", birth);
        if (constitution != null) tag.putString("constitution", constitution.id());
        tag.putString("manual", manual.getSerializedName());
        tag.putIntArray("meridians", meridians.clone());
        tag.putIntArray("foundations", foundations.stream().mapToInt(Enum::ordinal).toArray());
        ListTag seen = new ListTag();
        discoveries.forEach(d -> seen.add(StringTag.valueOf(d)));
        tag.put("discoveries", seen);
        tag.putFloat("density", density);
        CompoundTag known = new CompoundTag();
        techniques.forEach((t, uses) -> known.putFloat(t.getSerializedName(), uses));
        tag.put("techniques", known);
        ListTag chosen = new ListTag();
        for (Technique t : slots) chosen.add(StringTag.valueOf(t == null ? "" : t.getSerializedName()));
        tag.put("slots", chosen);
        tag.putIntArray("cooldowns", cooldowns.clone());
        tag.put("standing", standing.save());
        tag.put("saga", saga.save());
        tag.put("city", city.save());
        tag.put("clans", clans.save());
        tag.put("artisan", artisan.save());
        tag.put("herd", herd.save());
        tag.put("heart", heart.save());
        tag.putBoolean("returns", returns);
        tag.putInt("presence", presence.ordinal());
        tag.putFloat("ward", ward);
        if (core != null) tag.putInt("core", core.ordinal());
        tag.putLong("soulReady", soulReady);
        tag.putBoolean("above", above);
        tag.putBoolean("amongStars", amongStars);
        tag.putBoolean("inHeaven", inHeaven);
        tag.putIntArray("worldParts", worldParts);
        tag.putInt("worldSky", worldSky);
        if (worldFrom != null) {
            tag.putDouble("worldX", worldFrom.x);
            tag.putDouble("worldY", worldFrom.y);
            tag.putDouble("worldZ", worldFrom.z);
            tag.putString("worldFrom", worldFromName);
        }
        if (amongStars) tag.putLong("starSeed", starSeed);
        if (mortalGate != null) tag.putLong("mortalGate", mortalGate.asLong());
        if (!riftWorld.isEmpty() && riftFrom != null) {
            tag.putDouble("riftX", riftFrom.x);
            tag.putDouble("riftY", riftFrom.y);
            tag.putDouble("riftZ", riftFrom.z);
            tag.putString("riftWorld", riftWorld);
            tag.putLong("riftEnds", riftEnds);
        }
        if (bodyPlace != null) {
            tag.putDouble("bodyX", bodyPlace.x);
            tag.putDouble("bodyY", bodyPlace.y);
            tag.putDouble("bodyZ", bodyPlace.z);
            tag.putString("bodyWorld", bodyWorld);
            tag.putInt("bodyMode", bodyMode);
        }
        return tag;
    }

    public static Cultivation load(CompoundTag tag) {
        Cultivation c = new Cultivation();
        c.realm = Realm.load(tag, "realm");
        c.stage = Mth.clamp(tag.getInt("stage"), 0, Realm.STAGES - 1);
        c.body = tag.getFloat("body");
        c.insight = tag.getFloat("insight");
        c.deviation = tag.getFloat("deviation");
        for (SpiritRoot r : SpiritRoot.values()) if (r.getSerializedName().equals(tag.getString("root"))) c.root = r;
        for (Tag t : tag.getList("minorRoots", Tag.TAG_STRING)) for (SpiritRoot r : SpiritRoot.values()) if (r.getSerializedName().equals(t.getAsString())) c.minorRoots.add(r);
        c.grade = RootGrade.byName(tag.getString("grade"));
        c.tested = tag.getBoolean("tested") && c.grade != null;
        c.birth = tag.getString("birth");
        c.constitution = Constitution.byName(tag.getString("constitution"));
        for (Manual m : Manual.values()) if (m.getSerializedName().equals(tag.getString("manual"))) c.manual = m;
        int[] opened = tag.getIntArray("meridians");
        for (int i = 0; i < Math.min(opened.length, c.meridians.length); i++) c.meridians[i] = Mth.clamp(opened[i], 0, 2);
        for (int f : tag.getIntArray("foundations")) c.foundations.add(Foundation.values()[Mth.clamp(f, 0, 3)]);
        tag.getList("discoveries", Tag.TAG_STRING).forEach(d -> c.discoveries.add(d.getAsString()));
        if (tag.contains("techniques")) {
            c.techniques.clear();
            CompoundTag known = tag.getCompound("techniques");
            for (Technique t : Technique.values()) if (known.contains(t.getSerializedName())) c.techniques.put(t, known.getFloat(t.getSerializedName()));
            ListTag chosen = tag.getList("slots", Tag.TAG_STRING);
            for (int i = 0; i < c.slots.length; i++) c.slots[i] = Technique.byName(chosen.getString(i));
            int[] waiting = tag.getIntArray("cooldowns");
            System.arraycopy(waiting, 0, c.cooldowns, 0, Math.min(waiting.length, c.cooldowns.length));
        }
        c.ward = tag.getFloat("ward");
        if (tag.contains("core")) c.core = Quality.values()[Mth.clamp(tag.getInt("core"), 0, 3)];
        c.soulReady = tag.getLong("soulReady");
        c.above = tag.getBoolean("above");
        c.amongStars = tag.getBoolean("amongStars");
        c.inHeaven = tag.getBoolean("inHeaven");
        int[] parts = tag.getIntArray("worldParts");
        for (int i = 0; i < Math.min(4, parts.length); i++) c.worldParts[i] = Mth.clamp(parts[i], -1, 3);
        c.worldSky = Mth.clamp(tag.getInt("worldSky"), 0, 3);
        if (tag.contains("worldFrom")) {
            c.worldFrom = new Vec3(tag.getDouble("worldX"), tag.getDouble("worldY"), tag.getDouble("worldZ"));
            c.worldFromName = tag.getString("worldFrom");
        }
        c.starSeed = tag.getLong("starSeed");
        if (tag.contains("mortalGate")) c.mortalGate = BlockPos.of(tag.getLong("mortalGate"));
        if (tag.contains("riftWorld")) {
            c.riftFrom = new Vec3(tag.getDouble("riftX"), tag.getDouble("riftY"), tag.getDouble("riftZ"));
            c.riftWorld = tag.getString("riftWorld");
            c.riftEnds = tag.getLong("riftEnds");
        }
        if (tag.contains("bodyWorld")) {
            c.bodyPlace = new Vec3(tag.getDouble("bodyX"), tag.getDouble("bodyY"), tag.getDouble("bodyZ"));
            c.bodyWorld = tag.getString("bodyWorld");
            c.bodyMode = tag.getInt("bodyMode");
        }
        c.standing = Standing.load(tag.getCompound("standing"));
        c.saga = dev.endlessheavens.story.Saga.load(tag.getCompound("saga"));
        c.city = dev.endlessheavens.city.CityLife.load(tag.getCompound("city"));
        c.clans = dev.endlessheavens.clan.ClanLife.load(tag.getCompound("clans"));
        c.artisan = dev.endlessheavens.craft.Artisan.load(tag.getCompound("artisan"));
        c.herd = dev.endlessheavens.wild.Herd.load(tag.getCompound("herd"));
        c.heart = dev.endlessheavens.heart.Heart.load(tag.getCompound("heart"));
        c.returns = tag.getBoolean("returns");
        c.presence = Presence.Mode.byIndex(tag.getInt("presence"));
        if (tag.getInt("version") < 2) c.upgradeFromFirstVersion();
        c.density = tag.contains("density") ? tag.getFloat("density") : 1;
        c.qi = Mth.clamp(tag.getFloat("qi") * (tag.contains("amounts") ? 1 : c.realm.worth()), 0, c.maxQi()); // before 3.4 there was far less of it
        c.progress = Mth.clamp(tag.getFloat("progress"), 0, c.requiredProgress());
        return c;
    }

    /** Characters from 0.1 had no body, insight or foundations. Give them a fair start. */
    private void upgradeFromFirstVersion() {
        body = insight = trainingCap() / 2;
        while (foundations.size() < realm.ordinal()) foundations.add(Foundation.SOLID);
    }

    // --- Reading ---

    public Realm realm() { return realm; }
    public int stage() { return stage; }
    public float qi() { return qi; }
    public float progress() { return progress; }
    public float body() { return body; }
    public float insight() { return insight; }
    public float deviation() { return deviation; }
    public SpiritRoot root() { return root; }
    public List<SpiritRoot> minorRoots() { return minorRoots; }
    /** Unknown grades count as Black, which changes nothing. */
    public RootGrade grade() { return grade == null ? RootGrade.BLACK : grade; }
    public boolean isTested() { return tested; }
    @Nullable public Birth birth() { return Birth.byId(birth); }
    /** Has not chosen a life yet. */
    public boolean isUnborn() { return birth.equals(Birth.PENDING); }
    public boolean isBornAbove() { return birth() != null && birth().above; }
    public boolean hasElement(SpiritRoot r) { return root == r || minorRoots.contains(r); }
    /** One element draws in Qi without a quarrel. Five of them argue about every breath. */
    public double purity() { return root == SpiritRoot.NONE ? 0 : new double[] {0.1, 0, -0.05, -0.1, -0.15}[Math.min(minorRoots.size(), 4)]; }
    /** With the grade, if it is known. */
    public Component rootName() { return tested ? Component.translatable("root.endlessheavens.graded", grade().displayName(), root.displayName()) : root.displayName(); }
    public Constitution constitution() { return constitution == null ? Constitution.MORTAL : constitution; }
    public Manual manual() { return manual; }
    public List<Foundation> foundations() { return foundations; }
    public int meridian(Meridian m) { return meridians[m.ordinal()]; }
    public int openMeridians() {
        int open = 0;
        for (int m : meridians) if (m != 0) open++;
        return open;
    }

    /** Counts every stage of every realm, from 0. */
    public int level() { return realm.ordinal() * Realm.STAGES + stage; }
    /** Highest body and insight possible in this realm. */
    public float trainingCap() { return 100 * (realm.ordinal() + 1); }
    /** Body and insight needed before a breakthrough can be tried. */
    public float trainingNeeded() { return trainingCap() / 2; }
    /** What comes back every second without doing anything. */
    public float breath(float density) { return realm.flow() * 0.2F * Mth.clamp(density, 0.5F, 2); }
    /** A large amount, short enough for a small place. */
    public static String count(double n) {
        return n < 10000 ? String.valueOf((long) n) : n < 100000 ? String.format(java.util.Locale.ROOT, "%.1fk", Math.floor(n / 100) / 10) : (long) (n / 1000) + "k";
    }
    public float maxQi() {
        return Math.round(realm.storage(stage) * (1 + stat(Stat.MAX_QI) + foundationBonus()));
    }
    /** What a stage in the middle of a realm needs. */
    static float usualStage(int realm) { return REQUIRED[realm * Realm.STAGES + 1]; }
    public float requiredProgress() { return REQUIRED[Math.min(level(), REQUIRED.length - 1)]; }
    public boolean isProgressFull() { return progress >= requiredProgress(); }
    public boolean isLastStage() { return stage == Realm.STAGES - 1; }
    public boolean inTribulation() { return strikesLeft > 0 || foe != null || heart.facing != null; }
    /** The double with this id belongs to this player. */
    public boolean owns(UUID id) { return id.equals(foe) || id.equals(bodyId); }

    public double foundationBonus() { return foundations.stream().mapToDouble(f -> f.bonus).sum() + (core == null ? 0 : CORE_BONUS[core.ordinal()]); }

    /** Sum of all bonuses to one stat. */
    public double stat(Stat stat) {
        double sum = dev.endlessheavens.item.DivineTrophy.bonus(this, stat);
        for (Meridian m : Meridian.ALL) {
            int choice = meridian(m);
            if (choice != 0) {
                Stat.Bonus b = choice == 1 ? m.first : m.second;
                if (b.stat() == stat) sum += b.amount();
            }
        }
        if (root != SpiritRoot.NONE) {
            for (Stat.Bonus b : root.bonuses) if (b.stat() == stat) sum += b.amount();
            for (SpiritRoot r : minorRoots) for (Stat.Bonus b : r.bonuses) if (b.stat() == stat) sum += b.amount() / 2;
            for (Stat.Bonus b : grade().bonuses) if (b.stat() == stat) sum += b.amount();
            if (stat == Stat.CULTIVATION) sum += purity();
        }
        if (constitution != null) for (Stat.Bonus b : constitution.bonuses) if (b.stat() == stat) sum += b.amount() * Constitution.share(body);
        for (Stat.Bonus b : manual.bonuses) if (b.stat() == stat) sum += b.amount();
        if (law() >= 0) for (Stat.Bonus b : dev.endlessheavens.open.WorldPart.law(law())) if (b.stat() == stat) sum += b.amount();
        return sum;
    }

    public float qiCostOfNextMeridian() { return Math.min(maxQi(), 80 + 16 * openMeridians()); }
    public float insightForNextMeridian() { return 100 + 8 * openMeridians(); }

    // --- Techniques ---

    /** How many realms somebody has outgrown a technique. */
    public int lead(Technique t) { return Math.max(0, realm.ordinal() - t.realm().ordinal()); }
    /** The form a technique takes, 0 to 3. Power alone carries it to the third, only practice to the last. */
    public int form(Technique t) { return Math.max(Technique.masteryLevel(mastery(t)), Math.min(Technique.MAX_MASTERY - 1, lead(t))); }
    public double skillFactor(Technique t) { return 1 + 0.25 * Technique.masteryLevel(mastery(t)); }
    public double realmFactor(Technique t) { return 1 + 0.12 * lead(t); }
    /** Whoever has outgrown a technique puts far more Qi into it, that is where its power comes from, but it is a smaller part of what they have. Practice wastes less. */
    public float qiCost(Technique t) { return Math.round(t.cost * t.realm().worth() * Math.pow(1.7, lead(t)) * (1 - 0.1F * Technique.masteryLevel(mastery(t)))); }

    public boolean knows(Technique t) { return techniques.containsKey(t); }
    public float mastery(Technique t) { return techniques.getOrDefault(t, 0F); }
    @Nullable public Technique slot(int i) { return slots[i]; }
    public int cooldown(Technique t) { return cooldowns[t.ordinal()]; }
    public void setCooldown(Technique t, int ticks) { cooldowns[t.ordinal()] = ticks; changed = true; }
    /** Runs on both sides, so the client can show the time left. */
    public void tickCooldowns() { for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--; }
    public void addMastery(Technique t, float amount) { techniques.merge(t, amount, Float::sum); changed = true; }

    public void learn(Technique t) {
        if (techniques.putIfAbsent(t, 0F) != null) return;
        changed = true;
        if (t.isMovement()) {
            if (slots[Technique.MOVEMENT_SLOT] == null) slots[Technique.MOVEMENT_SLOT] = t;
            return;
        }
        for (int i = 0; i < Technique.MOVEMENT_SLOT; i++) if (slots[i] == null) { slots[i] = t; return; }
    }

    /** Puts a known technique into a slot. If it was in another one, they trade places. */
    public void assign(int slot, Technique t) {
        if (slot < 0 || slot >= slots.length || !knows(t) || t.isMovement() != (slot == Technique.MOVEMENT_SLOT)) return;
        for (int i = 0; i < slots.length; i++) if (slots[i] == t) slots[i] = slots[slot];
        slots[slot] = t;
        changed = true;
    }

    // --- Changing ---

    public void markChanged() { changed = true; }

    public void set(Realm realm, int stage) {
        this.realm = realm;
        this.stage = Mth.clamp(stage, 0, Realm.STAGES - 1);
        progress = 0;
        changed = true;
    }

    public void setQi(float value) {
        float clamped = Mth.clamp(value, 0, maxQi());
        changed |= clamped != qi;
        qi = clamped;
    }

    public void setProgress(float value) {
        float clamped = Mth.clamp(value, 0, requiredProgress());
        changed |= clamped != progress;
        progress = clamped;
    }

    public void setBody(float value) {
        body = Mth.clamp(value, 0, Math.max(body, trainingCap()));
        changed = true;
    }

    public void setInsight(float value) {
        insight = Mth.clamp(value, 0, Math.max(insight, trainingCap()));
        changed = true;
    }

    public void setDeviation(float value) {
        float clamped = Mth.clamp(value, 0, 100);
        changed |= clamped != deviation;
        deviation = clamped;
    }

    /** A pure root of this element. The grade stays. */
    public void setRoot(SpiritRoot root) { setRoots(root, List.of()); }

    public void setRoots(SpiritRoot main, List<SpiritRoot> minor) {
        root = main;
        minorRoots.clear();
        minorRoots.addAll(minor);
        changed = true;
    }

    public void setGrade(RootGrade grade) { this.grade = grade; changed = true; }
    public void setConstitution(@Nullable Constitution body) { constitution = body; changed = true; }
    public void setTested(boolean tested) { this.tested = tested; changed = true; }

    /** Draws new elements. A mutated root is never a poor one. */
    void rollRoot(RandomSource random) {
        SpiritRoot main = SpiritRoot.random(random);
        List<SpiritRoot> others = new ArrayList<>();
        if (main.isMutant()) {
            if (grade != null && grade.ordinal() < RootGrade.BLACK.ordinal()) grade = RootGrade.BLACK;
        } else {
            for (SpiritRoot r : SpiritRoot.values()) if (r != SpiritRoot.NONE && r != main && !r.isMutant()) others.add(r);
            int roll = random.nextInt(100), count = roll < 20 ? 0 : roll < 62 ? 1 : roll < 86 ? 2 : roll < 95 ? 3 : 4;
            while (others.size() > count) others.remove(random.nextInt(others.size()));
        }
        setRoots(main, others);
    }

    void forget(Technique t) {
        if (techniques.remove(t) == null) return;
        for (int i = 0; i < slots.length; i++) if (slots[i] == t) slots[i] = null;
        changed = true;
    }
    public void setManual(Manual manual) { this.manual = manual; changed = true; }
    public void setMeridian(Meridian m, int choice) { meridians[m.ordinal()] = choice; changed = true; }
    /** Returns true the first time something is discovered. */
    public boolean discover(String what) {
        boolean isNew = discoveries.add(what);
        changed |= isNew;
        return isNew;
    }

    public boolean hasDiscovered(String what) { return discoveries.contains(what); }

    public Component title() {
        return Component.translatable("stage.endlessheavens." + stage, realm.displayName()).withColor(realm.color);
    }
}
