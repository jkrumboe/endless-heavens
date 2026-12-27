package dev.endlessheavens.cultivation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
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
    private static final int[] REQUIRED = {60, 90, 120, 180, 240, 300, 360, 420, 480};

    private Realm realm = Realm.BODY_TEMPERING;
    private int stage;
    private float qi = 50, progress, body, insight, deviation;
    private SpiritRoot root = SpiritRoot.NONE;
    private Manual manual = Manual.BREATHING_BASICS;
    /** 0 closed, 1 first effect, 2 second effect. */
    private final int[] meridians = new int[Meridian.ALL.length];
    private final List<Foundation> foundations = new ArrayList<>();
    private final Set<String> discoveries = new HashSet<>();

    /** Qi density where the player stands. Kept here so the screen can show it. */
    public float density = 1;

    // Not saved: these reset on death and when leaving the world.
    int strikesLeft;
    int strikeTimer;
    float tribulationDamage;
    boolean changed = true;
    public int techniqueCooldown;

    public Cultivation() {}

    public Cultivation(int realm, int stage, float qi, float progress) {
        set(Realm.byIndex(realm), stage);
        setQi(qi);
        setProgress(progress);
    }

    // --- Saving and syncing use the same format ---

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 2);
        tag.putInt("realm", realm.ordinal());
        tag.putInt("stage", stage);
        tag.putFloat("qi", qi);
        tag.putFloat("progress", progress);
        tag.putFloat("body", body);
        tag.putFloat("insight", insight);
        tag.putFloat("deviation", deviation);
        tag.putString("root", root.getSerializedName());
        tag.putString("manual", manual.getSerializedName());
        tag.putIntArray("meridians", meridians.clone());
        tag.putIntArray("foundations", foundations.stream().mapToInt(Enum::ordinal).toArray());
        ListTag seen = new ListTag();
        discoveries.forEach(d -> seen.add(StringTag.valueOf(d)));
        tag.put("discoveries", seen);
        tag.putFloat("density", density);
        return tag;
    }

    public static Cultivation load(CompoundTag tag) {
        Cultivation c = new Cultivation();
        c.realm = Realm.byIndex(tag.getInt("realm"));
        c.stage = Mth.clamp(tag.getInt("stage"), 0, Realm.STAGES - 1);
        c.body = tag.getFloat("body");
        c.insight = tag.getFloat("insight");
        c.deviation = tag.getFloat("deviation");
        for (SpiritRoot r : SpiritRoot.values()) if (r.getSerializedName().equals(tag.getString("root"))) c.root = r;
        for (Manual m : Manual.values()) if (m.getSerializedName().equals(tag.getString("manual"))) c.manual = m;
        int[] opened = tag.getIntArray("meridians");
        for (int i = 0; i < Math.min(opened.length, c.meridians.length); i++) c.meridians[i] = Mth.clamp(opened[i], 0, 2);
        for (int f : tag.getIntArray("foundations")) c.foundations.add(Foundation.values()[Mth.clamp(f, 0, 3)]);
        tag.getList("discoveries", Tag.TAG_STRING).forEach(d -> c.discoveries.add(d.getAsString()));
        if (tag.getInt("version") < 2) c.upgradeFromFirstVersion();
        c.density = tag.contains("density") ? tag.getFloat("density") : 1;
        c.qi = Mth.clamp(tag.getFloat("qi"), 0, c.maxQi());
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
    public float maxQi() {
        return Math.round((100 + 20 * level() + 40 * realm.ordinal()) * (1 + stat(Stat.MAX_QI) + foundationBonus()));
    }
    public float requiredProgress() { return REQUIRED[Math.min(level(), REQUIRED.length - 1)]; }
    public boolean isProgressFull() { return progress >= requiredProgress(); }
    public boolean isLastStage() { return stage == Realm.STAGES - 1; }
    public boolean inTribulation() { return strikesLeft > 0; }

    public double foundationBonus() { return foundations.stream().mapToDouble(f -> f.bonus).sum(); }

    /** Sum of all bonuses to one stat. */
    public double stat(Stat stat) {
        double sum = 0;
        for (Meridian m : Meridian.ALL) {
            int choice = meridian(m);
            if (choice != 0) {
                Stat.Bonus b = choice == 1 ? m.first : m.second;
                if (b.stat() == stat) sum += b.amount();
            }
        }
        for (Stat.Bonus b : root.bonuses) if (b.stat() == stat) sum += b.amount();
        for (Stat.Bonus b : manual.bonuses) if (b.stat() == stat) sum += b.amount();
        return sum;
    }

    public float qiCostOfNextMeridian() { return Math.min(maxQi(), 60 + 12 * openMeridians()); }
    public float insightForNextMeridian() { return 100 + 8 * openMeridians(); }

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

    public void setRoot(SpiritRoot root) { this.root = root; changed = true; }
    public void setManual(Manual manual) { this.manual = manual; changed = true; }
    public void setMeridian(Meridian m, int choice) { meridians[m.ordinal()] = choice; changed = true; }
    /** Returns true the first time something is discovered. */
    public boolean discover(String what) {
        boolean isNew = discoveries.add(what);
        changed |= isNew;
        return isNew;
    }

    public Component title() {
        return Component.translatable("stage.endlessheavens." + stage, realm.displayName()).withColor(realm.color);
    }
}
